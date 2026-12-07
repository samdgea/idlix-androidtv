package com.idlix.data

import com.idlix.data.api.ApiClient
import com.idlix.data.model.PlaybackSpeed
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackSpeedAndBackendUrlTest {

    @Test
    fun apiClientAlwaysUsesHardcodedZ3Url() {
        assertEquals("https://z3.idlixku.com/", ApiClient.getDefaultUrl())
        assertEquals("https://z3.idlixku.com/", ApiClient.getBaseUrl())
        assertEquals("https://z3.idlixku.com", ApiClient.getOrigin())
        assertEquals("https://z3.idlixku.com/", BuildConfig.BACKEND_API_URL)
    }

    @Test
    fun playbackSpeedEntriesMatchExpectedOptions() {
        val entries = PlaybackSpeed.entries
        assertEquals(listOf(PlaybackSpeed.SLOW, PlaybackSpeed.NORMAL, PlaybackSpeed.FAST), entries)
        assertEquals(0.5f, PlaybackSpeed.SLOW.speed, 0.001f)
        assertEquals("0.5x", PlaybackSpeed.SLOW.shortLabel)
        assertEquals(1.0f, PlaybackSpeed.NORMAL.speed, 0.001f)
        assertEquals("1x", PlaybackSpeed.NORMAL.shortLabel)
        assertEquals(2.0f, PlaybackSpeed.FAST.speed, 0.001f)
        assertEquals("2x", PlaybackSpeed.FAST.shortLabel)
    }

    @Test
    fun playbackSpeedFromSpeedResolvesAndFallsBackToNormal() {
        assertEquals(PlaybackSpeed.SLOW, PlaybackSpeed.fromSpeed(0.5f))
        assertEquals(PlaybackSpeed.NORMAL, PlaybackSpeed.fromSpeed(1.0f))
        assertEquals(PlaybackSpeed.FAST, PlaybackSpeed.fromSpeed(2.0f))
        assertEquals(PlaybackSpeed.NORMAL, PlaybackSpeed.fromSpeed(1.5f))
        assertEquals(PlaybackSpeed.NORMAL, PlaybackSpeed.fromSpeed(0.0f))
    }
}
