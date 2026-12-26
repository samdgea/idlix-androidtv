package com.idlix.mobile.download

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadFolderNamesTest {

    private fun episode(contentId: String) = OfflineDownloadItem(
        contentId = contentId,
        contentType = "episode",
        slug = contentId,
        title = "S1E1 - Episode 1",
        seriesTitle = "100 Days of Deception",
        episodeTitle = "S1E1: Episode 1",
        seasonNumber = 1,
        episodeNumber = 1,
        status = DownloadStatus.COMPLETED
    )

    private fun movie(contentId: String) = OfflineDownloadItem(
        contentId = contentId,
        contentType = "movie",
        slug = contentId,
        title = "Some Movie",
        status = DownloadStatus.COMPLETED
    )

    @Test
    fun `episode folder name is the sanitized contentId`() {
        assertEquals("ep_123", DownloadFolderNames.folderName(episode("ep:123")))
    }

    @Test
    fun `movie folder name is the sanitized contentId`() {
        assertEquals("movie_456", DownloadFolderNames.folderName(movie("movie 456")))
    }

    @Test
    fun `special characters become underscores`() {
        assertEquals("a_b_c_d_e", DownloadFolderNames.sanitize("a/b:c d!e"))
    }

    @Test
    fun `dots dashes and underscores are kept`() {
        assertEquals("a.b-c_d", DownloadFolderNames.sanitize("a.b-c_d"))
    }
}
