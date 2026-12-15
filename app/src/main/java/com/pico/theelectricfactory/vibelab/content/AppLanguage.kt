package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.BitmapFactory
import android.os.LocaleList
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.runtime.staticCompositionLocalOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * The languages the app's words come in. English is the fallback: what a device set to anything but
 * Chinese starts in, and what a string missing from `values-zh/strings.xml` falls back to.
 * [nativeName] is how the Settings page names it — in its own language, whichever one is showing,
 * so it can always be found again.
 */
internal enum class AppLanguage(val locale: Locale, val nativeName: String) {
    English(Locale.ENGLISH, "English"),
    Chinese(Locale.SIMPLIFIED_CHINESE, "中文");

    companion object {
        /** What the device is set to: Chinese for any Chinese, English for everything else. */
        fun ofDevice(): AppLanguage =
            if (Resources.getSystem().configuration.locales[0].language == Locale.CHINESE.language) Chinese
            else English
    }
}

/**
 * The app's words in one [language]: its string resources looked up in that language — whatever
 * the device is set to — and its dates written in it. Every word on a panel or a page comes through
 * here ([LocalAppStrings]), so picking another language on the Settings page rewrites them all
 * at once, without the activity being recreated.
 */
@Immutable
internal class AppStrings(context: Context, val language: AppLanguage) {
    private val resources: Resources =
        context
            .createConfigurationContext(
                Configuration(context.resources.configuration).apply { setLocales(LocaleList(language.locale)) }
            )
            .resources

    val locale: Locale
        get() = language.locale

    operator fun get(@StringRes id: Int): String = resources.getString(id)

    fun format(@StringRes id: Int, vararg args: Any): String = resources.getString(id, *args)

    /** [date] written with the pattern kept as string [pattern] — each language orders it its own way. */
    fun date(@StringRes pattern: Int, date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern(get(pattern), locale))

    /** A weekday's short name, as the calendar heads its columns: "Mon", "周一". */
    fun shortWeekday(day: java.time.DayOfWeek): String = day.getDisplayName(TextStyle.SHORT, locale)

    private val images = LruCache<Long, ImageBitmap>(IMAGE_CACHE_SIZE)

    /**
     * Raster drawable [id] as this language has it — a Words sticker is drawn in each language
     * (`drawable-nodpi`, `drawable-zh-nodpi`) — decoded at 1/[sample] of its size, and kept, so a
     * sheet shown again or a sticker on every page is decoded once.
     */
    fun image(@DrawableRes id: Int, sample: Int = 1): ImageBitmap {
        val key = (id.toLong() shl 8) or sample.toLong()
        return images.get(key)
            ?: BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inSampleSize = sample })
                .asImageBitmap()
                .also { images.put(key, it) }
    }
}

/** How many decoded images each language keeps: a sheet's tiles, and the stickers on the pages. */
private const val IMAGE_CACHE_SIZE = 64

/**
 * The app's words, in the language picked. Provided by `HomeVolume` round the `SpatialView` — and
 * again inside each page panel, which composes apart from it. No default: a composition that misses
 * it fails at once rather than quietly showing one language.
 */
internal val LocalAppStrings =
    staticCompositionLocalOf<AppStrings> { error("LocalAppStrings is not provided here — see HomeVolume") }

/** String [id] in the language picked. */
@Composable internal fun uiString(@StringRes id: Int): String = LocalAppStrings.current[id]

/** Raster drawable [id] in the language picked, at 1/[sample] of its size — see [AppStrings.image]. */
@Composable
internal fun uiImage(@DrawableRes id: Int, sample: Int = 1): Painter {
    val strings = LocalAppStrings.current
    return remember(strings, id, sample) { BitmapPainter(strings.image(id, sample)) }
}

/** String [id] in the language picked, its placeholders filled with [args]. */
@Composable
internal fun uiString(@StringRes id: Int, vararg args: Any): String = LocalAppStrings.current.format(id, *args)
