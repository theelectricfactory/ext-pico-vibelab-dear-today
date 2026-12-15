package com.pico.theelectricfactory.vibelab.content

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.pico.theelectricfactory.vibelab.R
import java.time.LocalDate

/**
 * The bar above the book: the day's prompt — the one written under the date on the Today page — and
 * what the writer can do with it, for that day alone: write their own ([onWritePrompt]), hide it
 * ([onHidePrompt]), or swap it for another ([onNewPrompt]), which stays at the bar's right end, where
 * the tour points at it.
 *
 * While the prompt is [hidden], the bar says so and offers it back. Writing one's own puts a field
 * in its place, holding the writer's words if the day has them already, and empty otherwise; it is
 * dropped if the book turns to another day first.
 *
 * Everything is read through lambdas, here and not in [HomeVolume], so a new day or prompt
 * recomposes the bar alone. Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun PromptPanel(
    day: () -> LocalDate,
    prompt: () -> String,
    ownPrompt: () -> Boolean,
    hidden: () -> Boolean,
    onNewPrompt: () -> Unit,
    onWritePrompt: (String) -> Unit,
    onHidePrompt: (Boolean) -> Unit,
) {
    // The words being written, or null while the bar shows the day's prompt.
    var draft by remember(day()) { mutableStateOf<String?>(null) }
    GlassPanel(width = PROMPT_PANEL_WIDTH) {
        PanelRow {
            val writing = draft
            when {
                writing != null -> {
                    val done = {
                        onWritePrompt(writing)
                        draft = null
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        PanelEyebrow(uiString(R.string.prompt_eyebrow))
                        PromptField(
                            value = writing,
                            onValueChange = { draft = it },
                            placeholder = uiString(R.string.prompt_write_placeholder),
                            onDone = done,
                        )
                    }
                    PanelIconCard(
                        painterResource(R.drawable.ic_dt_close),
                        uiString(R.string.prompt_cancel),
                        onClick = { draft = null },
                    )
                    PanelCard(onClick = done, fillWidth = false, sound = Sfx.Prompt) {
                        GlyphLabel(painterResource(R.drawable.ic_dt_check), uiString(R.string.prompt_done), emphasized = true)
                    }
                }
                hidden() -> {
                    Column(modifier = Modifier.weight(1f)) {
                        PanelEyebrow(uiString(R.string.prompt_eyebrow))
                        PromptText(uiString(R.string.prompt_hidden), faint = true)
                    }
                    PanelCard(onClick = { onHidePrompt(false) }, fillWidth = false, sound = Sfx.ToggleOn) {
                        GlyphLabel(painterResource(R.drawable.ic_dt_eye), uiString(R.string.prompt_show), emphasized = true)
                    }
                }
                else -> {
                    Column(modifier = Modifier.weight(1f)) {
                        PanelEyebrow(uiString(R.string.prompt_eyebrow))
                        PromptText(prompt())
                    }
                    PanelIconCard(
                        painterResource(R.drawable.ic_dt_pencil),
                        uiString(R.string.prompt_write),
                        onClick = { draft = if (ownPrompt()) prompt() else "" },
                    )
                    PanelIconCard(
                        painterResource(R.drawable.ic_dt_eye_off),
                        uiString(R.string.prompt_hide),
                        onClick = { onHidePrompt(true) },
                        sound = Sfx.ToggleOff,
                    )
                    PanelCard(onClick = onNewPrompt, fillWidth = false, sound = Sfx.Prompt) {
                        GlyphLabel(painterResource(R.drawable.ic_dt_refresh), uiString(R.string.prompt_new), emphasized = true)
                    }
                }
            }
        }
    }
}
