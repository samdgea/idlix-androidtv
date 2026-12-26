package com.idlix.data.player

object RefreshRate {

    const val MAX_DIFFERENCE_FPS = 2.0f

    fun chooseFrameRate(videoFps: Float, supportedRates: List<Float>): Float? {
        if (videoFps <= 0f || !videoFps.isFinite()) return null
        if (supportedRates.isEmpty()) return null
        val closest = supportedRates.minByOrNull { kotlin.math.abs(it - videoFps) }
            ?: return null
        if (kotlin.math.abs(closest - videoFps) > MAX_DIFFERENCE_FPS) return null
        return closest
    }
}
