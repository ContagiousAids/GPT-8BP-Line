package com.gpt8bp.line

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class AimOverlayView(context: Context) : View(context) {
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.CYAN
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 25f
        style = Paint.Style.FILL
    }
    private var line: AimLine? = null
    private var status = "GPT-8BP-Line: waiting for screen"

    fun update(value: AimLine?) {
        line = value
        status = if (value == null) "Searching for visible guideline (prototype)" else "Candidate line found (unverified)"
        invalidate()
    }

    fun setStatus(value: String) {
        status = value
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawText(status, 24f, 38f, textPaint)
        val candidate = line ?: return
        canvas.drawLine(candidate.x1, candidate.y1, candidate.x2, candidate.y2, linePaint)
    }
}
