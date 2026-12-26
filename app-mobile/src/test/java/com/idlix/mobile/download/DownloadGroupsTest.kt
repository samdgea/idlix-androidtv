package com.idlix.mobile.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadGroupsTest {

    private fun episode(
        contentId: String,
        seriesTitle: String? = "100 Days of Deception",
        season: Int? = 1,
        episode: Int? = 1,
        status: DownloadStatus = DownloadStatus.COMPLETED
    ) = OfflineDownloadItem(
        contentId = contentId,
        contentType = "episode",
        slug = contentId,
        title = "S${season}E${episode}",
        seriesTitle = seriesTitle,
        seasonNumber = season,
        episodeNumber = episode,
        status = status
    )

    private fun movie(contentId: String) = OfflineDownloadItem(
        contentId = contentId,
        contentType = "movie",
        slug = contentId,
        title = "Some Movie",
        status = DownloadStatus.COMPLETED
    )

    @Test
    fun `same series episodes form one group in season and episode order`() {
        val input = listOf(
            episode("e5", episode = 5),
            episode("e1s2", season = 2, episode = 1),
            episode("e1", episode = 1),
            episode("e2", episode = 2)
        )

        val entries = DownloadGroups.groupCompleted(input)

        assertEquals(1, entries.size)
        val folder = entries[0] as DownloadGroups.CompletedEntry.Folder
        assertEquals("100 Days of Deception", folder.title)
        assertEquals(listOf("e1", "e2", "e5", "e1s2"), folder.items.map { it.contentId })
    }

    @Test
    fun `different series form different groups in first appearance order`() {
        val input = listOf(
            episode("b1", seriesTitle = "Series B"),
            episode("a1", seriesTitle = "Series A"),
            episode("b2", seriesTitle = "Series B", episode = 2)
        )

        val entries = DownloadGroups.groupCompleted(input)

        val folders = entries.filterIsInstance<DownloadGroups.CompletedEntry.Folder>()
        assertEquals(listOf("Series B", "Series A"), folders.map { it.title })
        assertEquals(listOf("b1", "b2"), folders[0].items.map { it.contentId })
    }

    @Test
    fun `movies are not foldered`() {
        val input = listOf(movie("m1"), episode("e1"), movie("m2"))

        val entries = DownloadGroups.groupCompleted(input)

        assertEquals(3, entries.size)
        assertTrue(entries[0] is DownloadGroups.CompletedEntry.Single)
        assertTrue(entries[1] is DownloadGroups.CompletedEntry.Folder)
        assertTrue(entries[2] is DownloadGroups.CompletedEntry.Single)
        assertEquals("m1", (entries[0] as DownloadGroups.CompletedEntry.Single).item.contentId)
        assertEquals("m2", (entries[2] as DownloadGroups.CompletedEntry.Single).item.contentId)
    }

    @Test
    fun `episodes without series title are not foldered`() {
        val input = listOf(
            episode("no-series-null", seriesTitle = null),
            episode("no-series-blank", seriesTitle = "   "),
            episode("e1")
        )

        val entries = DownloadGroups.groupCompleted(input)

        val singles = entries.filterIsInstance<DownloadGroups.CompletedEntry.Single>()
        assertEquals(listOf("no-series-null", "no-series-blank"), singles.map { it.item.contentId })
        assertEquals(1, entries.filterIsInstance<DownloadGroups.CompletedEntry.Folder>().size)
    }

    @Test
    fun `helper does not filter by status`() {
        val input = listOf(
            episode("done", episode = 1),
            episode("running", episode = 2, status = DownloadStatus.DOWNLOADING)
        )

        val entries = DownloadGroups.groupCompleted(input)

        assertEquals(1, entries.size)
        val folder = entries[0] as DownloadGroups.CompletedEntry.Folder
        assertEquals(listOf("done", "running"), folder.items.map { it.contentId })
    }

    @Test
    fun `episodes without numbers keep their relative order after numbered ones`() {
        val input = listOf(
            episode("x", season = null, episode = null),
            episode("y", season = null, episode = null),
            episode("e1", episode = 1)
        )

        val entries = DownloadGroups.groupCompleted(input)

        val folder = entries[0] as DownloadGroups.CompletedEntry.Folder
        assertEquals(listOf("e1", "x", "y"), folder.items.map { it.contentId })
    }

    @Test
    fun `folders and singles keep first appearance order`() {
        val input = listOf(
            movie("m1"),
            episode("a1", seriesTitle = "Series A"),
            episode("b1", seriesTitle = "Series B"),
            episode("a2", seriesTitle = "Series A", episode = 2)
        )

        val entries = DownloadGroups.groupCompleted(input)

        assertEquals(3, entries.size)
        assertTrue(entries[0] is DownloadGroups.CompletedEntry.Single)
        assertEquals("Series A", (entries[1] as DownloadGroups.CompletedEntry.Folder).title)
        assertEquals("Series B", (entries[2] as DownloadGroups.CompletedEntry.Folder).title)
        assertEquals(
            listOf("a1", "a2"),
            (entries[1] as DownloadGroups.CompletedEntry.Folder).items.map { it.contentId }
        )
    }
}
