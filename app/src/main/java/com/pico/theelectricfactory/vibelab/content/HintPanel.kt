package com.pico.theelectricfactory.vibelab.content

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import com.pico.theelectricfactory.vibelab.R

/**
 * The one-line coach mark under the book. While the diaries are on the shelf ([choosing]) it asks
 * for one; on the Today page its text follows the active tool; on the Week and Month pages it says
 * how to get to a day.
 *
 * Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun HintPanel(tool: () -> JournalTool, tab: () -> DiaryTab, choosing: () -> Boolean) {
    // Read here, through lambdas, so a change recomposes the hint alone.
    val text by remember {
        derivedStateOf {
            val shown = tab()
            when {
                choosing() -> R.string.hint_choose_notebook
                shown == DiaryTab.Week || shown == DiaryTab.Month -> R.string.hint_tap_day
                else -> toolHint(tool())
            }
        }
    }
    HintPill(glyph = painterResource(R.drawable.ic_dt_sparkle), text = uiString(text))
}

@StringRes
private fun toolHint(tool: JournalTool): Int =
    when (tool) {
        JournalTool.Write -> R.string.hint_write
        JournalTool.Draw -> R.string.hint_draw
        JournalTool.Stickers -> R.string.hint_stickers
        JournalTool.Photos -> R.string.hint_photos
    }
