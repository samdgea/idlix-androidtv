package com.idlix.mobile.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

class OfflinePlaybackTest {

    private val playlistFile = File.createTempFile("master", ".m3u8").apply { deleteOnExit() }

    private fun episode(
        contentId: String,
        slug: String = "100-days-of-deception",
        season: Int? = 1,
        episode: Int? = 1,
        status: DownloadStatus = DownloadStatus.COMPLETED,
        playlistPath: String? = playlistFile.absolutePath
    ) = OfflineDownloadItem(
        contentId = contentId,
        contentType = "episode",
        slug = slug,
        title = "S${season}E${episode}",
        seriesTitle = "100 Days of Deception",
        seasonNumber = season,
        episodeNumber = episode,
        status = status,
        localPlaylistPath = playlistPath
    )

    private fun movie(
        contentId: String,
        slug: String = "some-movie",
        status: DownloadStatus = DownloadStatus.COMPLETED,
        playlistPath: String? = playlistFile.absolutePath
    ) = OfflineDownloadItem(
        contentId = contentId,
        contentType = "movie",
        slug = slug,
        title = "Some Movie",
        status = status,
        localPlaylistPath = playlistPath
    )

    @Test
    fun `exact contentId match is returned`() {
        val stored = episode("stored-ep-1")
        val input = listOf(episode("other-ep", episode = 2), stored)

        val found = OfflinePlayback.findPlayableOffline(
            downloads = input,
            contentId = "stored-ep-1",
            contentType = "episode",
            slug = null
        )

        assertEquals(stored, found)
    }

    @Test
    fun `slug plus season and episode match when contentId differs`() {
        val stored = episode("stored-ep-1")
        val input = listOf(episode("stored-ep-2", episode = 2), stored)

        val found = OfflinePlayback.findPlayableOffline(
            downloads = input,
            contentId = "detail-ep-1",
            contentType = "episode",
            slug = "100-days-of-deception",
            seasonNumber = 1,
            episodeNumber = 1
        )

        assertEquals(stored, found)
    }

    @Test
    fun `movie matches by slug when contentId differs`() {
        val stored = movie("stored-movie")
        val input = listOf(movie("other-movie", slug = "another-movie"), stored)

        val found = OfflinePlayback.findPlayableOffline(
            downloads = input,
            contentId = "detail-movie",
            contentType = "movie",
            slug = "some-movie"
        )

        assertEquals(stored, found)
    }

    @Test
    fun `no match returns null`() {
        val input = listOf(episode("stored-ep-1"), movie("stored-movie"))

        assertNull(
            OfflinePlayback.findPlayableOffline(
                downloads = input,
                contentId = "missing",
                contentType = "episode",
                slug = "unknown-slug"
            )
        )
        assertNull(
            OfflinePlayback.findPlayableOffline(
                downloads = emptyList(),
                contentId = "missing",
                contentType = "episode",
                slug = "100-days-of-deception"
            )
        )
    }

    @Test
    fun `completed item with missing file returns null`() {
        val missingPath = File(playlistFile.parent, "missing-${System.nanoTime()}/master.m3u8").absolutePath
        val stored = episode("stored-ep-1", playlistPath = missingPath)

        assertFalse(stored.isPlayableOffline)
        assertNull(
            OfflinePlayback.findPlayableOffline(
                downloads = listOf(stored),
                contentId = "stored-ep-1",
                contentType = "episode",
                slug = "100-days-of-deception",
                seasonNumber = 1,
                episodeNumber = 1
            )
        )
    }

    @Test
    fun `exact id match wins over slug fallback`() {
        val byId = episode("exact-id", episode = 2)
        val bySlug = episode("slug-only", episode = 1)
        val input = listOf(bySlug, byId)

        val found = OfflinePlayback.findPlayableOffline(
            downloads = input,
            contentId = "exact-id",
            contentType = "episode",
            slug = "100-days-of-deception",
            seasonNumber = 1,
            episodeNumber = 1
        )

        assertEquals(byId, found)
    }

    @Test
    fun `unplayable exact id falls back to slug match`() {
        val downloading = episode("exact-id", episode = 1, status = DownloadStatus.DOWNLOADING)
        val playable = episode("slug-only", episode = 1)
        val input = listOf(downloading, playable)

        val found = OfflinePlayback.findPlayableOffline(
            downloads = input,
            contentId = "exact-id",
            contentType = "episode",
            slug = "100-days-of-deception",
            seasonNumber = 1,
            episodeNumber = 1
        )

        assertEquals(playable, found)
    }

    @Test
    fun `episode with wrong numbers does not match via slug`() {
        val stored = episode("stored-ep-2", episode = 2)

        assertNull(
            OfflinePlayback.findPlayableOffline(
                downloads = listOf(stored),
                contentId = "detail-ep-1",
                contentType = "episode",
                slug = "100-days-of-deception",
                seasonNumber = 1,
                episodeNumber = 1
            )
        )
    }

    @Test
    fun `slug match without numbers returns first playable`() {
        val first = episode("first-ep", episode = 2)
        val second = episode("second-ep", episode = 5)
        val input = listOf(first, second)

        val found = OfflinePlayback.findPlayableOffline(
            downloads = input,
            contentId = "detail-ep",
            contentType = "episode",
            slug = "100-days-of-deception"
        )

        assertEquals(first, found)
    }

    @Test
    fun `isNetworkError detects connection failures only`() {
        assertTrue(OfflinePlayback.isNetworkError(IOException("Failed to connect")))
        assertTrue(
            OfflinePlayback.isNetworkError(
                Exception("Gagal menghubungi server klaim pemutaran: Failed to connect to /104.26.5.185:443")
            )
        )
        assertFalse(OfflinePlayback.isNetworkError(Exception("Gagal mengklaim sesi pemutaran (HTTP 403).")))
        assertFalse(OfflinePlayback.isNetworkError(Exception("Verifikasi keamanan diperlukan.")))
        assertFalse(OfflinePlayback.isNetworkError(Exception("Failed to play stream")))
    }
}
