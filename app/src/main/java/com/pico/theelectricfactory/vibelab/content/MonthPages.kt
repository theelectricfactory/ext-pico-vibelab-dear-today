package com.pico.theelectricfactory.vibelab.content

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.pico.theelectricfactory.vibelab.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** The weekdays on each page of the spread, Monday first: four on the left, three on the right. */
private val LEFT_DAYS =
    listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY)
private val RIGHT_DAYS = listOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

/**
 * What one page panel shows while the Month tab is selected: the month's
 * title with arrows to the month before ([onPrevious]) and after ([onNext]) on the left page, and
 * the month's days across both, Monday to Thursday on the left and Friday to Sunday on the right. A day with
 * something on its pages (see [marks]) is washed in a colour and shows one of its stickers, both
 * picked at random but kept per day. Tapping a day opens it ([onDay]).
 *
 * Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun MonthPageContent(
    side: PageSide,
    month: YearMonth,
    marks: Map<LocalDate, DayMark>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDay: (LocalDate) -> Unit,
) {
    val strings = LocalAppStrings.current
    val today = LocalDate.now()
    val columns = if (side == PageSide.Left) LEFT_DAYS else RIGHT_DAYS
    val first = month.atDay(1)
    val firstMonday = first.minusDays((first.dayOfWeek.value - 1).toLong())
    val weeks =
        generateSequence(firstMonday) { it.plusWeeks(1) }
            .takeWhile { !it.isAfter(month.atEndOfMonth()) }
            .map { monday ->
                columns.map { weekday ->
                    val date = monday.plusDays((weekday.value - 1).toLong())
                    if (YearMonth.from(date) != month) null
                    else {
                        val mark = marks[date]
                        CalendarDay(
                            date = date,
                            label = strings.date(R.string.date_heading_pattern, date),
                            tint = mark?.let { dayTint(it.seed) },
                            sticker = mark?.sticker?.art,
                            today = date == today,
                            later = date.isAfter(today),
                        )
                    }
                }
            }
            .toList()

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsPage(side) {
            // Every column is as wide on both pages; the right page's three sit a little past centre.
            val lead = if (side == PageSide.Left) 0f else CALENDAR_RIGHT_PAGE_LEAD
            CalendarWeekdays(columns.map(strings::shortWeekday), lead)
            CalendarGrid(weeks, lead = lead, onDay = onDay)
        }
        if (side == PageSide.Left) {
            // Another month is not another day: a plain tap, not a page turning.
            PageHeading(
                text = strings.date(R.string.date_month_pattern, month.atDay(1)),
                onPrevious = onPrevious,
                onNext = onNext,
                sound = Sfx.Tap,
            )
        }
    }
}
