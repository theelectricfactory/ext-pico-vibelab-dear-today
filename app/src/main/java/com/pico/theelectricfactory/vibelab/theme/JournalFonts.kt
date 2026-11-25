package com.pico.theelectricfactory.vibelab.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.pico.theelectricfactory.vibelab.R

/*
 * The four handwriting faces, all from Google Fonts (OFL / Apache):
 * Cursive = Dancing Script, Print = Caveat, Typewriter = Special Elite, Marker = Kalam Bold.
 * Dancing Script and Caveat are variable fonts, pinned here to the weight the design uses.
 *
 * And two that write Chinese as well as Latin, both OFL, trimmed to everyday Chinese (GB2312 and
 * every character the app's Chinese strings use): Kai = LXGW WenKai (shipped renamed "WenKai DT", as its
 * license asks of a subset), the neat one, which also prints the pages in Chinese; Brush = Long
 * Cang, a quick pen hand. Their Latin is basic: few accents in Long Cang.
 */

@OptIn(ExperimentalTextApi::class)
internal val CursiveFontFamily =
    FontFamily(
        Font(
            resId = R.font.dancing_script,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        )
    )

@OptIn(ExperimentalTextApi::class)
internal val PrintFontFamily =
    FontFamily(
        Font(
            resId = R.font.caveat,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        )
    )

internal val TypewriterFontFamily = FontFamily(Font(R.font.special_elite))

internal val MarkerFontFamily = FontFamily(Font(R.font.kalam_bold, FontWeight.Bold))

internal val KaiFontFamily = FontFamily(Font(R.font.wenkai))

internal val BrushFontFamily = FontFamily(Font(R.font.long_cang))
