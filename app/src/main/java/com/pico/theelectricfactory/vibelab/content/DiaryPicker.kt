package com.pico.theelectricfactory.vibelab.content

import android.util.Log
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TAG = "DiaryPicker"

/** Name prefix of each small diary's tap target; see [diaryPickOf]. */
private const val PICK_TARGET_PREFIX = "DiaryPick_"

/** MyScene's light; every copy carries one, and only the first keeps it on. */
private const val SCENE_LIGHT = "DirectionalLight"

/** The index of the small diary a tap target belongs to, or null if [entity] is not one. */
internal fun diaryPickOf(entity: Entity): Int? =
    entity.getName().removePrefix(PICK_TARGET_PREFIX).takeIf { it != entity.getName() }?.toIntOrNull()

/**
 * The shelf the app starts on: one small closed diary per [DiaryCover], in a grid. The user picks
 * one, it grows into the diary's place, and there it hands over to the real diary — dressed in the
 * same cover — which opens.
 *
 * The small diaries are clones of the real one, taken before it gets its tap target and page panels,
 * so each is just the closed book plus a tap target of its own. Each owns its materials, so each can
 * wear its own cover; they show up as the exported book and change as their textures load.
 *
 * Once [start]ed they idle — each bobs up and down and sways from side to side, out of step with
 * its neighbours — but each stays hidden until [dress] has put its cover on, then pops in, growing
 * from nothing with a bounce. Covers load one at a time, so the books appear one after another.
 *
 * After a pick the small diaries are only hidden ([hide]), not thrown away: choosing another diary
 * from the Settings page brings them back ([shrink]) — the picked one shrinks back into its place,
 * and the others pop in again.
 */
internal class DiaryPicker {
    /** The parent of every small diary; add it to the scene once. */
    val shelf = Entity().apply { setName("DiaryShelf") }

    private var copies: List<Entity> = emptyList()
    private var home: Vector3 = Vector3(0f)
    private var homeScale: Vector3 = Vector3(1f)
    private var homeRotation: Quat = Quat.identity()

    /** Each small diary's place in the grid, which it bobs about. */
    private var slots: List<Vector3> = emptyList()

    /** Each small diary's current sway, in degrees, so the picked one can turn back from it. */
    private var sways = FloatArray(0)

    /** When each small diary pops in, in seconds on [clock]; null until it is dressed. */
    private var appearAt = arrayOfNulls<Float>(0)

    /**
     * When each small diary's idle starts easing in, in seconds on [clock] — as it pops in, or as
     * the picked one lands back in its place, so neither starts mid-swing.
     */
    private var idleFrom = FloatArray(0)

    /** Which small diaries wear their cover already. */
    private var dressed = BooleanArray(0)

    /** Which small diaries have started popping in since they were last set to — for [onPop]. */
    private var popped = BooleanArray(0)

    /** Called as each small diary starts popping in. */
    var onPop: () -> Unit = {}

    /** The small diary last picked, while the real diary stands in for it. */
    private var picked: Int? = null

    /**
     * The one diary shown on its own when the app opens straight onto the diary picked last time —
     * already where the real one opens and its size, idling there; null while the whole shelf is out.
     */
    private var solo: Int? = null

    /** The time base of the pop-ins and the idle, from [fill]. */
    private var clock = 0L

    private fun now(): Float = (System.nanoTime() - clock) / 1e9f

    private var motion: Job? = null

    /**
     * Fills the shelf from [diary], already placed where it will open. The grid is centred on
     * [center], in meters. With [solo], only that one comes out — the diary picked last time — alone,
     * already full size in the real diary's place, without the pop-in; the rest stay hidden until
     * [shrink] brings the whole shelf out.
     */
    fun fill(diary: Entity, center: Vector3, solo: Int? = null) {
        this.solo = solo
        val transform = diary.components[TransformComponent::class.java] ?: return
        home = transform.position
        homeScale = transform.scaleVector
        homeRotation = transform.quaternion
        val rows = (PICKER_COUNT + PICKER_COLUMNS - 1) / PICKER_COLUMNS
        slots =
            (0 until PICKER_COUNT).map { i ->
                Vector3(
                    center.x + (i % PICKER_COLUMNS - (PICKER_COLUMNS - 1) / 2f) * PICKER_SPACING_X,
                    center.y + ((rows - 1) / 2f - i / PICKER_COLUMNS) * PICKER_SPACING_Y,
                    center.z,
                )
            }
        sways = FloatArray(PICKER_COUNT)
        appearAt = arrayOfNulls(PICKER_COUNT)
        idleFrom = FloatArray(PICKER_COUNT)
        dressed = BooleanArray(PICKER_COUNT)
        popped = BooleanArray(PICKER_COUNT)
        clock = System.nanoTime()
        copies =
            (0 until PICKER_COUNT).mapNotNull { i ->
                val copy = diary.clone(Entity.CloneOptions(recursive = true))
                if (copy == null) Log.w(TAG, "Could not clone '${diary.getName()}'")
                copy?.apply {
                    enabled = true
                    // One light is enough for the whole shelf: the first diary's — or, alone, its.
                    if (i != (solo ?: 0)) findEntity(SCENE_LIGHT)?.enabled = false
                    // Nothing to see until [dress] has put its cover on and it pops in.
                    components[TransformComponent::class.java]?.apply {
                        setPosition(slots[i])
                        setScaleVector(homeScale * MIN_SCALE)
                    }
                    addDiaryTapTarget(this, name = PICK_TARGET_PREFIX + i)
                    shelf.addChild(this)
                }
            }
    }

    /**
     * Pops the small diaries in and keeps them idling, frame by frame on [scope], until a pick
     * ([grow]) or [clear] stops it.
     */
    fun start(scope: CoroutineScope) {
        motion?.cancel()
        motion =
            scope.launch {
                while (true) {
                    val seconds = now()
                    copies.forEachIndexed { i, copy -> pose(i, copy, seconds) }
                    delay(FRAME_MS)
                }
            }
    }

    /** Where small diary [i] is at [seconds] on [clock]: hidden, popping in, then bobbing and swaying. */
    private fun pose(i: Int, copy: Entity, seconds: Float) {
        val transform = copy.components[TransformComponent::class.java] ?: return
        val from = appearAt[i]
        if (from != null && seconds >= from && !popped[i]) {
            popped[i] = true
            onPop()
        }
        val appear = if (from == null) 0f else ((seconds - from) / APPEAR_SECONDS).coerceIn(0f, 1f)
        val idle =
            if (from == null) 0f else ((seconds - idleFrom[i]) / APPEAR_SECONDS).coerceIn(0f, 1f)
        val phase = i * IDLE_PHASE_STEP
        val bob = sin(2f * PI.toFloat() * seconds / BOB_SECONDS + phase) * BOB_METERS * idle
        sways[i] = sin(2f * PI.toFloat() * seconds / SWAY_SECONDS + phase) * SWAY_DEGREES * idle
        val slot = if (i == solo) home else slots[i]
        transform.setPosition(Vector3(slot.x, slot.y + bob, slot.z))
        transform.setQuaternion(yawed(sways[i]))
        val size =
            when {
                // Last time's diary pops in as the others do, but at its own size.
                i == solo -> easeOutBack(appear).coerceAtLeast(MIN_SCALE)
                else -> (PICKER_SCALE * easeOutBack(appear)).coerceAtLeast(MIN_SCALE)
            }
        transform.setScaleVector(homeScale * size)
    }

    /**
     * Seconds until every small diary out, or on its way out, has finished popping in — 0 once
     * they all have.
     */
    fun secondsUntilIn(): Float {
        val last = appearAt.filterNotNull().maxOrNull() ?: return 0f
        return (last + APPEAR_SECONDS - now()).coerceAtLeast(0f)
    }

    /** The authored rotation, turned [degrees] about the vertical. */
    private fun yawed(degrees: Float): Quat =
        Quat(Vector3.UP, Math.toRadians(degrees.toDouble()).toFloat()) * homeRotation

    /** The cover of the small diary at [index] on the shelf. */
    fun coverAt(index: Int): DiaryCover = DiaryCover.entries[index]

    /**
     * Dresses each small diary not yet dressed in its cover, one at a time, as their textures load,
     * and lets each pop in once it has it on — at least [APPEAR_STAGGER_SECONDS] after the one
     * before, so books whose textures were already loaded still come one by one.
     */
    suspend fun dress(textures: DiaryCoverTextures) {
        var last = -APPEAR_STAGGER_SECONDS
        copies.forEachIndexed { i, copy ->
            if (dressed[i]) return@forEachIndexed
            // Alone at the centre: the others wait, undressed, for the whole shelf.
            if (solo != null && i != solo) return@forEachIndexed
            copy.wearCover(textures.load(coverAt(i)))
            dressed[i] = true
            last = maxOf(now(), last + APPEAR_STAGGER_SECONDS)
            appearAt[i] = last
            popped[i] = false
            idleFrom[i] = last
        }
    }

    /**
     * Hides every small diary but [index] and grows that one from its place on the shelf into the
     * real diary's — at its size [zoom] times the authored one, as pinched — returning once it is
     * there.
     */
    suspend fun grow(index: Int, zoom: Float = 1f) {
        motion?.cancel()
        val chosen = copies.getOrNull(index) ?: return
        picked = index
        copies.forEachIndexed { i, copy -> if (i != index) copy.enabled = false }
        // The shelf's light may have gone with a hidden copy; the chosen one carries it on.
        chosen.findEntity(SCENE_LIGHT)?.enabled = true
        val transform = chosen.components[TransformComponent::class.java] ?: return
        val from = transform.position
        val fromScale = transform.scaleVector
        val toScale = homeScale * zoom
        val fromSway = sways[index]
        val start = System.nanoTime()
        while (true) {
            val t = ((System.nanoTime() - start) / 1e9f / GROW_SECONDS).coerceAtMost(1f)
            val k = t * t * (3f - 2f * t)
            transform.setPosition(from + (home - from) * k)
            transform.setScaleVector(fromScale + (toScale - fromScale) * k)
            // Turns back to face the user as it comes, landing in the real diary's pose.
            transform.setQuaternion(yawed(fromSway * (1f - k)))
            if (t >= 1f) break
            delay(FRAME_MS)
        }
    }

    /** The book's root node of the small diary at [index] — where the page panels hang on a book. */
    fun bookRootAt(index: Int): Entity? = copies.getOrNull(index)?.let(::bookRootOf)

    /** Hides the picked small diary too, once the real diary has taken over in its pose. */
    fun hide() {
        picked?.let { copies.getOrNull(it)?.enabled = false }
    }

    /**
     * The way back to the shelf, [grow] reversed: the picked small diary — shown again in the real
     * diary's pose, at the real diary's size [zoom] times the authored one — shrinks back into its
     * place on the shelf and resumes its idle, and the others pop in again around it, one after
     * another. Returns once the picked one is in place; the idle runs on [scope].
     */
    suspend fun shrink(scope: CoroutineScope, zoom: Float = 1f) {
        val index = picked ?: return
        val chosen = copies.getOrNull(index) ?: return
        val transform = chosen.components[TransformComponent::class.java] ?: return
        // Back to the whole shelf, even if it started with this one alone.
        solo = null
        val fromScale = homeScale * zoom
        transform.setPosition(home)
        transform.setScaleVector(fromScale)
        transform.setQuaternion(homeRotation)
        chosen.enabled = true
        val slot = slots[index]
        val slotScale = homeScale * PICKER_SCALE
        val start = System.nanoTime()
        while (true) {
            val t = ((System.nanoTime() - start) / 1e9f / GROW_SECONDS).coerceAtMost(1f)
            val k = t * t * (3f - 2f * t)
            transform.setPosition(home + (slot - home) * k)
            transform.setScaleVector(fromScale + (slotScale - fromScale) * k)
            if (t >= 1f) break
            delay(FRAME_MS)
        }
        val back = now()
        // Already in: it shrank back into its place.
        appearAt[index] = back - APPEAR_SECONDS
        popped[index] = true
        idleFrom[index] = back
        popIn(scope, except = index, from = back + APPEAR_STAGGER_SECONDS)
    }

    /**
     * The way back to the shelf when the picked diary is gone for good (erased): nothing comes back
     * from the real diary's place — every small diary, the picked one too, pops in again in its own
     * place, one after another, as on the first launch.
     */
    fun bringBack(scope: CoroutineScope) {
        motion?.cancel()
        solo = null
        popIn(scope, except = null, from = now())
    }

    /**
     * Pops every small diary but [except] in again, one after another from [from], and sets the
     * shelf idling on [scope].
     */
    private fun popIn(scope: CoroutineScope, except: Int?, from: Float) {
        // One light for the shelf, as at the start: the first small diary's.
        copies.forEachIndexed { i, copy -> copy.findEntity(SCENE_LIGHT)?.enabled = i == 0 }
        var last = from - APPEAR_STAGGER_SECONDS
        copies.forEachIndexed { i, copy ->
            if (i == except) return@forEachIndexed
            copy.components[TransformComponent::class.java]?.setScaleVector(homeScale * MIN_SCALE)
            copy.enabled = true
            // The undressed ones pop in when [dress] gets to them.
            if (dressed[i]) {
                last += APPEAR_STAGGER_SECONDS
                appearAt[i] = last
                popped[i] = false
                idleFrom[i] = last
            } else {
                appearAt[i] = null
            }
        }
        picked = null
        start(scope)
    }
}

/** How many small diaries — one per cover — and in how many columns. */
private val PICKER_COUNT = DiaryCover.entries.size
private const val PICKER_COLUMNS = 4

/** The small diaries' size, as a fraction of the real one. */
private const val PICKER_SCALE = 0.3f

/** Centre-to-centre distance between small diaries, in meters. A closed book is about 0.41 × 0.56. */
private const val PICKER_SPACING_X = 0.2f
private const val PICKER_SPACING_Y = 0.24f

/**
 * The pop-in: each book takes [APPEAR_SECONDS] to grow from nothing, overshooting its size before
 * settling — [APPEAR_OVERSHOOT] is how much: 0 is none, 2.2 peaks about 15% over. It waits for its
 * cover's textures, and comes at least [APPEAR_STAGGER_SECONDS] after the one before it.
 */
private const val APPEAR_SECONDS = 0.6f
private const val APPEAR_STAGGER_SECONDS = 0.15f
private const val APPEAR_OVERSHOOT = 2.2f

/** A scale a little above nothing: the renderer and the colliders are spared a zero scale. */
private const val MIN_SCALE = 0.001f

/** The idle: a bob of ±[BOB_METERS] every [BOB_SECONDS], and a sway of ±[SWAY_DEGREES]. */
private const val BOB_METERS = 0.012f
private const val BOB_SECONDS = 3f
private const val SWAY_DEGREES = 25f
private const val SWAY_SECONDS = 5f

/** How far out of step each book idles from the one before it, in radians of the cycle. */
private const val IDLE_PHASE_STEP = 0.9f

/** Eases 0→1 past 1 and back — the bounce of the pop-in. */
private fun easeOutBack(t: Float): Float {
    val u = t - 1f
    return 1f + (APPEAR_OVERSHOOT + 1f) * u * u * u + APPEAR_OVERSHOOT * u * u
}

/** How long the chosen diary takes to grow into place, in seconds. */
private const val GROW_SECONDS = 0.8f

private const val FRAME_MS = 16L
