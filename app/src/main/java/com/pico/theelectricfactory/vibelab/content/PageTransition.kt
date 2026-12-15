package com.pico.theelectricfactory.vibelab.content

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import android.graphics.Bitmap
import android.graphics.Picture
import android.graphics.RenderNode
import android.util.Log
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as DrawCanvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What a page is showing: its tab, and the day, week or month that tab is on. A change turns the
 * page (see [PageTransition]). Only the tab's own field is set — the Today page does not turn when
 * the Week tab's week changes.
 *
 * The Today page also has the day's [sheet], and its [visit] (see [JournalDays.visit]), which tells
 * two sheets apart when a blank one going leaves the next at the same number.
 */
internal data class PageKey(
    val tab: DiaryTab,
    val day: LocalDate? = null,
    val week: LocalDate? = null,
    val month: YearMonth? = null,
    val sheet: Int = 0,
    val visit: Int = 0,
)

/**
 * A page as it was when the book turned away from it, kept to show it going: the Today page's
 * [pages], [prompt] and how many sheets its day had ([sheetCount]), or the Week and Month pages'
 * [marks]. The Settings page needs nothing kept.
 */
internal class PageFrame(
    val key: PageKey,
    val pages: PagesSnapshot? = null,
    val prompt: String? = null,
    val marks: Map<LocalDate, DayMark> = emptyMap(),
    val sheetCount: Int = 1,
)

/**
 * One page panel, turning: whenever [key] changes, the page it showed soaks away into the paper
 * while the new one is written in through the same blotches, in the same order — the new ink coming
 * back where the old went first, each blotch wet as it comes in. A bump of [entrance] writes the
 * page in afresh without anything going (the book opening).
 *
 * **One layer each way, and only as big as the panel's stretch of the page** ([window]). The reveal
 * is a layer drawn off-screen and run through its shader every frame of the turn, and every panel
 * lays out the whole page (see JournalPages.kt) — so a reveal round the whole page, or round each
 * thing on it, would work the shader over the page several times a panel, most of it never seen,
 * and slow the turn down. So the page going and the page coming are each one
 * layer, as big as what this panel shows, and [inkReveal] is told where on the page it is.
 *
 * **The page going is a picture of it.** The page coming is drawn into a node of its own as well
 * as on screen ([PageRecord]); the moment the key changes — the state already showing the next
 * page, but nothing yet drawn from it — that node still holds the page as last drawn, and a picture
 * is taken of it. Composing the page going again, from what [freeze] kept, would cost a second
 * page's worth of composing and drawing in the turn's first frames; that is only how it is drawn when
 * there is no picture to be had ([frozen]). Either way it takes no input.
 *
 * The right page follows the left by [lagMillis]. Turns while one is under way cut it short.
 */
@Composable
internal fun PageTransition(
    key: PageKey,
    entrance: Int,
    lagMillis: Int,
    window: ClosedFloatingPointRange<Float>,
    freeze: (PageKey) -> PageFrame,
    frozen: @Composable (frame: PageFrame) -> Unit,
    live: @Composable () -> Unit,
) {
    // What the page last showed, and the last entrance it played — plain fields, compared and
    // updated as the page composes, so the very first frame of a turn already draws it.
    val shown = remember { Shown(key, entrance) }
    val record = remember { PageRecord() }
    val slot = remember(window) { PageWindow(window) }
    var leaving by remember { mutableStateOf<Leaving?>(null) }
    var turn by remember { mutableIntStateOf(0) }
    val written = remember { mutableFloatStateOf(1f) }
    val soaked = remember { mutableFloatStateOf(0f) }

    if (key != shown.key) {
        leaving = Leaving(freeze(shown.key), record.picture())
        written.floatValue = 0f
        soaked.floatValue = 0f
        turn++
        shown.key = key
    }
    if (entrance != shown.entrance) {
        shown.entrance = entrance
        leaving = null
        written.floatValue = 0f
        turn++
    }

    val going = leaving != null
    val writeDelay = (if (going) PAGE_WRITE_DELAY_MILLIS else 0) + lagMillis
    LaunchedEffect(turn) {
        if (turn == 0) return@LaunchedEffect
        if (leaving != null) {
            launch {
                animate(0f, 1f, animationSpec = tween(PAGE_SOAK_MILLIS, easing = PAGE_SOAK_EASING)) { v, _ ->
                    soaked.floatValue = v
                }
                leaving = null
            }
        }
        delay(writeDelay.toLong())
        animate(0f, 1f, animationSpec = tween(PAGE_WRITE_MILLIS, easing = PAGE_WRITE_EASING)) { v, _ ->
            written.floatValue = v
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        leaving?.let { (frame, picture) ->
            key(frame.key, turn) {
                Box(
                    modifier =
                        slot.stretch
                            .inkReveal(
                                progress = { soaked.floatValue },
                                soak = true,
                                seed = turn * 3.7f,
                                origin = slot::origin,
                                page = slot::pageSize,
                            )
                            .takeNoInput()
                ) {
                    if (picture != null) {
                        Canvas(modifier = Modifier.fillMaxSize()) { drawImage(picture) }
                    } else {
                        Box(modifier = slot.whole) { frozen(frame) }
                    }
                }
            }
        }
        // Composed afresh each turn.
        key(turn) {
            Box(
                modifier =
                    slot.stretch
                        .inkReveal(
                            progress = { written.floatValue },
                            // The soak's own seed: written in through the blotches it went by.
                            seed = turn * 3.7f,
                            origin = slot::origin,
                            page = slot::pageSize,
                        )
                        .then(record.modifier)
            ) {
                Box(modifier = slot.whole) { live() }
            }
        }
    }
}

private class Shown(var key: PageKey, var entrance: Int)

/** The page going: what [PageTransition]'s `freeze` kept of it, and the picture taken of it, if any. */
private data class Leaving(val frame: PageFrame, val picture: ImageBitmap?)

/**
 * Lays a page out in a box only as big as the stretch of it a panel shows — [window], as fractions
 * of the page's width: [stretch] goes on the box, which takes that stretch's place on the page, and
 * [whole] on what the box holds, laid out as big as the whole page and put back where it belongs, so
 * everything on it keeps its place. What lies outside the stretch is still there, and still takes
 * input; only a layer on the box ([inkReveal]) is held to it.
 */
private class PageWindow(private val window: ClosedFloatingPointRange<Float>) {
    private var left = 0
    private var width = 0
    private var height = 0

    /** Where the box's top-left corner is on the page, in pixels. */
    fun origin(): Offset = Offset(left.toFloat(), 0f)

    /** How big the whole page is, in pixels. */
    fun pageSize(): Size = Size(width.toFloat(), height.toFloat())

    val stretch: Modifier =
        Modifier.layout { measurable, constraints ->
            width = constraints.maxWidth
            height = constraints.maxHeight
            // A few pixels past the stretch each side, so its edge never shows at the panel's.
            left = (window.start * width).toInt().minus(PAGE_WINDOW_SLACK_PX).coerceIn(0, width)
            val right = (window.endInclusive * width).toInt().plus(PAGE_WINDOW_SLACK_PX).coerceIn(left, width)
            val box = measurable.measure(Constraints.fixed(right - left, height))
            layout(width, height) { box.place(left, 0) }
        }

    val whole: Modifier =
        Modifier.layout { measurable, constraints ->
            val whole = measurable.measure(Constraints.fixed(width, height))
            layout(constraints.maxWidth, constraints.maxHeight) { whole.place(-left, 0) }
        }
}

/** How far past its stretch of the page a panel's reveal layer reaches, each side. */
private const val PAGE_WINDOW_SLACK_PX = 2

/**
 * What a panel's page last drew, recorded into a [RenderNode] of its own as it is drawn on screen —
 * the pieces of the page are nodes of their own, which it draws by reference, so it is always the
 * page as it is. [picture] takes a picture of it there and then, on the calling thread.
 */
private class PageRecord {
    private val node = RenderNode("PageRecord")

    val modifier: Modifier =
        Modifier.drawWithContent {
            val width = size.width.toInt()
            val height = size.height.toInt()
            if (width <= 0 || height <= 0) return@drawWithContent drawContent()
            node.setPosition(0, 0, width, height)
            val canvas = node.beginRecording(width, height)
            try {
                draw(this, layoutDirection, DrawCanvas(canvas), size) { this@drawWithContent.drawContent() }
            } finally {
                node.endRecording()
            }
            drawIntoCanvas { it.nativeCanvas.drawRenderNode(node) }
        }

    /** A picture of the page as last drawn, or null if it has not been drawn or cannot be taken. */
    fun picture(): ImageBitmap? {
        val width = node.width
        val height = node.height
        if (width <= 0 || height <= 0 || !node.hasDisplayList()) return null
        val source =
            object : Picture() {
                override fun getWidth() = width

                override fun getHeight() = height

                override fun requiresHardwareAcceleration() = true

                override fun draw(canvas: android.graphics.Canvas) = canvas.drawRenderNode(node)
            }
        // Without the days' looked-at lines: see withoutInkHover.
        return runCatching { withoutInkHover { Bitmap.createBitmap(source) }.asImageBitmap() }
            .onFailure { Log.w(TAG, "Could not take a picture of the page going", it) }
            .getOrNull()
    }
}

private const val TAG = "PageTransition"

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
