package com.idlix.data

import com.idlix.data.player.JumpToTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JumpToTimeTest {

    private val durationMs = 3_600_000L

    @Test
    fun parseAcceptsMinutesAndSeconds() {
        assertEquals(90_000L, JumpToTime.parse("01:30", durationMs))
        assertEquals(90_000L, JumpToTime.parse("1:30", durationMs))
        assertEquals(0L, JumpToTime.parse("00:00", durationMs))
        assertEquals(599_000L, JumpToTime.parse("09:59", durationMs))
    }

    @Test
    fun parseAcceptsHoursMinutesSeconds() {
        assertEquals(3_723_000L, JumpToTime.parse("1:02:03", 3_723_000L))
        assertEquals(3_600_000L, JumpToTime.parse("1:00:00", durationMs))
    }

    @Test
    fun parseTrimsWhitespace() {
        assertEquals(90_000L, JumpToTime.parse("  01:30  ", durationMs))
    }

    @Test
    fun parseRejectsOutOfRangeTimes() {
        assertNull(JumpToTime.parse("1:00:01", durationMs))
        assertNull(JumpToTime.parse("60:00", durationMs))
        assertNull(JumpToTime.parse("61:00", durationMs))
    }

    @Test
    fun parseRejectsBadFieldValues() {
        assertNull(JumpToTime.parse("01:60", durationMs))
        assertNull(JumpToTime.parse("01:61", durationMs))
        assertNull(JumpToTime.parse("1:60:00", durationMs))
        assertNull(JumpToTime.parse("-01:30", durationMs))
    }

    @Test
    fun parseRejectsMalformedInput() {
        assertNull(JumpToTime.parse("", durationMs))
        assertNull(JumpToTime.parse("   ", durationMs))
        assertNull(JumpToTime.parse("90", durationMs))
        assertNull(JumpToTime.parse("1:30:00:00", durationMs))
        assertNull(JumpToTime.parse("ab:cd", durationMs))
        assertNull(JumpToTime.parse("1:30.5", durationMs))
        assertNull(JumpToTime.parse("1::30", durationMs))
        assertNull(JumpToTime.parse(":30", durationMs))
    }

    @Test
    fun parseRejectsNonPositiveDuration() {
        assertNull(JumpToTime.parse("00:01", 0L))
        assertNull(JumpToTime.parse("00:01", -1L))
    }

    @Test
    fun formatMatchesParse() {
        assertEquals("00:00", JumpToTime.format(0L))
        assertEquals("01:30", JumpToTime.format(90_000L))
        assertEquals("1:02:03", JumpToTime.format(3_723_000L))
        assertEquals("59:59", JumpToTime.format(3_599_000L))
    }
}
