package com.idlix.data.player

import java.util.Locale

object PlaybackSpeed {

    const val MIN_SPEED = 0.25f
    const val MAX_SPEED = 5.0f
    const val DEFAULT_SPEED = 1.0f

    val PRESETS: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    fun clamp(speed: Float): Float {
        if (!speed.isFinite()) return DEFAULT_SPEED
        return speed.coerceIn(MIN_SPEED, MAX_SPEED)
    }

    fun parseCustom(raw: String): Float? {
        val normalized = raw.trim().replace(',', '.')
        if (normalized.isEmpty()) return null
        val value = normalized.toFloatOrNull() ?: return null
        if (!value.isFinite()) return null
        return clamp(value)
    }

    fun format(speed: Float): String =
        String.format(Locale.US, "%.2fx", clamp(speed))
}
