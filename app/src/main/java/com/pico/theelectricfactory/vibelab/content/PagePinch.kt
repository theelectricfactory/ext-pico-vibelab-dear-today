package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Tells a two-handed pinch on the open book from writing and drawing on it.
 *
 * With gaze-pinch both hands' pinches go to what the user looks at — on the open book, a page panel
 * — so a pinch meant to zoom arrives there as two ordinary pointers, and the page would take each as
 * a stroke or a tap. Both page panels report their pointers here ([pagePinch]), and so does the
 * SpatialView for pinches on the book's 3D grip ([report]). From the moment two are down at once,
 * anywhere on the book, [active] holds until every one of them is up: the pages swallow the
 * pointers, so nothing is written or drawn, and the spread between the two on the pages drives the
 * book's zoom ([onAim], then [onSettle]) — the same zoom as a pinch on the grip.
 *
 * A pointer is keyed by where it came from, as each page panel numbers its pointers on its own.
 * Must run on the main thread.
 */
@Stable
internal class PagePinch(
    /** The book's zoom as it stands now. */
    private val zoom: () -> Float,
    /** Where the pinch would take the book's zoom. */
    private val onAim: (zoom: Float) -> Unit,
    /** The pinch is over. */
    private val onSettle: () -> Unit,
) {
    /** Every pointer down on the book, by key: its spread position, or null off the pages. */
    private val pointers = mutableMapOf<Any, Offset?>()

    /** The two pointers on the pages measured from, and their spread and the zoom when it began. */
    private var pair: List<Any> = emptyList()
    private var startSpread = 0f
    private var startZoom = 1f

    /** Two pointers have been down together, and not all of them are up yet. */
    var active = false
        private set

    fun press(key: Any, at: Offset?) {
        pointers[key] = at
        if (!active && pointers.size >= 2) {
            active = true
            pair = emptyList()
        }
    }

    fun move(key: Any, at: Offset) {
        if (key in pointers) pointers[key] = at
    }

    fun release(key: Any) {
        pointers.remove(key)
        if (active && pointers.isEmpty()) {
            active = false
            onSettle()
        }
    }

    /**
     * After a batch of moves: aims the zoom at the start's zoom times how far the two pointers on
     * the pages have spread since the start — measured from the start, not step to step, so no error
     * builds up. The pages scale with the book, which shrinks the same spread in their pixels as it
     * grows; the spread is put back in the book's own measure by the zoom, or the book would chase
     * its own growth, back and forth.
     */
    fun step() {
        if (!active) return
        val onPages = pointers.entries.filter { it.value != null }.take(2)
        if (onPages.size < 2) {
            pair = emptyList()
            return
        }
        val keys = onPages.map { it.key }
        val spread = (onPages[0].value!! - onPages[1].value!!).getDistance() * zoom()
        if (keys != pair || startSpread <= 0f) {
            pair = keys
            startSpread = spread
            startZoom = zoom()
            return
        }
        onAim(startZoom * spread / startSpread)
    }

    /** Pointers down somewhere other than the pages — the book's grip — counted, not measured. */
    fun report(key: Any, down: Boolean) {
        if (down) press(key, null) else release(key)
    }

    /**
     * Forgets [source]'s pointers that are no longer down there — [down] are its keys that are — so
     * one whose release never arrived cannot leave the pages blocked.
     */
    fun retain(source: Any, down: Set<Any>) {
        pointers.keys.filter { it is Pair<*, *> && it.first == source && it !in down }.forEach(::release)
    }

    /** Lets go of every pointer: the pages are about to change, or to go. */
    fun clear() {
        pointers.clear()
        active = false
    }

}

/**
 * Reports this page panel's pointers to [pinch], in spread coordinates — the right page continues
 * the left one's — and while a pinch is [PagePinch.active] swallows them before anything on the page
 * sees them. Goes outermost on the page, so it sees each event first — inside the panel's window on
 * the page (see `pageWindow`), so positions are the whole page's. A page is several panels: each
 * numbers its pointers on its own, so they are keyed by [source], the panel.
 */
internal fun Modifier.pagePinch(pinch: PagePinch, side: PageSide, source: Any = side): Modifier =
    pointerInput(pinch, side, source) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val offsetX = if (side == PageSide.Right) size.width.toFloat() else 0f
                fun keyOf(id: Any) = source to id
                event.changes.forEach { change ->
                    val at = change.position + Offset(offsetX, 0f)
                    when {
                        change.changedToDownIgnoreConsumed() -> pinch.press(keyOf(change.id), at)
                        !change.changedToUpIgnoreConsumed() -> pinch.move(keyOf(change.id), at)
                    }
                }
                pinch.step()
                // Swallowed through the release that ends it, so the page sees none of it.
                val swallow = pinch.active
                event.changes.forEach { change ->
                    if (change.changedToUpIgnoreConsumed()) pinch.release(keyOf(change.id))
                }
                pinch.retain(source, event.changes.filter { it.pressed }.map { keyOf(it.id) }.toSet())
                if (swallow) event.changes.forEach { it.consume() }
            }
        }
    }

/**
 * Reports the SpatialView's pointers — pinches on the book's grip and tabs — to [pinch], so one hand
 * on the grip and one on a page still count as two. Only counts them: it never swallows them.
 */
internal fun Modifier.gripPinch(pinch: PagePinch): Modifier =
    pointerInput(pinch) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                fun keyOf(id: Any) = GRIP to id
                event.changes.forEach { change ->
                    when {
                        change.changedToDownIgnoreConsumed() -> pinch.report(keyOf(change.id), true)
                        change.changedToUpIgnoreConsumed() -> pinch.report(keyOf(change.id), false)
                    }
                }
                pinch.retain(GRIP, event.changes.filter { it.pressed }.map { keyOf(it.id) }.toSet())
            }
        }
    }

/** The source key of pointers on the SpatialView rather than a page. */
private const val GRIP = "grip"
