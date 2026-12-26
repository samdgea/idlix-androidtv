package com.idlix.data

import com.idlix.data.player.UpNextQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpNextQueueTest {

    @Test
    fun orderWithoutShuffleIsSeasonOrder() {
        assertEquals(listOf(3, 4, 5), UpNextQueue.order(2, 6, false, 0L))
        assertEquals(listOf(1), UpNextQueue.order(0, 2, false, 0L))
    }

    @Test
    fun orderIsEmptyAtTheLastEpisode() {
        assertEquals(emptyList<Int>(), UpNextQueue.order(5, 6, false, 0L))
        assertEquals(emptyList<Int>(), UpNextQueue.order(0, 1, false, 0L))
        assertEquals(emptyList<Int>(), UpNextQueue.order(-1, 6, false, 0L))
        assertEquals(emptyList<Int>(), UpNextQueue.order(6, 6, false, 0L))
        assertEquals(emptyList<Int>(), UpNextQueue.order(0, 0, false, 0L))
    }

    @Test
    fun shuffledOrderKeepsTheSameEpisodes() {
        val shuffled = UpNextQueue.order(2, 6, true, 42L)
        assertEquals(listOf(3, 4, 5), shuffled.sorted())
        assertEquals(3, shuffled.size)
    }

    @Test
    fun shuffledOrderIsDeterministicForOneSeed() {
        assertEquals(
            UpNextQueue.order(0, 8, true, 7L),
            UpNextQueue.order(0, 8, true, 7L)
        )
    }

    @Test
    fun orderRemainderShufflesOnlyWithShuffleOn() {
        assertEquals(listOf(0, 1, 2), UpNextQueue.orderRemainder(3, false, 42L))
        val shuffled = UpNextQueue.orderRemainder(3, true, 42L)
        assertEquals(listOf(0, 1, 2), shuffled.sorted())
        assertEquals(
            UpNextQueue.orderRemainder(5, true, 9L),
            UpNextQueue.orderRemainder(5, true, 9L)
        )
        assertEquals(emptyList<Int>(), UpNextQueue.orderRemainder(0, true, 1L))
    }

    @Test
    fun nextIndexIsFirstInOrder() {
        assertEquals(3, UpNextQueue.nextIndex(2, 6, false, 0L))
        assertNull(UpNextQueue.nextIndex(5, 6, false, 0L))
    }

    @Test
    fun labelShowsSeasonEpisodeAndName() {
        assertEquals(
            "S1E14 — The Final Step",
            UpNextQueue.label(1, 14, "The Final Step")
        )
    }
}
