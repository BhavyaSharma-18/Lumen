package com.subhashh.lumen.ui.editor

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.subhashh.lumen.data.edit.MarkupStroke
import com.subhashh.lumen.data.edit.MarkupTool
import com.subhashh.lumen.ui.components.pressable
import kotlin.math.roundToInt

@StringRes
internal fun markupToolLabel(tool: MarkupTool): Int = when (tool) {
    MarkupTool.Pen -> R.string.editor_markup_pen
    MarkupTool.Highlighter -> R.string.editor_markup_highlighter
    MarkupTool.Blur -> R.string.editor_markup_blur
    MarkupTool.Mosaic -> R.string.editor_markup_mosaic
}

private fun markupToolIcon(tool: MarkupTool): ImageVector = when (tool) {
    MarkupTool.Pen -> EditorIcons.Pencil
    MarkupTool.Highlighter -> EditorIcons.Highlighter
    MarkupTool.Blur -> EditorIcons.Blur
    MarkupTool.Mosaic -> EditorIcons.Pixelate
}

/**
 * Freehand Markup controls (Pen, Highlighter, Blur, Mosaic), colour swatches, brush size,
 * undo last stroke, and clear.
 */
@Composable
internal fun MarkupPanel(ui: EditorUi, wide: Boolean = false) {
    val activeTool = ui.markupTool
    val hasStrokes = ui.edit.markup.isNotEmpty()
    val usesColor = activeTool == MarkupTool.Pen || activeTool == MarkupTool.Highlighter
    val sizeFraction = ((ui.markupSize - MarkupStroke.MinSize) / (MarkupStroke.MaxSize - MarkupStroke.MinSize)).coerceIn(0f, 1f)

    Column(
        Modifier.fillMaxWidth().padding(horizontal = if (wide) 0.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (wide) {
            WideSection(stringResource(R.string.editor_markup)) {
                WideGrid(2, MarkupTool.entries.size) { i, mod ->
                    val tool = MarkupTool.entries[i]
                    WideTile(
                        stringResource(markupToolLabel(tool)),
                        selected = tool == activeTool,
                        onClick = { ui.onMarkupTool(tool) },
                        modifier = mod,
                        icon = markupToolIcon(tool),
                    )
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (tool in MarkupTool.entries) {
                    EditorChip(
                        stringResource(markupToolLabel(tool)),
                        selected = tool == activeTool,
                        onClick = { ui.onMarkupTool(tool) },
                        icon = markupToolIcon(tool),
                    )
                }
                if (hasStrokes) {
                    Spacer(Modifier.width(4.dp))
                    EditorChip(stringResource(R.string.editor_markup_undo), selected = false, onClick = ui.onUndoMarkup, icon = EditorIcons.Undo)
                    EditorChip(stringResource(R.string.editor_markup_clear), selected = false, onClick = ui.onClearMarkup, icon = EditorIcons.Delete)
                }
            }
        }

        if (usesColor) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (argb in MarkupStroke.PresetColors) {
                    val chosen = argb == ui.markupColor
                    Box(
                        Modifier
                            .size(if (wide) 32.dp else 28.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (chosen) 2.5.dp else 1.dp,
                                color = if (chosen) EditorAccent else Color.White.copy(alpha = 0.3f),
                                shape = CircleShape,
                            )
                            .pressable({ ui.onMarkupColor(argb) }, shape = CircleShape),
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.editor_markup_size),
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(end = 10.dp),
            )
            EditorSlider(
                value = sizeFraction,
                onValueChange = { f ->
                    ui.onMarkupSize(MarkupStroke.MinSize + f * (MarkupStroke.MaxSize - MarkupStroke.MinSize))
                },
                min = 0f,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${(sizeFraction * 100f).roundToInt()}",
                color = EditorAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 10.dp),
            )
        }

        if (wide && hasStrokes) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WideButton(stringResource(R.string.editor_markup_undo), EditorIcons.Undo, ui.onUndoMarkup, Modifier.weight(1f), compact = true)
                WideButton(stringResource(R.string.editor_markup_clear), EditorIcons.Delete, ui.onClearMarkup, Modifier.weight(1f), compact = true)
            }
        }
    }
}
