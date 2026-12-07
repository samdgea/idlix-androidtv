package com.idlix.data.model

import kotlin.math.abs

enum class PlaybackSpeed(
    val speed: Float,
    val shortLabel: String
) {
    SLOW(0.5f, "0.5x"),
    NORMAL(1.0f, "1x"),
    FAST(2.0f, "2x");

    companion object {
        fun fromSpeed(speed: Float): PlaybackSpeed {
            return entries.minByOrNull { abs(it.speed - speed) }
                ?.takeIf { abs(it.speed - speed) < 0.05f }
                ?: NORMAL
        }
    }
}
