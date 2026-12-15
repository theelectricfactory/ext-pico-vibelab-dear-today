package com.pico.theelectricfactory.vibelab.content

import androidx.compose.ui.geometry.Offset
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlin.math.abs
import kotlinx.coroutines.delay

/*
 * Dragging a sticker off the Stickers panel and onto the diary.
 *
 * The same idea as the kanban's sticky notes being carried to a board: the thing in the hand is a 3D
 * entity moved straight from the drag's deltas, and whether it lands is decided by where it is when
 * it is let go — over a page's paper it sticks there, anywhere else it goes back to where it came
 * from. The difference is where the drag starts: on a tile of a 2D panel rather than on the entity,
 * so the tile's `detectSpatialDragGesture` drives an entity that only exists for the drag.
 *
 * **Over a page, the pages draw it**, where it would land, and the entity is hidden. A see-through
 * panel lying over the pages hides whatever page panel the renderer draws after it behind its
 * transparent corners — at some distances and spots, the strips along the gutter (JournalPages.kt) —
 * so the stretch of page around the sticker would go blank. Nothing 3D floats over the paper.
 */

/** How far in front of the panel the carried sticker floats, so it never sinks into the glass. */
internal const val CARRY_LIFT_METERS = 0.02f

/**
 * The way the user looks at the book, in the volume's frame: straight in from the front. A sticker
 * is over a page when the page is behind it, seen this way — at any depth.
 */
private val VIEW_DEPTH = Vector3(0f, 0f, 1f)

/** How far above the paper a sticker lifted off a page flies back to, if it is let go over none. */
private const val SNAP_LIFT_METERS = 0.01f

/** How long a sticker let go in the air takes to fly back to its tile. */
private const val RETURN_MILLIS = 250L
private const val RETURN_FRAME_MILLIS = 16L

/** How long the emptied panel stays up when it is put away, so it is drawn empty before it hides. */
private const val PUT_AWAY_MILLIS = 150L

/**
 * The sticker in the hand: one entity, shown only while a drag is under way, carrying a panel
 * with the sticker's ghost (see `CarriedStickerPanel`).
 *
 * Positions are in the volume's frame — the frame the side panels are placed in — so a drag can
 * start from a tile's spot on the Stickers panel. [onOver] hears where it would land each time it
 * moves — a page and the spot on it, or null — so the pages can draw it there.
 */
internal class StickerCarrier(private val onOver: (Pair<PageSide, Offset>?) -> Unit) {
    private var entity: Entity? = null
    private var home = Vector3(0f, 0f, 0f)
    private var homeRotation = Quat.identity()

    /** Where the hand has carried it — what the drag moves, whether or not it is lying on a page. */
    private var hand = home

    /** Where it is actually shown, which differs from [hand] while it lies on a page. */
    private var at = home

    /** Counts the drags, so putting one away does not hide the next if it starts meanwhile. */
    private var drags = 0

    /** Takes over [carrier], an entity already in the scene holding the ghost's panel. */
    fun attach(carrier: Entity) {
        entity = carrier.apply { enabled = false }
    }

    /** Shows the sticker at [from], the spot of the tile it was picked off. */
    fun pickUp(from: Vector3) {
        drags++
        home = from
        homeRotation = Quat.identity()
        hand = from
        place(from)
        show(null)
    }

    /**
     * Lifts the sticker off [surface] — one of [pages] — from [local], its centre in the surface's
     * frame (meters, +Y up the page). The hand starts on the paper, so it is drawn just where it
     * was; just over there is also where it flies back to if it is let go over no page.
     */
    fun pickUpFromPage(surface: Entity, local: Vector3, pages: Map<PageSide, Entity>) {
        val parent = entity?.getParent() ?: return
        drags++
        home = surface.convertPositionTo(Vector3(local.x, local.y, SNAP_LIFT_METERS), parent)
        homeRotation = surface.convertRotationTo(Quat.identity(), parent)
        hand = surface.convertPositionTo(Vector3(local.x, local.y, 0f), parent)
        place(hand, homeRotation)
        show(dropTarget(pages))
    }

    /**
     * Like [move], for a drag that started on a panel lying in [frame]'s plane — a page — rather
     * than one facing the user: [delta] is in that frame (meters), so it is turned into the
     * volume's before the sticker follows it.
     */
    fun moveIn(frame: Entity, delta: Vector3, pages: Map<PageSide, Entity>) {
        val parent = entity?.getParent() ?: return
        val origin = frame.convertPositionTo(Vector3(0f, 0f, 0f), parent)
        val moved = frame.convertPositionTo(delta, parent)
        move(Vector3(moved.x - origin.x, moved.y - origin.y, moved.z - origin.z), pages)
    }

    /**
     * Follows the hand by [delta], in meters. Over the paper of one of [pages] the page draws it
     * where it would land, at the book's tilt, so it can be seen there before it is let go;
     * anywhere else it stands facing the user.
     */
    fun move(delta: Vector3, pages: Map<PageSide, Entity>) {
        hand = Vector3(hand.x + delta.x, hand.y + delta.y, hand.z + delta.z)
        val over = dropTarget(pages)
        // Hidden over a page, so left where it is: every transform written makes every panel redraw.
        if (over == null) place(hand) else at = hand
        show(over)
    }

    /** Shows the entity while the sticker is over no page; over one ([over]), the page draws it. */
    private fun show(over: Pair<PageSide, Offset>?) {
        val off = over == null
        entity?.let { if (it.enabled != off) it.enabled = off }
        onOver(over)
    }

    /**
     * Where the sticker would land if let go now: the page whose paper it is over, and the spot on
     * it as fractions of the page (across, then down) — or null if it is over no page.
     *
     * Each page surface ([pages]) is a panel lying in its entity's XY plane, centred on its origin,
     * with the top of the page towards +Y. Bringing the sticker's position into that frame makes the
     * test a plain rectangle check, at any tilt or scale of the book.
     */
    fun dropTarget(pages: Map<PageSide, Entity>): Pair<PageSide, Offset>? {
        val (side, _, local) = pageUnder(pages) ?: return null
        return side to Offset(local.x / PAGE_WIDTH_METERS + 0.5f, 0.5f - local.y / PAGE_HEIGHT_METERS)
    }

    /**
     * The page whose paper the sticker is over, its surface, and the spot on the paper it is over,
     * in the surface's frame — seen from the front ([VIEW_DEPTH]), whatever its depth. The pages lie
     * tilted back and the hand carries the sticker at the panel's depth, so a sticker over the foot
     * of a page, or over the far page, is well off the paper's plane; only where it shows counts.
     */
    private fun pageUnder(pages: Map<PageSide, Entity>): Triple<PageSide, Entity, Vector3>? {
        val parent = entity?.getParent() ?: return null
        for ((side, surface) in pages) {
            val local = surface.convertPositionFrom(hand, parent)
            val origin = surface.convertPositionFrom(Vector3(0f, 0f, 0f), parent)
            val toward = surface.convertPositionFrom(VIEW_DEPTH, parent) - origin
            // Seen edge on, a page is under nothing.
            if (abs(toward.z) < 1e-4f) continue
            // Along the line of sight onto the paper's plane (z = 0 in its frame).
            val along = -local.z / toward.z
            val onPaper = Vector3(local.x + toward.x * along, local.y + toward.y * along, 0f)
            val inside = abs(onPaper.x) <= PAGE_WIDTH_METERS / 2 && abs(onPaper.y) <= PAGE_HEIGHT_METERS / 2
            if (inside) return Triple(side, surface, onPaper)
        }
        return null
    }

    /**
     * The drag is over and the hand let go of the sticker — its panel already emptied: shows the
     * empty panel at [spot], off the pages, long enough for it to be drawn so, then hides it. A
     * hidden panel comes back showing the last frame it was drawn with: hidden with the sticker
     * on it, the next drag would show that sticker for its first frames.
     */
    suspend fun putAway(spot: Vector3) {
        val drag = drags
        onOver(null)
        place(spot)
        entity?.enabled = true
        delay(PUT_AWAY_MILLIS)
        if (drag == drags) entity?.enabled = false
    }

    /** Let go over no page: eases back to its tile; [putAway] is what hides it after. */
    suspend fun flyHome() {
        show(null)
        val from = at
        val start = System.nanoTime()
        while (true) {
            val t = ((System.nanoTime() - start) / 1e6f / RETURN_MILLIS).coerceAtMost(1f)
            // Ease out: quick to leave the hand, gentle into the slot.
            val k = 1f - (1f - t) * (1f - t)
            place(
                Vector3(
                    from.x + (home.x - from.x) * k,
                    from.y + (home.y - from.y) * k,
                    from.z + (home.z - from.z) * k,
                ),
                homeRotation,
            )
            if (t >= 1f) break
            delay(RETURN_FRAME_MILLIS)
        }
    }

    /** Shows it at [position], turned by [rotation] — facing the user unless lying on a page. */
    private fun place(position: Vector3, rotation: Quat = Quat.identity()) {
        at = position
        entity?.components?.get(TransformComponent::class.java)?.apply {
            setPosition(position)
            setQuaternion(rotation)
        }
    }
}
