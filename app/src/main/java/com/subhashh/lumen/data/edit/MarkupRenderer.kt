package com.subhashh.lumen.data.edit

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Draws [MarkupStroke] freehand brushes (Pen, Highlighter) onto a finished picture.
 * Used identically by the editor's live preview and [PhotoEditSaver] so preview and export match.
 */
object MarkupRenderer {

    /** Draws [strokes] into [canvas] over the rectangle [bounds]. */
    fun draw(canvas: Canvas, strokes: List<MarkupStroke>, bounds: RectF) {
        if (strokes.isEmpty() || bounds.width() <= 0f || bounds.height() <= 0f) return
        val longest = max(bounds.width(), bounds.height())
        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val path = buildPath(stroke.points, bounds)
            val widthPx = (stroke.size * longest).coerceAtLeast(2f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.color
                alpha = (stroke.opacity * 255f).roundToInt().coerceIn(0, 255)
                style = Paint.Style.STROKE
                strokeWidth = if (stroke.tool == MarkupTool.Highlighter) widthPx * 1.9f else widthPx
                strokeCap = if (stroke.tool == MarkupTool.Highlighter) Paint.Cap.SQUARE else Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            if (stroke.points.size == 1) {
                val (px, py) = stroke.points[0]
                val dot = Paint(paint).apply { style = Paint.Style.FILL }
                canvas.drawCircle(
                    bounds.left + px * bounds.width(),
                    bounds.top + py * bounds.height(),
                    paint.strokeWidth / 2f,
                    dot,
                )
            } else {
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun buildPath(points: List<Pair<Float, Float>>, bounds: RectF): Path {
        val path = Path()
        val first = points[0]
        var lastX = bounds.left + first.first * bounds.width()
        var lastY = bounds.top + first.second * bounds.height()
        path.moveTo(lastX, lastY)
        for (i in 1 until points.size) {
            val x = bounds.left + points[i].first * bounds.width()
            val y = bounds.top + points[i].second * bounds.height()
            val midX = (lastX + x) * 0.5f
            val midY = (lastY + y) * 0.5f
            path.quadTo(lastX, lastY, midX, midY)
            lastX = x
            lastY = y
        }
        path.lineTo(lastX, lastY)
        return path
    }
}
