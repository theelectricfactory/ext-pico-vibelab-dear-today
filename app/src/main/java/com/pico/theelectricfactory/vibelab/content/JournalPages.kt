package com.pico.theelectricfactory.vibelab.content

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import com.pico.spatial.ui.geometry.Offset3D
import com.pico.spatial.core.ecs.AttachmentPanelComponent
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3

/*
 * The two see-through panels that lie on the open diary's pages — where the writing, the ink and
 * the stickers will go.
 *
 * Same pattern as the kanban's sticky-note labels: an `attachmentPanelComponent` sized in meters to
 * match the paper, on a child entity of the book model so it rides along with everything the book
 * does — its tilt, its scale, wherever it is put. `HomeVolume` shows them only while the book is
 * open.
 */

// ---------------------------------------------------------------------------------------------
// Where the page panels sit — tune here
// ---------------------------------------------------------------------------------------------

/**
 * Where the two page panels sit on one diary model: each panel's centre, in meters, and their turn
 * in degrees, both in the frame of the model's root node ([BOOK_ROOT]) — the model as exported,
 * before the tilt, scale and position the app or the scene gives the whole book.
 *
 * A panel faces +Z with its top towards +Y, so [rotation] is whatever turns that onto the open
 * paper, facing out of it, its top towards the top of the page.
 */
internal class PagePlacement(
    val left: Vector3,
    val right: Vector3,
    val rotation: EulerAngles,
    /**
     * The grip a pinch takes hold of (see [attachBookGrip]): boxes in the same frame — each a centre
     * and a size, in meters — framing the pages without covering them. Nothing 3D may lie under the
     * paper: gaze-pinch picks a collider behind a page panel over the panel itself, at any depth, and
     * the page's controls never get the pinch.
     */
    val grip: List<Pair<Vector3, Vector3>>,
)

/**
 * A frame of four boxes around the open pages, in the USD export's axes (x across the spread, y up
 * the page, z out of the paper): the pages' half extents [pageHalfX] × [pageHalfY] stay clear, and
 * the frame reaches out to [outerHalfX] × [outerHalfY] — past the covers' edge, so it is easy to land
 * on. [depth] thick, centred at height [z].
 */
private fun gripFrame(
    pageHalfX: Float,
    pageHalfY: Float,
    outerHalfX: Float,
    outerHalfY: Float,
    z: Float,
    depth: Float,
): List<Pair<Vector3, Vector3>> {
    val bandY = outerHalfY - pageHalfY
    val bandX = outerHalfX - pageHalfX
    val midY = (outerHalfY + pageHalfY) / 2
    val midX = (outerHalfX + pageHalfX) / 2
    return listOf(
        Vector3(0f, midY, z) to Vector3(outerHalfX * 2, bandY, depth),
        Vector3(0f, -midY, z) to Vector3(outerHalfX * 2, bandY, depth),
        Vector3(-midX, 0f, z) to Vector3(bandX, pageHalfY * 2, depth),
        Vector3(midX, 0f, z) to Vector3(bandX, pageHalfY * 2, depth),
    )
}

/**
 * The USD diary placed in MyScene through the Spatial Editor (`diary_skel.usdc`). Blender's USD
 * export keeps Z up: +X across the spread, +Y up the page, +Z up out of the paper — already how a
 * panel faces, so no turn.
 *
 * Measured from the file's last frame (the book open): the top sheet on the left lies flat at
 * z 0.0396, across x −0.433…−0.002; on the right, at z 0.0411, across x −0.002…0.428. Each panel
 * floats [PAGE_LIFT_METERS] over its own page, which is not the same height on both sides.
 */
internal val EDITOR_PAGE_PLACEMENT =
    PagePlacement(
        left = Vector3(-0.2175f, 0f, 0.0396f + PAGE_LIFT_METERS),
        right = Vector3(0.213f, 0f, 0.0411f + PAGE_LIFT_METERS),
        rotation = EulerAngles(0f, 0f, 0f),
        // The page panels span x −0.433…0.428, y ±0.269; the covers reach x ±0.44, y ±0.281. The
        // frame goes on 3 cm or so past them, at the back cover's depth.
        grip =
            gripFrame(
                pageHalfX = 0.433f,
                pageHalfY = 0.269f,
                outerHalfX = 0.47f,
                outerHalfY = 0.31f,
                z = 0.002f,
                depth = 0.008f,
            ),
    )

/** How far over the paper the page panels float, so they never sink into it. */
private const val PAGE_LIFT_METERS = 0.002f

/** The book's root node in the export, which the page panels hang from. */
private const val BOOK_ROOT = "Journal_C"

/** The book's root node of [diary] — or one of its copies — or null if the export has none. */
internal fun bookRootOf(diary: Entity): Entity? = diary.findEntity(BOOK_ROOT)

/** The two pages, and where each falls in the spread coordinates text, ink and stickers use. */
internal enum class PageSide(val spreadOffset: Float) {
    Left(0f),
    Right(1f),
}

/** The opened page meshes' footprint — across, and down the page — in meters. */
internal const val PAGE_WIDTH_METERS = 0.43f
internal const val PAGE_HEIGHT_METERS = 0.538f

private const val TAG = "JournalPages"

/**
 * Hangs [panel] on the book model for [side], where [placement] puts that page in the book's root
 * node — so it rides along with everything the book does. `HomeVolume` shows it only while the book
 * is open.
 */
internal fun attachPageSurface(
    diary: Entity,
    side: PageSide,
    panel: AttachmentPanelComponent,
    placement: PagePlacement,
): Entity {
    val root =
        diary.findEntity(BOOK_ROOT)
            ?: diary.also { Log.w(TAG, "'$BOOK_ROOT' not found; hanging the pages from the model") }
    val surface =
        Entity().apply {
            setName("PageSurface_${side.name}")
            components.set(panel)
            components[TransformComponent::class.java]?.apply {
                setPosition(if (side == PageSide.Left) placement.left else placement.right)
                setEulerAngles(placement.rotation)
            }
        }
    root.addChild(surface)
    return surface
}

/**
 * Gives the open book something a pinch can take hold of: invisible box colliders framing the
 * pages (see [PagePlacement.grip]), under one parent hung on the book's root node like the page
 * panels, so they scale with the book. The paper itself has no collider, so taps and gaze on the
 * pages always reach the page panels. `HomeVolume` enables the grip only while the book is open.
 */
internal fun attachBookGrip(diary: Entity, placement: PagePlacement): Entity {
    val root = diary.findEntity(BOOK_ROOT) ?: diary
    val grip = Entity().apply { setName("BookGrip") }
    placement.grip.forEachIndexed { i, (center, size) ->
        grip.addChild(
            Entity().apply {
                setName("BookGrip_$i")
                components[TransformComponent::class.java]?.setPosition(center)
                components.set(InteractableComponent())
                components.set(
                    CollisionComponent(
                        collisionShape = listOf(ShapeResource.createBox(size)),
                        physicsMaterial = PhysicsMaterialResource(),
                    )
                )
            }
        )
    }
    root.addChild(grip)
    return grip
}

/**
 * What one page panel shows: the photos mounted on the spread, the ink drawn on it, the text blocks
 * written on it, the stickers stuck on it and its [heading], if any (the Today page's date) — in
 * that order, bottom to top. The heading is on top so its controls (the date's arrows) get their taps before the ink
 * layer, which takes every pointer on the page while drawing.
 *
 * With the Stickers tool, a tap on a stuck sticker selects it to move, turn or remove; new ones are
 * dragged here off the Stickers panel (see StickerCarry.kt). With any tool, a tap on a sticker or a
 * text block that tool does not work with picks up the one that does, with it selected.
 *
 * With the Draw tool, a drag on the page draws a stroke — or, with the eraser on, removes every
 * stroke it passes over.
 *
 * With the Write tool, a tap on bare paper starts a block there (or ends the one being written),
 * and a tap on a block selects it for editing. With any other tool the blocks are only shown, so
 * taps are left for drawing and stickers.
 *
 * **Both pages draw every block**, each shifted by its own place in the spread, and each panel
 * clips what falls off its paper — so a block dragged across the spine shows half on each page.
 * That is also what keeps a drag alive as it crosses: the block's composable never leaves the page
 * the drag started on. Only the page holding the block's centre lets it take the keyboard; both
 * show its handle and delete button while it is selected.
 *
 * [written] is how the page is written in as it turns (see PageTransition.kt): it goes on the ink,
 * the writing, the stickers and the heading, so everything on the page comes in as it goes — the
 * stickers on a layer of their own, over the writing.
 *
 * [gazeGain] is how far a stroke drawn with gaze-pinch goes for the hand's movement, and [pinching]
 * whether a two-handed pinch has taken the pointers (see [PageInkLayer]).
 *
 * Content only — the look comes from `PanelStyle.kt`, and the state from [JournalState].
 */
@Composable
internal fun JournalPage(
    side: PageSide,
    journal: JournalState,
    lift: StickerLift,
    written: Modifier = Modifier,
    gazeGain: Float = 1f,
    pinching: () -> Boolean = { false },
    heading: (@Composable () -> Unit)? = null,
) {
    val writing = journal.tool == JournalTool.Write
    // Where each text block and sticker lies on this page, as fractions of it, so a tap made with
    // another tool can find what it landed on — and pick it up, with its own tool.
    val blockBounds = remember { mutableMapOf<Int, Rect>() }
    val stickerBounds = remember { mutableMapOf<Int, Rect>() }
    val photoBounds = remember { mutableMapOf<Int, Rect>() }
    // From the top down: stickers, then writing, then the photos everything else lies over.
    fun pickAt(at: Offset): Boolean {
        journal.stickers
            .lastOrNull { it.id != journal.liftedStickerId && stickerBounds[it.id]?.contains(at) == true }
            ?.let {
                journal.pickSticker(it.id)
                return true
            }
        journal.textBlocks
            .lastOrNull { blockBounds[it.id]?.contains(at) == true }
            ?.let {
                journal.pickBlock(it.id)
                return true
            }
        journal.photos
            .lastOrNull { photoBounds[it.id]?.contains(at) == true }
            ?.let {
                journal.pickPhoto(it.id)
                return true
            }
        return false
    }
    PageSurface(
        onTap =
            when (journal.tool) {
                JournalTool.Write -> { at -> if (!pickAt(at)) journal.tapPage(side, at.x, at.y) }
                // Stickers arrive by being dragged off the panel; a tap on bare paper only lets go
                // of the selected one.
                JournalTool.Stickers -> { at -> if (!pickAt(at)) journal.deselectSticker() }
                // Photos arrive from the panel's "Add a photo"; a tap on bare paper only lets go of
                // the selected one.
                JournalTool.Photos -> { at -> if (!pickAt(at)) journal.deselectPhoto() }
                // The ink layer takes every pointer, and hands its taps to [pickAt].
                JournalTool.Draw -> null
            },
    ) {
        Box(modifier = Modifier.fillMaxSize().then(written)) {
            // Photos first, stuck to the paper: the ink and the writing go over them.
            journal.photos.forEach { photo ->
                key("photo", photo.id) {
                    PagePhoto(
                        file = photo.file,
                        frame = photo.frame,
                        aspect = photo.aspect,
                        rotation = photo.rotation,
                        selected = journal.selectedPhotoId == photo.id,
                        interactive = journal.tool == JournalTool.Photos,
                        onSelect = { journal.selectPhoto(photo.id) },
                        onGestureStart = journal::checkpoint,
                        onMove = { dx, dy -> journal.movePhoto(photo.id, dx, dy) },
                        onRotate = { degrees -> journal.rotatePhoto(photo.id, degrees) },
                        onDelete = { journal.deletePhoto(photo.id) },
                        developing = photo.id in journal.developing,
                        onDeveloped = { journal.developed(photo.id) },
                        modifier =
                            Modifier.atPageFraction(photo.x - side.spreadOffset, photo.y, photo.width)
                                .keepBounds(photoBounds, photo.id),
                    )
                }
            }
            PageInkLayer(
                strokes = journal.strokes,
                spreadOffset = side.spreadOffset,
                drawing = journal.tool == JournalTool.Draw && !journal.erasing,
                erasing = journal.tool == JournalTool.Draw && journal.erasing,
                penColor = journal.ink.color,
                penWidth = journal.nib.widthFraction * journal.medium.widthScale,
                penMedium = journal.medium,
                onStroke = { points -> journal.addStroke(side, points) },
                onEraseStart = journal::checkpoint,
                onErase = { at -> journal.eraseAt(side, at.x, at.y) },
                drying = journal.drying,
                erased = journal.erased,
                onDried = journal::dried,
                onSoakedAway = journal::soakedAway,
                onTap = { at -> pickAt(at) },
                gazeGain = gazeGain,
                pinching = pinching,
            )
            journal.textBlocks.forEach { block ->
                key(block.id) {
                    PageTextBlock(
                        text = block.text,
                        fontFamily = block.handwriting.fontFamily,
                        fontWeight = block.handwriting.fontWeight,
                        fontSize = block.size.fontSize,
                        lineHeight = block.size.lineHeight,
                        ink = block.ink.color,
                        selected = journal.selectedBlockId == block.id,
                        editable = writing && block.side == side,
                        showControls = writing,
                        onTextChange = { journal.editText(block.id, it) },
                        onSelect = { journal.select(block.id) },
                        onDelete = { journal.delete(block.id) },
                        onMove = { dx, dy -> journal.moveBlock(block.id, dx, dy) },
                        rotation = block.rotation,
                        onRotate = { degrees -> journal.rotateBlock(block.id, degrees) },
                        onGestureStart = journal::checkpoint,
                        onDone = journal::deselect,
                        modifier =
                            Modifier.atPageFraction(
                                    block.x - side.spreadOffset,
                                    block.y,
                                    TEXT_BLOCK_WIDTH,
                                )
                                .keepBounds(blockBounds, block.id),
                    )
                }
            }
        }
        // Stickers last, so they sit on top of the ink and the writing.
        Box(modifier = Modifier.fillMaxSize().then(written)) {
            journal.stickers.forEach { placed ->
                key("sticker", placed.id) {
                    PageSticker(
                        art = painterResource(placed.sticker.art),
                        name = uiString(placed.sticker.label),
                        rotation = placed.rotation,
                        selected = journal.selectedStickerId == placed.id,
                        // Shown in the hand instead — but kept here, invisible, because the drag that
                        // carries it lives on this composable and would die with it.
                        lifted = journal.liftedStickerId == placed.id,
                        interactive = journal.tool == JournalTool.Stickers,
                        onSelect = { journal.selectSticker(placed.id) },
                        onGestureStart = journal::checkpoint,
                        onRotate = { degrees -> journal.rotateSticker(placed.id, degrees) },
                        onDelete = { journal.deleteSticker(placed.id) },
                        onLiftStart = { lift.start(placed) },
                        onLift = { step -> lift.drag(side, step) },
                        onLiftEnd = lift.end,
                        modifier =
                            Modifier.atPageFraction(
                                    placed.x - side.spreadOffset,
                                    placed.y,
                                    STICKER_SIZE,
                                )
                                .keepBounds(stickerBounds, placed.id),
                        fresh = placed.id in journal.stuck,
                        seed = placed.id * 3.7f,
                        onSettled = { journal.settled(placed.id) },
                    )
                }
            }
        }
        heading?.let { PrintedHeading(written, it) }
    }
}

/** Keeps where this lies on its page, as fractions of the page, in [into] under [id]. */
private fun Modifier.keepBounds(into: MutableMap<Int, Rect>, id: Int): Modifier =
    onGloballyPositioned { coordinates ->
        val page = coordinates.findRootCoordinates().size
        if (page.width == 0 || page.height == 0) return@onGloballyPositioned
        val box = coordinates.boundsInRoot()
        into[id] =
            Rect(box.left / page.width, box.top / page.height, box.right / page.width, box.bottom / page.height)
    }

/**
 * A page's heading — the date and the prompt — printed by the book: in the paper like the rest of
 * what it prints, and written in with the page.
 */
@Composable
private fun PrintedHeading(written: Modifier, heading: @Composable () -> Unit) {
    PrintedPage(written) { heading() }
}

/**
 * A journal page as it was — [pages], a day the book has turned away from — drawn to be seen going
 * (see PageTransition.kt): everything on it as [JournalPage] draws it, with nothing selected and
 * nothing to take input.
 */
@Composable
internal fun FrozenJournalPage(
    side: PageSide,
    pages: PagesSnapshot,
    heading: (@Composable () -> Unit)? = null,
) {
    PageSurface(onTap = null) {
        pages.photos.forEach { photo ->
            key("photo", photo.id) {
                PagePhoto(
                    file = photo.file,
                    frame = photo.frame,
                    aspect = photo.aspect,
                    rotation = photo.rotation,
                    selected = false,
                    interactive = false,
                    onSelect = {},
                    onGestureStart = {},
                    onMove = { _, _ -> },
                    onRotate = {},
                    onDelete = {},
                    modifier = Modifier.atPageFraction(photo.x - side.spreadOffset, photo.y, photo.width),
                )
            }
        }
        PageInkLayer(
            strokes = pages.strokes,
            spreadOffset = side.spreadOffset,
            drawing = false,
            erasing = false,
            penColor = Color.Unspecified,
            penWidth = 0f,
            onStroke = {},
            onEraseStart = {},
            onErase = {},
        )
        pages.textBlocks.forEach { block ->
            key(block.id) {
                PageTextBlock(
                    text = block.text,
                    fontFamily = block.handwriting.fontFamily,
                    fontWeight = block.handwriting.fontWeight,
                    fontSize = block.size.fontSize,
                    lineHeight = block.size.lineHeight,
                    ink = block.ink.color,
                    selected = false,
                    editable = false,
                    showControls = false,
                    onTextChange = {},
                    onSelect = {},
                    onDelete = {},
                    onMove = { _, _ -> },
                    rotation = block.rotation,
                    onRotate = {},
                    onGestureStart = {},
                    onDone = {},
                    modifier =
                        Modifier.atPageFraction(block.x - side.spreadOffset, block.y, TEXT_BLOCK_WIDTH),
                )
            }
        }
        pages.stickers.forEach { placed ->
            key("sticker", placed.id) {
                PageSticker(
                    art = painterResource(placed.sticker.art),
                    name = uiString(placed.sticker.label),
                    rotation = placed.rotation,
                    selected = false,
                    lifted = false,
                    interactive = false,
                    onSelect = {},
                    onGestureStart = {},
                    onRotate = {},
                    onDelete = {},
                    onLiftStart = {},
                    onLift = {},
                    onLiftEnd = {},
                    modifier =
                        Modifier.atPageFraction(placed.x - side.spreadOffset, placed.y, STICKER_SIZE),
                )
            }
        }
        heading?.let { PrintedHeading(Modifier, it) }
    }
}

/** What the sticker in the hand shows while it is carried to the diary: its ghost, or nothing. */
@Composable
internal fun CarriedStickerPanel(sticker: Sticker?, rotation: Float) {
    sticker?.let { StickerGhost(painterResource(it.art), uiString(it.label), rotation) }
}

/**
 * What a page does when one of its stickers is dragged: lift it into the hand, carry it — each
 * step in pixels of the page the drag started on — and let it go. Lives in `HomeVolume`, which
 * owns the sticker in the hand (see StickerCarry.kt).
 */
internal class StickerLift(
    val start: (PlacedSticker) -> Unit,
    val drag: (PageSide, Offset3D) -> Unit,
    val end: (cancelled: Boolean) -> Unit,
)
