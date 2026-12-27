package com.heider.cctv.core.motion

import android.graphics.Bitmap
import kotlin.math.abs

data class MotionResult(
    val detected: Boolean,
    val changePercent: Int
)

/**
 * Detector local de movimiento mediante comparación de luminancia entre fotogramas consecutivos.
 * No requiere servidores externos ni nube de pago.
 */
class MotionDetector(
    private val sampleWidth: Int = 64,
    private val sampleHeight: Int = 36
) {
    private var previousLuma: IntArray? = null

    fun analyzeBitmap(bitmap: Bitmap, sensitivity: Int): MotionResult {
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleWidth, sampleHeight, false)
        val pixels = IntArray(sampleWidth * sampleHeight)
        scaled.getPixels(pixels, 0, sampleWidth, 0, 0, sampleWidth, sampleHeight)
        if (scaled !== bitmap) scaled.recycle()

        val luma = IntArray(pixels.size) { i ->
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            (r * 299 + g * 587 + b * 114) / 1000
        }
        return analyzeLuma(luma, sensitivity)
    }

    fun analyzeLuma(currentLuma: IntArray, sensitivity: Int): MotionResult {
        val prev = previousLuma
        previousLuma = currentLuma
        if (prev == null || prev.size != currentLuma.size) {
            return MotionResult(detected = false, changePercent = 0)
        }

        val clampedSensitivity = sensitivity.coerceIn(1, 100)
        val pixelThreshold = (55 - (clampedSensitivity * 0.45)).toInt().coerceIn(10, 50)
        val requiredChangePercent = (20 - (clampedSensitivity * 0.18)).toInt().coerceIn(2, 20)

        var changedPixels = 0
        for (i in currentLuma.indices) {
            if (abs(currentLuma[i] - prev[i]) >= pixelThreshold) {
                changedPixels++
            }
        }
        val changePercent = (changedPixels * 100) / currentLuma.size
        return MotionResult(
            detected = changePercent >= requiredChangePercent,
            changePercent = changePercent
        )
    }

    fun reset() {
        previousLuma = null
    }
}
