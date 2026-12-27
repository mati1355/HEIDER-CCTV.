package com.heider.cctv.core.rtspplayer

import org.junit.Assert.assertEquals
import org.junit.Test

class RtspUrlBuilderTest {
    @Test
    fun build_withCredentials_formatsCorrectRtspUrl() {
        val url = RtspUrlBuilder.build("192.168.1.20", 554, "/stream1", "admin", "12345")
        assertEquals("rtsp://admin:12345@192.168.1.20:554/stream1", url)
    }

    @Test
    fun build_withoutCredentials_formatsCleanRtspUrl() {
        val url = RtspUrlBuilder.build("192.168.1.20", 554, "live/ch0")
        assertEquals("rtsp://192.168.1.20:554/live/ch0", url)
    }
}
