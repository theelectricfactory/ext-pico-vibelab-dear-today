package com.pico.theelectricfactory.vibelab.content

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.pico.theelectricfactory.vibelab.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * How much larger or smaller the book must be pinched for the tour to take it as done — less than
 * the room there is either way from anywhere in the zoom's range — and how long it must then rest
 * there.
 */
private const val TOUR_ZOOM_STEP = 0.08f
private const val TOUR_ZOOM_REST_MS = 500L

/**
 * What a tour callout points at. Each knows which way its arrow points: down onto something under
 * it, or left at something beside it.
 */
internal sealed class CalloutTarget(val arrow: CalloutArrow) {
    /**
     * A point on the [side] page: [across] of the way from its middle to its right edge (−1..1),
     * and [up] of the way from its middle to its top edge. Keep it on the top edge (up = 1), so the
     * callout stands above the book: anywhere lower it stands in front of the paper and takes the
     * taps meant for it.
     */
    class Page(val side: PageSide, val across: Float, val up: Float) : CalloutTarget(CalloutArrow.Down)

    /** The tool dock, left of the book: from above it. */
    data object ToolDock : CalloutTarget(CalloutArrow.Down)

    /** The tool panel, right of the book: from above it. */
    data object ToolPanel : CalloutTarget(CalloutArrow.Down)

    /** The prompt bar's "New prompt", at its right end: from beside it. */
    data object Prompt : CalloutTarget(CalloutArrow.Left)

    /** One of the index tabs on the book's right edge: from beside it. */
    class Tab(val tab: DiaryTab) : CalloutTarget(CalloutArrow.Left)
}

/**
 * The tour's steps, in order. A step with no [target] is a card, centred, which the user moves on
 * from with its [button]; the rest are callouts pointing at their [target] and waiting for what
 * they ask to be done ([awaitOutcome]). [tab] is the tab the step happens on — while another shows,
 * the step waits out of sight — or null for any.
 */
internal enum class TourStep(
    @StringRes val text: Int,
    @DrawableRes val glyph: Int,
    val target: CalloutTarget? = null,
    val tab: DiaryTab? = DiaryTab.Today,
    /** A card's title and button; a callout has neither. */
    @StringRes val title: Int = 0,
    @StringRes val button: Int = 0,
) {
    Welcome(
        title = R.string.tour_welcome_title,
        text = R.string.tour_welcome_text,
        glyph = R.drawable.ic_dt_sparkle,
        button = R.string.tour_welcome_button,
        tab = null,
    ),
    Write(R.string.tour_write, R.drawable.ic_dt_write, CalloutTarget.Page(PageSide.Right, 0f, 1f)),
    Style(R.string.tour_style, R.drawable.ic_dt_write, CalloutTarget.ToolPanel),
    Zoom(R.string.tour_zoom, R.drawable.ic_dt_move, CalloutTarget.Page(PageSide.Left, 0f, 1f)),
    PickPen(R.string.tour_pick_pen, R.drawable.ic_dt_draw, CalloutTarget.ToolDock),
    Draw(R.string.tour_draw, R.drawable.ic_dt_draw, CalloutTarget.Page(PageSide.Right, 0f, 1f)),
    OpenStickers(R.string.tour_open_stickers, R.drawable.ic_dt_stickers, CalloutTarget.ToolDock),
    Stick(R.string.tour_stick, R.drawable.ic_dt_stickers, CalloutTarget.ToolPanel),
    OpenPhotos(R.string.tour_open_photos, R.drawable.ic_dt_photo, CalloutTarget.ToolDock),
    AddPhoto(R.string.tour_add_photo, R.drawable.ic_dt_photo, CalloutTarget.ToolPanel),
    Month(R.string.tour_month, R.drawable.ic_dt_book_open, CalloutTarget.Tab(DiaryTab.Month), tab = null),
    // Where the prompt bar is on the Today page — it is not on the Month page.
    Day(R.string.tour_day, R.drawable.ic_dt_tap, CalloutTarget.Page(PageSide.Left, 1f, 1f), tab = DiaryTab.Month),
    Prompt(R.string.tour_prompt, R.drawable.ic_dt_refresh, CalloutTarget.Prompt),
    Settings(R.string.tour_settings, R.drawable.ic_dt_tap, CalloutTarget.Tab(DiaryTab.Settings), tab = null),
    Done(
        title = R.string.tour_done_title,
        text = R.string.tour_done_text,
        glyph = R.drawable.ic_dt_write,
        button = R.string.tour_done_button,
        tab = null,
    );

    val isCard: Boolean
        get() = target == null

    /** The step after this one; the last is its own. */
    val next: TourStep
        get() = entries.getOrElse(ordinal + 1) { this }

    /**
     * Where a tap on this step's panel takes the tour: a card's button, or a callout taken as done.
     * Steps that only make sense together go by together — tapping past the pen would leave the
     * drawing step waiting for a pen, and it would come straight back.
     */
    val afterTap: TourStep
        get() =
            when (this) {
                PickPen, Draw -> OpenStickers
                OpenStickers, Stick -> OpenPhotos
                OpenPhotos, AddPhoto -> Month
                Month, Day -> Prompt
                else -> next
            }
}

/**
 * The tour: which [step] it is on, and whether that step is [showing] — not in the pause after the
 * one before, while what was just done is seen. HomeVolume shows the step's panel and waits for it.
 */
@Stable
internal class Tour {
    var step by mutableStateOf<TourStep?>(null)
        private set

    var showing by mutableStateOf(false)
        private set

    val active: Boolean
        get() = step != null

    fun start() {
        step = TourStep.entries.first()
        showing = true
    }

    fun stop() {
        step = null
        showing = false
    }

    /** On to [next] — after a pause, if [pause], for what was just done to be seen. */
    suspend fun goTo(next: TourStep, pause: Boolean) {
        showing = false
        if (pause) delay(TOUR_STEP_PAUSE_MS)
        step = next
        showing = true
    }
}

/**
 * Waits for what this step asks to be done, and says where the tour goes then: on to the next step,
 * or back to the one before when what that one did is undone — the pen put down before drawing,
 * the Month page left without a day picked. Everything is read from state, and each step only counts
 * what is done while it waits: whatever was on the page before does not. A card never finishes
 * here — its button moves it on. [noPhotos] says the Photos panel's gallery has been read and has
 * nothing to pick.
 */
internal suspend fun TourStep.awaitOutcome(
    journal: JournalState,
    days: JournalDays,
    tab: () -> DiaryTab,
    zoom: () -> DiaryZoom?,
    noPhotos: () -> Boolean,
): TourStep =
    when (this) {
        TourStep.Welcome,
        TourStep.Done -> awaitCancellation()

        // Taken as written once typing has stopped a moment, so the next step does not jump in
        // under the words. The block stays selected, for the next step to restyle.
        TourStep.Write -> {
            val before = journal.textBlocks.associate { it.id to it.text }
            awaitSteady({ journal.textBlocks.toList() }, TOUR_TYPING_PAUSE_MS) { blocks ->
                blocks.any { it.text.isNotBlank() && before[it.id] != it.text }
            }
            next
        }

        // Selecting another block brings its own style up: only a change to the style while the
        // same block (or none) stays selected counts.
        TourStep.Style -> {
            fun style() = Triple(journal.handwriting, journal.ink, journal.textSize)
            var selected = journal.selectedBlockId
            var from = style()
            snapshotFlow { journal.selectedBlockId to style() }
                .first { (id, now) ->
                    if (id != selected) {
                        selected = id
                        from = now
                        false
                    } else {
                        now != from
                    }
                }
            next
        }

        // Done once the book has been pinched larger or smaller, and has come to rest there.
        TourStep.Zoom -> {
            val book = zoom()
            if (book != null) {
                val from = book.zoom
                awaitSteady({ book.zoom }, TOUR_ZOOM_REST_MS) { abs(it - from) >= TOUR_ZOOM_STEP }
            }
            next
        }

        TourStep.PickPen -> {
            snapshotFlow { journal.tool }.first { it == JournalTool.Draw }
            next
        }

        TourStep.Draw -> {
            val before = journal.strokes.size
            val (tool, _) =
                snapshotFlow { journal.tool to journal.strokes.size }
                    .first { (tool, count) -> tool != JournalTool.Draw || count > before }
            if (tool == JournalTool.Draw) next else TourStep.PickPen
        }

        TourStep.OpenStickers -> {
            snapshotFlow { journal.tool }.first { it == JournalTool.Stickers }
            next
        }

        TourStep.Stick -> {
            val before = journal.stickers.size
            val (tool, _) =
                snapshotFlow { journal.tool to journal.stickers.size }
                    .first { (tool, count) -> tool != JournalTool.Stickers || count > before }
            if (tool == JournalTool.Stickers) next else TourStep.OpenStickers
        }

        TourStep.OpenPhotos -> {
            snapshotFlow { journal.tool }.first { it == JournalTool.Photos }
            next
        }

        // A photo tapped in the gallery comes onto the page. The panel asks for leave to see the
        // photos first, if it has none; the step waits through that. With nothing to pick — the
        // gallery read and empty — there is nothing to ask for: the step goes by.
        TourStep.AddPhoto -> {
            val before = journal.photos.map { it.id }.toSet()
            val (tool, _) =
                snapshotFlow { Triple(journal.tool, journal.photos.map { it.id }, noPhotos()) }
                    .first { (tool, ids, none) -> tool != JournalTool.Photos || ids.any { it !in before } || none }
            if (tool == JournalTool.Photos) next else TourStep.OpenPhotos
        }

        TourStep.Month -> {
            snapshotFlow { tab() }.first { it == DiaryTab.Month }
            next
        }

        // A day tapped opens on the Today tab; back on it with the same day — the Today tab tapped
        // — asks for the Month page again.
        TourStep.Day -> {
            val from = days.day
            snapshotFlow { tab() }.first { it != DiaryTab.Month }
            if (tab() == DiaryTab.Today && days.day != from) next else TourStep.Month
        }

        // Another day has its own prompt: stepping to one is not asking for a new prompt.
        TourStep.Prompt -> {
            var day = days.day
            var from = days.prompt
            snapshotFlow { days.day to days.prompt }
                .first { (now, prompt) ->
                    if (now != day) {
                        day = now
                        from = prompt
                        false
                    } else {
                        prompt != from
                    }
                }
            next
        }

        TourStep.Settings -> {
            snapshotFlow { tab() }.first { it == DiaryTab.Settings }
            next
        }
    }

/** Waits until [done] holds for what [read] reads, and has gone [millis] without it changing. */
private suspend fun <T> awaitSteady(read: () -> T, millis: Long, done: (T) -> Boolean) {
    val steady = CompletableDeferred<Unit>()
    coroutineScope {
        val watch = launch {
            snapshotFlow(read).collectLatest {
                if (done(it)) {
                    delay(millis)
                    steady.complete(Unit)
                }
            }
        }
        steady.await()
        watch.cancel()
    }
}
