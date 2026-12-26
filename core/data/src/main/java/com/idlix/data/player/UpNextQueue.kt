package com.idlix.data.player

import kotlin.random.Random

object UpNextQueue {

    fun order(
        currentIndex: Int,
        size: Int,
        shuffle: Boolean,
        seed: Long
    ): List<Int> {
        if (size <= 0) return emptyList()
        if (currentIndex < 0 || currentIndex >= size - 1) return emptyList()
        val remaining = ((currentIndex + 1) until size).toMutableList()
        if (shuffle) remaining.shuffle(Random(seed))
        return remaining
    }

    fun nextIndex(
        currentIndex: Int,
        size: Int,
        shuffle: Boolean,
        seed: Long
    ): Int? = order(currentIndex, size, shuffle, seed).firstOrNull()

    fun orderRemainder(size: Int, shuffle: Boolean, seed: Long): List<Int> {
        if (size <= 0) return emptyList()
        val indexes = (0 until size).toMutableList()
        if (shuffle) indexes.shuffle(Random(seed))
        return indexes
    }

    fun label(seasonNumber: Int, episodeNumber: Int, name: String): String =
        "S${seasonNumber}E${episodeNumber} — $name"
}
