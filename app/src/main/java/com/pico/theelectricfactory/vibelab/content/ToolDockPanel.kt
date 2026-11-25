package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.pico.theelectricfactory.vibelab.R

/**
 * The dock left of the book: Write · Draw · Stickers, then Undo.
 *
 * Content only — the look comes from `PanelStyle.kt`. State lives in [HomeVolume].
 */
@Composable
fun ToolDockPanel(
    selectedTool: JournalTool,
    onSelectTool: (JournalTool) -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassPanel(modifier = modifier, width = TOOL_DOCK_WIDTH) {
        JournalTool.entries.forEach { tool ->
            val selected = tool == selectedTool
            PanelCard(onClick = { onSelectTool(tool) }, selected = selected, sound = Sfx.Select) {
                GlyphLabel(painterResource(tool.glyph), uiString(tool.label), emphasized = selected)
            }
        }
        PanelTextAction(painterResource(R.drawable.ic_dt_undo), uiString(R.string.undo), onUndo, sound = Sfx.Undo)
    }
}
