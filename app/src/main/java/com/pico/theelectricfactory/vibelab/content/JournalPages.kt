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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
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
 * The see-through panels that lie on the open diary's pages — where the writing, the ink and the
 * stickers go.
 *
 * Same pattern as the kanban's sticky-note labels: `attachmentPanelComponent`s sized in meters to
 * match the paper, on child entities of the book model so they ride along with everything the book
 * does — its tilt, its scale, wherever it is put. `HomeVolume` shows them only while the book is
 * open.
 *
 * **A page is several panels** ([PagePanel]): the paper is flat for most of its width, then curves
 * down into the gutter, and a panel is always flat. So each page is a wide flat panel, reaching a
 * little way into the curve, and two narrow strips down towards the spine, each tilted ([PagePlacement.leftPaper],
 * [PagePlacement.rightPaper]). Every panel lays out the whole page and shows its own stretch of it
 * ([pageWindow]), so what is on the page keeps its place and size, and runs on from one panel to
 * the next.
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
    /**
     * How the paper lies across each page: points (across the page from its left edge as a fraction
     * of its width, then how far below the flat paper in meters), in order across, from one edge to
     * the other. Between each two the page has a flat panel ([PagePanel]) — the paper is a cylinder
     * along the spine, the same all the way up the page, so a panel only needs to tilt about Y.
     */
    val leftPaper: List<Pair<Float, Float>>,
    val rightPaper: List<Pair<Float, Float>>,
) {
    /** The panels [side]'s page is made of, in order across it. */
    fun panels(side: PageSide): List<PagePanel> =
        (if (side == PageSide.Left) leftPaper else rightPaper).zipWithNext().mapIndexed { i, (from, to) ->
            PagePanel(side, i, from.first, to.first, from.second, to.second)
        }
}

/**
 * One flat panel of a page: the stretch of it across [from]…[to] (fractions of the page's width,
 * from its left edge), lying from [dropFrom] to [dropTo] below the flat paper (meters, negative) —
 * flat where the paper is, tilted along the gutter's curve. [index] tells it from the page's others.
 */
internal data class PagePanel(
    val side: PageSide,
    val index: Int,
    val from: Float,
    val to: Float,
    val dropFrom: Float,
    val dropTo: Float,
) {
    private val across: Float
        get() = (to - from) * PAGE_WIDTH_METERS

    /** How wide the panel is, in meters: across the tilt, so a little wider than the stretch it shows. */
    val widthMeters: Float
        get() = hypot(across, dropTo - dropFrom)

    /**
     * How much wider the panel is than the stretch of page it shows: what it shows is stretched by
     * this across it, so that, tilted, it still covers just that stretch seen from over the page.
     */
    val stretch: Float
        get() = widthMeters / across

    /** Its centre in the page's frame (see [attachPageSurface]): the middle of its stretch, at its drop. */
    val center: Vector3
        get() = Vector3(((from + to) / 2 - 0.5f) * PAGE_WIDTH_METERS, 0f, (dropFrom + dropTo) / 2)

    /** Its turn about the page's up axis, in degrees, so its edges lie on the paper at its drops. */
    val yawDegrees: Float
        get() = Math.toDegrees(atan2(-(dropTo - dropFrom), across).toDouble()).toFloat()

    /**
     * Whether something whose left edge is at [x] (a fraction across the page) is this panel's to
     * hold: the one thing on the page only one panel may do — take the keyboard.
     */
    fun holds(x: Float): Boolean {
        val at = x.coerceIn(0f, 1f)
        return at >= from && (at < to || to >= 1f)
    }
}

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
 *
 * Towards the spine both top sheets curve down, 3.4 cm by the gutter, starting some 15 cm out
 * (fitted to the evaluated mesh: the skeleton posed at frame 42, the "Curl" keys at 1). The page's
 * flat panel reaches well into the curve — to where the paper has dropped 5.5 mm, the 85% of the
 * left page and 15% of the right — and two strips, flatter than the paper, carry it on to the
 * spine. So the panels float over the curve rather than follow it: 6 mm over the paper where the
 * flat panel ends, 7 mm at the next seam, 14 mm at the spine. Few, wide panels on purpose — the
 * system lights a control looked at only on the panel the gaze lands on, so a control across a
 * seam lights up cut in two (see [flatStretch]).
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
        // 0 is the outer edge on the left page, the spine on the right.
        leftPaper = listOf(0f to 0f, 0.8507f to 0f, 0.93f to -0.008f, 1f to -0.02f),
        rightPaper = listOf(0f to -0.02f, 0.07f to -0.008f, 0.1519f to 0f, 1f to 0f),
    )

/**
 * The stretch of [side]'s page its flat panel shows, as fractions of the page's width from its
 * left edge. Anything that lights up when looked at keeps inside it: the system lights a control
 * only on the panel the gaze lands on, so one across a seam lights up cut in two.
 */
internal fun flatStretch(side: PageSide): ClosedFloatingPointRange<Float> =
    EDITOR_PAGE_PLACEMENT.panels(side).maxBy { it.to - it.from }.let { it.from..it.to }

/** How far over the paper the page panels float, so they never sink into it. */
private const val PAGE_LIFT_METERS = 0.002f

/** The book's root node in the export, which the page panels hang from. */
private const val BOOK_ROOT = "Journal_C"

/** The book's root node of [diary] — or one of its copies — or null if the export has none. */
internal fun bookRootOf(diary: Entity): Entity? = diary.findEntity(BOOK_ROOT)

/**
 * The two pages, and where each falls in the spread coordinates text, ink and stickers use.
 *
 * [underRibbon] is the strip of the page the ribbon lies over, across it as fractions of the page's
 * width from the spine — on the right page only ([RIBBON_FROM]…[RIBBON_TO]). Whatever is written,
 * drawn or stuck in it goes under the ribbon; on either side of it, it shows. The panel itself still
 * covers the whole page, and everything on it keeps its place and size.
 */
internal enum class PageSide(val spreadOffset: Float, val underRibbon: ClosedFloatingPointRange<Float>?) {
    Left(0f, null),
    Right(1f, RIBBON_FROM..RIBBON_TO),
}

/** The opened page meshes' footprint — across, and down the page — in meters. */
internal const val PAGE_WIDTH_METERS = 0.43f
internal const val PAGE_HEIGHT_METERS = 0.538f

/**
 * Where the ribbon lies across the right page — its edge nearer the spine, then the far one — as
 * fractions of the page's width from the panel's edge at the spine. Measured from the file's last
 * frame (the ribbon's "Open" key at 1, "Lift" at 0): over the page's height the ribbon lies across
 * x 0.004…0.039 in [BOOK_ROOT]'s frame, and the right page panel starts at x −0.002 — so the ribbon
 * starts 6 mm in, not at the edge. Redo these if the ribbon is moved in the export.
 */
internal const val RIBBON_FROM = 0.007f / PAGE_WIDTH_METERS
internal const val RIBBON_TO = 0.04f / PAGE_WIDTH_METERS

private const val TAG = "JournalPages"

/**
 * Hangs [side]'s page on the book model, where [placement] puts it in the book's root node — so it
 * rides along with everything the book does: an entity lying where the flat paper is, centred on
 * the whole page, with each of its [panels] on a child, at its place and tilt along the paper (see
 * [PagePanel]). Everything that finds a spot on the page in 3D — a sticker carried to it, the
 * tour's callout — works in the returned entity's frame. `HomeVolume` shows it only while the book
 * is open.
 */
internal fun attachPageSurface(
    diary: Entity,
    side: PageSide,
    panels: List<Pair<PagePanel, AttachmentPanelComponent>>,
    placement: PagePlacement,
): Entity {
    val root =
        diary.findEntity(BOOK_ROOT)
            ?: diary.also { Log.w(TAG, "'$BOOK_ROOT' not found; hanging the pages from the model") }
    val surface =
        Entity().apply {
            setName("PageSurface_${side.name}")
            components[TransformComponent::class.java]?.apply {
                setPosition(if (side == PageSide.Left) placement.left else placement.right)
                setEulerAngles(placement.rotation)
            }
        }
    panels.forEach { (panel, component) ->
        surface.addChild(
            Entity().apply {
                setName("PagePanel_${side.name}_${panel.index}")
                components.set(component)
                components[TransformComponent::class.java]?.apply {
                    setPosition(panel.center)
                    setEulerAngles(EulerAngles(0f, panel.yawDegrees, 0f))
                }
            }
        )
    }
    root.addChild(surface)
    return surface
}

/**
 * Lays this out as the whole page, of which [panel] shows its own stretch: as wide as the page, at
 * the panel's own scale, slid so the stretch starts at the panel's edge, and stretched across by
 * [PagePanel.stretch] — on a tilted strip, so it covers just that stretch seen from over the page.
 * The page's fractions and size are the same on every panel, and taps and strokes land on the page
 * where they are on it (Compose undoes the layer's scale for the pointer).
 */
internal fun Modifier.pageWindow(panel: PagePanel): Modifier =
    layout { measurable, constraints ->
        val shown = constraints.maxWidth
        // The panel's pixels per meter, across: it is [PagePanel.widthMeters] wide.
        val whole = (shown / panel.widthMeters * PAGE_WIDTH_METERS).roundToInt()
        val page = measurable.measure(Constraints.fixed(whole, constraints.maxHeight))
        layout(shown, constraints.maxHeight) {
            page.placeWithLayer(0, 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = panel.stretch
                translationX = -panel.from * whole * panel.stretch
            }
        }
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
 * The page comes and goes as a whole as the book turns (see PageTransition.kt) — the ink, the
 * writing, the stickers on a layer of their own over it, and the heading.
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
    gazeGain: Float = 1f,
    pinching: () -> Boolean = { false },
    holds: (Float) -> Boolean = { true },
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
        hidden = side.underRibbon,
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
        val page = LocalPageCoordinates.current
        Box(modifier = Modifier.fillMaxSize()) {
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
                        // A drag or a turn moves it on its layers alone, the page left as it is
                        // (see JournalState.moveShift).
                        turn = { journal.photoTurn(photo.id) },
                        onGestureEnd = journal::endGesture,
                        modifier =
                            Modifier.atPageFraction(photo.x - side.spreadOffset, photo.y, photo.width)
                                .shiftedOnPage { journal.photoShift(photo.id) }
                                .keepBounds(photoBounds, photo.id, page),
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
                live = journal.liveInk,
            )
            journal.textBlocks.forEach { block ->
                key(block.id) {
                    PageTextBlock(
                        text = block.text,
                        fontFamily = block.handwriting.fontFamily,
                        fontWeight = block.handwriting.fontWeight,
                        fontSize = block.size.fontSize,
                        lineHeight = block.size.lineHeight,
                        textAlign = block.alignment.align,
                        ink = block.ink.color,
                        selected = journal.selectedBlockId == block.id,
                        // Only the selected block, once tapped again, takes the keyboard — on
                        // one panel of its page only. Every other block lets a tap through to the
                        // page, which picks it (pickAt).
                        editable =
                            writing &&
                                block.side == side &&
                                holds(block.x - side.spreadOffset) &&
                                journal.selectedBlockId == block.id &&
                                journal.typing,
                        showControls = writing,
                        onTextChange = { journal.editText(block.id, it) },
                        onSelect = { journal.select(block.id) },
                        onDelete = { journal.delete(block.id) },
                        // Kept from running off the bottom of the page by its height, as laid out,
                        // and from wrapping at the page's edge by its width.
                        onMove = { dx, dy ->
                            val bounds = blockBounds[block.id]
                            journal.moveBlock(block.id, dx, dy, bounds?.height ?: 0f, bounds?.width ?: 0f)
                        },
                        rotation = block.rotation,
                        onRotate = { degrees -> journal.rotateBlock(block.id, degrees) },
                        onResize = { dw, shown, aspect -> journal.resizeBlock(block.id, dw, shown, aspect) },
                        onGestureStart = journal::startBlockGesture,
                        turn = { journal.blockTurn(block.id) },
                        onGestureEnd = journal::endGesture,
                        modifier =
                            Modifier.atPageFraction(
                                    block.x - side.spreadOffset,
                                    block.y,
                                    // While its width handle is dragged, the width it has got to.
                                    { journal.blockWidth(block.id) ?: block.maxWidth },
                                    fit = block.autoWidth,
                                )
                                .shiftedOnPage { journal.blockShift(block.id) }
                                .keepBounds(blockBounds, block.id, page),
                        fitWidth = block.autoWidth,
                        onWidthFilled = { journal.fillWidth(block.id) },
                        top = block.y,
                        onRefuse = journal::refuseWriting,
                        onTooBigSizes = { sizes -> journal.textSizesTooBig(block.id, sizes) },
                        onTap = { journal.pickBlock(block.id) },
                    )
                }
            }
        }
        // Stickers last, so they sit on top of the ink and the writing.
        Box(modifier = Modifier.fillMaxSize()) {
            journal.stickers.forEach { placed ->
                key("sticker", placed.id) {
                    PageSticker(
                        art = uiImage(placed.sticker.art),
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
                                    placed.width,
                                )
                                .keepBounds(stickerBounds, placed.id, page),
                        fresh = placed.id in journal.stuck,
                        onSettled = { journal.settled(placed.id) },
                        turn = { journal.stickerTurn(placed.id) },
                        onGestureEnd = journal::endGesture,
                    )
                }
            }
        }
        HoveringSticker(journal, side)
        heading?.let { PrintedHeading(it) }
    }
}

/**
 * The sticker in the hand, drawn on the page where it would land while it is carried over the
 * paper — its ghost, at its size and turn. Both pages draw it, each its own share, so one over the
 * spine shows across it. Reads the spot here, so only this redraws as the hand moves.
 */
@Composable
private fun HoveringSticker(journal: JournalState, side: PageSide) {
    val sticker = journal.grabbedSticker ?: return
    val spot = journal.hoverSpot ?: return
    StickerGhost(
        uiImage(sticker.art),
        uiString(sticker.label),
        journal.grabbedRotation,
        modifier = Modifier.atPageFraction(spot.x - side.spreadOffset, spot.y, journal.grabbedSize.widthFraction),
    )
}

/**
 * Keeps where this lies on its page, as fractions of the page, in [into] under [id]: measured on
 * the page laid out ([page], see [LocalPageCoordinates]) — not the panel, which shows only a stretch
 * of it.
 */
private fun Modifier.keepBounds(into: MutableMap<Int, Rect>, id: Int, page: () -> LayoutCoordinates?): Modifier =
    onGloballyPositioned { coordinates ->
        val laidOut = page()?.takeIf { it.isAttached } ?: return@onGloballyPositioned
        val size = laidOut.size
        if (size.width == 0 || size.height == 0) return@onGloballyPositioned
        val box = laidOut.localBoundingBoxOf(coordinates)
        into[id] = Rect(box.left / size.width, box.top / size.height, box.right / size.width, box.bottom / size.height)
    }

/**
 * A page's heading — the date and the prompt — printed by the book: in the paper like the rest of
 * what it prints, and written in with the page.
 */
@Composable
private fun PrintedHeading(heading: @Composable () -> Unit) {
    PrintedPage(Modifier) { heading() }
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
    PageSurface(onTap = null, hidden = side.underRibbon) {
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
                    textAlign = block.alignment.align,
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
                    onResize = { _, _, _ -> },
                    onGestureStart = {},
                    modifier =
                        Modifier.atPageFraction(
                            block.x - side.spreadOffset,
                            block.y,
                            block.maxWidth,
                            fit = block.autoWidth,
                        ),
                    fitWidth = block.autoWidth,
                )
            }
        }
        pages.stickers.forEach { placed ->
            key("sticker", placed.id) {
                PageSticker(
                    art = uiImage(placed.sticker.art),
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
                        Modifier.atPageFraction(placed.x - side.spreadOffset, placed.y, placed.width),
                )
            }
        }
        heading?.let { PrintedHeading(it) }
    }
}

/**
 * What the sticker in the hand shows while it is carried to the diary: its ghost, or nothing. The
 * panel is a [StickerSize.L] sticker's size; a smaller one is drawn at its share of it.
 */
@Composable
internal fun CarriedStickerPanel(sticker: Sticker?, rotation: Float, size: StickerSize) {
    sticker?.let {
        StickerGhost(
            uiImage(it.art),
            uiString(it.label),
            rotation,
            scale = size.widthFraction / StickerSize.L.widthFraction,
        )
    }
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
