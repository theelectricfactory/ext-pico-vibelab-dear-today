package com.pico.theelectricfactory.vibelab.content

import android.content.ContentValues
import android.content.Context
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import com.pico.theelectricfactory.vibelab.R
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "DiaryExport"

/** Where the PDF is saved, under the device's Downloads. */
private val EXPORT_FOLDER = "${Environment.DIRECTORY_DOWNLOADS}/Dear Today"

/** Where "Save as PDF" on the Settings page is: what its button says. */
internal enum class ExportState(@StringRes val label: Int) {
    Ready(R.string.export_ready),
    Saving(R.string.export_saving),
    Saved(R.string.export_saved),
    Empty(R.string.export_empty),
    Failed(R.string.export_failed),
}

/**
 * Saves the diary — [days], every day with something on it — as a PDF in Downloads/Dear Today: a
 * title page, then one spread per day, as the book prints it — on its [paper], the date and prompt
 * in its [ink], the photos, the writing, the drawing and the stickers where they lie. None of the paper
 * effects: what ink soaks into paper on the book is flat ink here. Its dates and prompts are in
 * the language of [strings], as the book shows them.
 *
 * Every position is a page fraction, so the pages are drawn again at the PDF's size; [pageWidthDp],
 * how many dp wide a page panel is, keeps the writing as big against the page as it is on the book.
 * Through Compose's own drawing, so strokes are drawn by the same code the pages draw them with.
 */
internal suspend fun saveDiaryPdf(
    context: Context,
    days: List<WrittenDay>,
    paper: PaperColour,
    ink: BookInk,
    pageWidthDp: Float,
    strings: AppStrings,
): ExportState =
    withContext(Dispatchers.IO) {
        if (days.isEmpty()) return@withContext ExportState.Empty
        val pdf = PdfDocument()
        try {
            val print = DiaryPrint(context, paper, ink, pageWidthDp, strings)
            print.page(pdf) { with(print) { titlePage(days.first().day, days.last().day) } }
            days.forEach { day -> print.page(pdf) { with(print) { spread(day) } } }
            writeToDownloads(context, pdf, "Dear Today ${LocalDate.now()}.pdf")
            ExportState.Saved
        } catch (e: Exception) {
            Log.w(TAG, "Could not save the diary", e)
            ExportState.Failed
        } finally {
            pdf.close()
        }
    }

/** Adds [pdf] to Downloads as [name] — hidden from other apps until it is written whole. */
private fun writeToDownloads(context: Context, pdf: PdfDocument, name: String) {
    val resolver = context.contentResolver
    val values =
        ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, EXPORT_FOLDER)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
    val uri =
        resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Downloads would not take $name")
    try {
        resolver.openOutputStream(uri)?.use { pdf.writeTo(it) } ?: error("Could not open $uri")
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}

/** Draws the diary's pages — on the [paper], the book's own words in [ink] — one PDF page at a time. */
private class DiaryPrint(
    private val context: Context,
    private val paper: PaperColour,
    private val ink: BookInk,
    pageWidthDp: Float,
    private val strings: AppStrings,
) {
    private val resources = context.resources
    private val density = Density(density = PDF_PAGE_WIDTH_PT / pageWidthDp, fontScale = 1f)
    private val text = TextMeasurer(createFontFamilyResolver(context), density, LayoutDirection.Ltr)
    private val pageHeight = (PDF_PAGE_WIDTH_PT * PAGE_HEIGHT_METERS / PAGE_WIDTH_METERS).roundToInt()
    private val stickerArt = mutableMapOf<Int, ImageBitmap>()
    // Only the photos of the day being drawn are kept: a diary can hold many.
    private val photos = mutableMapOf<String, ImageBitmap?>()
    private var pages = 0

    /** Adds a spread-sized page to [pdf], drawn by [draw]. */
    fun page(pdf: PdfDocument, draw: DrawScope.() -> Unit) {
        val info = PdfDocument.PageInfo.Builder(PDF_PAGE_WIDTH_PT * 2, pageHeight, ++pages).create()
        val page = pdf.startPage(info)
        val size = Size(info.pageWidth.toFloat(), info.pageHeight.toFloat())
        CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(page.canvas), size, draw)
        pdf.finishPage(page)
    }

    /** The first spread: blank paper, then the title and the days the diary runs over. */
    fun DrawScope.titlePage(first: LocalDate, last: LocalDate) {
        onPage(PageSide.Left) { paperPage() }
        onPage(PageSide.Right) {
            paperPage()
            fun date(day: LocalDate) = strings.date(R.string.date_full_pattern, day)
            val span = if (first == last) date(first) else strings.format(R.string.date_range, date(first), date(last))
            centredOnRule("Dear Today", PDF_TITLE_SIZE, PDF_TITLE_LINE)
            centredOnRule(span, PAGE_DATE_SIZE, PDF_DATES_LINE)
        }
        spine()
    }

    /**
     * One day's spread, as the Today tab shows it. Everything on it is drawn once, from the left
     * page, its positions running on across the spine (x 1..2 is the right page) — so what crosses
     * the spine carries on across it.
     *
     * **Nothing is clipped.** Skia turns a clip it cannot keep as a rectangle into a region when it
     * writes the PDF, and doing that for a page's clip once spun `PdfDocument.writeTo` forever
     * (`SkRegion::setPath`) — "Saving…" that never ended.
     */
    fun DrawScope.spread(day: WrittenDay) {
        PageSide.entries.forEach { side -> onPage(side) { paperPage() } }
        photos.keys.retainAll(day.pages.photos.map { it.file }.toSet())
        onPage(PageSide.Left) {
            heading(day)
            // Photos first, stuck to the paper: the ink and the writing go over them, as on the page.
            day.pages.photos.forEach { photo(it) }
            strokes(day.pages.strokes)
            day.pages.textBlocks.forEach { block(it) }
            // Stickers last, so they sit on top of the ink and the writing.
            day.pages.stickers.forEach { sticker(it) }
        }
        spine()
    }

    /**
     * The day's [strokes], in the order they were drawn, a run of one medium at a time as the book
     * lays them (see [inMediumRuns]). A run in a medium the paper shows through is drawn solid on a
     * layer of its own and the layer put down at its opacity, so where its strokes overlap they are
     * no darker — as on the page. A medium whose strokes overlap puts each down at its opacity
     * itself (see `drawStroke`).
     */
    private fun DrawScope.strokes(strokes: List<InkStroke>) {
        strokes.inMediumRuns().forEach { laid ->
            val medium = laid.first().medium
            if (medium.opacity >= 1f || medium.overlaps) {
                laid.forEach { drawStroke(it, 0f) }
                return@forEach
            }
            // The whole spread, and a margin for a broad stroke's edge: a rectangle, never a clip
            // Skia has to turn into a region.
            val bounds = Rect(-size.width, -size.height, size.width * 3, size.height * 2)
            drawContext.canvas.saveLayer(bounds, Paint().apply { alpha = medium.opacity })
            laid.forEach { drawStroke(it, 0f) }
            drawContext.canvas.restore()
        }
    }

    /** Draws [draw] on [side]'s page, sized to it. Not clipped to it: see [spread]. */
    private fun DrawScope.onPage(side: PageSide, draw: DrawScope.() -> Unit) {
        val page = size.width / 2
        inset(left = page * side.spreadOffset, top = 0f, right = page * (1 - side.spreadOffset), bottom = 0f, block = draw)
    }

    /**
     * [texture] — the paper or its rules — as the PDF prints it on this [paper]: as the book shows
     * it, then [PDF_PAPER_LIGHTEN] of the way to white. The book's paper is lit in the room; flat on
     * a screen or a printed sheet, the same colour reads heavier.
     */
    private fun printed(texture: Color): Color {
        val onPaper = paper.over(texture)
        fun lighten(c: Float) = c + (1f - c) * PDF_PAPER_LIGHTEN
        return Color(lighten(onPaper.red), lighten(onPaper.green), lighten(onPaper.blue))
    }

    /** The paper, ruled as the book's is. */
    private fun DrawScope.paperPage() {
        drawRect(printed(PRINTED_PAPER))
        val rule = printed(PRINTED_RULE)
        repeat(RULE_COUNT) { line ->
            val y = size.height * (RULE_FIRST + line * RULE_STEP)
            drawLine(
                color = rule,
                start = Offset(size.width * PDF_RULE_START, y),
                end = Offset(size.width * PDF_RULE_END, y),
                strokeWidth = size.height * PDF_RULE_WEIGHT,
            )
        }
    }

    private fun DrawScope.spine() {
        val x = size.width / 2
        drawLine(
            color = printed(PRINTED_RULE).copy(alpha = PDF_SPINE_ALPHA),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = PDF_SPINE_WIDTH.toPx(),
        )
    }

    /**
     * The left page's heading, as [PageHeading] and [PagePrompt] write it: the date, and under it
     * the day's prompt — both lined up past the room the date's back arrow takes.
     */
    private fun DrawScope.heading(day: WrittenDay) {
        val start = (PAGE_HEADING_START + PAGE_ARROW_HIT_SIZE).toPx()
        val width = size.width - start - SETTINGS_PAGE_PADDING.toPx()
        writeOnRule(
            dateHeading(day.day, strings),
            TextStyle(fontFamily = pageFontFamily(strings.language), fontSize = PAGE_DATE_SIZE, color = ink.color),
            x = start,
            line = PAGE_HEADING_LINE,
            width = width,
        )
        writeOnRule(
            promptText(day.prompt, strings),
            TextStyle(
                fontFamily = pageFontFamily(strings.language),
                fontSize = PAGE_PROMPT_SIZE,
                lineHeight = (size.height * RULE_STEP).toSp(),
                color = ink.color.copy(alpha = PAGE_PROMPT_ALPHA),
            ),
            x = start,
            line = PAGE_PROMPT_LINE.toFloat(),
            width = width,
            maxLines = PAGE_PROMPT_LINES,
        )
    }

    /** [words] written on ruled line [line] from [x], as [onRule] places them: just clear of the line. */
    private fun DrawScope.writeOnRule(
        words: String,
        style: TextStyle,
        x: Float,
        line: Float,
        width: Float,
        maxLines: Int = 1,
    ) {
        val layout =
            text.measure(
                words,
                style,
                overflow = TextOverflow.Ellipsis,
                maxLines = maxLines,
                constraints = Constraints(maxWidth = width.roundToInt()),
            )
        val ruleY = size.height * (RULE_FIRST + line * RULE_STEP)
        paintText(layout, Offset(x, ruleY - SETTINGS_TEXT_LIFT.toPx() - layout.firstBaseline))
    }

    /** [words] in [pageFontFamily] and the book's ink, centred across the page on ruled line [line]. */
    private fun DrawScope.centredOnRule(words: String, fontSize: TextUnit, line: Float) {
        val margin = SETTINGS_PAGE_PADDING.toPx()
        val width = size.width - 2 * margin
        val style =
            TextStyle(fontFamily = pageFontFamily(strings.language), fontSize = fontSize, color = ink.color, textAlign = TextAlign.Center)
        writeOnRule(words, style, x = margin, line = line, width = width)
    }

    /**
     * A text block as [PageTextBlock] lays it out: [TEXT_BLOCK_WIDTH] of the page from its top-left
     * corner, the writing inset by [PAGE_TEXT_PADDING], turned about the block's centre.
     */
    private fun DrawScope.block(block: TextBlock) {
        if (block.text.isBlank()) return
        val padding = PAGE_TEXT_PADDING.toPx()
        val width = size.width * TEXT_BLOCK_WIDTH
        val layout =
            text.measure(
                block.text,
                TextStyle(
                    fontFamily = block.handwriting.fontFamily,
                    fontWeight = block.handwriting.fontWeight,
                    fontSize = block.size.fontSize,
                    lineHeight = block.size.lineHeight,
                    color = block.ink.color,
                ),
                constraints = Constraints.fixedWidth((width - 2 * padding).roundToInt().coerceAtLeast(0)),
            )
        val left = size.width * block.x
        val top = size.height * block.y
        val height = layout.size.height + 2 * padding
        rotate(block.rotation, pivot = Offset(left + width / 2, top + height / 2)) {
            paintText(layout, Offset(left + padding, top + padding))
        }
    }

    /**
     * [layout] painted with its top left at [topLeft] — as `drawText` would, but never clipped to its
     * box, which `drawText` does to text cut short or spilling over (see [spread]).
     */
    private fun DrawScope.paintText(layout: TextLayoutResult, topLeft: Offset) {
        translate(topLeft.x, topLeft.y) { layout.multiParagraph.paint(drawContext.canvas) }
    }

    /** A photo as [PagePhoto] lays it out: [PlacedPhoto.width] of the page, mounted, turned about its centre. */
    private fun DrawScope.photo(placed: PlacedPhoto) {
        val image = photos.getOrPut(placed.file) { decodePhoto(context, placed.file, PHOTO_PRINT_PX) } ?: return
        val width = size.width * placed.width
        val height = width * photoOuterAspect(placed.frame, placed.aspect)
        val topLeft = Offset(size.width * placed.x, size.height * placed.y)
        rotate(placed.rotation, pivot = topLeft + Offset(width / 2, height / 2)) {
            drawPhoto(image, placed.frame, placed.aspect, topLeft, width)
        }
    }

    /** A sticker as [PageSticker] lays it out: [STICKER_SIZE] of the page, square, turned about its centre. */
    private fun DrawScope.sticker(placed: PlacedSticker) {
        val art = stickerArt.getOrPut(placed.sticker.art) { ImageBitmap.imageResource(resources, placed.sticker.art) }
        val box = size.width * STICKER_SIZE
        val left = size.width * placed.x
        val top = size.height * placed.y
        // Fitted in its square, as the page's Icon fits it.
        val scale = box / maxOf(art.width, art.height)
        val drawn = IntSize((art.width * scale).roundToInt(), (art.height * scale).roundToInt())
        val at = IntOffset((left + (box - drawn.width) / 2).roundToInt(), (top + (box - drawn.height) / 2).roundToInt())
        rotate(placed.rotation, pivot = Offset(left + box / 2, top + box / 2)) {
            drawImage(art, dstOffset = at, dstSize = drawn)
        }
    }
}
