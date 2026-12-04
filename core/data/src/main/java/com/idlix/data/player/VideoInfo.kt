package com.idlix.data.player

import java.util.Locale

object VideoInfo {

    data class Data(
        val resolution: String,
        val codec: String,
        val bitrate: String,
        val frameRate: String,
        val audio: String,
        val duration: String
    )

    fun build(
        width: Int,
        height: Int,
        codec: String?,
        bitrateBps: Int,
        frameRateFps: Float,
        audioCodec: String?,
        audioLanguage: String?,
        durationMs: Long
    ): Data = Data(
        resolution = formatResolution(width, height),
        codec = codec?.takeIf { it.isNotBlank() } ?: "—",
        bitrate = formatBitrate(bitrateBps),
        frameRate = formatFrameRate(frameRateFps),
        audio = formatAudio(audioCodec, audioLanguage),
        duration = formatDuration(durationMs)
    )

    fun formatResolution(width: Int, height: Int): String =
        if (width > 0 && height > 0) "$width × $height" else "—"

    fun formatBitrate(bitrateBps: Int): String {
        if (bitrateBps <= 0) return "—"
        return if (bitrateBps >= 1_000_000) {
            String.format(Locale.US, "%.1f Mbps", bitrateBps / 1_000_000f)
        } else {
            String.format(Locale.US, "%d kbps", bitrateBps / 1_000)
        }
    }

    fun formatFrameRate(frameRateFps: Float): String =
        if (frameRateFps > 0f && frameRateFps.isFinite()) {
            String.format(Locale.US, "%.0f fps", frameRateFps)
        } else {
            "—"
        }

    fun formatAudio(audioCodec: String?, audioLanguage: String?): String {
        val codec = audioCodec?.takeIf { it.isNotBlank() }
        val language = audioLanguage?.takeIf { it.isNotBlank() }
        return when {
            codec != null && language != null -> "$codec ($language)"
            codec != null -> codec
            language != null -> language
            else -> "—"
        }
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "—"
        val totalSeconds = durationMs / 1000
        val seconds = totalSeconds % 60
        val minutes = (totalSeconds / 60) % 60
        val hours = totalSeconds / 3600
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }
}
