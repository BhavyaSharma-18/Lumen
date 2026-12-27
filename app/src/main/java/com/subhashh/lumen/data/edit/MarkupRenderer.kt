package com.subhashh.lumen.data.edit

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Region
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Draws [MarkupStroke] freehand brushes (Pen, Highlighter, Blur, Mosaic) onto a finished picture.
 * Used identically by the editor's live preview and [PhotoEditSaver] so preview and export match.
 */
object MarkupRenderer {

    /**
     * Draws [strokes] into [canvas] over the rectangle [bounds] (or full canvas when saving).
     * [backdrop] is the underlying photo bitmap used for Blur and Mosaic strokes (optional in
     * lightweight preview overlays where a frosted/pixelated mask is drawn instead).
     */
    fun draw(
        canvas: Canvas,
        strokes: List<MarkupStroke>,
        bounds: RectF,
        backdrop: Bitmap? = null,
    ) {
        if (strokes.isEmpty() || bounds.width() <= 0f || bounds.height() <= 0f) return
        val longest = max(bounds.width(), bounds.height())
        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val path = buildPath(stroke.points, bounds)
            val widthPx = (stroke.size * longest).coerceAtLeast(2f)
            when (stroke.tool) {
                MarkupTool.Pen -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = stroke.color
                        alpha = (stroke.opacity * 255f).roundToInt().coerceIn(0, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = widthPx
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    drawPointOrPath(canvas, stroke, bounds, path, paint)
                }
                MarkupTool.Highlighter -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = stroke.color
                        alpha = (stroke.opacity * 255f).roundToInt().coerceIn(0, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = widthPx * 1.9f
                        strokeCap = Paint.Cap.SQUARE
                        strokeJoin = Paint.Join.ROUND
                    }
                    drawPointOrPath(canvas, stroke, bounds, path, paint)
                }
                MarkupTool.Blur, MarkupTool.Mosaic -> {
                    drawPrivacyStroke(canvas, stroke, bounds, path, widthPx * 1.6f, backdrop)
                }
            }
        }
    }

    private fun drawPointOrPath(canvas: Canvas, stroke: MarkupStroke, bounds: RectF, path: Path, paint: Paint) {
        if (stroke.points.size == 1) {
            val (px, py) = stroke.points[0]
            val dot = Paint(paint).apply { style = Paint.Style.FILL }
            canvas.drawCircle(bounds.left + px * bounds.width(), bounds.top + py * bounds.height(), paint.strokeWidth / 2f, dot)
        } else {
            canvas.drawPath(path, paint)
        }
    }

    private fun drawPrivacyStroke(
        canvas: Canvas,
        stroke: MarkupStroke,
        bounds: RectF,
        path: Path,
        widthPx: Float,
        backdrop: Bitmap?,
    ) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = widthPx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val clipPath = Path()
        strokePaint.getFillPath(path, clipPath)
        if (stroke.points.size == 1) {
            val (px, py) = stroke.points[0]
            clipPath.addCircle(bounds.left + px * bounds.width(), bounds.top + py * bounds.height(), widthPx / 2f, Path.Direction.CW)
        }

        canvas.save()
        canvas.clipPath(clipPath)
        if (backdrop != null && !backdrop.isRecycled) {
            val block = if (stroke.tool == MarkupTool.Mosaic) {
                (widthPx * 0.45f).roundToInt().coerceAtLeast(6)
            } else {
                (widthPx * 0.35f).roundToInt().coerceAtLeast(8)
            }
            val smallW = (backdrop.width / block).coerceIn(2, 512)
            val smallH = (backdrop.height / block).coerceIn(2, 512)
            val small = Bitmap.createScaledBitmap(backdrop, smallW, smallH, stroke.tool == MarkupTool.Blur)
            val paint = Paint().apply {
                isFilterBitmap = stroke.tool == MarkupTool.Blur
                isAntiAlias = true
            }
            canvas.drawBitmap(small, null, bounds, paint)
            if (small !== backdrop) small.recycle()
        } else {
            // Lightweight visual fallback when no backing bitmap is supplied (preview canvas).
            val fallback = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (stroke.tool == MarkupTool.Mosaic) 0xCC8E8E93.toInt() else 0xAAFFFFFF.toInt()
                if (stroke.tool == MarkupTool.Blur) maskFilter = BlurMaskFilter(widthPx * 0.25f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawRect(bounds, fallback)
        }
        canvas.restore()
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
