package com.idlix.data.player

object JumpToTime {

    fun parse(raw: String, durationMs: Long): Long? {
        if (durationMs <= 0L) return null
        val normalized = raw.trim()
        if (normalized.isEmpty()) return null
        val parts = normalized.split(":")
        if (parts.size !in 2..3) return null
        val numbers = parts.map { it.toLongOrNull() ?: return null }
        if (numbers.any { it < 0L }) return null
        val hours: Long
        val minutes: Long
        val seconds: Long
        if (numbers.size == 3) {
            hours = numbers[0]
            minutes = numbers[1]
            seconds = numbers[2]
        } else {
            hours = 0L
            minutes = numbers[0]
            seconds = numbers[1]
        }
        if (minutes >= 60L || seconds >= 60L) return null
        val totalMs = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
        if (totalMs > durationMs) return null
        return totalMs
    }

    fun format(ms: Long): String {
        if (ms <= 0L) return "00:00"
        val totalSeconds = ms / 1000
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
