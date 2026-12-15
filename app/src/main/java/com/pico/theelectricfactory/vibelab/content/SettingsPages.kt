package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.pico.theelectricfactory.vibelab.R

/**
 * What one page panel shows while the Settings tab is selected. The left
 * page holds the book's own settings: the paper colour, the ink the book prints its pages in, the
 * ribbon's colour, choosing another diary ([onChooseCover]), erasing this one ([onErase]), saving
 * it as a PDF ([onExport]; [exportState] is what its button says) and how far a gaze-pinch stroke
 * goes, and closing the app ([onExit]). The
 * right page holds the sound: the music, which piece and how loud, then the interaction sounds'
 * theme and how loud — then the tour, taken again from the start ([onReplayTour]), and the language
 * every word is shown in.
 *
 * Erasing — the pages and the settings both — asks first: while [confirmingErase], the right page
 * explains what erasing loses and offers Yes ([onEraseConfirmed]) or No ([onEraseCancelled]).
 * Closing the app asks the same way: while [confirmingExit], Yes ([onExitConfirmed]) or No
 * ([onExitCancelled]). Saving as a PDF asks which days: while there is an [exportChoice], the right
 * page offers one day, several or the whole diary, and Save ([onExportConfirmed]) or Cancel
 * ([onExportCancelled]).
 *
 * Content only — the look comes from `PanelStyle.kt`, and the state from [DiarySettings].
 */
@Composable
internal fun SettingsPageContent(
    side: PageSide,
    settings: DiarySettings,
    confirmingErase: Boolean,
    onChooseCover: () -> Unit,
    onErase: () -> Unit,
    onEraseConfirmed: () -> Unit,
    onEraseCancelled: () -> Unit,
    exportState: ExportState = ExportState.Ready,
    onExport: () -> Unit = {},
    onReplayTour: () -> Unit = {},
    confirmingExit: Boolean = false,
    onExit: () -> Unit = {},
    onExitConfirmed: () -> Unit = {},
    onExitCancelled: () -> Unit = {},
    exportChoice: ExportChoice? = null,
    onExportConfirmed: (ExportChoice) -> Unit = {},
    onExportCancelled: () -> Unit = {},
) {
    // The right page sits further from the spine than the left.
    SettingsPage(side) {
        when {
            side == PageSide.Left -> SettingsList(settings, onChooseCover, onErase, exportState, onExport, onExit)
            confirmingErase -> EraseConfirmation(onEraseConfirmed, onEraseCancelled)
            confirmingExit -> ExitConfirmation(onExitConfirmed, onExitCancelled)
            exportChoice != null ->
                ExportConfirmation(exportChoice, { onExportConfirmed(exportChoice) }, onExportCancelled)
            else -> SoundSettings(settings, onReplayTour)
        }
    }
}

/**
 * The left page: each setting written on a ruled line of the paper (0 = the first), its control
 * beside it in the same band.
 */
@Composable
private fun SettingsList(
    settings: DiarySettings,
    onChooseCover: () -> Unit,
    onErase: () -> Unit,
    exportState: ExportState,
    onExport: () -> Unit,
    onExit: () -> Unit,
) {
    SettingsHeading(uiString(R.string.settings_title))
    SettingsRow(
        glyph = painterResource(R.drawable.ic_dt_book_open),
        label = uiString(R.string.settings_paper),
        line = 3,
    ) {
        PaperColour.entries.forEach { colour ->
            PaperSwatch(
                color = colour.swatch,
                selected = settings.paper == colour,
                label = uiString(colour.label),
                onClick = { settings.selectPaper(colour) },
            )
        }
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_draw), label = uiString(R.string.settings_ink), line = 5) {
        BookInk.entries.forEach { ink ->
            PaperSwatch(
                color = ink.color,
                selected = settings.ink == ink,
                label = uiString(ink.label),
                onClick = { settings.selectInk(ink) },
            )
        }
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_ribbon), label = uiString(R.string.settings_ribbon), line = 7) {
        RibbonColour.entries.forEach { colour ->
            PaperSwatch(
                color = colour.swatch,
                selected = (settings.ribbon ?: settings.cover?.ribbon) == colour,
                label = uiString(R.string.ribbon_swatch, uiString(colour.label)),
                onClick = { settings.selectRibbon(colour) },
            )
        }
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_sparkle), label = uiString(R.string.settings_cover), line = 9) {
        PaperButton(uiString(R.string.settings_choose_another), onChooseCover)
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_refresh), label = uiString(R.string.settings_reset), line = 11) {
        PaperButton(uiString(R.string.settings_erase_all), onErase)
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_export), label = uiString(R.string.settings_export), line = 13) {
        PaperButton(uiString(exportState.label), onExport)
    }
    // Only strokes drawn with gaze-pinch: with a ray the ink stays under the ray.
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_draw), label = uiString(R.string.settings_gaze), line = 15) {
        PaperSlider(
            value = (settings.gazePen - GAZE_PEN_MIN) / (GAZE_PEN_MAX - GAZE_PEN_MIN),
            label = uiString(R.string.settings_gaze_slider),
            onChange = { settings.changeGazePen(GAZE_PEN_MIN + it * (GAZE_PEN_MAX - GAZE_PEN_MIN)) },
            onDone = settings::keepGazePen,
        )
    }
    // The last line: leaving the app, asked on the right page first.
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_exit), label = uiString(R.string.settings_exit), line = 17) {
        PaperButton(uiString(R.string.settings_exit_button), onExit)
    }
}

/**
 * The right page: everything to do with sound, each on its ruled line like the left page — and,
 * under it, the tour and the language.
 */
@Composable
private fun SoundSettings(settings: DiarySettings, onReplayTour: () -> Unit) {
    SettingsHeading(uiString(R.string.settings_sound))
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_music), label = uiString(R.string.settings_music), line = 3) {
        PaperToggle(settings.music, uiString(R.string.settings_music), settings::toggleMusic)
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_waves), label = uiString(R.string.settings_track), line = 5) {
        PaperChoice(
            text = uiString(settings.track.label),
            onPrevious = { settings.selectTrack(Music.entries.before(settings.track)) },
            onNext = { settings.selectTrack(Music.entries.after(settings.track)) },
        )
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_volume), label = uiString(R.string.settings_music_volume), line = 7) {
        // The music itself is the feedback.
        PaperSlider(
            value = settings.musicVolume,
            label = uiString(R.string.settings_music_volume),
            onChange = settings::changeMusicVolume,
            onDone = settings::keepMusicVolume,
            sound = null,
        )
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_tap), label = uiString(R.string.settings_effects_theme), line = 9) {
        // No tick from the arrows: the new theme plays a sound of its own once it is in.
        val theme = settings.effectsTheme
        PaperChoice(
            text = uiString(theme.label),
            onPrevious = { settings.selectEffectsTheme(SfxTheme.entries.before(theme)) },
            onNext = { settings.selectEffectsTheme(SfxTheme.entries.after(theme)) },
            sound = null,
        )
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_volume), label = uiString(R.string.settings_effects_volume), line = 11) {
        PaperSlider(
            value = settings.effectsVolume,
            label = uiString(R.string.settings_effects_volume),
            onChange = settings::changeEffectsVolume,
            onDone = settings::keepEffectsVolume,
        )
    }
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_sparkle), label = uiString(R.string.settings_tour), line = 13) {
        PaperButton(uiString(R.string.settings_replay), onReplayTour)
    }
    // Each language is named in its own words, so it can be found whichever one is showing. A new
    // one rewrites every word on the panels and pages at once.
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_globe), label = uiString(R.string.settings_language), line = 15) {
        val language = settings.language
        PaperChoice(
            text = language.nativeName,
            onPrevious = { settings.selectLanguage(AppLanguage.entries.before(language)) },
            onNext = { settings.selectLanguage(AppLanguage.entries.after(language)) },
        )
    }
}

/** The right page while erasing waits for a yes: what it loses, and the two answers. */
@Composable
private fun EraseConfirmation(onYes: () -> Unit, onNo: () -> Unit) {
    SettingsHeading(uiString(R.string.erase_title))
    RuledParagraph(
        text = uiString(R.string.erase_text),
        line = 3,
    )
    SettingsActions(line = 11) {
        PaperButton(uiString(R.string.erase_no), onNo)
        PaperButton(uiString(R.string.erase_yes), onYes, emphasized = true, sound = Sfx.Clear)
    }
}

/** The right page while closing the app waits for a yes: nothing is lost, and the two answers. */
@Composable
private fun ExitConfirmation(onYes: () -> Unit, onNo: () -> Unit) {
    SettingsHeading(uiString(R.string.exit_title))
    RuledParagraph(
        text = uiString(R.string.exit_text),
        line = 3,
    )
    SettingsActions(line = 9) {
        PaperButton(uiString(R.string.exit_no), onNo)
        PaperButton(uiString(R.string.exit_yes), onYes, emphasized = true)
    }
}

/**
 * The right page while "Save as PDF" asks which days: one day, several or the whole diary (see
 * [ExportChoice]), the day or days, then what that comes to, and the two answers.
 */
@Composable
private fun ExportConfirmation(choice: ExportChoice, onSave: () -> Unit, onCancel: () -> Unit) {
    val strings = LocalAppStrings.current
    fun date(index: Int) = strings.date(R.string.date_full_pattern, choice.written[index].day)
    SettingsHeading(uiString(R.string.export_ready))
    SettingsRow(glyph = painterResource(R.drawable.ic_dt_export), label = uiString(R.string.export_scope), line = 3) {
        val scope = choice.scope
        PaperChoice(
            text = uiString(scope.label),
            onPrevious = { choice.selectScope(ExportScope.entries.before(scope)) },
            onNext = { choice.selectScope(ExportScope.entries.after(scope)) },
        )
    }
    when (choice.scope) {
        ExportScope.OneDay ->
            SettingsRow(glyph = painterResource(R.drawable.ic_dt_book_open), label = uiString(R.string.export_day), line = 5) {
                PaperChoice(text = date(choice.from), onPrevious = { choice.stepFrom(-1) }, onNext = { choice.stepFrom(1) })
            }
        ExportScope.SeveralDays -> {
            SettingsRow(glyph = painterResource(R.drawable.ic_dt_book_open), label = uiString(R.string.export_from), line = 5) {
                PaperChoice(text = date(choice.from), onPrevious = { choice.stepFrom(-1) }, onNext = { choice.stepFrom(1) })
            }
            SettingsRow(glyph = painterResource(R.drawable.ic_dt_book_open), label = uiString(R.string.export_to), line = 7) {
                PaperChoice(text = date(choice.to), onPrevious = { choice.stepTo(-1) }, onNext = { choice.stepTo(1) })
            }
        }
        ExportScope.WholeDiary -> Unit
    }
    // One day says all it needs on its own line; a run of days, how many it comes to and over when.
    if (choice.scope != ExportScope.OneDay) {
        val days = choice.chosen
        val first = days.first().day
        val last = days.last().day
        val span =
            if (first == last) strings.date(R.string.date_full_pattern, first)
            else
                strings.format(
                    R.string.date_range,
                    strings.date(R.string.date_full_pattern, first),
                    strings.date(R.string.date_full_pattern, last),
                )
        RuledParagraph(
            text =
                if (days.size == 1) strings.format(R.string.export_summary_one, span)
                else strings.format(R.string.export_summary_many, days.size, span),
            line = 9,
        )
    }
    SettingsActions(line = 11) {
        PaperButton(uiString(R.string.export_cancel), onCancel)
        PaperButton(uiString(R.string.export_save), onSave, emphasized = true)
    }
}
