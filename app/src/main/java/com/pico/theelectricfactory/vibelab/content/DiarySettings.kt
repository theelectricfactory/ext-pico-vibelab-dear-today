package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.math.Color4
import com.pico.theelectricfactory.vibelab.R
import kotlin.math.pow

/** The file the settings are kept in, in the app's private storage. */
private const val PREFS = "diary_settings"
private const val KEY_PAPER = "paper"
private const val KEY_MUSIC = "music"
private const val KEY_TRACK = "track"
private const val KEY_MUSIC_VOLUME = "music_volume"
private const val KEY_EFFECTS_THEME = "effects_theme"
private const val KEY_EFFECTS_VOLUME = "effects_volume"
private const val KEY_INK = "ink"
private const val KEY_COVER = "cover"
private const val KEY_RIBBON = "ribbon"
private const val KEY_GAZE_PEN = "gaze_pen"
private const val KEY_TOUR_DONE = "tour_done"
private const val KEY_HINTS_LEARNED = "hints_learned"
private const val KEY_DRAW_SESSIONS = "draw_sessions"
private const val KEY_LANGUAGE = "language"

/** The book's paper materials, as named in the export: the sheets and their stacked edges. */
private val PAPER_MATERIALS = setOf("JR_Paper", "JR_PageEdgeLayers")

/**
 * The colours the paper comes in. [swatch] is the dot on the Settings page and the paper itself: the
 * paper textures are white, so the tint the material takes is the swatch, as it is. Each is pale
 * enough for the book's inks to read on it. Cream is the paper as first painted.
 */
internal enum class PaperColour(@StringRes val label: Int, val swatch: Color) {
    Cream(R.string.paper_cream, Color(0xFFF1E3BE)),
    Yellow(R.string.paper_yellow, Color(0xFFF5E19A)),
    Rose(R.string.paper_rose, Color(0xFFEFD0C8)),
    Sage(R.string.paper_sage, Color(0xFFD5DFC0)),
    Blue(R.string.paper_blue, Color(0xFFCFDDEA));

    /** The paper's tint, linear, as the material takes it. */
    val paperTint: Color4
        get() = Color4(linear(swatch.red), linear(swatch.green), linear(swatch.blue), 1f)

    /**
     * [printed] — a colour of the paper texture — as it shows on this paper: multiplied by the
     * swatch in linear, as the material does. The texture's white is the swatch itself.
     */
    fun over(printed: Color): Color {
        val tint = swatch.convert(ColorSpaces.LinearSrgb)
        val base = printed.convert(ColorSpaces.LinearSrgb)
        return Color(
                red = base.red * tint.red,
                green = base.green * tint.green,
                blue = base.blue * tint.blue,
                colorSpace = ColorSpaces.LinearSrgb,
            )
            .convert(ColorSpaces.Srgb)
    }
}

/**
 * The inks the book can print its own pages in — the Settings page, the dates, the calendar's rules
 * and every outline (not what the user writes, which has its own ink). Dark enough to read on any of
 * the paper colours.
 */
internal enum class BookInk(@StringRes val label: Int, val color: Color) {
    Sepia(R.string.book_ink_black, Color(0xFF2B2420)),
    Navy(R.string.book_ink_navy, Color(0xFF3B4B6E)),
    Grey(R.string.book_ink_grey, Color(0xFF575552)),
    Forest(R.string.book_ink_forest, Color(0xFF567E5E)),
    Plum(R.string.book_ink_plum, Color(0xFF814A5C)),
}

/** The music and the family of sounds a diary starts with. */
private val DEFAULT_TRACK = Music.Box
private val DEFAULT_EFFECTS_THEME = SfxTheme.Glass

/** Where the volume sliders start. */
private const val DEFAULT_MUSIC_VOLUME = 0.5f
private const val DEFAULT_EFFECTS_VOLUME = 0.75f

/**
 * How far a stroke drawn with gaze-pinch goes for the hand's movement (see `PageInkLayer`): from
 * [GAZE_PEN_MIN] to [GAZE_PEN_MAX], the whole of it. After a gaze-pinch the pointer follows the hand,
 * and on the pages a small movement makes a long stroke; a quarter of it, the least, is easiest to steer.
 */
internal const val GAZE_PEN_MIN = 0.25f
internal const val GAZE_PEN_MAX = 1f
private const val DEFAULT_GAZE_PEN = GAZE_PEN_MIN

/** An sRGB channel, 0..1, in linear — as the materials take their colours. */
internal fun linear(srgb: Float): Float =
    if (srgb <= 0.04045f) srgb / 12.92f else ((srgb + 0.055f) / 1.055f).pow(2.4f)

/**
 * What the Settings tab sets, kept across launches in the app's private storage. Each change is
 * written straight away — but a volume only once its slider is let go. The sound settings drive
 * [BackgroundMusic] and [SoundEffects].
 */
@Stable
internal class DiarySettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var paper by
        mutableStateOf(
            prefs.getString(KEY_PAPER, null)
                ?.let { name -> PaperColour.entries.firstOrNull { it.name == name } }
                ?: PaperColour.Cream
        )
        private set

    var ink by
        mutableStateOf(
            prefs.getString(KEY_INK, null)
                ?.let { name -> BookInk.entries.firstOrNull { it.name == name } }
                ?: BookInk.Sepia
        )
        private set

    /**
     * The diary picked last time, which the app opens straight onto next time; null until one has
     * been picked — then it starts on the shelf of them all.
     */
    var cover by
        mutableStateOf(
            prefs.getString(KEY_COVER, null)?.let { name ->
                DiaryCover.entries.firstOrNull { it.name == name }
            }
        )
        private set

    /**
     * The colour the ribbon — the bookmark, not the cover — is given; null leaves each diary its
     * own.
     */
    var ribbon by
        mutableStateOf(
            prefs.getString(KEY_RIBBON, null)?.let { name ->
                RibbonColour.entries.firstOrNull { it.name == name }
            }
        )
        private set

    var music by mutableStateOf(prefs.getBoolean(KEY_MUSIC, true))
        private set

    /** Which music plays while [music] is on. */
    var track by
        mutableStateOf(
            prefs.getString(KEY_TRACK, null)
                ?.let { name -> Music.entries.firstOrNull { it.name == name } }
                ?: DEFAULT_TRACK
        )
        private set

    /** The music's volume, 0..1. */
    var musicVolume by mutableFloatStateOf(prefs.getFloat(KEY_MUSIC_VOLUME, DEFAULT_MUSIC_VOLUME))
        private set

    /** Which family of interaction sounds plays. */
    var effectsTheme by
        mutableStateOf(
            prefs.getString(KEY_EFFECTS_THEME, null)
                ?.let { name -> SfxTheme.entries.firstOrNull { it.name == name } }
                ?: DEFAULT_EFFECTS_THEME
        )
        private set

    /** The interaction sounds' volume, 0..1. */
    var effectsVolume by
        mutableFloatStateOf(prefs.getFloat(KEY_EFFECTS_VOLUME, DEFAULT_EFFECTS_VOLUME))
        private set

    /** How far a gaze-pinch stroke goes for the hand's movement, [GAZE_PEN_MIN]..[GAZE_PEN_MAX]. */
    var gazePen by mutableFloatStateOf(prefs.getFloat(KEY_GAZE_PEN, DEFAULT_GAZE_PEN))
        private set

    /**
     * The tour (Tutorial.kt) has been taken, or skipped: it starts on its own only until then. The
     * Settings page's "Replay" clears it, and so does erasing everything.
     */
    var tourDone by mutableStateOf(prefs.getBoolean(KEY_TOUR_DONE, false))
        private set

    /**
     * The hints under the book whose action has been done once: they are not shown again. "Replay"
     * on the Settings page forgets them, and so does erasing everything.
     */
    var hintsLearned by
        mutableStateOf(
            prefs.getStringSet(KEY_HINTS_LEARNED, null).orEmpty()
                .mapNotNull { name -> Hint.entries.firstOrNull { it.name == name } }
                .toSet()
        )
        private set

    /**
     * How many drawing sessions have been counted, up to [MOUSE_TIP_SESSIONS]: the first ones bring
     * up the mouse tip (see [MouseTip]). Forgotten with the hints.
     */
    var drawSessions by mutableIntStateOf(prefs.getInt(KEY_DRAW_SESSIONS, 0))
        private set

    fun countDrawSession() {
        if (drawSessions >= MOUSE_TIP_SESSIONS) return
        drawSessions++
        prefs.edit().putInt(KEY_DRAW_SESSIONS, drawSessions).apply()
    }

    fun learnHint(hint: Hint) {
        if (hint in hintsLearned) return
        hintsLearned = hintsLearned + hint
        prefs.edit().putStringSet(KEY_HINTS_LEARNED, hintsLearned.map { it.name }.toSet()).apply()
    }

    /**
     * The language every word is shown in. Until one is picked on the Settings page it follows the
     * device — Chinese for a device in Chinese, English otherwise — at each launch; once picked, it
     * is kept. Erasing the diary keeps it too: it is the app's language, not the diary's.
     */
    var language by
        mutableStateOf(
            prefs.getString(KEY_LANGUAGE, null)
                ?.let { name -> AppLanguage.entries.firstOrNull { it.name == name } }
                ?: AppLanguage.ofDevice()
        )
        private set

    fun selectLanguage(next: AppLanguage) {
        language = next
        prefs.edit().putString(KEY_LANGUAGE, next.name).apply()
    }

    fun finishTour() {
        tourDone = true
        prefs.edit().putBoolean(KEY_TOUR_DONE, true).apply()
    }

    fun replayTour() {
        tourDone = false
        hintsLearned = emptySet()
        drawSessions = 0
        prefs.edit().putBoolean(KEY_TOUR_DONE, false).remove(KEY_HINTS_LEARNED).remove(KEY_DRAW_SESSIONS).apply()
    }

    /** Back to how the settings first were, forgetting every choice — but the [language]. */
    fun resetAll() {
        val pickedLanguage = prefs.getString(KEY_LANGUAGE, null)
        prefs.edit().clear().apply { if (pickedLanguage != null) putString(KEY_LANGUAGE, pickedLanguage) }.apply()
        paper = PaperColour.Cream
        ink = BookInk.Sepia
        cover = null
        ribbon = null
        music = true
        track = DEFAULT_TRACK
        musicVolume = DEFAULT_MUSIC_VOLUME
        effectsTheme = DEFAULT_EFFECTS_THEME
        effectsVolume = DEFAULT_EFFECTS_VOLUME
        gazePen = DEFAULT_GAZE_PEN
        tourDone = false
        hintsLearned = emptySet()
        drawSessions = 0
    }

    fun selectPaper(colour: PaperColour) {
        paper = colour
        prefs.edit().putString(KEY_PAPER, colour.name).apply()
    }

    fun selectCover(next: DiaryCover) {
        cover = next
        prefs.edit().putString(KEY_COVER, next.name).apply()
    }

    fun selectRibbon(next: RibbonColour) {
        ribbon = next
        prefs.edit().putString(KEY_RIBBON, next.name).apply()
    }

    fun selectInk(next: BookInk) {
        ink = next
        prefs.edit().putString(KEY_INK, next.name).apply()
    }

    fun toggleMusic() {
        music = !music
        prefs.edit().putBoolean(KEY_MUSIC, music).apply()
    }

    fun selectTrack(next: Music) {
        track = next
        prefs.edit().putString(KEY_TRACK, next.name).apply()
    }

    fun selectEffectsTheme(next: SfxTheme) {
        effectsTheme = next
        prefs.edit().putString(KEY_EFFECTS_THEME, next.name).apply()
    }

    // The volumes follow their sliders as they move, and are written down once let go.
    fun changeMusicVolume(next: Float) {
        musicVolume = next.coerceIn(0f, 1f)
    }

    fun keepMusicVolume() {
        prefs.edit().putFloat(KEY_MUSIC_VOLUME, musicVolume).apply()
    }

    fun changeEffectsVolume(next: Float) {
        effectsVolume = next.coerceIn(0f, 1f)
    }

    fun keepEffectsVolume() {
        prefs.edit().putFloat(KEY_EFFECTS_VOLUME, effectsVolume).apply()
    }

    fun changeGazePen(next: Float) {
        gazePen = next.coerceIn(GAZE_PEN_MIN, GAZE_PEN_MAX)
    }

    fun keepGazePen() {
        prefs.edit().putFloat(KEY_GAZE_PEN, gazePen).apply()
    }
}

/** Tints the paper — sheets and page edges — of the book at or under [entity] in [colour]. */
internal fun Entity.tintPaper(colour: PaperColour) {
    forEachModel { model ->
        for (i in 0 until model.materials.size) {
            val material = model.materials[i] as? PhysicallyBasedMaterial ?: continue
            if (material.getName() in PAPER_MATERIALS) material.setBaseColor(colour.paperTint)
        }
    }
}
