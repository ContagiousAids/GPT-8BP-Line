package com.gpt8bp.line

import android.graphics.Bitmap
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class AimLine(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val confidence: Float)

object GuidelineDetector {
    // Prototype only: finds long diagonal edge pairs in the table region.
    // Later filtering must anchor the candidate to the detected cue ball and
    // verify the characteristic bright-centre/dark-outline appearance.
    fun detect(bitmap: Bitmap): AimLine? {
        val src = Mat()
        val gray = Mat()
        val edges = Mat()
        val lines = Mat()
        try {
            Utils.bitmapToMat(bitmap, src)
            Imgproc.cvtColor(src, gray, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.Canny(gray, edges, 65.0, 155.0)
            Imgproc.HoughLinesP(edges, lines, 1.0, Math.PI / 180.0, 55,
                bitmap.width * 0.075, 18.0)
            var best: AimLine? = null
            var bestScore = 0.0
            val left = bitmap.width * 0.14
            val right = bitmap.width * 0.88
            val top = bitmap.height * 0.12
            val bottom = bitmap.height * 0.99
            for (i in 0 until lines.rows()) {
                val v = lines.get(i, 0) ?: continue
                val x1 = v[0]; val y1 = v[1]; val x2 = v[2]; val y2 = v[3]
                val length = hypot(x2 - x1, y2 - y1)
                val mx = (x1 + x2) / 2.0
                val my = (y1 + y2) / 2.0
                if (length < bitmap.width * 0.09 || mx !in left..right || my !in top..bottom) continue
                val angle = abs(atan2(y2 - y1, x2 - x1))
                if (angle < Math.toRadians(8.0) ||
                    abs(angle - Math.PI / 2) < Math.toRadians(5.0)) continue
                if (length > bestScore) {
                    bestScore = length
                    best = AimLine(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(),
                        (length / (bitmap.width * 0.35)).coerceIn(0.1, 1.0).toFloat())
                }
            }
            return best
        } finally {
            src.release(); gray.release(); edges.release(); lines.release()
        }
    }
}
