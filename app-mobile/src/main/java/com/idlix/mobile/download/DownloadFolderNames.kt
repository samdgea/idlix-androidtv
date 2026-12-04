package com.idlix.mobile.download

object DownloadFolderNames {

    fun folderName(item: OfflineDownloadItem): String = sanitize(item.contentId)

    fun sanitize(raw: String): String = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
