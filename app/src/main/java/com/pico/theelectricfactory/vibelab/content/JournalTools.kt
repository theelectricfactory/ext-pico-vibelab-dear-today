package com.pico.theelectricfactory.vibelab.content

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.theelectricfactory.vibelab.R
import com.pico.theelectricfactory.vibelab.theme.BrushFontFamily
import com.pico.theelectricfactory.vibelab.theme.CursiveFontFamily
import com.pico.theelectricfactory.vibelab.theme.KaiFontFamily
import com.pico.theelectricfactory.vibelab.theme.MarkerFontFamily
import com.pico.theelectricfactory.vibelab.theme.PrintFontFamily
import com.pico.theelectricfactory.vibelab.theme.TypewriterFontFamily

/*
 * The choices the panels offer, as data.
 */

/** The dock's tools. Each one swaps the content of the tool panel. */
enum class JournalTool(@StringRes val label: Int, @DrawableRes val glyph: Int) {
    Write(R.string.tool_write, R.drawable.ic_dt_write),
    Draw(R.string.tool_draw, R.drawable.ic_dt_draw),
    Stickers(R.string.tool_stickers, R.drawable.ic_dt_stickers),
    Photos(R.string.tool_photos, R.drawable.ic_dt_photo),
}

/**
 * How a photo is mounted on the page: an instant print with its wide bottom margin, a print taped
 * down at its top corners, or a bare photo held by four album corners. The look of each is in
 * `PanelStyle.kt` ([drawPhoto]). A placed photo is saved with its frame's name, so never rename one.
 */
enum class PhotoFrame(@StringRes val label: Int) {
    Instant(R.string.photo_frame_instant),
    Taped(R.string.photo_frame_taped),
    Corners(R.string.photo_frame_corners),
}

/**
 * How wide a photo is on the paper, as a fraction of a page's width. Saved by name, so never rename
 * one.
 */
enum class PhotoSize(val widthFraction: Float, @StringRes val label: Int) {
    S(0.34f, R.string.photo_size_small),
    M(0.46f, R.string.photo_size_medium),
    L(0.62f, R.string.photo_size_large),
}


/**
 * The Write panel's hands, two to a row in this order. The last two write Chinese as well as Latin;
 * the first four are Latin only (Chinese in them falls back to the system font). [sample] is the
 * word the panel shows each in — the same in every language: it shows the face, not the language.
 * A text block is saved with its hand's name, so never rename one.
 */
enum class Handwriting(val fontFamily: FontFamily, val fontWeight: FontWeight, val sample: String = "Today") {
    Cursive(CursiveFontFamily, FontWeight.Medium),
    Print(PrintFontFamily, FontWeight.Medium),
    Typewriter(TypewriterFontFamily, FontWeight.Normal),
    Marker(MarkerFontFamily, FontWeight.Bold),
    Kai(KaiFontFamily, FontWeight.Normal, sample = "今天"),
    Brush(BrushFontFamily, FontWeight.Normal, sample = "今天"),
}

/**
 * How big the writing on the page is. [fontSize] and [lineHeight] are what a text block uses;
 * [sampleSize] is how big its "A" is drawn on the Write panel's size picker.
 */
enum class TextSize(val fontSize: TextUnit, val lineHeight: TextUnit, val sampleSize: TextUnit) {
    S(22.sp, 29.sp, 18.sp),
    M(28.sp, 36.sp, 23.sp),
    L(36.sp, 46.sp, 29.sp),
    XL(46.sp, 58.sp, 36.sp),
}

/**
 * Shared by Write and Draw, so a colour picked in one carries over to the other. The panels show
 * them [INK_COLUMNS] to a row, in this order.
 */
enum class Ink(val color: Color, @StringRes val label: Int) {
    Sepia(Color(0xFF5A3E2B), R.string.ink_sepia),
    Charcoal(Color(0xFF2E2A26), R.string.ink_charcoal),
    Olive(Color(0xFF484745), R.string.ink_olive),
    DustyBlue(Color(0xFF7F93A8), R.string.ink_dusty_blue),
    Terracotta(Color(0xFFB9694E), R.string.ink_terracotta),
    Navy(Color(0xFF34466B), R.string.ink_navy),
    Teal(Color(0xFF4F7F7A), R.string.ink_teal),
    Moss(Color(0xFF4F6B3A), R.string.ink_moss),
    Ochre(Color(0xFFC09A4A), R.string.ink_ochre),
    OldRose(Color(0xFFB98088), R.string.ink_old_rose),
    Plum(Color(0xFF6B3F5E), R.string.ink_plum),
    Lavender(Color(0xFF8A7BAE), R.string.ink_lavender),
    Sky(Color(0xFF5E93B5), R.string.ink_sky),
    Coral(Color(0xFFD47A63), R.string.ink_coral),
    Wine(Color(0xFF8E3B4A), R.string.ink_wine),
}

/** How many ink dots the Write and Draw panels fit in a row. */
const val INK_COLUMNS = 5

/**
 * Draw-panel stroke widths. [widthFraction] is the line's width as a fraction of a page's width, so
 * a drawing keeps its weight at any panel size; [dotSize] is how big the choice is drawn on the panel.
 */
enum class Nib(val widthFraction: Float, val dotSize: Dp) {
    S(0.005f, 8.dp),
    M(0.009f, 14.dp),
    L(0.015f, 20.dp),
    XL(0.024f, 28.dp),
}

/**
 * What the Draw panel draws with — pen, pencil, fountain pen, brush or marker — on top of its [Nib]: how
 * the line's width is loaded along it ([load]), how wide it is against the nib ([widthScale]), how
 * the ink sits in the paper ([look]) and how much of the paper shows through it ([opacity]). The
 * panel shows each as its [glyph], in this order. Values are in `PanelStyle.kt`.
 *
 * Strokes of a medium that [overlaps] each show through the one before where they cross, as a
 * marker run over a marker does; of any other, a run of strokes reads as one wash — unless each is
 * a layer of its own ([strokeLayers]).
 */
enum class Medium(
    @StringRes val label: Int,
    @DrawableRes val glyph: Int,
    internal val load: MediumLoad,
    internal val widthScale: Float,
    internal val opacity: Float,
    internal val look: InkLook,
    internal val overlaps: Boolean = false,
    /**
     * Each stroke is laid as a layer of its own, in the paper and at its opacity, just as it was
     * while it was being painted — so a wash over another shows both, and drying changes nothing.
     * Each is a pass of the ink shader, so only for a broad medium drawn in few strokes.
     */
    internal val strokeLayers: Boolean = false,
) {
    Pen(R.string.medium_pen, R.drawable.ic_dt_pen, MediumLoad.Speed, 1f, 1f, PEN_INK_LOOK),
    Pencil(R.string.medium_pencil, R.drawable.ic_dt_pencil, MediumLoad.Even, PENCIL_WIDTH_SCALE, PENCIL_OPACITY, PENCIL_INK_LOOK),
    Calligraphy(R.string.medium_calligraphy, R.drawable.ic_dt_fountain_pen, MediumLoad.Angle, CALLIGRAPHY_WIDTH_SCALE, 1f, PEN_INK_LOOK),
    Watercolour(
        R.string.medium_watercolour,
        R.drawable.ic_dt_brush,
        MediumLoad.Speed,
        WATERCOLOUR_WIDTH_SCALE,
        WATERCOLOUR_OPACITY,
        WATERCOLOUR_INK_LOOK,
        strokeLayers = true,
    ),
    Marker(
        R.string.medium_marker,
        R.drawable.ic_dt_marker,
        MediumLoad.Flat,
        MARKER_WIDTH_SCALE,
        MARKER_OPACITY,
        MARKER_INK_LOOK,
        overlaps = true,
    ),
}

/** How a [Medium] loads its width along a stroke — see `drawPenLine`. */
internal enum class MediumLoad {
    /** Wider where the hand moved slowly, finer where fast, with a drop where it touched down. */
    Speed,

    /** The same width all along. */
    Even,

    /** The same width all along, cut square across at both ends, as a chisel-tipped marker leaves it. */
    Flat,

    /** A broad nib held at an angle: wide across it, a hairline along it. */
    Angle,
}

/**
 * One die-cut sticker: every one in the same palette, outline and white die-cut edge. [name] is the key a placed
 * sticker is saved under ("Celestial/Moon", see `JournalStore.kt`) — never change one; [label] is
 * what it is called in the language picked.
 */
data class Sticker(val name: String, @DrawableRes val art: Int, @StringRes val label: Int)

/**
 * The sticker sheets. Each sticker's art is one drawable, so swapping it is all a repaint needs.
 */
enum class StickerTheme(@StringRes val label: Int, val stickers: List<Sticker>) {
    Celestial(
        R.string.stickers_celestial,
        listOf(
            Sticker("Sun", R.drawable.sticker_celestial_sun, R.string.sticker_sun),
            Sticker("Moon", R.drawable.sticker_celestial_moon, R.string.sticker_moon),
            Sticker("Compass Star", R.drawable.sticker_celestial_compass_star, R.string.sticker_compass_star),
            Sticker("Shooting Star", R.drawable.sticker_celestial_shooting_star, R.string.sticker_shooting_star),
            Sticker("Cloud", R.drawable.sticker_celestial_cloud, R.string.sticker_cloud),
            Sticker("Gold Star", R.drawable.sticker_celestial_gold_star, R.string.sticker_gold_star),
            Sticker("Sparkle", R.drawable.sticker_celestial_sparkle, R.string.sticker_sparkle),
            Sticker("Planet", R.drawable.sticker_celestial_planet, R.string.sticker_planet),
            Sticker("Constellation", R.drawable.sticker_celestial_constellation, R.string.sticker_constellation),
        ),
    ),
    Botanical(
        R.string.stickers_botanical,
        listOf(
            Sticker("Sprig", R.drawable.sticker_botanical_sprig, R.string.sticker_sprig),
            Sticker("Flower", R.drawable.sticker_botanical_flower, R.string.sticker_flower),
            Sticker("Butterfly", R.drawable.sticker_botanical_butterfly, R.string.sticker_butterfly),
            Sticker("Ginkgo", R.drawable.sticker_botanical_ginkgo, R.string.sticker_ginkgo),
            Sticker("Lavender", R.drawable.sticker_botanical_lavender, R.string.sticker_lavender),
            Sticker("Tulip", R.drawable.sticker_botanical_tulip, R.string.sticker_tulip),
            Sticker("Clover", R.drawable.sticker_botanical_clover, R.string.sticker_clover),
            Sticker("Maple Leaf", R.drawable.sticker_botanical_maple, R.string.sticker_maple_leaf),
            Sticker("Ladybug", R.drawable.sticker_botanical_ladybug, R.string.sticker_ladybug),
        ),
    ),
    WaxSeals(
        R.string.stickers_wax_seals,
        listOf(
            Sticker("Sprig", R.drawable.sticker_waxseal_sprig, R.string.sticker_sprig),
            Sticker("Sun", R.drawable.sticker_waxseal_sun, R.string.sticker_sun),
            Sticker("Moon", R.drawable.sticker_waxseal_moon, R.string.sticker_moon),
            Sticker("Heart", R.drawable.sticker_waxseal_heart, R.string.sticker_heart),
            Sticker("Star", R.drawable.sticker_waxseal_star, R.string.sticker_star),
            Sticker("Daisy", R.drawable.sticker_waxseal_daisy, R.string.sticker_daisy),
            Sticker("Clover", R.drawable.sticker_waxseal_clover, R.string.sticker_clover),
            Sticker("Lavender", R.drawable.sticker_waxseal_lavender, R.string.sticker_lavender),
            Sticker("Planet", R.drawable.sticker_waxseal_planet, R.string.sticker_planet),
        ),
    ),
    Ribbons(
        R.string.stickers_ribbons,
        listOf(
            Sticker("Banner", R.drawable.sticker_ribbon_banner, R.string.sticker_banner),
            Sticker("Bow", R.drawable.sticker_ribbon_bow, R.string.sticker_bow),
            Sticker("Pennant", R.drawable.sticker_ribbon_pennant, R.string.sticker_pennant),
            Sticker("Ornament", R.drawable.sticker_ribbon_ornament, R.string.sticker_ornament),
            Sticker("Swag", R.drawable.sticker_ribbon_swag, R.string.sticker_swag),
            Sticker("Wing", R.drawable.sticker_ribbon_wing, R.string.sticker_wing),
            Sticker("Rosette", R.drawable.sticker_ribbon_rosette, R.string.sticker_rosette),
            Sticker("Bookmark", R.drawable.sticker_ribbon_bookmark, R.string.sticker_bookmark),
            Sticker("Loop", R.drawable.sticker_ribbon_loop, R.string.sticker_loop),
        ),
    ),
}

/**
 * The prompts. "New prompt" cycles through them. A day keeps its prompt by [key] — the English words it was first saved with, in each
 * day's file — and shows it as [text], in the language picked; never change a key.
 */
internal enum class JournalPrompt(val key: String, @StringRes val text: Int) {
    Smile("What made you smile today?", R.string.prompt_smile),
    Grateful("What are you grateful for right now?", R.string.prompt_grateful),
    Notice("What did you notice today that you usually miss?", R.string.prompt_notice),
    Who("Who made your day a little better?", R.string.prompt_who),
    Remember("What would you like to remember about today?", R.string.prompt_remember),
    Hard("What felt hard today, and how did you get through it?", R.string.prompt_hard);

    companion object {
        fun ofKey(key: String): JournalPrompt? = entries.firstOrNull { it.key == key }
    }
}

/** A day's prompt, kept as [key], in the language of [strings] — a key not in the list as it is. */
internal fun promptText(key: String, strings: AppStrings): String =
    JournalPrompt.ofKey(key)?.let { strings[it.text] } ?: key
