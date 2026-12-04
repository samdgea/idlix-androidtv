package com.idlix.data

import com.idlix.data.player.RefreshRate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RefreshRateTest {

    @Test
    fun choosesClosestSupportedRate() {
        assertEquals(24f, RefreshRate.chooseFrameRate(23.976f, listOf(24f, 30f, 60f)))
        assertEquals(60f, RefreshRate.chooseFrameRate(60f, listOf(24f, 30f, 60f)))
        assertEquals(30f, RefreshRate.chooseFrameRate(29.97f, listOf(24f, 30f, 60f)))
    }

    @Test
    fun returnsNullWhenNothingMatches() {
        assertNull(RefreshRate.chooseFrameRate(23.976f, emptyList()))
        assertNull(RefreshRate.chooseFrameRate(0f, listOf(24f, 60f)))
        assertNull(RefreshRate.chooseFrameRate(-5f, listOf(24f, 60f)))
        assertNull(RefreshRate.chooseFrameRate(120f, listOf(24f, 30f, 60f)))
    }
}
