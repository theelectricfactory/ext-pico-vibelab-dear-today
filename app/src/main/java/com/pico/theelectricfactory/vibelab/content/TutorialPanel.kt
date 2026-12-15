package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.pico.theelectricfactory.vibelab.R

/**
 * One of the tour's cards (Tutorial.kt), centred in front of the book: its title and a line, then
 * the button that moves the tour on, as wide as the card, with "Skip tour" under it while there is still a tour
 * to skip ([onSkip] null on the last card). [sound] is what the button sounds like, null when what
 * it does sounds itself.
 *
 * Content only — the look comes from `PanelStyle.kt`. State lives in [HomeVolume].
 */
@Composable
internal fun TourCardPanel(step: TourStep, onButton: () -> Unit, onSkip: (() -> Unit)?, sound: Sfx? = Sfx.Tap) {
    CenteredGlassPanel(
        width = TOUR_CARD_WIDTH,
        text = {
            PanelTitle(uiString(step.title), centered = true)
            PanelBody(uiString(step.text), centered = true)
        },
        actions = {
            PanelCard(onClick = onButton, centered = true, sound = sound, tint = TOUR_CARD_TINT) {
                GlyphLabel(painterResource(step.glyph), uiString(step.button), emphasized = true)
            }
            if (onSkip != null) PanelQuietAction(uiString(R.string.tour_skip), onSkip, fillWidth = true)
        },
    )
}

/**
 * One of the tour's callouts: what to do, by the glyph of what it is about, with its arrow pointing
 * at where to do it — HomeVolume puts the arrow's tip there — and "Skip tour" under it. A tap on it
 * ([onTap]) takes the step as done.
 *
 * Content only — the look comes from `PanelStyle.kt`. State lives in [HomeVolume].
 */
@Composable
internal fun TourCalloutPanel(step: TourStep, arrow: CalloutArrow, onTap: () -> Unit, onSkip: () -> Unit) {
    CalloutPanel(arrow, onClick = onTap) {
        CalloutText(painterResource(step.glyph), uiString(step.text))
        PanelQuietAction(uiString(R.string.tour_skip), onSkip, Modifier.align(Alignment.End))
    }
}
