package com.pico.theelectricfactory.vibelab.content

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.pico.theelectricfactory.vibelab.R

/**
 * The bar above the book: the day's prompt — the one written under the date on the Today page —
 * and the button that swaps it for another ([onNewPrompt]).
 *
 * Content only — the look comes from `PanelStyle.kt`. State lives in [HomeVolume].
 */
@Composable
internal fun PromptPanel(prompt: String, onNewPrompt: () -> Unit) {
    GlassPanel(width = PROMPT_PANEL_WIDTH) {
        PanelRow {
            Column(modifier = Modifier.weight(1f)) {
                PanelEyebrow(uiString(R.string.prompt_eyebrow))
                PromptText(prompt)
            }
            PanelCard(onClick = onNewPrompt, fillWidth = false, sound = Sfx.Prompt) {
                GlyphLabel(painterResource(R.drawable.ic_dt_refresh), uiString(R.string.prompt_new), emphasized = true)
            }
        }
    }
}
