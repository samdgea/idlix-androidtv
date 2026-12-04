package com.idlix.data

import com.idlix.data.player.PlaybackSpeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackSpeedTest {

    @Test
    fun clampKeepsInRangeValuesUnchanged() {
        assertEquals(0.5f, PlaybackSpeed.clamp(0.5f), 0.0f)
        assertEquals(1.0f, PlaybackSpeed.clamp(1.0f), 0.0f)
        assertEquals(2.0f, PlaybackSpeed.clamp(2.0f), 0.0f)
        assertEquals(5.0f, PlaybackSpeed.clamp(5.0f), 0.0f)
    }

    @Test
    fun clampBoundsAreInclusive() {
        assertEquals(0.25f, PlaybackSpeed.clamp(0.25f), 0.0f)
        assertEquals(5.0f, PlaybackSpeed.clamp(5.0f), 0.0f)
    }

    @Test
    fun clampClipsValuesOutsideRange() {
        assertEquals(0.25f, PlaybackSpeed.clamp(0.1f), 0.0f)
        assertEquals(0.25f, PlaybackSpeed.clamp(0.0f), 0.0f)
        assertEquals(0.25f, PlaybackSpeed.clamp(-1.0f), 0.0f)
        assertEquals(5.0f, PlaybackSpeed.clamp(5.5f), 0.0f)
        assertEquals(5.0f, PlaybackSpeed.clamp(10.0f), 0.0f)
    }

    @Test
    fun clampRejectsNonFiniteValues() {
        assertEquals(1.0f, PlaybackSpeed.clamp(Float.NaN), 0.0f)
        assertEquals(1.0f, PlaybackSpeed.clamp(Float.POSITIVE_INFINITY), 0.0f)
        assertEquals(1.0f, PlaybackSpeed.clamp(Float.NEGATIVE_INFINITY), 0.0f)
    }

    @Test
    fun presetListIsExpectedSet() {
        assertEquals(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f), PlaybackSpeed.PRESETS)
    }

    @Test
    fun presetsAreWithinRange() {
        for (preset in PlaybackSpeed.PRESETS) {
            assertEquals(preset, PlaybackSpeed.clamp(preset), 0.0f)
        }
    }

    @Test
    fun parseCustomAcceptsPlainNumbers() {
        assertEquals(1.5f, PlaybackSpeed.parseCustom("1.5")!!, 0.0f)
        assertEquals(2.0f, PlaybackSpeed.parseCustom("2")!!, 0.0f)
        assertEquals(0.25f, PlaybackSpeed.parseCustom("0.25")!!, 0.0f)
    }

    @Test
    fun parseCustomAcceptsCommaDecimalSeparator() {
        assertEquals(1.5f, PlaybackSpeed.parseCustom("1,5")!!, 0.0f)
    }

    @Test
    fun parseCustomTrimsWhitespace() {
        assertEquals(1.25f, PlaybackSpeed.parseCustom("  1.25  ")!!, 0.0f)
    }

    @Test
    fun parseCustomClampsOutOfRangeNumbers() {
        assertEquals(0.25f, PlaybackSpeed.parseCustom("0.1")!!, 0.0f)
        assertEquals(5.0f, PlaybackSpeed.parseCustom("9")!!, 0.0f)
    }

    @Test
    fun parseCustomRejectsNonNumericInput() {
        assertNull(PlaybackSpeed.parseCustom(""))
        assertNull(PlaybackSpeed.parseCustom("   "))
        assertNull(PlaybackSpeed.parseCustom("fast"))
        assertNull(PlaybackSpeed.parseCustom("1.5x"))
        assertNull(PlaybackSpeed.parseCustom("NaN"))
    }

    @Test
    fun formatShowsTwoDecimalsWithXSuffix() {
        assertEquals("1.00x", PlaybackSpeed.format(1.0f))
        assertEquals("0.50x", PlaybackSpeed.format(0.5f))
        assertEquals("1.25x", PlaybackSpeed.format(1.25f))
        assertEquals("2.00x", PlaybackSpeed.format(2.0f))
        assertEquals("5.00x", PlaybackSpeed.format(5.0f))
    }
}
