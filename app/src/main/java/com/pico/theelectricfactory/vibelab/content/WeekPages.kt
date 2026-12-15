package com.pico.theelectricfactory.vibelab.content

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pico.theelectricfactory.vibelab.R
import java.time.LocalDate

/** The Monday of [day]'s week — weeks run Monday to Sunday, as on the Month page. */
internal fun mondayOf(day: LocalDate): LocalDate = day.minusDays((day.dayOfWeek.value - 1).toLong())

/**
 * What one page panel shows while the Week tab is selected: the week's dates
 * as the left page's title, with arrows to the week before ([onPrevious]) and after ([onNext]), and
 * a card per day — Monday to Wednesday on the left page, Thursday to Sunday on the right. A day with
 * something on its pages (see [marks]) shows its colour, one of its stickers and the start of its
 * writing, as on the Month page. Tapping a card opens that day ([onDay]).
 *
 * Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun WeekPageContent(
    side: PageSide,
    monday: LocalDate,
    marks: Map<LocalDate, DayMark>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDay: (LocalDate) -> Unit,
) {
    val strings = LocalAppStrings.current
    val today = LocalDate.now()
    val dayRange = if (side == PageSide.Left) 0L..2L else 3L..6L
    val days =
        dayRange.map { offset ->
            val date = monday.plusDays(offset)
            val mark = marks[date]
            val excerpt = mark?.excerpt
            WeekDay(
                date = date,
                label = strings.date(R.string.date_week_card_pattern, date),
                tint = mark?.let { dayTint(it.seed) },
                sticker = mark?.sticker?.art,
                excerpt = excerpt?.text,
                excerptFont = excerpt?.handwriting?.fontFamily,
                excerptWeight = excerpt?.handwriting?.fontWeight,
                excerptInk = excerpt?.ink?.color,
                today = date == today,
            )
        }

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsPage(side) { WeekCards(days, outer = side == PageSide.Right, onDay = onDay) }
        if (side == PageSide.Left) {
            // Another week is not another day: a plain tap, not a page turning.
            PageHeading(
                text = weekTitle(monday, strings),
                onPrevious = onPrevious,
                onNext = onNext,
                sound = Sfx.Tap,
            )
        }
    }
}

/**
 * "26 October – 1 November", or "2 – 8 November" when the week stays in one month — in Chinese,
 * "10月26日 – 11月1日" and "11月2日 – 8日".
 */
private fun weekTitle(monday: LocalDate, strings: AppStrings): String {
    val sunday = monday.plusDays(6)
    return if (monday.month == sunday.month)
        strings.format(
            R.string.date_range,
            strings.date(R.string.date_week_first_same_month_pattern, monday),
            strings.date(R.string.date_week_last_same_month_pattern, sunday),
        )
    else
        strings.format(
            R.string.date_range,
            strings.date(R.string.date_day_month_pattern, monday),
            strings.date(R.string.date_day_month_pattern, sunday),
        )
}
