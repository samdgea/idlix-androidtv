package com.idlix.mobile.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HlsQualityOptionsTest {

    @Test
    fun `listVariants returns heights tallest first`() {
        val masterContent = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-STREAM-INF:BANDWIDTH=1200000,RESOLUTION=854x480
            480p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=4500000,RESOLUTION=1920x1080
            1080p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1280x720
            720p/index.m3u8
        """.trimIndent()

        val variants = HlsQualityOptions.listVariants(masterContent)

        assertEquals(listOf(1080, 720, 480), variants.map { it.height })
        assertEquals(listOf("1080p", "720p", "480p"), variants.map { it.label })
        assertEquals(4_500_000L, variants[0].bandwidth)
    }

    @Test
    fun `listVariants merges duplicate heights keeping highest bandwidth`() {
        val masterContent = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=2000000,RESOLUTION=1280x720
            720p-low/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=3500000,RESOLUTION=1280x720
            720p-high/index.m3u8
        """.trimIndent()

        val variants = HlsQualityOptions.listVariants(masterContent)

        assertEquals(1, variants.size)
        assertEquals(720, variants[0].height)
        assertEquals(3_500_000L, variants[0].bandwidth)
    }

    @Test
    fun `listVariants ignores variants without a resolution`() {
        val masterContent = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=900000
            audio-only/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1280x720
            720p/index.m3u8
        """.trimIndent()

        val variants = HlsQualityOptions.listVariants(masterContent)

        assertEquals(listOf(720), variants.map { it.height })
    }

    @Test
    fun `listVariants returns empty list when there are no variants`() {
        assertTrue(HlsQualityOptions.listVariants("#EXTM3U\n#EXT-X-VERSION:3\n").isEmpty())
        assertTrue(HlsQualityOptions.listVariants("").isEmpty())
    }

    @Test
    fun `listVariants never exposes a playlist url`() {
        val masterContent = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1280x720
            https://cdn.example.com/secret/720p/index.m3u8?t=token
        """.trimIndent()

        val variants = HlsQualityOptions.listVariants(masterContent)

        assertEquals(1, variants.size)
        assertEquals("720p", variants[0].label)
    }
}
