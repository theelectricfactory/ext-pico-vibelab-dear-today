package com.pico.theelectricfactory.vibelab.content

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.painterResource
import com.pico.theelectricfactory.vibelab.R

/**
 * What the coach mark under the book can say. [ChooseNotebook] shows every time the shelf is out;
 * every other one only until what it asks for has been done once ([DiarySettings.hintsLearned]) —
 * a day opened from the Week or Month page, a block started, a stroke drawn, a sticker or a photo
 * put on the page. [Mouse] is never learned: it comes and goes on its own (see [MouseTip]). Saved by
 * name, so never rename one.
 */
internal enum class Hint(@StringRes val text: Int) {
    ChooseNotebook(R.string.hint_choose_notebook),
    TapDay(R.string.hint_tap_day),
    Write(R.string.hint_write),
    Draw(R.string.hint_draw),
    Stickers(R.string.hint_stickers),
    Photos(R.string.hint_photos),
    Mouse(R.string.hint_mouse),
}

/**
 * The hint for the open book: how to open a day on the Week and Month pages, else the tool's — or,
 * drawing on the Today page while [mouseTip] is up, the mouse tip.
 */
internal fun openBookHint(tab: DiaryTab, tool: JournalTool, mouseTip: Boolean): Hint =
    when {
        tab == DiaryTab.Week || tab == DiaryTab.Month -> Hint.TapDay
        mouseTip && tab == DiaryTab.Today && tool == JournalTool.Draw -> Hint.Mouse
        else -> tool.hint
    }

/** The hint for [this] tool, on the Today page. */
internal val JournalTool.hint: Hint
    get() =
        when (this) {
            JournalTool.Write -> Hint.Write
            JournalTool.Draw -> Hint.Draw
            JournalTool.Stickers -> Hint.Stickers
            JournalTool.Photos -> Hint.Photos
        }

/**
 * The one-line coach mark under the book. While the diaries are on the shelf ([choosing]) it asks
 * for one; on the Today page its text follows the active tool; on the Week and Month pages it says
 * how to get to a day. Whether it shows at all — a hint already learned does not — is HomeVolume's.
 *
 * Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun HintPanel(
    tool: () -> JournalTool,
    tab: () -> DiaryTab,
    choosing: () -> Boolean,
    mouseTip: () -> Boolean,
) {
    // Read here, through lambdas, so a change recomposes the hint alone.
    val hint by remember {
        derivedStateOf { if (choosing()) Hint.ChooseNotebook else openBookHint(tab(), tool(), mouseTip()) }
    }
    HintPill(glyph = painterResource(R.drawable.ic_dt_sparkle), text = uiString(hint.text))
}
