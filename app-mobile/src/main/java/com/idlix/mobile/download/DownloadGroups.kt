package com.idlix.mobile.download

object DownloadGroups {

    sealed interface CompletedEntry {
        data class Folder(val title: String, val items: List<OfflineDownloadItem>) : CompletedEntry
        data class Single(val item: OfflineDownloadItem) : CompletedEntry
    }

    fun groupCompleted(completed: List<OfflineDownloadItem>): List<CompletedEntry> {
        val entries = mutableListOf<CompletedEntry>()
        val folders = linkedMapOf<String, MutableList<OfflineDownloadItem>>()
        for (item in completed) {
            val series = item.seriesTitle?.takeIf { it.isNotBlank() }
            if (item.contentType == "episode" && series != null) {
                folders.getOrPut(series) {
                    mutableListOf<OfflineDownloadItem>().also { entries.add(CompletedEntry.Folder(series, it)) }
                }.add(item)
            } else {
                entries.add(CompletedEntry.Single(item))
            }
        }
        return entries.map { entry ->
            when (entry) {
                is CompletedEntry.Folder -> entry.copy(items = entry.items.sortedWith(episodeOrder))
                is CompletedEntry.Single -> entry
            }
        }
    }

    private val episodeOrder = compareBy<OfflineDownloadItem> { it.seasonNumber ?: Int.MAX_VALUE }
        .thenBy { it.episodeNumber ?: Int.MAX_VALUE }
}
