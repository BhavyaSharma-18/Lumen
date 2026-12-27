package com.subhashh.lumen.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.subhashh.lumen.R
import com.subhashh.lumen.data.edit.CropOutline
import com.subhashh.lumen.data.edit.LensBlurMode
import com.subhashh.lumen.data.edit.MarkupStroke
import com.subhashh.lumen.data.edit.PhotoEdit
import com.subhashh.lumen.ui.components.pressable
import com.subhashh.lumen.ui.theme.Lumen
import kotlin.math.roundToInt

internal fun outlineLabel(outline: CropOutline): Int = when (outline) {
    CropOutline.Rectangle -> R.string.editor_outline_rectangle
    CropOutline.Circle -> R.string.editor_outline_circle
    CropOutline.RoundedSquare -> R.string.editor_outline_rounded
}

internal fun outlineIcon(outline: CropOutline): ImageVector = when (outline) {
    CropOutline.Rectangle -> EditorIcons.OutlineRect
    CropOutline.Circle -> EditorIcons.OutlineCircle
    CropOutline.RoundedSquare -> EditorIcons.OutlineRounded
}

internal fun blurModeLabel(mode: LensBlurMode): Int = when (mode) {
    LensBlurMode.Off -> R.string.editor_blur_off
    LensBlurMode.Radial -> R.string.editor_blur_radial
    LensBlurMode.Linear -> R.string.editor_blur_linear
}

/**
 * Lens Blur (Off / Radial / Linear) + Strength, Transition, Angle, plus Border colour swatches.
 * Rendered cleanly below Effects controls on both phone and wide panels.
 */
@Composable
internal fun EffectsExtrasPanel(
    edit: PhotoEdit,
    onChange: (PhotoEdit, Boolean) -> Unit,
    wide: Boolean = false,
) {
    val blur = edit.lensBlur
    val hasBorder = edit.level(com.subhashh.lumen.data.edit.Adjustment.Border) > 0f
    Column(
        Modifier.fillMaxWidth().padding(horizontal = if (wide) 0.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (hasBorder) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    stringResource(R.string.editor_border_colour),
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                for (argb in MarkupStroke.BorderPresetColors) {
                    val chosen = argb == edit.borderColor
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                if (chosen) 2.dp else 1.dp,
                                if (chosen) EditorAccent else Color.White.copy(alpha = 0.35f),
                                CircleShape,
                            )
                            .pressable({ onChange(edit.copy(borderColor = argb), false) }, shape = CircleShape),
                    )
                }
            }
        }

        if (wide) {
            WideSection(stringResource(R.string.editor_lens_blur)) {
                WideSegments(LensBlurMode.entries, blur.mode, { stringResource(blurModeLabel(it)) }, { mode ->
                    onChange(edit.copy(lensBlur = blur.copy(mode = mode, strength = if (mode != LensBlurMode.Off && blur.strength == 0f) 0.5f else blur.strength)), false)
                })
                if (blur.mode != LensBlurMode.Off) {
                    LabeledSlider(
                        stringResource(R.string.editor_filter_strength), blur.strength, 0f,
                        onChange = { onChange(edit.copy(lensBlur = blur.copy(strength = it)), true) },
                    )
                    LabeledSlider(
                        stringResource(R.string.editor_blur_transition), blur.transition, 0.05f,
                        onChange = { onChange(edit.copy(lensBlur = blur.copy(transition = it)), true) },
                    )
                    if (blur.mode == LensBlurMode.Linear) {
                        LabeledSlider(
                            stringResource(R.string.editor_blur_angle), blur.angle / 90f, -1f,
                            onChange = { onChange(edit.copy(lensBlur = blur.copy(angle = it * 90f)), true) },
                        )
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.editor_lens_blur),
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(end = 2.dp),
                )
                for (mode in LensBlurMode.entries) {
                    EditorChip(
                        stringResource(blurModeLabel(mode)),
                        selected = blur.mode == mode,
                        onClick = {
                            onChange(edit.copy(lensBlur = blur.copy(mode = mode, strength = if (mode != LensBlurMode.Off && blur.strength == 0f) 0.5f else blur.strength)), false)
                        },
                    )
                }
            }
            if (blur.mode != LensBlurMode.Off) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.editor_filter_strength),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    EditorSlider(
                        value = blur.strength,
                        onValueChange = { onChange(edit.copy(lensBlur = blur.copy(strength = it)), true) },
                        min = 0f,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${(blur.strength * 100).roundToInt()}",
                        color = EditorAccent,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

/** Crop outline selector (Rect / Circle / Rounded) shown inside Crop controls. */
@Composable
internal fun CropOutlineRow(
    outline: CropOutline,
    onOutline: (CropOutline) -> Unit,
    wide: Boolean = false,
) {
    if (wide) {
        WideSection(stringResource(R.string.editor_crop_outline)) {
            WideGrid(3, CropOutline.entries.size) { i, mod ->
                val option = CropOutline.entries[i]
                WideTile(
                    stringResource(outlineLabel(option)),
                    selected = option == outline,
                    onClick = { onOutline(option) },
                    modifier = mod,
                    icon = outlineIcon(option),
                )
            }
        }
    } else {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (option in CropOutline.entries) {
                EditorChip(
                    stringResource(outlineLabel(option)),
                    selected = option == outline,
                    onClick = { onOutline(option) },
                    icon = outlineIcon(option),
                )
            }
        }
    }
}
