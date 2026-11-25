package com.pico.theelectricfactory.vibelab.content

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What a page is showing: its tab, and the day, week or month that tab is on. A change turns the
 * page (see [PageTransition]). Only the tab's own field is set — the Today page does not turn when
 * the Week tab's week changes.
 */
internal data class PageKey(
    val tab: DiaryTab,
    val day: LocalDate? = null,
    val week: LocalDate? = null,
    val month: YearMonth? = null,
)

/**
 * A page as it was when the book turned away from it, kept to show it going: the Today page's
 * [pages] and [prompt], or the Week and Month pages' [marks]. The Settings page needs nothing kept.
 */
internal class PageFrame(
    val key: PageKey,
    val pages: PagesSnapshot? = null,
    val prompt: String? = null,
    val marks: Map<LocalDate, DayMark> = emptyMap(),
)

/**
 * One page panel, turning: whenever [key] changes, the page it showed soaks away into the paper
 * while the new one is written in, a front of wet ink sweeping across it — forwards in time from
 * left to right, back from right to left, to another tab from the top down. A bump of [entrance]
 * writes the page in afresh without anything going (the book opening).
 *
 * The page going is drawn by [frozen], from what [freeze] kept of it the moment the key changed —
 * by then the live state shows the new page — and takes no input. The page coming is [live], given
 * the modifier that writes it in: the page puts it on everything on it — the writing, the
 * stickers, what the book prints.
 *
 * The right page follows the left by [lagMillis]. Turns while one is under way cut it short.
 */
@Composable
internal fun PageTransition(
    key: PageKey,
    entrance: Int,
    lagMillis: Int,
    freeze: (PageKey) -> PageFrame,
    frozen: @Composable (frame: PageFrame, going: Modifier) -> Unit,
    live: @Composable (written: Modifier) -> Unit,
) {
    // What the page last showed, and the last entrance it played — plain fields, compared and
    // updated as the page composes, so the very first frame of a turn already draws it.
    val shown = remember { Shown(key, entrance) }
    var leaving by remember { mutableStateOf<PageFrame?>(null) }
    var turn by remember { mutableIntStateOf(0) }
    var direction by remember { mutableStateOf(DOWN) }
    val written = remember { mutableFloatStateOf(1f) }
    val soaked = remember { mutableFloatStateOf(0f) }

    if (key != shown.key) {
        leaving = freeze(shown.key)
        direction = sweep(shown.key, key)
        written.floatValue = 0f
        soaked.floatValue = 0f
        turn++
        shown.key = key
    }
    if (entrance != shown.entrance) {
        shown.entrance = entrance
        leaving = null
        direction = DOWN
        written.floatValue = 0f
        turn++
    }

    val going = leaving != null
    val writeDelay = (if (going) PAGE_WRITE_DELAY_MILLIS else 0) + lagMillis
    LaunchedEffect(turn) {
        if (turn == 0) return@LaunchedEffect
        if (leaving != null) {
            launch {
                animate(0f, 1f, animationSpec = tween(PAGE_SOAK_MILLIS, easing = LinearEasing)) { v, _ ->
                    soaked.floatValue = v
                }
                leaving = null
            }
        }
        delay(writeDelay.toLong())
        animate(0f, 1f, animationSpec = tween(PAGE_WRITE_MILLIS, easing = FastOutSlowInEasing)) { v, _ ->
            written.floatValue = v
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        leaving?.let { frame ->
            key(frame.key, turn) {
                Box(modifier = Modifier.fillMaxSize().takeNoInput()) {
                    frozen(
                        frame,
                        Modifier.inkReveal(
                            progress = { soaked.floatValue },
                            direction = direction,
                            soak = true,
                            seed = turn * 3.7f,
                        ),
                    )
                }
            }
        }
        // Composed afresh each turn.
        key(turn) {
            live(
                Modifier.inkReveal(
                    progress = { written.floatValue },
                    direction = direction,
                    seed = turn * 3.7f + 11f,
                )
            )
        }
    }
}

private class Shown(var key: PageKey, var entrance: Int)

private val DOWN = Offset(0f, 1f)

/**
 * The way the writing sweeps in, turning from [from] to [to]: to a later day, week or month, left
 * to right as a page is read; to an earlier one, right to left; to another tab, top to bottom.
 */
private fun sweep(from: PageKey, to: PageKey): Offset {
    if (from.tab != to.tab) return DOWN
    val later =
        when {
            from.day != null && to.day != null -> to.day.isAfter(from.day)
            from.week != null && to.week != null -> to.week.isAfter(from.week)
            from.month != null && to.month != null -> to.month.isAfter(from.month)
            else -> return DOWN
        }
    return if (later) Offset(1f, 0f) else Offset(-1f, 0f)
}

/**
 * Keeps every pointer from reaching what this wraps — the page going, which is still drawn but no
 * longer there to be used. Taken in the first pass, before anything under it sees it.
 */
internal fun Modifier.takeNoInput(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}
