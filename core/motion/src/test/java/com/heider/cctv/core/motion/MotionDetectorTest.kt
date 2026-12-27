package com.heider.cctv.core.motion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionDetectorTest {
    @Test
    fun analyzeLuma_detectsSignificantChange() {
        val detector = MotionDetector()
        val frame1 = IntArray(100) { 40 }
        val frame2 = IntArray(100) { 40 }
        val frame3 = IntArray(100) { idx -> if (idx < 30) 200 else 40 }

        assertFalse(detector.analyzeLuma(frame1, 70).detected)
        assertFalse(detector.analyzeLuma(frame2, 70).detected)
        val result = detector.analyzeLuma(frame3, 70)
        assertTrue(result.detected)
        assertTrue(result.changePercent >= 25)
    }
}
