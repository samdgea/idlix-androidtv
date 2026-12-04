package com.idlix.mobile.download

import java.io.IOException

object OfflinePlayback {

    fun findPlayableOffline(
        downloads: List<OfflineDownloadItem>,
        contentId: String,
        contentType: String,
        slug: String? = null,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null
    ): OfflineDownloadItem? {
        downloads.firstOrNull { it.contentId == contentId && it.isPlayableOffline }
            ?.let { return it }
        if (slug.isNullOrBlank()) return null
        return downloads.firstOrNull { item ->
            item.isPlayableOffline &&
                item.contentType == contentType &&
                (item.slug.equals(slug, ignoreCase = true) || item.contentId.equals(slug, ignoreCase = true)) &&
                (seasonNumber == null || item.seasonNumber == seasonNumber) &&
                (episodeNumber == null || item.episodeNumber == episodeNumber)
        }
    }

    fun isNetworkError(err: Throwable): Boolean {
        var cause: Throwable? = err
        while (cause != null) {
            if (cause is IOException) return true
            cause = cause.cause
        }
        return err.message?.startsWith("Gagal menghubungi server klaim pemutaran") == true
    }
}
