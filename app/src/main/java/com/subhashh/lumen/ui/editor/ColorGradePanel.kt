package com.subhashh.lumen.ui.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subhashh.lumen.R
import com.subhashh.lumen.data.edit.ColorGrade
import com.subhashh.lumen.data.edit.ColorWheel
import com.subhashh.lumen.data.edit.GradeZone
import com.subhashh.lumen.ui.components.pressable
import com.subhashh.lumen.ui.theme.Lumen
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@StringRes
internal fun gradeZoneLabel(zone: GradeZone): Int = when (zone) {
    GradeZone.Shadows -> R.string.editor_grade_shadows
    GradeZone.Midtones -> R.string.editor_grade_midtones
    GradeZone.Highlights -> R.string.editor_grade_highlights
}

/**
 * 3-way colour grading wheel for Shadows, Midtones, and Highlights.
 * Matches Lumen's dark glass / Material 3 Expressive editor controls.
 */
@Composable
internal fun ColorGradePanel(
    grade: ColorGrade,
    zone: GradeZone,
    onZone: (GradeZone) -> Unit,
    onChange: (ColorGrade, Boolean) -> Unit,
    wide: Boolean = false,
) {
    val wheel = grade.wheel(zone)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = if (wide) 0.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (wide) {
            WideSegments(GradeZone.entries, zone, { stringResource(gradeZoneLabel(it)) }, onZone)
        } else if (Lumen.material) {
            SegmentedRow(GradeZone.entries, zone, { stringResource(gradeZoneLabel(it)) }, onZone)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (z in GradeZone.entries) {
                    EditorChip(
                        stringResource(gradeZoneLabel(z)),
                        selected = z == zone,
                        onClick = { onZone(z) },
                        detail = if (grade.wheel(z).isNeutral) null else "•",
                    )
                }
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        ) {
            ColorWheelCanvas(
                wheel = wheel,
                size = if (wide) 148.dp else 112.dp,
                onChange = { next, continuous -> onChange(grade.with(zone, next), continuous) },
            )
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.editor_luminance),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        shownValue(wheel.luminance),
                        color = if (wheel.luminance != 0f) EditorAccent else Color.White.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (wide) {
                    Ruler(
                        value = wheel.luminance,
                        min = -1f,
                        max = 1f,
                        onChange = { onChange(grade.with(zone, wheel.copy(luminance = it)), true) },
                    )
                } else {
                    EditorSlider(
                        value = wheel.luminance,
                        onValueChange = { onChange(grade.with(zone, wheel.copy(luminance = it)), true) },
                        min = -1f,
                    )
                }
                if (!wheel.isNeutral) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .pressable({ onChange(grade.with(zone, ColorWheel()), false) }, shape = CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            stringResource(R.string.editor_grade_reset),
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorWheelCanvas(
    wheel: ColorWheel,
    size: Dp,
    onChange: (ColorWheel, Boolean) -> Unit,
) {
    val current by rememberUpdatedState(wheel)
    val currentOnChange by rememberUpdatedState(onChange)
    Canvas(
        Modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .pointerInput(Unit) {
                fun update(pos: Offset, continuous: Boolean) {
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val maxR = min(cx, cy) - 6.dp.toPx()
                    val dx = pos.x - cx
                    val dy = pos.y - cy
                    val dist = hypot(dx, dy)
                    val amount = (dist / maxR).coerceIn(0f, 1f)
                    val hue = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f
                    currentOnChange(current.copy(hue = hue, amount = amount), continuous)
                }
                detectTapGestures(onDoubleTap = { currentOnChange(current.copy(hue = 0f, amount = 0f), false) }) { offset ->
                    update(offset, false)
                }
            }
            .pointerInput(Unit) {
                fun update(pos: Offset, continuous: Boolean) {
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val maxR = min(cx, cy) - 6.dp.toPx()
                    val dx = pos.x - cx
                    val dy = pos.y - cy
                    val dist = hypot(dx, dy)
                    val amount = (dist / maxR).coerceIn(0f, 1f)
                    val hue = (Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 360f) % 360f
                    currentOnChange(current.copy(hue = hue, amount = amount), continuous)
                }
                detectDragGestures(
                    onDragStart = { update(it, true) },
                ) { change, _ ->
                    change.consume()
                    update(change.position, true)
                }
            },
    ) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        // Sweep gradient hue wheel + radial white center fade.
        val hues = listOf(
            Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFF34C759),
            Color(0xFF00C7BE), Color(0xFF0A84FF), Color(0xFFAF52DE),
            Color(0xFFFF3B30),
        )
        drawCircle(Brush.sweepGradient(hues, center), radius = radius, center = center)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFF2C2C2E), Color(0x552C2C2E), Color.Transparent), center = center, radius = radius),
            radius = radius,
            center = center,
        )
        // Subtle crosshair for the neutral center.
        val guide = Color.White.copy(alpha = 0.25f)
        drawLine(guide, Offset(center.x - 8.dp.toPx(), center.y), Offset(center.x + 8.dp.toPx(), center.y), 1.dp.toPx())
        drawLine(guide, Offset(center.x, center.y - 8.dp.toPx()), Offset(center.x, center.y + 8.dp.toPx(),), 1.dp.toPx())
        // Thumb position.
        val rad = Math.toRadians(wheel.hue.toDouble())
        val r = wheel.amount * (radius - 6.dp.toPx())
        val thumb = Offset(center.x + (cos(rad) * r).toFloat(), center.y + (sin(rad) * r).toFloat())
        drawCircle(Color.Black.copy(alpha = 0.45f), radius = 9.dp.toPx(), center = thumb)
        drawCircle(Color.White, radius = 7.dp.toPx(), center = thumb, style = Stroke(2.dp.toPx()))
    }
}
