package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3
import kotlin.math.sqrt
import kotlin.math.sign
import com.pico.spatial.core.math.EulerAngles

/** How small the user can pinch the open diary, relative to its authored size. */
private const val MIN_DIARY_ZOOM = 0.7f

/**
 * How large the user can pinch the open diary, relative to its authored size. The volume clips
 * whatever leaves its walls, and the panels around the book move out as it grows — raise this only
 * as far as they still fit.
 */
private const val MAX_DIARY_ZOOM = 1.4f

/** How much of the way to a pinch's aim the book goes each step. 1 = all the way, no smoothing. */
private const val PINCH_SMOOTHING = 0.35f

/**
 * The open diary's pinch zoom, and the panels that keep their distance from its edges as it changes.
 *
 * Everything hung on the diary (the page panels and what is on them, the tabs, the tap targets)
 * scales with it for free. The panels live beside it in the SpatialView's root instead, so each one
 * registered with [follow] is pushed out along its own direction by however much the book's edge on
 * that side has moved — or pulled in as it shrinks. The book scales about its own origin, the centre
 * of the open spread, so each edge moves by its half-extent times the change in zoom.
 *
 * Writes transforms directly, no Compose state in the loop — [zoom] and [target] are state only to
 * be read, by the tour (Tutorial.kt). Must run on the main thread.
 */
internal class DiaryZoom(
    private val diary: Entity,
    /** The open book's footprint at its authored size, in meters, as the panels are laid out. */
    private val halfWidth: Float,
    private val halfHeight: Float,
) {
    private class Follower(
        val entity: Entity,
        val base: Vector3,
        val direction: Vector3,
        val pitch: Float?,
        val pitchPerMeter: Float,
    )

    private val authoredScale: Vector3 =
        diary.components[TransformComponent::class.java]?.scaleVector ?: Vector3(1f)
    private val followers = mutableListOf<Follower>()
    private val riders = mutableListOf<Pair<Entity, Vector3>>()

    /** Current size relative to the authored one, within [MIN_DIARY_ZOOM]..[MAX_DIARY_ZOOM]. */
    var zoom by mutableFloatStateOf(1f)
        private set

    /**
     * Where a pinch in progress is taking the book: [aim] eases [zoom] towards it, and [settle]
     * lands it there when the hands let go.
     */
    var target by mutableFloatStateOf(1f)
        private set

    /**
     * Keeps [entity], laid out at [base] for the authored book, clear of it: it moves by
     * [direction] times however far the book's edge that way has moved — (−1, 0, 0) follows the
     * left edge, (0, 1, 0) the top one; a z part brings it forward as the book grows, by that much
     * of the book's half-width. Shrinking reverses it.
     *
     * With a [pitch], it is also tipped about its horizontal axis, in degrees — negative tips its top
     * back, so a panel below the eye looks up at the user — and by [pitchPerMeter] more for every
     * meter the zoom has pushed it out (less as it is pulled back in).
     */
    fun follow(
        entity: Entity,
        base: Vector3,
        direction: Vector3,
        pitch: Float? = null,
        pitchPerMeter: Float = 0f,
    ) {
        followers += Follower(entity, base, direction, pitch, pitchPerMeter)
        place(followers.last())
    }

    /**
     * Scales [entity] along with the book without moving it — something that stands for an object
     * on the paper while it is somewhere else, like the sticker being carried.
     */
    fun scaleAlong(entity: Entity) {
        val scale = entity.components[TransformComponent::class.java]?.scaleVector ?: Vector3(1f)
        riders += entity to scale
        entity.components[TransformComponent::class.java]?.scaleVector = scale * zoom
    }

    /**
     * One step of a pinch: the book is taken towards [next] a part of the way, [PINCH_SMOOTHING] —
     * so the hands' tremor, and any one reading that comes in off, eases out instead of showing.
     */
    fun aim(next: Float) {
        target = next.coerceIn(MIN_DIARY_ZOOM, MAX_DIARY_ZOOM)
        apply(zoom + (target - zoom) * PINCH_SMOOTHING)
    }

    /** The pinch is over: the book lands on where it was being taken. */
    fun settle() = apply(target)

    private fun apply(scale: Float) {
        val next = scale.coerceIn(MIN_DIARY_ZOOM, MAX_DIARY_ZOOM)
        if (next == zoom) return
        zoom = next
        diary.components[TransformComponent::class.java]?.scaleVector = authoredScale * zoom
        followers.forEach(::place)
        riders.forEach { (entity, scale) ->
            entity.components[TransformComponent::class.java]?.scaleVector = scale * zoom
        }
    }

    private fun place(follower: Follower) {
        val grow = zoom - 1f
        val push =
            Vector3(
                follower.direction.x * halfWidth * grow,
                follower.direction.y * halfHeight * grow,
                // Towards the user, in step with the book's width: the side panels come forward
                // as it grows.
                follower.direction.z * halfWidth * grow,
            )
        val transform = follower.entity.components[TransformComponent::class.java] ?: return
        transform.position = follower.base + push
        follower.pitch?.let { pitch ->
            // How far it has been pushed, out (+) or back in (−).
            val moved = sqrt(push.x * push.x + push.y * push.y + push.z * push.z) * sign(grow)
            transform.setEulerAngles(EulerAngles(pitch + follower.pitchPerMeter * moved, 0f, 0f))
        }
    }
}
