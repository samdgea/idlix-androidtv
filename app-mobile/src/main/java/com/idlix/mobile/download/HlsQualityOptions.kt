package com.idlix.mobile.download

data class HlsVariantOption(
    val height: Int,
    val bandwidth: Long,
    val label: String
)

object HlsQualityOptions {

    private val REGEX_BANDWIDTH = Regex("""BANDWIDTH=(\d+)""")
    private val REGEX_RESOLUTION = Regex("""RESOLUTION=(\d+)x(\d+)""")

    fun listVariants(masterContent: String): List<HlsVariantOption> {
        val lines = masterContent.lines().map { it.trim() }
        val byHeight = linkedMapOf<Int, HlsVariantOption>()

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) {
                val bandwidth = REGEX_BANDWIDTH.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val height = REGEX_RESOLUTION.find(line)?.groupValues?.get(2)?.toIntOrNull() ?: 0
                if (height > 0) {
                    val existing = byHeight[height]
                    if (existing == null || bandwidth > existing.bandwidth) {
                        byHeight[height] = HlsVariantOption(
                            height = height,
                            bandwidth = bandwidth,
                            label = labelForHeight(height)
                        )
                    }
                }
            }
            i++
        }

        return byHeight.values.sortedByDescending { it.height }
    }

    private fun labelForHeight(height: Int): String = when {
        height >= 2160 -> "2160p"
        height >= 1080 -> "1080p"
        height >= 720 -> "720p"
        height >= 480 -> "480p"
        height > 0 -> "${height}p"
        else -> "HD"
    }
}
