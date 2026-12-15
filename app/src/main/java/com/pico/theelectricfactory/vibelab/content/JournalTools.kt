package com.pico.theelectricfactory.vibelab.content

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * How wide a sticker is on the paper, as a fraction of a page's width; it is square on the paper.
 * A sticker saved without a size is M. Saved by name, so never rename one.
 */
enum class StickerSize(val widthFraction: Float, @StringRes val label: Int) {
    S(0.15f, R.string.photo_size_small),
    M(0.22f, R.string.photo_size_medium),
    L(0.32f, R.string.photo_size_large);

    /** Its height as a fraction of a page's height: square on the paper. */
    val heightFraction: Float
        get() = widthFraction * PAGE_WIDTH_METERS / PAGE_HEIGHT_METERS
}


/**
 * The Write panel's hands, two to a row in this order. The last two [writesChinese] as well as
 * Latin; the first four are Latin only (Chinese in them falls back to the system font). The panel
 * offers each language only the hands that write it ([offeredIn]), each shown in the language's
 * own word (`handwriting_sample`). A text block is saved with its hand's name, so never rename one.
 */
enum class Handwriting(val fontFamily: FontFamily, val fontWeight: FontWeight, val writesChinese: Boolean = false) {
    Cursive(CursiveFontFamily, FontWeight.Medium),
    Print(PrintFontFamily, FontWeight.Medium),
    Typewriter(TypewriterFontFamily, FontWeight.Normal),
    Marker(MarkerFontFamily, FontWeight.Bold),
    Kai(KaiFontFamily, FontWeight.Normal, writesChinese = true),
    Brush(BrushFontFamily, FontWeight.Normal, writesChinese = true);

    companion object {
        /** The hands the Write panel offers in [language]: every one writes English; in Chinese, those that write it. */
        internal fun offeredIn(language: AppLanguage): List<Handwriting> =
            if (language == AppLanguage.Chinese) entries.filter { it.writesChinese } else entries

        /** The hand the pen starts in, in [language]. */
        internal fun defaultIn(language: AppLanguage): Handwriting =
            if (language == AppLanguage.Chinese) Kai else Print
    }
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
 * Where the lines of a text block sit across its width. A text block is saved with its alignment's
 * name, so never rename one.
 */
enum class TextAlignment(@StringRes val label: Int, @DrawableRes val glyph: Int, val align: TextAlign) {
    Left(R.string.text_align_left, R.drawable.ic_dt_align_left, TextAlign.Left),
    Center(R.string.text_align_center, R.drawable.ic_dt_align_center, TextAlign.Center),
    Right(R.string.text_align_right, R.drawable.ic_dt_align_right, TextAlign.Right),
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
     * Each is a pass of the ink shader over what it reaches (see `StrokeLayer`), so only for a
     * broad medium drawn in few strokes.
     */
    internal val strokeLayers: Boolean = false,
    /** How far its colour is pushed from grey, against the ink as picked (1: as picked) — see `pigment`. */
    internal val saturation: Float = 1f,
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
        saturation = WATERCOLOUR_SATURATION,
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
 * One die-cut sticker: every one in the same palette and outline, with the same die-cut edge and
 * shadow. A Words sticker is drawn in each language (`drawable-nodpi`, `drawable-zh-nodpi`), so its
 * art is always loaded in the language picked (`uiImage`). [name] is the key a placed sticker is
 * saved under ("Celestial/Moon", see `JournalStore.kt`) — never change one; [label] is what it is
 * called in the language picked.
 */
data class Sticker(val name: String, @DrawableRes val art: Int, @StringRes val label: Int)

/**
 * The sticker sheets, twelve stickers each — the Stickers panel is sized for one sheet, so keep
 * them twelve. It shows each sheet by its [icon]. A sheet is saved by its constant's name, so never
 * rename one. A sticker taken off a sheet goes into `RETIRED_STICKERS` (JournalStore.kt), so the days that hold it
 * still show it.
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
            Sticker("Rainbow", R.drawable.sticker_celestial_rainbow, R.string.sticker_rainbow),
            Sticker("Telescope", R.drawable.sticker_celestial_telescope, R.string.sticker_telescope),
            Sticker("Snowflake", R.drawable.sticker_celestial_snowflake, R.string.sticker_snowflake),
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
            Sticker("Mushroom", R.drawable.sticker_botanical_mushroom, R.string.sticker_mushroom),
            Sticker("Sunflower", R.drawable.sticker_botanical_sunflower, R.string.sticker_sunflower),
            Sticker("Bee", R.drawable.sticker_botanical_bee, R.string.sticker_bee),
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
            Sticker("Key", R.drawable.sticker_waxseal_key, R.string.sticker_key),
            Sticker("Feather", R.drawable.sticker_waxseal_feather, R.string.sticker_feather),
            Sticker("Rose", R.drawable.sticker_waxseal_rose, R.string.sticker_rose),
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
            Sticker("Spool", R.drawable.sticker_ribbon_spool, R.string.sticker_spool),
            Sticker("Rosette", R.drawable.sticker_ribbon_rosette, R.string.sticker_rosette),
            Sticker("Bookmark", R.drawable.sticker_ribbon_bookmark, R.string.sticker_bookmark),
            Sticker("Loop", R.drawable.sticker_ribbon_loop, R.string.sticker_loop),
            Sticker("Scroll", R.drawable.sticker_ribbon_scroll, R.string.sticker_scroll),
            Sticker("Heart Ribbon", R.drawable.sticker_ribbon_heart_ribbon, R.string.sticker_heart_ribbon),
            Sticker("Medal", R.drawable.sticker_ribbon_medal, R.string.sticker_medal),
        ),
    ),
    Washi(
        R.string.stickers_washi,
        listOf(
            Sticker("Washi Tape", R.drawable.sticker_washi_tape, R.string.sticker_washi_tape),
            Sticker("Striped Tape", R.drawable.sticker_washi_striped_tape, R.string.sticker_striped_tape),
            Sticker("Paper Clip", R.drawable.sticker_washi_paper_clip, R.string.sticker_paper_clip),
            Sticker("Red Pin", R.drawable.sticker_washi_red_pin, R.string.sticker_red_pin),
            Sticker("Postage Stamp", R.drawable.sticker_washi_stamp, R.string.sticker_stamp),
            Sticker("Photo Corner", R.drawable.sticker_washi_photo_corner, R.string.sticker_photo_corner),
            Sticker("Torn Note", R.drawable.sticker_washi_torn_note, R.string.sticker_torn_note),
            Sticker("Sticky Note", R.drawable.sticker_washi_sticky_note, R.string.sticker_sticky_note),
            Sticker("Push Pin", R.drawable.sticker_washi_push_pin, R.string.sticker_push_pin),
            Sticker("Label Tag", R.drawable.sticker_washi_tag, R.string.sticker_tag),
            Sticker("Envelope", R.drawable.sticker_washi_envelope, R.string.sticker_envelope),
            Sticker("Snapshot", R.drawable.sticker_washi_polaroid, R.string.sticker_snapshot),
        ),
    ),
    Moods(
        R.string.stickers_moods,
        listOf(
            Sticker("Happy", R.drawable.sticker_mood_happy, R.string.sticker_happy),
            Sticker("Calm", R.drawable.sticker_mood_calm, R.string.sticker_calm),
            Sticker("Excited", R.drawable.sticker_mood_excited, R.string.sticker_excited),
            Sticker("Tired", R.drawable.sticker_mood_tired, R.string.sticker_tired),
            Sticker("Sad", R.drawable.sticker_mood_sad, R.string.sticker_sad),
            Sticker("Loved", R.drawable.sticker_mood_loved, R.string.sticker_loved),
            Sticker("Proud", R.drawable.sticker_mood_proud, R.string.sticker_proud),
            Sticker("Anxious", R.drawable.sticker_mood_anxious, R.string.sticker_anxious),
            Sticker("Silly", R.drawable.sticker_mood_silly, R.string.sticker_silly),
            Sticker("Grateful", R.drawable.sticker_mood_grateful, R.string.sticker_grateful),
            Sticker("Sick", R.drawable.sticker_mood_sick, R.string.sticker_sick),
            Sticker("Grumpy", R.drawable.sticker_mood_grumpy, R.string.sticker_grumpy),
        ),
    ),
    Cozy(
        R.string.stickers_cozy,
        listOf(
            Sticker("Coffee", R.drawable.sticker_cozy_coffee, R.string.sticker_coffee),
            Sticker("Teapot", R.drawable.sticker_cozy_teapot, R.string.sticker_teapot),
            Sticker("Croissant", R.drawable.sticker_cozy_croissant, R.string.sticker_croissant),
            Sticker("Candle", R.drawable.sticker_cozy_candle, R.string.sticker_candle),
            Sticker("Books", R.drawable.sticker_cozy_books, R.string.sticker_books),
            Sticker("Cookie", R.drawable.sticker_cozy_cookie, R.string.sticker_cookie),
            Sticker("Slippers", R.drawable.sticker_cozy_slippers, R.string.sticker_slippers),
            Sticker("Houseplant", R.drawable.sticker_cozy_houseplant, R.string.sticker_houseplant),
            Sticker("Record Player", R.drawable.sticker_cozy_record_player, R.string.sticker_record_player),
            Sticker("Fireplace", R.drawable.sticker_cozy_fireplace, R.string.sticker_fireplace),
            Sticker("Cocoa", R.drawable.sticker_cozy_cocoa, R.string.sticker_cocoa),
            Sticker("Puzzle", R.drawable.sticker_cozy_puzzle, R.string.sticker_puzzle),
        ),
    ),
    Travel(
        R.string.stickers_travel,
        listOf(
            Sticker("Postmark", R.drawable.sticker_travel_postmark, R.string.sticker_postmark),
            Sticker("Plane", R.drawable.sticker_travel_plane, R.string.sticker_plane),
            Sticker("Suitcase", R.drawable.sticker_travel_suitcase, R.string.sticker_suitcase),
            Sticker("Map Pin", R.drawable.sticker_travel_map_pin, R.string.sticker_map_pin),
            Sticker("Compass", R.drawable.sticker_travel_compass, R.string.sticker_compass),
            Sticker("Boarding Pass", R.drawable.sticker_travel_boarding_pass, R.string.sticker_boarding_pass),
            Sticker("Camera", R.drawable.sticker_travel_camera, R.string.sticker_camera),
            Sticker("Passport", R.drawable.sticker_travel_passport, R.string.sticker_passport),
            Sticker("Train", R.drawable.sticker_travel_train, R.string.sticker_train),
            Sticker("Hot-air Balloon", R.drawable.sticker_travel_balloon, R.string.sticker_balloon),
            Sticker("Mountain", R.drawable.sticker_travel_mountain, R.string.sticker_mountain),
            Sticker("Palm Tree", R.drawable.sticker_travel_palm_tree, R.string.sticker_palm_tree),
        ),
    ),
    Critters(
        R.string.stickers_critters,
        listOf(
            Sticker("Cat", R.drawable.sticker_critter_cat, R.string.sticker_cat),
            Sticker("Fox", R.drawable.sticker_critter_fox, R.string.sticker_fox),
            Sticker("Bird", R.drawable.sticker_critter_bird, R.string.sticker_bird),
            Sticker("Hedgehog", R.drawable.sticker_critter_hedgehog, R.string.sticker_hedgehog),
            Sticker("Bunny", R.drawable.sticker_critter_bunny, R.string.sticker_bunny),
            Sticker("Owl", R.drawable.sticker_critter_owl, R.string.sticker_owl),
            Sticker("Dog", R.drawable.sticker_critter_dog, R.string.sticker_dog),
            Sticker("Frog", R.drawable.sticker_critter_frog, R.string.sticker_frog),
            Sticker("Snail", R.drawable.sticker_critter_snail, R.string.sticker_snail),
            Sticker("Bear", R.drawable.sticker_critter_bear, R.string.sticker_bear),
            Sticker("Duck", R.drawable.sticker_critter_duck, R.string.sticker_duck),
            Sticker("Whale", R.drawable.sticker_critter_whale, R.string.sticker_whale),
        ),
    ),
    Wellness(
        R.string.stickers_wellness,
        listOf(
            Sticker("Water", R.drawable.sticker_wellness_water, R.string.sticker_water),
            Sticker("Sleep", R.drawable.sticker_wellness_sleep, R.string.sticker_sleep),
            Sticker("Avocado", R.drawable.sticker_wellness_avocado, R.string.sticker_avocado),
            Sticker("Sneakers", R.drawable.sticker_wellness_sneakers, R.string.sticker_sneakers),
            Sticker("Apple", R.drawable.sticker_wellness_apple, R.string.sticker_apple),
            Sticker("Lotus", R.drawable.sticker_wellness_lotus, R.string.sticker_lotus),
            Sticker("Bath", R.drawable.sticker_wellness_bath, R.string.sticker_bath),
            Sticker("Bike", R.drawable.sticker_wellness_bike, R.string.sticker_bike),
            Sticker("Footprints", R.drawable.sticker_wellness_footprints, R.string.sticker_footprints),
            Sticker("Salad", R.drawable.sticker_wellness_salad, R.string.sticker_salad),
            Sticker("Dumbbell", R.drawable.sticker_wellness_dumbbell, R.string.sticker_dumbbell),
            Sticker("Heartbeat", R.drawable.sticker_wellness_heartbeat, R.string.sticker_heartbeat),
        ),
    ),
    Eastern(
        R.string.stickers_eastern,
        listOf(
            Sticker("Lantern", R.drawable.sticker_oriental_lantern, R.string.sticker_lantern),
            Sticker("Red Envelope", R.drawable.sticker_oriental_red_envelope, R.string.sticker_red_envelope),
            Sticker("Koi", R.drawable.sticker_oriental_koi, R.string.sticker_koi),
            Sticker("Plum Blossom", R.drawable.sticker_oriental_plum_blossom, R.string.sticker_plum_blossom),
            Sticker("Lucky Cloud", R.drawable.sticker_oriental_lucky_cloud, R.string.sticker_lucky_cloud),
            Sticker("Fan", R.drawable.sticker_oriental_fan, R.string.sticker_fan),
            Sticker("Teacup", R.drawable.sticker_oriental_teacup, R.string.sticker_teacup),
            Sticker("Bamboo", R.drawable.sticker_oriental_bamboo, R.string.sticker_bamboo),
            Sticker("Chinese Knot", R.drawable.sticker_oriental_knot, R.string.sticker_knot),
            Sticker("Paper Crane", R.drawable.sticker_oriental_paper_crane, R.string.sticker_paper_crane),
            Sticker("Mooncake", R.drawable.sticker_oriental_mooncake, R.string.sticker_mooncake),
            Sticker("Dumpling", R.drawable.sticker_oriental_dumpling, R.string.sticker_dumpling),
        ),
    ),
    Seasons(
        R.string.stickers_seasons,
        listOf(
            Sticker("Blossom", R.drawable.sticker_season_blossom, R.string.sticker_blossom),
            Sticker("Kite", R.drawable.sticker_season_kite, R.string.sticker_kite),
            Sticker("Watermelon", R.drawable.sticker_season_watermelon, R.string.sticker_watermelon),
            Sticker("Ice Cream", R.drawable.sticker_season_ice_cream, R.string.sticker_ice_cream),
            Sticker("Pumpkin", R.drawable.sticker_season_pumpkin, R.string.sticker_pumpkin),
            Sticker("Acorn", R.drawable.sticker_season_acorn, R.string.sticker_acorn),
            Sticker("Fallen Leaf", R.drawable.sticker_season_fallen_leaf, R.string.sticker_fallen_leaf),
            Sticker("Umbrella", R.drawable.sticker_season_umbrella, R.string.sticker_umbrella),
            Sticker("Snowman", R.drawable.sticker_season_snowman, R.string.sticker_snowman),
            Sticker("Mitten", R.drawable.sticker_season_mitten, R.string.sticker_mitten),
            Sticker("Gift", R.drawable.sticker_season_gift, R.string.sticker_gift),
            Sticker("Party Hat", R.drawable.sticker_season_party_hat, R.string.sticker_party_hat),
        ),
    ),
    Hobbies(
        R.string.stickers_hobbies,
        listOf(
            Sticker("Palette", R.drawable.sticker_hobby_palette, R.string.sticker_palette),
            Sticker("Guitar", R.drawable.sticker_hobby_guitar, R.string.sticker_guitar),
            Sticker("Skateboard", R.drawable.sticker_hobby_skateboard, R.string.sticker_skateboard),
            Sticker("Watering Can", R.drawable.sticker_hobby_watering_can, R.string.sticker_watering_can),
            Sticker("Movie Night", R.drawable.sticker_hobby_movie, R.string.sticker_movie),
            Sticker("Game Controller", R.drawable.sticker_hobby_controller, R.string.sticker_controller),
            Sticker("Baking", R.drawable.sticker_hobby_baking, R.string.sticker_baking),
            Sticker("Chess", R.drawable.sticker_hobby_chess, R.string.sticker_chess),
            Sticker("Headphones", R.drawable.sticker_hobby_headphones, R.string.sticker_headphones),
            Sticker("Pottery", R.drawable.sticker_hobby_pottery, R.string.sticker_pottery),
            Sticker("Ticket Stub", R.drawable.sticker_hobby_ticket, R.string.sticker_ticket),
            Sticker("Dice", R.drawable.sticker_hobby_dice, R.string.sticker_dice),
        ),
    ),
    Words(
        R.string.stickers_words,
        listOf(
            Sticker("Today", R.drawable.sticker_word_today, R.string.sticker_word_today),
            Sticker("Thanks", R.drawable.sticker_word_thanks, R.string.sticker_word_thanks),
            Sticker("Yay", R.drawable.sticker_word_yay, R.string.sticker_word_yay),
            Sticker("Love", R.drawable.sticker_word_love, R.string.sticker_word_love),
            Sticker("Wow", R.drawable.sticker_word_wow, R.string.sticker_word_wow),
            Sticker("Oops", R.drawable.sticker_word_oops, R.string.sticker_word_oops),
            Sticker("Me Time", R.drawable.sticker_word_me_time, R.string.sticker_word_me_time),
            Sticker("Goals", R.drawable.sticker_word_goals, R.string.sticker_word_goals),
            Sticker("Remember", R.drawable.sticker_word_remember, R.string.sticker_word_remember),
            Sticker("Happy Birthday", R.drawable.sticker_word_happy_birthday, R.string.sticker_word_happy_birthday),
            Sticker("Good Day", R.drawable.sticker_word_good_day, R.string.sticker_word_good_day),
            Sticker("Rest", R.drawable.sticker_word_rest, R.string.sticker_word_rest),
        ),
    );

    /** The sticker the Stickers panel shows this sheet by: its first, unless one says it better. */
    val icon: Sticker
        get() {
            val art =
                when (this) {
                    Celestial -> R.drawable.sticker_celestial_planet
                    Botanical -> R.drawable.sticker_botanical_tulip
                    Washi -> R.drawable.sticker_washi_paper_clip
                    Travel -> R.drawable.sticker_travel_plane
                    Wellness -> R.drawable.sticker_wellness_lotus
                    Seasons -> R.drawable.sticker_season_pumpkin
                    else -> return stickers.first()
                }
            return stickers.first { it.art == art }
        }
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
