package com.idlix.data

import com.idlix.data.player.VideoInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoInfoTest {

    @Test
    fun formatResolutionNeedsBothDimensions() {
        assertEquals("1920 × 1080", VideoInfo.formatResolution(1920, 1080))
        assertEquals("—", VideoInfo.formatResolution(0, 1080))
        assertEquals("—", VideoInfo.formatResolution(1920, 0))
    }

    @Test
    fun formatBitrateUsesMbpsAboveOneMegabit() {
        assertEquals("5.0 Mbps", VideoInfo.formatBitrate(5_000_000))
        assertEquals("800 kbps", VideoInfo.formatBitrate(800_000))
        assertEquals("—", VideoInfo.formatBitrate(0))
        assertEquals("—", VideoInfo.formatBitrate(-1))
    }

    @Test
    fun formatFrameRateNeedsPositiveRate() {
        assertEquals("24 fps", VideoInfo.formatFrameRate(23.976f))
        assertEquals("—", VideoInfo.formatFrameRate(0f))
    }

    @Test
    fun formatAudioCombinesCodecAndLanguage() {
        assertEquals("aac (en)", VideoInfo.formatAudio("aac", "en"))
        assertEquals("aac", VideoInfo.formatAudio("aac", null))
        assertEquals("en", VideoInfo.formatAudio(null, "en"))
        assertEquals("—", VideoInfo.formatAudio(null, null))
    }

    @Test
    fun formatDurationMatchesJumpToTime() {
        assertEquals("01:30", VideoInfo.formatDuration(90_000L))
        assertEquals("1:02:03", VideoInfo.formatDuration(3_723_000L))
        assertEquals("—", VideoInfo.formatDuration(0L))
    }

    @Test
    fun buildFillsEveryField() {
        val data = VideoInfo.build(
            width = 1280,
            height = 720,
            codec = "avc1",
            bitrateBps = 2_500_000,
            frameRateFps = 30f,
            audioCodec = "aac",
            audioLanguage = "id",
            durationMs = 1_500_000L
        )
        assertEquals("1280 × 720", data.resolution)
        assertEquals("avc1", data.codec)
        assertEquals("2.5 Mbps", data.bitrate)
        assertEquals("30 fps", data.frameRate)
        assertEquals("aac (id)", data.audio)
        assertEquals("25:00", data.duration)
    }
}
