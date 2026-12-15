package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * A piece of writing placed on the open spread: where it sits, what it says, and the hand and ink
 * it was written in.
 *
 * Positions are fractions of a page, like the kanban's ink strokes, so a block lands in the same
 * place on the paper whatever the panel's size or the device's density. [y] runs down a page (0..1).
 * [x] runs across **the whole spread**: 0..1 is the left page and 1..2 the right one, the spine at 1
 * — which is what lets a block be dragged from one page onto the other. Its [side] is whichever page
 * holds its centre. Each block keeps its own [handwriting], [ink], [size] and [alignment]: changing
 * them on the Write panel restyles the selected block only.
 */
internal data class TextBlock(
    val id: Int,
    val x: Float,
    val y: Float,
    val text: String,
    val handwriting: Handwriting,
    val ink: Ink,
    val size: TextSize,
    /** Clockwise, in degrees, about the block's centre. */
    val rotation: Float = 0f,
    /** As a fraction of a page's width, unless [autoWidth]. Its height follows what is written. */
    val width: Float = TEXT_BLOCK_WIDTH,
    val alignment: TextAlignment = TextAlignment.Left,
    /**
     * As wide as its longest line, out to the edge of its page and wrapping there — so it starts
     * where it was tapped, and fits the room wherever it is moved. A new block is; its width handle
     * fixes it at [width].
     */
    val autoWidth: Boolean = false,
) {
    /** The most it is laid out across: its own [width], or for an [autoWidth] block its page's edge. */
    val maxWidth: Float
        get() = if (autoWidth) maxOf(TEXT_BLOCK_MIN_WIDTH, pageEnd(x) - x) else width

    /** An [autoWidth] block never crosses the spine by its width, so its left edge tells. */
    val side: PageSide
        get() = if (x + (if (autoWidth) 0f else width / 2) < 1f) PageSide.Left else PageSide.Right
}

/** The right edge of the page [x] is on, across the spread. */
private fun pageEnd(x: Float): Float = if (x < 1f) 1f else SPREAD_WIDTH

/**
 * One line drawn on the spread: the points the ray passed through, and the ink, nib and medium it
 * was drawn with.
 *
 * Points are in the same spread coordinates as a [TextBlock] — x across both pages (0..2, the spine
 * at 1), y down a page (0..1) — so both pages can draw every stroke and each clips its own half.
 */
internal data class InkStroke(
    val id: Int,
    val points: List<Offset>,
    val ink: Ink,
    val nib: Nib,
    val medium: Medium = Medium.Pen,
) {
    /** How wide the line is, as a fraction of a page's width: its nib, as wide as its medium draws it. */
    val widthFraction: Float
        get() = nib.widthFraction * medium.widthScale
}

/**
 * These strokes in runs of one medium, in the order they were drawn: each run is laid on the page
 * as a layer of its own, in its medium's ink and opacity (see `PageInkLayer`), so what was drawn
 * later lies over what was drawn before, whatever it was drawn with. A medium whose every stroke
 * is a layer ([Medium.strokeLayers]) makes a run of each.
 */
internal fun List<InkStroke>.inMediumRuns(): List<List<InkStroke>> {
    val runs = mutableListOf<MutableList<InkStroke>>()
    forEach { stroke ->
        val run = runs.lastOrNull()
        if (run != null && run.first().medium == stroke.medium && !stroke.medium.strokeLayers) run.add(stroke)
        else runs.add(mutableListOf(stroke))
    }
    return runs
}

/**
 * How close, as a fraction of a page's width, the eraser has to pass to a stroke to take it —
 * at least this, or the stroke's own half-width if that is bigger.
 */
private const val ERASER_REACH = 0.02f

/**
 * A sticker stuck on the spread. Its top-left corner is at ([x], [y]) in the same spread
 * coordinates as a [TextBlock], it is [size] wide, square on the paper, and turned [rotation]
 * degrees clockwise about its centre.
 */
internal data class PlacedSticker(
    val id: Int,
    val sticker: Sticker,
    val x: Float,
    val y: Float,
    val rotation: Float = 0f,
    val size: StickerSize = StickerSize.M,
) {
    /** How wide it is, as a fraction of a page's width. */
    val width: Float
        get() = size.widthFraction

    /** How tall it is, as a fraction of a page's height. */
    val height: Float
        get() = size.heightFraction

    /** The page holding the sticker's centre. */
    val side: PageSide
        get() = if (x + width / 2 < 1f) PageSide.Left else PageSide.Right

    /** The sticker's centre on its [side], as fractions of that page. */
    val centerOnPage: Offset
        get() = Offset(x + width / 2 - side.spreadOffset, y + height / 2)
}

/**
 * One of the user's photos, mounted on the spread. Its top-left corner is at ([x], [y]) in the same
 * spread coordinates as a [TextBlock]; it is [size] wide, and as tall as its [frame] around a
 * picture of [aspect] (the photo's own height over its width) makes it — see [photoOuterAspect]. It
 * is turned [rotation] degrees clockwise about its centre. [file] names the diary's own copy of the
 * photo (see JournalPhotos.kt).
 */
internal data class PlacedPhoto(
    val id: Int,
    val file: String,
    val aspect: Float,
    val x: Float,
    val y: Float,
    val size: PhotoSize,
    val frame: PhotoFrame,
    val rotation: Float = 0f,
) {
    /** How wide it is, as a fraction of a page's width. */
    val width: Float
        get() = size.widthFraction

    /** How tall it is, frame and all, as a fraction of a page's height. */
    val height: Float
        get() = photoHeight(size, frame, aspect)

    /** The page holding the photo's centre. */
    val side: PageSide
        get() = if (x + width / 2 < 1f) PageSide.Left else PageSide.Right
}

/**
 * This photo moved, if it has to be, so that all of it — turned as it is, its tape, corners and
 * shadow too ([photoReach]) — lies on the paper: the page panels are the paper's size, and clip
 * whatever reaches past it. Only the spread's outer edges hold it; across the spine it shows half
 * on each page. A photo too big to fit is centred on the paper.
 */
private fun PlacedPhoto.onPaper(): PlacedPhoto {
    // In meters on the paper, so a turn is a true turn on a page that is taller than wide.
    val w = width * PAGE_WIDTH_METERS
    val h = height * PAGE_HEIGHT_METERS
    val turn = Math.toRadians(rotation.toDouble())
    val c = abs(cos(turn)).toFloat()
    val s = abs(sin(turn)).toFloat()
    val reach = photoReach(frame) * w
    val halfAcross = (w * c + h * s) / 2 + reach
    val halfDown = (w * s + h * c) / 2 + reach
    fun held(at: Float, half: Float, extent: Float): Float =
        if (2 * half > extent) extent / 2 else at.coerceIn(half, extent - half)
    val centreX = held((x + width / 2) * PAGE_WIDTH_METERS, halfAcross, SPREAD_WIDTH * PAGE_WIDTH_METERS)
    val centreY = held((y + height / 2) * PAGE_HEIGHT_METERS, halfDown, PAGE_HEIGHT_METERS)
    return copy(x = centreX / PAGE_WIDTH_METERS - width / 2, y = centreY / PAGE_HEIGHT_METERS - height / 2)
}

/** How tall a photo of [aspect] is in [frame] at [size], as a fraction of a page's height. */
private fun photoHeight(size: PhotoSize, frame: PhotoFrame, aspect: Float) =
    size.widthFraction * photoOuterAspect(frame, aspect) * PAGE_WIDTH_METERS / PAGE_HEIGHT_METERS

/** Where a new photo lands: its centre, down the right page — whose top the left's heading leaves free. */
private const val NEW_PHOTO_Y = 0.42f

/** Each photo already on the right page moves the next one this much down and across, so none hides another. */
private const val NEW_PHOTO_CASCADE = 0.035f

/** A new photo is put down turned by up to this much either way, as a hand would stick it. */
private const val NEW_PHOTO_TILT = 3f

/** How many steps Undo can go back. */
private const val UNDO_DEPTH = 50

/**
 * How much of the page's width a text block saved before blocks had a width of their own takes. A
 * new block is as wide as what is written in it ([TextBlock.autoWidth]); its width handle fixes it.
 */
internal const val TEXT_BLOCK_WIDTH = 0.8f

/** The narrowest a text block can be made, as a fraction of a page's width. */
private const val TEXT_BLOCK_MIN_WIDTH = 0.2f

/** The open spread is two pages wide, in page fractions. */
private const val SPREAD_WIDTH = 2f

/** The lowest a new block may start, so there is always room for a line below it. */
private const val TEXT_BLOCK_MAX_Y = 0.92f

/**
 * Everything the panels and the two pages share: the active tool and the Write and Draw settings,
 * and what has been written on the pages.
 *
 * One object rather than loose `remember`ed values in `HomeVolume`, because the page panels are
 * `attachmentPanelComponent`s whose content is set once, for the life of the panel — they have to
 * read everything that changes through state, and this is that state.
 *
 * **Selection, not focus.** The selected block is the one the Write panel restyles and the one
 * outlined on the page. It is kept separately from keyboard focus on purpose: tapping a handwriting
 * tile on the Write panel moves focus to another window, and if losing focus ended the selection the
 * new style would land on nothing. A selection ends when the page is tapped elsewhere, the tool
 * changes, or the block is deleted — and a block left empty then is removed.
 */
@Stable
internal class JournalState {
    /**
     * Where the pages' own sounds go (see SoundEffects.kt): a block started, a stroke laid down or
     * rubbed out, a sticker stuck, something selected. What a button does — Undo, delete — its
     * button sounds itself.
     */
    var onSound: (Sfx) -> Unit = {}

    var tool by mutableStateOf(JournalTool.Write)
        private set

    var handwriting by mutableStateOf(Handwriting.Print)
        private set

    /** The language picked on the Settings page, which says what hands the Write panel offers. */
    private var language = AppLanguage.English

    var ink by mutableStateOf(Ink.Sepia)
        private set

    var textSize by mutableStateOf(TextSize.M)
        private set

    var textAlignment by mutableStateOf(TextAlignment.Left)
        private set

    /**
     * The sizes the selected block would run off the bottom of its page in, which the Write panel
     * does not offer. The block measures them itself, as it is laid out ([textSizesTooBig]).
     */
    var tooBigTextSizes by mutableStateOf(emptySet<TextSize>())
        private set

    var nib by mutableStateOf(Nib.M)
        private set

    var medium by mutableStateOf(Medium.Pen)
        private set

    /** The Draw panel's eraser: while on, dragging over a stroke removes the whole stroke. */
    var erasing by mutableStateOf(false)
        private set

    val strokes = mutableStateListOf<InkStroke>()

    /**
     * The strokes just laid down, still drying, by id — the ink layer shows them wet and lets each
     * go with [dried] once it has dried (see `PageInkLayer`).
     */
    val drying = mutableStateListOf<Int>()

    /**
     * The strokes just rubbed out, still soaking away into the paper — off the pages already (and
     * out of Undo's way), only shown going. The ink layer lets each go with [soakedAway].
     */
    val erased = mutableStateListOf<InkStroke>()

    /**
     * The stroke being drawn, in spread coordinates, until it is let go and kept with [addStroke].
     * Both pages draw it, so a stroke crossing the spine shows on the facing page as it is drawn.
     */
    val liveInk = mutableStateListOf<Offset>()

    private var nextStrokeId = 1

    /**
     * The sticker being dragged from the Stickers panel towards the diary, if any. Its tile on the
     * sheet shows an empty die-cut slot while it is away.
     */
    var grabbedSticker by mutableStateOf<Sticker?>(null)
        private set

    /** The turn of the sticker in the hand, so a sticker lifted off a page keeps its slant. */
    var grabbedRotation by mutableStateOf(0f)
        private set

    /** The size of the sticker in the hand: the one picked, or the lifted sticker's own. */
    var grabbedSize by mutableStateOf(StickerSize.M)
        private set

    /**
     * Where the sticker in the hand would land if let go now — its page, and its centre on it as
     * fractions of the page — or null while it is over no page. Over a page the pages draw it
     * themselves ([hoverSpot]); see StickerCarry.kt for why.
     */
    var stickerHover by mutableStateOf<Pair<PageSide, Offset>?>(null)
        private set

    /** The Stickers panel's size: what the next sticker is stuck down at, and the selected one resized to. */
    var stickerSize by mutableStateOf(StickerSize.M)
        private set

    /**
     * The stuck sticker that has been lifted off the page and is in the hand, if any. It is hidden
     * on the page while away, and either lands somewhere new or comes back.
     */
    var liftedStickerId by mutableStateOf<Int?>(null)
        private set

    val stickers = mutableStateListOf<PlacedSticker>()

    /**
     * The stickers just stuck down, by id, still being pressed onto the paper — the page lets each
     * go with [settled] once it has settled (see `PageSticker`).
     */
    val stuck = mutableStateListOf<Int>()

    /** The stuck sticker showing its handles. Only one thing on the pages is selected at a time. */
    var selectedStickerId by mutableStateOf<Int?>(null)
        private set

    private var nextStickerId = 1

    /** The Photos panel's frame and size: what the next photo is mounted in, and the selected one restyled to. */
    var photoFrame by mutableStateOf(PhotoFrame.Instant)
        private set

    var photoSize by mutableStateOf(PhotoSize.M)
        private set

    val photos = mutableStateListOf<PlacedPhoto>()

    /**
     * The photos just added, by id, still developing as an instant print does — the page lets each
     * go with [developed] once it has (see `PagePhoto`).
     */
    val developing = mutableStateListOf<Int>()

    /** The photo showing its handles. */
    var selectedPhotoId by mutableStateOf<Int?>(null)
        private set

    private var nextPhotoId = 1

    /**
     * Undo keeps whole snapshots of what is on the pages, taken just before each change starts:
     * a new or reopened text block (so one Undo takes back a whole editing session, not a letter),
     * a delete, the start of a move or a turn, a stroke, the start of an erase. Small data, so a
     * copy is simpler and safer than a log of inverse operations.
     */
    private val history = ArrayDeque<PagesSnapshot>()

    val textBlocks = mutableStateListOf<TextBlock>()

    var selectedBlockId by mutableStateOf<Int?>(null)
        private set

    /**
     * Whether the selected block takes the keyboard. A block tapped into being starts typing; an
     * existing one tapped is only selected, wearing its handles, and a second tap types into it.
     * Moving or turning it lets go of the keyboard, which would otherwise hide half the page.
     */
    var typing by mutableStateOf(false)
        private set

    private var nextBlockId = 1

    fun selectTool(next: JournalTool) {
        tool = next
        deselect()
        selectedStickerId = null
        selectedPhotoId = null
    }

    /**
     * Mounts the photo just copied in as [file], of [aspect], on the right page in the Photos
     * panel's frame and size, turned a little, and selects it so it can be moved straight away. It
     * develops as it lands.
     */
    fun addPhoto(file: String, aspect: Float) {
        checkpoint()
        if (tool != JournalTool.Photos) selectTool(JournalTool.Photos)
        val width = photoSize.widthFraction
        val height = photoHeight(photoSize, photoFrame, aspect)
        val shift = photos.count { it.side == PageSide.Right } * NEW_PHOTO_CASCADE
        val placed =
            PlacedPhoto(
                    id = nextPhotoId++,
                    file = file,
                    aspect = aspect,
                    // Across the middle of what the panel shows of the page, clear of the ribbon.
                    x = PageSide.Right.run {
                        val clear = underRibbon?.endInclusive ?: 0f
                        spreadOffset + clear + (1f - clear - width) / 2
                    } + shift,
                    y = NEW_PHOTO_Y - height / 2 + shift,
                    size = photoSize,
                    frame = photoFrame,
                    rotation = (Random.nextFloat() * 2f - 1f) * NEW_PHOTO_TILT,
                )
                .onPaper()
        photos.add(placed)
        developing.add(placed.id)
        selectedPhotoId = placed.id
        onSound(Sfx.Stick)
    }

    /** Photo [id] has developed: it sits on the page like any other from now on. */
    fun developed(id: Int) {
        developing.remove(id)
    }

    /** Selecting a photo also shows its own frame and size on the Photos panel. */
    fun selectPhoto(id: Int) {
        val photo = photos.firstOrNull { it.id == id } ?: return
        if (selectedPhotoId != id) onSound(Sfx.Select)
        selectedPhotoId = id
        photoFrame = photo.frame
        photoSize = photo.size
    }

    /** A tap on a photo made with another tool: the Photos tool, with that photo selected. */
    fun pickPhoto(id: Int) {
        if (tool != JournalTool.Photos) selectTool(JournalTool.Photos)
        selectPhoto(id)
    }

    /** A tap on bare paper with the Photos tool lets go of the selected photo. */
    fun deselectPhoto() {
        selectedPhotoId = null
    }

    /**
     * One step of a drag moving a photo, kept on the paper — held apart from [photos] until the
     * drag ends ([endGesture]); see [moveShift].
     */
    fun movePhoto(id: Int, dx: Float, dy: Float) = changePhoto(id) { it.copy(x = it.x + dx, y = it.y + dy).onPaper() }

    /**
     * One step of a turn of a photo about its centre — nudged in off an edge its corners would reach
     * past — held apart from [photos] until the turn ends ([endGesture]); see [moveShift].
     */
    fun rotatePhoto(id: Int, degrees: Float) =
        changePhoto(id) { it.copy(rotation = turned(it.rotation, degrees)).onPaper() }

    /** Photo [id] changed by [change] — from where a gesture under way has got it to — and held. */
    private fun changePhoto(id: Int, change: (PlacedPhoto) -> PlacedPhoto) {
        val held = photos.firstOrNull { it.id == id } ?: return
        endOtherGesture(photo = id)
        val from = movingPhoto?.let { held.copy(x = it.x, y = it.y, rotation = it.rotation) } ?: held
        val to = change(from)
        movingPhoto = to
        publishShift(to.x - held.x, to.y - held.y, to.rotation - held.rotation)
    }

    fun deletePhoto(id: Int) {
        checkpoint()
        photos.removeAll { it.id == id }
        developing.remove(id)
        if (selectedPhotoId == id) selectedPhotoId = null
    }

    /** The frame for the next photo — and the selected one, remounted where it is. */
    fun selectPhotoFrame(next: PhotoFrame) {
        photoFrame = next
        restyleSelectedPhoto { it.copy(frame = next) }
    }

    /** The size for the next photo — and the selected one, grown or shrunk about its centre. */
    fun selectPhotoSize(next: PhotoSize) {
        photoSize = next
        restyleSelectedPhoto { it.copy(size = next) }
    }

    /** Restyles the selected photo by [change], keeping its centre where it was and the photo on the paper. */
    private fun restyleSelectedPhoto(change: (PlacedPhoto) -> PlacedPhoto) {
        val id = selectedPhotoId ?: return
        val before = photos.firstOrNull { it.id == id } ?: return
        val after = change(before)
        if (after == before) return
        checkpoint()
        val centreX = before.x + before.width / 2
        val centreY = before.y + before.height / 2
        updatePhoto(id) {
            after.copy(x = centreX - after.width / 2, y = centreY - after.height / 2).onPaper()
        }
    }

    private fun updatePhoto(id: Int, change: (PlacedPhoto) -> PlacedPhoto) {
        val index = photos.indexOfFirst { it.id == id }
        if (index >= 0) photos[index] = change(photos[index])
    }

    /**
     * The photo, the text block or the sticker a gesture is moving or turning, as far as it has got
     * — held here, not in [photos], [textBlocks] or [stickers], until the gesture ends
     * ([endGesture]) — and [moveShift] and [turnShift], how far that is from where the list has it:
     * across and down, as fractions of a page, and round, in degrees; and [widthHeld], the width a
     * text block's width handle has got it to, which only that block reads, as it is laid out.
     *
     * **Only the item's own layers read the shifts** (see `shiftedOnPage`, and the turn each page
     * item takes). A change to the lists recomposes everything on the page and draws it again — the
     * ink, the writing, every photo — on each of the page's panels: at every step of a drag or a
     * turn, on a full page, that would be slow, and the panels, drawn one after another, would fall out
     * of step, the item cut in blocks where they meet. Shifting and turning a layer redraws nothing.
     */
    private var movingPhoto: PlacedPhoto? = null
    private var movingBlock: TextBlock? = null
    private var movingSticker: PlacedSticker? = null
    private val moveShift = mutableStateOf(Offset.Zero)
    private val turnShift = mutableFloatStateOf(0f)
    private val widthHeld = mutableStateOf<Float?>(null)

    /** How far the gesture under way has moved photo [id] from where [photos] has it. Read as it is drawn. */
    fun photoShift(id: Int): Offset {
        val shift = moveShift.value
        return if (movingPhoto?.id == id) shift else Offset.Zero
    }

    /** How far the gesture under way has moved text block [id] from where [textBlocks] has it. Read as it is drawn. */
    fun blockShift(id: Int): Offset {
        val shift = moveShift.value
        return if (movingBlock?.id == id) shift else Offset.Zero
    }

    /**
     * The width, as a fraction of a page's, the width handle has got text block [id] to — or null,
     * if it is not being resized. Read as the block is laid out: only it is laid out again.
     */
    fun blockWidth(id: Int): Float? {
        val width = widthHeld.value
        return if (movingBlock?.id == id) width else null
    }

    /** How far, in degrees, the turn under way has turned photo [id] past its [PlacedPhoto.rotation]. Read as it is drawn. */
    fun photoTurn(id: Int): Float {
        val turn = turnShift.floatValue
        return if (movingPhoto?.id == id) turn else 0f
    }

    /** How far, in degrees, the turn under way has turned text block [id] past its [TextBlock.rotation]. Read as it is drawn. */
    fun blockTurn(id: Int): Float {
        val turn = turnShift.floatValue
        return if (movingBlock?.id == id) turn else 0f
    }

    /** How far, in degrees, the turn under way has turned sticker [id] past its [PlacedSticker.rotation]. Read as it is drawn. */
    fun stickerTurn(id: Int): Float {
        val turn = turnShift.floatValue
        return if (movingSticker?.id == id) turn else 0f
    }

    /** A gesture moving or turning a photo, a text block or a sticker has ended: where it got to goes into its list. */
    fun endGesture() {
        movingPhoto?.let { moved ->
            updatePhoto(moved.id) { it.copy(x = moved.x, y = moved.y, rotation = moved.rotation).onPaper() }
        }
        movingBlock?.let { moved ->
            update(moved.id) { it.copy(x = moved.x, y = moved.y, rotation = moved.rotation, width = moved.width) }
        }
        movingSticker?.let { moved -> updateSticker(moved.id) { it.copy(rotation = moved.rotation) } }
        dropGesture()
    }

    /** Ends a gesture held on any item but the one named — a new gesture is starting on that. */
    private fun endOtherGesture(photo: Int? = null, block: Int? = null, sticker: Int? = null) {
        if (
            movingPhoto.let { it != null && it.id != photo } ||
                movingBlock.let { it != null && it.id != block } ||
                movingSticker.let { it != null && it.id != sticker }
        ) {
            endGesture()
        }
    }

    private fun publishShift(dx: Float, dy: Float, turn: Float) {
        moveShift.value = Offset(dx, dy)
        turnShift.floatValue = turn
    }

    /** Forgets a gesture under way: the pages it was on have been replaced. */
    private fun dropGesture() {
        movingPhoto = null
        movingBlock = null
        movingSticker = null
        publishShift(0f, 0f, 0f)
        widthHeld.value = null
    }

    /** A sticker has been picked up off the sheet and is being carried. */
    fun startCarrying(sticker: Sticker) {
        grabbedSticker = sticker
        grabbedRotation = 0f
        grabbedSize = stickerSize
        selectedStickerId = null
    }

    /** A stuck sticker has been picked up off its page by dragging it. */
    fun liftSticker(id: Int) {
        val placed = stickers.firstOrNull { it.id == id } ?: return
        grabbedSticker = placed.sticker
        grabbedRotation = placed.rotation
        grabbedSize = placed.size
        liftedStickerId = id
        selectStickerQuietly(placed)
    }

    /**
     * The carried sticker was let go — stuck down or sent back, either way it has left the hand. A
     * sticker lifted off a page shows on the page again.
     */
    fun stopCarrying() {
        grabbedSticker = null
        liftedStickerId = null
        stickerHover = null
    }

    /** The sticker in the hand is over [over]'s page and spot — or over none, if null. */
    fun hoverSticker(over: Pair<PageSide, Offset>?) {
        stickerHover = over
    }

    /**
     * The top-left corner, in spread coordinates, of the sticker in the hand as it would land if let
     * go now — kept on the paper as [placeSticker] keeps it — or null while it is over no page.
     */
    val hoverSpot: Offset?
        get() =
            stickerHover?.let { (side, at) ->
                Offset(stickerLeft(side, at.x, grabbedSize), stickerTop(at.y, grabbedSize))
            }

    /** The lifted sticker lands on [side] with its centre at ([x], [y]), fractions of that page. */
    fun dropLiftedSticker(side: PageSide, x: Float, y: Float) {
        val id = liftedStickerId ?: return
        checkpoint()
        updateSticker(id) {
            it.copy(x = stickerLeft(side, x, it.size), y = stickerTop(y, it.size))
        }
        stuck.add(id)
        onSound(Sfx.Stick)
    }

    /**
     * Sticks [sticker] down on [side] with its centre at ([x], [y]), fractions of that page, and
     * selects it so it can be nudged straight away.
     */
    fun placeSticker(side: PageSide, sticker: Sticker, x: Float, y: Float) {
        checkpoint()
        val placed =
            PlacedSticker(
                id = nextStickerId++,
                sticker = sticker,
                x = stickerLeft(side, x, stickerSize),
                y = stickerTop(y, stickerSize),
                size = stickerSize,
            )
        stickers.add(placed)
        stuck.add(placed.id)
        selectedStickerId = placed.id
        onSound(Sfx.Stick)
    }

    /** Sticker [id] has been pressed down: it sits on the page like any other from now on. */
    fun settled(id: Int) {
        stuck.remove(id)
    }

    /** A tap on bare paper with the Stickers tool lets go of the selected sticker. */
    fun deselectSticker() {
        selectedStickerId = null
    }

    /**
     * A tap on a sticker made with another tool (Write, Draw): picks up the Stickers tool with that
     * sticker selected, as if it had been tapped with it.
     */
    fun pickSticker(id: Int) {
        if (tool != JournalTool.Stickers) selectTool(JournalTool.Stickers)
        selectSticker(id)
    }

    /**
     * A tap on a text block, with any tool: the Write tool, with the block selected. A tap on the
     * block already selected types into it.
     */
    fun pickBlock(id: Int) {
        if (tool != JournalTool.Write) selectTool(JournalTool.Write)
        if (selectedBlockId == id) typing = true else select(id)
    }

    /** Selecting a sticker also shows its own size on the Stickers panel. */
    fun selectSticker(id: Int) {
        val placed = stickers.firstOrNull { it.id == id } ?: return
        if (selectedStickerId != id) onSound(Sfx.Select)
        selectStickerQuietly(placed)
    }

    private fun selectStickerQuietly(placed: PlacedSticker) {
        selectedStickerId = placed.id
        stickerSize = placed.size
    }

    /** The size for the next sticker — and the selected one, grown or shrunk about its centre. */
    fun selectStickerSize(next: StickerSize) {
        stickerSize = next
        val id = selectedStickerId ?: return
        val before = stickers.firstOrNull { it.id == id } ?: return
        if (before.size == next) return
        checkpoint()
        val side = before.side
        val centre = before.centerOnPage
        updateSticker(id) {
            it.copy(
                size = next,
                x = stickerLeft(side, centre.x, next),
                y = stickerTop(centre.y, next),
            )
        }
    }

    /**
     * One step of a turn of a sticker about its centre — held apart from [stickers] until the turn
     * ends ([endGesture]); see [moveShift].
     */
    fun rotateSticker(id: Int, degrees: Float) {
        val held = stickers.firstOrNull { it.id == id } ?: return
        endOtherGesture(sticker = id)
        val to = held.copy(rotation = turned(movingSticker?.rotation ?: held.rotation, degrees))
        movingSticker = to
        publishShift(0f, 0f, to.rotation - held.rotation)
    }

    fun deleteSticker(id: Int) {
        checkpoint()
        stickers.removeAll { it.id == id }
        if (selectedStickerId == id) selectedStickerId = null
    }

    private fun updateSticker(id: Int, change: (PlacedSticker) -> PlacedSticker) {
        val index = stickers.indexOfFirst { it.id == id }
        if (index >= 0) stickers[index] = change(stickers[index])
    }

    fun selectHandwriting(next: Handwriting) {
        handwriting = next
        updateSelected { it.copy(handwriting = next) }
    }

    /**
     * A new language picked: the pen goes to its own hand if the language does not offer the one it
     * holds. A block selected keeps its hand until it is let go ([deselect]); what is written stays
     * in the hand it was written in.
     */
    fun selectLanguage(next: AppLanguage) {
        language = next
        if (selectedBlockId == null) fitHandwriting()
    }

    /** Back to the language's own hand if the pen holds one the Write panel does not offer in it. */
    private fun fitHandwriting() {
        if (handwriting !in Handwriting.offeredIn(language)) handwriting = Handwriting.defaultIn(language)
    }

    /** A colour picked is for drawing with: it puts the eraser down, back to the nib it had. */
    fun selectInk(next: Ink) {
        ink = next
        erasing = false
        updateSelected { it.copy(ink = next) }
    }

    fun selectNib(next: Nib) {
        nib = next
        erasing = false
    }

    fun selectMedium(next: Medium) {
        medium = next
        erasing = false
    }

    fun toggleEraser() {
        erasing = !erasing
    }

    /**
     * Keeps a finished stroke drawn on [side]. Its points arrive as fractions of that page — past its
     * edge where it ran on over the spine — and are stored in spread coordinates.
     */
    fun addStroke(side: PageSide, pagePoints: List<Offset>) {
        if (pagePoints.isEmpty()) return
        checkpoint()
        val stroke =
            InkStroke(
                id = nextStrokeId++,
                points = pagePoints.map { Offset(it.x + side.spreadOffset, it.y) },
                ink = ink,
                nib = nib,
                medium = medium,
            )
        strokes.add(stroke)
        drying.add(stroke.id)
        onSound(Sfx.Ink)
    }

    /** Stroke [id] has dried: it is drawn with the rest of the ink from now on. */
    fun dried(id: Int) {
        drying.remove(id)
    }

    /** Removes every stroke passing near ([x], [y]), a point on [side] in page fractions. */
    fun eraseAt(side: PageSide, x: Float, y: Float) {
        val at = Offset(x + side.spreadOffset, y)
        val gone =
            strokes.filter { stroke ->
                val reach = maxOf(ERASER_REACH, stroke.widthFraction / 2)
                stroke.distanceTo(at) <= reach
            }
        if (gone.isEmpty()) return
        strokes.removeAll(gone)
        drying.removeAll(gone.map { it.id })
        erased.addAll(gone)
        onSound(Sfx.Erase)
    }

    /** Erased stroke [id] has soaked away: nothing is left of it to show. */
    fun soakedAway(id: Int) {
        erased.removeAll { it.id == id }
    }

    /**
     * Saves the pages as they are now, for Undo. Called just before a change starts; a snapshot
     * identical to the last one is not kept twice.
     */
    fun checkpoint() {
        val now = snapshot()
        if (history.lastOrNull() == now) return
        history.addLast(now)
        if (history.size > UNDO_DEPTH) history.removeFirst()
    }

    /** Puts the pages back as they were before the last change; true if that changed the ink. */
    fun undo(): Boolean {
        dropGesture()
        val now = snapshot()
        while (history.isNotEmpty()) {
            val previous = history.removeLast()
            if (previous == now) continue
            textBlocks.clear()
            textBlocks.addAll(previous.textBlocks)
            strokes.clear()
            strokes.addAll(previous.strokes)
            stickers.clear()
            stickers.addAll(previous.stickers)
            photos.clear()
            photos.addAll(previous.photos)
            if (stickers.none { it.id == selectedStickerId }) selectedStickerId = null
            if (textBlocks.none { it.id == selectedBlockId }) selectedBlockId = null
            if (photos.none { it.id == selectedPhotoId }) selectedPhotoId = null
            return previous.strokes != now.strokes
        }
        return false
    }

    private fun snapshot() =
        PagesSnapshot(textBlocks.toList(), strokes.toList(), stickers.toList(), photos.toList())

    /**
     * What is on the pages now, as a day keeps it (see JournalStore.kt): everything but a text block
     * started and left empty.
     */
    fun pages(): PagesSnapshot =
        PagesSnapshot(
            textBlocks.filter { it.text.isNotBlank() },
            strokes.toList(),
            stickers.toList(),
            photos.toList(),
        )

    /**
     * Whether anything is on the page [side] — writing, a stroke that reaches onto it, a sticker or a
     * photo whose centre is on it. A text block started and left empty is nothing yet.
     */
    fun hasContentOn(side: PageSide): Boolean =
        textBlocks.any { it.side == side && it.text.isNotBlank() } ||
            strokes.any { stroke -> stroke.points.any { (if (it.x < 1f) PageSide.Left else PageSide.Right) == side } } ||
            stickers.any { it.side == side } ||
            photos.any { it.side == side }

    /**
     * Puts [pages] — another day's, or another sheet's — on the spread in place of what is there.
     * Nothing stays selected, and Undo starts afresh: it never reaches back into another page.
     */
    fun open(pages: PagesSnapshot) {
        dropGesture()
        selectedBlockId = null
        selectedStickerId = null
        history.clear()
        textBlocks.clear()
        textBlocks.addAll(pages.textBlocks)
        strokes.clear()
        strokes.addAll(pages.strokes)
        drying.clear()
        erased.clear()
        stuck.clear()
        stickers.clear()
        stickers.addAll(pages.stickers)
        selectedPhotoId = null
        developing.clear()
        photos.clear()
        photos.addAll(pages.photos)
        nextBlockId = (textBlocks.maxOfOrNull { it.id } ?: 0) + 1
        nextStrokeId = (strokes.maxOfOrNull { it.id } ?: 0) + 1
        nextStickerId = (stickers.maxOfOrNull { it.id } ?: 0) + 1
        nextPhotoId = (photos.maxOfOrNull { it.id } ?: 0) + 1
    }

    fun selectTextSize(next: TextSize) {
        if (selectedBlockId != null && next in tooBigTextSizes) return
        textSize = next
        updateSelected { it.copy(size = next) }
    }

    /** The selected block, measured: in these sizes it would run off the bottom of its page. */
    fun textSizesTooBig(id: Int, sizes: Set<TextSize>) {
        if (selectedBlockId == id) tooBigTextSizes = sizes
    }

    /** A key refused, as what it would write would run off the bottom of the page. */
    fun refuseWriting() = onSound(Sfx.Limit)

    fun selectTextAlignment(next: TextAlignment) {
        textAlignment = next
        updateSelected { it.copy(alignment = next) }
    }

    /**
     * A tap on an empty spot of a page while writing: ends the current block if there is one,
     * otherwise starts a new one there, selected and ready to type into. [x] and [y] are fractions
     * of the tapped page.
     */
    fun tapPage(side: PageSide, x: Float, y: Float) {
        if (selectedBlockId != null) {
            deselect()
            return
        }
        checkpoint()
        val block =
            TextBlock(
                id = nextBlockId++,
                // Where it was tapped, with room for its narrowest on the tapped page: a block
                // starting by the spine does not straddle it.
                x = side.spreadOffset + x.coerceIn(0f, 1f - TEXT_BLOCK_MIN_WIDTH),
                y = y.coerceIn(0f, TEXT_BLOCK_MAX_Y),
                text = "",
                handwriting = handwriting,
                ink = ink,
                size = textSize,
                alignment = textAlignment,
                autoWidth = true,
            )
        textBlocks.add(block)
        selectedBlockId = block.id
        typing = true
        onSound(Sfx.Write)
    }

    /**
     * Selecting a block also shows its own hand, ink, size and alignment on the Write panel. It is
     * selected only, without the keyboard: see [typing].
     */
    fun select(id: Int) {
        if (selectedBlockId == id) return
        deselect()
        val block = textBlocks.firstOrNull { it.id == id } ?: return
        checkpoint()
        selectedBlockId = id
        typing = false
        onSound(Sfx.Select)
        handwriting = block.handwriting
        ink = block.ink
        textSize = block.size
        textAlignment = block.alignment
    }

    fun editText(id: Int, text: String) = update(id) { it.copy(text = text) }

    /**
     * What is typed into an [TextBlock.autoWidth] block has wrapped at its page's edge: the width
     * it reached is now its own, kept wherever it is moved, until its width handle changes it.
     */
    fun fillWidth(id: Int) = update(id) {
        if (it.autoWidth) it.copy(width = it.maxWidth, autoWidth = false) else it
    }

    /** A move, a turn or a change of width starting: one step for Undo, and the keyboard goes. */
    fun startBlockGesture() {
        checkpoint()
        typing = false
    }

    /**
     * Moves a block by a fraction of a page, keeping it on the paper — anywhere across the spread,
     * so it can cross the spine onto the other page. An [TextBlock.autoWidth] block keeps room for
     * its narrowest and goes on growing into the room it is moved into, until it is moved so near
     * the page's edge that its writing — [shownWidth] of a page wide, as laid out — would wrap: it
     * then keeps that width, like a block whose width was set.
     *
     * Held apart from [textBlocks] until the drag ends ([endGesture]; see [moveShift]) — except the
     * step that fixes its width, which lays it out again and so goes into the list at once.
     */
    fun moveBlock(id: Int, dx: Float, dy: Float, height: Float = 0f, shownWidth: Float = 0f) =
        changeBlock(id) { it.movedBy(dx, dy, height, shownWidth) }

    /** Block [id] changed by [change] — from where a gesture under way has got it to — and held. */
    private fun changeBlock(id: Int, change: (TextBlock) -> TextBlock) {
        val held = textBlocks.firstOrNull { it.id == id } ?: return
        endOtherGesture(block = id)
        val from = movingBlock?.let { held.copy(x = it.x, y = it.y, rotation = it.rotation, width = it.width) } ?: held
        val to = change(from)
        // A block that stops fitting its writing — moved near the edge, or given a width — is laid
        // out anew, its controls too: into the list at once, as it happens once a gesture.
        if (to.autoWidth != held.autoWidth) {
            dropGesture()
            update(id) { to }
            return
        }
        movingBlock = to
        publishShift(to.x - held.x, to.y - held.y, to.rotation - held.rotation)
        widthHeld.value = to.width.takeIf { it != held.width }
    }

    /** This block moved by ([dx], [dy]), kept on the paper — see [moveBlock]. */
    private fun TextBlock.movedBy(dx: Float, dy: Float, height: Float, shownWidth: Float): TextBlock {
        val narrowest = if (autoWidth) TEXT_BLOCK_MIN_WIDTH else width
        val x = (this.x + dx).coerceIn(0f, SPREAD_WIDTH - narrowest)
        // An [TextBlock.autoWidth] block moved so near the page's edge that its writing would wrap
        // keeps the width it has: moving it never lays its lines out again.
        val fixed = autoWidth && text.isNotEmpty() && shownWidth > 0f && pageEnd(x) - x < shownWidth
        return copy(
            x = if (fixed) x.coerceAtMost(SPREAD_WIDTH - shownWidth) else x,
            // Its bottom no lower than the page's: [height] is how tall it is, of the page.
            y = (y + dy).coerceIn(0f, minOf(TEXT_BLOCK_MAX_Y, 1f - height).coerceAtLeast(0f)),
            width = if (fixed) shownWidth else width,
            autoWidth = autoWidth && !fixed,
        )
    }

    /**
     * Widens a block by [dw] of a page's width (narrows it, below zero), from its left edge out to
     * the edge of the page it starts on, and no narrower than [TEXT_BLOCK_MIN_WIDTH]. A block that
     * already reaches past that edge — moved across the spine — can be narrowed, not widened. An
     * [TextBlock.autoWidth] block is fixed by it, starting from [shownWidth], how wide it is laid out.
     *
     * A turned block turns about its centre, which moves as it widens: it is moved back by as much,
     * so its left edge stays where it is on the paper. [pageAspect] is the page's width over its
     * height, which that takes to turn a step across the page into a step down it.
     *
     * Held apart from [textBlocks] until the drag ends ([endGesture]; see [moveShift]) — except the
     * first step on an [TextBlock.autoWidth] block, which fixes its width.
     */
    fun resizeBlock(id: Int, dw: Float, shownWidth: Float, pageAspect: Float) = changeBlock(id) {
        val from = if (it.autoWidth) shownWidth else it.width
        val widest = maxOf(TEXT_BLOCK_MIN_WIDTH, pageEnd(it.x) - it.x, from)
        val width = (from + dw).coerceIn(TEXT_BLOCK_MIN_WIDTH, widest)
        val half = (width - from) / 2
        val turn = Math.toRadians(it.rotation.toDouble())
        it.copy(
            width = width,
            autoWidth = false,
            x = (it.x + half * (cos(turn).toFloat() - 1f)).coerceIn(0f, SPREAD_WIDTH - width),
            y = (it.y + half * sin(turn).toFloat() * pageAspect).coerceIn(0f, TEXT_BLOCK_MAX_Y),
        )
    }

    /**
     * Turns a block by [degrees] about its centre, kept within ±180° — held apart from [textBlocks]
     * until the turn ends ([endGesture]); see [moveShift].
     */
    fun rotateBlock(id: Int, degrees: Float) = changeBlock(id) { it.copy(rotation = turned(it.rotation, degrees)) }

    fun delete(id: Int) {
        checkpoint()
        textBlocks.removeAll { it.id == id }
        if (selectedBlockId == id) selectedBlockId = null
    }

    fun deselect() {
        val id = selectedBlockId ?: return
        selectedBlockId = null
        typing = false
        tooBigTextSizes = emptySet()
        textBlocks.removeAll { it.id == id && it.text.isBlank() }
        // An old block in a hand this language does not offer brought it up on the pen: not for the next.
        fitHandwriting()
    }

    private fun updateSelected(change: (TextBlock) -> TextBlock) {
        selectedBlockId?.let { update(it, change) }
    }

    private fun update(id: Int, change: (TextBlock) -> TextBlock) {
        val index = textBlocks.indexOfFirst { it.id == id }
        if (index >= 0) textBlocks[index] = change(textBlocks[index])
    }
}

/** Everything on the pages at one moment: what Undo restores, and what a day keeps. */
internal data class PagesSnapshot(
    val textBlocks: List<TextBlock>,
    val strokes: List<InkStroke>,
    val stickers: List<PlacedSticker>,
    val photos: List<PlacedPhoto> = emptyList(),
)

/** [rotation] turned by [degrees], kept within ±180°. */
private fun turned(rotation: Float, degrees: Float): Float {
    var r = (rotation + degrees) % 360f
    if (r > 180f) r -= 360f
    if (r < -180f) r += 360f
    return r
}

/**
 * The shortest distance from [at] to this stroke's line, in page-width fractions. y is scaled by
 * the page's height-to-width ratio so a distance means the same on the paper in either direction.
 */
private fun InkStroke.distanceTo(at: Offset): Float {
    val aspect = PAGE_HEIGHT_METERS / PAGE_WIDTH_METERS
    fun onPaper(p: Offset) = Offset(p.x, p.y * aspect)
    val point = onPaper(at)
    if (points.size == 1) return (onPaper(points[0]) - point).getDistance()
    var best = Float.MAX_VALUE
    for (i in 0 until points.lastIndex) {
        val a = onPaper(points[i])
        val b = onPaper(points[i + 1])
        val ab = b - a
        val lengthSquared = ab.x * ab.x + ab.y * ab.y
        val t =
            if (lengthSquared == 0f) 0f
            else (((point - a).x * ab.x + (point - a).y * ab.y) / lengthSquared).coerceIn(0f, 1f)
        best = minOf(best, (a + ab * t - point).getDistance())
    }
    return best
}

/**
 * A [size] sticker's left edge, in spread coordinates, for its centre at [centerX] on [side] (a
 * fraction of that page): kept on the paper. Only the spread's outer edges hold it, as they hold a
 * photo — across the spine it shows half on each page, so carried over the gutter it never jumps.
 */
private fun stickerLeft(side: PageSide, centerX: Float, size: StickerSize) =
    (side.spreadOffset + centerX - size.widthFraction / 2).coerceIn(0f, SPREAD_WIDTH - size.widthFraction)

/** A [size] sticker's top edge for its centre at [centerY]: kept on the paper. */
private fun stickerTop(centerY: Float, size: StickerSize) =
    (centerY - size.heightFraction / 2).coerceIn(0f, 1f - size.heightFraction)
