package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.util.Log
import com.pico.spatial.core.ecs.BlendShapeControllerComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

/*
 * The title: "Dear Today" in paper letters, a haze of warm dust, and origami cranes round it — all
 * MyScene's own, under one node (`TitleNode`: the letters and dust in `titulo_dear_today`, the cranes
 * in `Grullas`), placed in the Spatial Editor where the title rests over the book. That node is what
 * moves: it starts larger, in the middle of the volume, and the cranes come
 * in each in its own time: some fold themselves out of a sheet of paper, the rest grow out of nothing
 * already flying, and then all of them keep flapping.
 */

/** How much larger than in the scene the title starts. */
const val TITLE_START_GROWTH = 1.8f

/**
 * Where the middle of the title starts, in meters from the volume's centre — moved with BOOK_CENTER
 * (HomeVolume.kt) whenever the manifest's volume height changes.
 */
private val TITLE_START_CENTER = Vector3(0f, 0.01f, 0f)

/** How the title is turned while it is large, in degrees; it turns to the scene's own as it shrinks. */
private val TITLE_START_TURN = EulerAngles(0f, 0f, 0f)

/**
 * How long before the last crane is in the title sets off for its place, in seconds: the cranes
 * finish folding on the way.
 */
const val TITLE_SETS_OFF_EARLY = 1.5f

/** How long the title's flight to its place over the book takes, in seconds. */
private const val TITLE_FLIGHT_SECONDS = 3.2f

/*
 * In flight the title floats: it rises and falls [TITLE_HOVER_METERS] every [TITLE_HOVER_SECONDS],
 * swelling in as it sets off and dying away as it lands — never tipping: it keeps its angle all the
 * way. While it waits, large, it holds still.
 */
private const val TITLE_HOVER_METERS = 0.012f
private const val TITLE_HOVER_SECONDS = 3.4f

/*
 * Its flight home is a curve, not a straight line: out towards the user ([TITLE_FLIGHT_FORWARD]) and
 * off to one side ([TITLE_FLIGHT_SWING]) first, then in from a little above its place
 * ([TITLE_FLIGHT_LIFT]), landing softly. In meters, of the volume.
 */
private const val TITLE_FLIGHT_FORWARD = 0.22f
private const val TITLE_FLIGHT_SWING = 0.16f
private const val TITLE_FLIGHT_LIFT = 0.14f

private const val TITLE_NODE = "TitleNode"
private const val CRANES_NODE = "Grullas"

/** The crane's animation, baked out of its model into keyframes played in code. */
private const val CRANE_ANIMATION = "title/crane_animation.json"

private const val TAG = "TitleIntro"

/**
 * The title, taken out of the scene, and where the scene had it: [home], [homeRotation] and
 * [homeScale] in the volume, where it ends up over the book.
 */
internal class Title(val entity: Entity, val home: Vector3, val homeRotation: Quat, val homeScale: Vector3)

/**
 * Takes the title out of [scene], to stand in the volume on its own: the scene is the diary, hidden
 * while the shelf stands in for it and cloned into the shelf's small diaries, neither of which the
 * title should follow. Call it once the scene is placed, before it is cloned.
 */
internal fun detachTitle(scene: Entity): Title? {
    val title = scene.findEntity(TITLE_NODE)
    val transform = title?.components?.get(TransformComponent::class.java)
    val sceneTransform = scene.components[TransformComponent::class.java]
    if (title == null || transform == null || sceneTransform == null) {
        Log.e(TAG, "'$TITLE_NODE' not found in the scene")
        return null
    }
    // The scene's Root carries no transform, and the scene is not scaled yet, so the title's place
    // in the volume is the scene's plus its own.
    val home = sceneTransform.position + transform.position
    return Title(title, home, transform.quaternion, transform.scaleVector).also { title.removeFromParent() }
}

/**
 * Puts the title where it starts: [TITLE_START_GROWTH] times larger, turned [TITLE_START_TURN], with
 * what is seen of it — letters, dust and cranes, not its origin — centred on [TITLE_START_CENTER].
 * It must be in the volume already, to measure it there.
 */
internal fun Title.placeLarge() {
    val transform = entity.components[TransformComponent::class.java] ?: return
    transform.setEulerAngles(TITLE_START_TURN)
    transform.setScaleVector(homeScale * TITLE_START_GROWTH)
    transform.setPosition(home)
    val middle = entity.getVisualBounds(relativeTo = null).center
    transform.setPosition(home + TITLE_START_CENTER - middle)
}

/**
 * Holds the title still where it is for [waitSeconds], then flies it to its place over the book —
 * along a curve, floating, shrinking on the way, turning to the scene's own turn (none, as the scene
 * has it, so it keeps its angle) — and
 * returns once it has landed, having called [onSetOff] as it set off and [onHalfway] as it passed
 * halfway. Call it straight after [placeLarge].
 */
internal suspend fun Title.flyHome(waitSeconds: Float, onSetOff: () -> Unit = {}, onHalfway: () -> Unit = {}) {
    val transform = entity.components[TransformComponent::class.java] ?: return
    val from = transform.position
    val fromRotation = transform.quaternion
    val fromScale = transform.scaleVector
    // The curve's two handles: the first pulls it out and to the side, the second brings it in from
    // above and the other side, so it arrives gliding down rather than sliding across.
    val out = from + Vector3(TITLE_FLIGHT_SWING, TITLE_FLIGHT_LIFT * 0.3f, TITLE_FLIGHT_FORWARD)
    val over = home + Vector3(-TITLE_FLIGHT_SWING * 0.5f, TITLE_FLIGHT_LIFT, TITLE_FLIGHT_FORWARD * 0.5f)
    var setOff = false
    var halfway = false
    val start = System.nanoTime()
    while (true) {
        val seconds = (System.nanoTime() - start) / 1e9f
        val flight = ((seconds - waitSeconds) / TITLE_FLIGHT_SECONDS).coerceIn(0f, 1f)
        // Only in flight: it swells in as the title sets off and dies away as it lands.
        val hover = sin(PI.toFloat() * flight)
        val phase = 2f * PI.toFloat() * (seconds - waitSeconds) / TITLE_HOVER_SECONDS
        val bob = Vector3(0f, sin(phase) * TITLE_HOVER_METERS * hover, 0f)

        val along = easeInOutSine(flight)
        val place = bezier(from, out, over, home, along)
        transform.setPosition(place + bob)
        transform.setQuaternion(turnBetween(fromRotation, homeRotation, along))
        // It shrinks a little behind the move, most of it on the way in.
        val shrink = easeInOutCubic(((flight - 0.1f) / 0.9f).coerceIn(0f, 1f))
        transform.setScaleVector(lerp(fromScale, homeScale, shrink))
        if (!setOff && flight > 0f) {
            setOff = true
            onSetOff()
        }
        if (!halfway && flight >= 0.5f) {
            halfway = true
            onHalfway()
        }
        if (flight >= 1f) {
            // Landed exactly as the scene has it: no float left over.
            transform.setPosition(home)
            transform.setQuaternion(homeRotation)
            transform.setScaleVector(homeScale)
            break
        }
        delay(FRAME_INTERVAL_MS)
    }
}

// ---------------------------------------------------------------------------------------------
// The cranes
// ---------------------------------------------------------------------------------------------

/** How a crane comes in, [delay] seconds after the title shows. */
private class CraneEntrance(val delay: Float, val folds: Boolean)

/**
 * Each crane by its name in the scene: [CraneEntrance.folds] ones fold themselves out of a sheet of
 * paper (the animation from its first frame), the others grow out of nothing already flying, from a
 * frame of the flapping of their own. Four fold, picked well apart from each other — bottom left, top
 * left, bottom middle, right — and the rest grow in between them, at uneven gaps, so neither they
 * nor the sound each makes as it comes in fall into a beat. Tune the order and the timing here; a
 * crane not listed grows in.
 */
private val CRANE_ENTRANCES =
    mapOf(
        "grulla_origami_1" to CraneEntrance(delay = 0.15f, folds = true),
        "grulla_origami_8" to CraneEntrance(delay = 0.95f, folds = true),
        "grulla_origami_3" to CraneEntrance(delay = 1.35f, folds = true),
        "grulla_origami_7" to CraneEntrance(delay = 2.0f, folds = true),
        "grulla_origami" to CraneEntrance(delay = 0.42f, folds = false),
        "grulla_origami_2" to CraneEntrance(delay = 1.08f, folds = false),
        "grulla_origami_4" to CraneEntrance(delay = 1.78f, folds = false),
        "grulla_origami_5" to CraneEntrance(delay = 2.32f, folds = false),
        "grulla_origami_6" to CraneEntrance(delay = 2.6f, folds = false),
    )

/** How long a crane that does not fold takes to grow in (easing out, past full size and back), in seconds. */
private const val CRANE_POP_SECONDS = 0.8f

/*
 * The crane's animation (24 fps, frames 1–469): a sheet of paper spins in (1–9) and folds (6–22), the
 * crane takes its place (31–40) and opens out (36–48), and from 49 it flaps and sways. From 241 the
 * flapping repeats every 72 frames, and from 169 the body's sway every 96 — so each is looped on its
 * own, and the crane flies on for ever without a seam. Redo these if the animation is re-timed.
 */
private const val FOLD_SECONDS = 48f / 24f
private const val WING_LOOP_FROM = 241f
private const val WING_LOOP_FRAMES = 72f
private const val BODY_LOOP_FROM = 169f
private const val BODY_LOOP_FRAMES = 96f

private fun wingFrame(frame: Float) =
    if (frame < WING_LOOP_FROM) frame else WING_LOOP_FROM + (frame - WING_LOOP_FROM) % WING_LOOP_FRAMES

private fun bodyFrame(frame: Float) =
    if (frame < BODY_LOOP_FROM) frame else BODY_LOOP_FROM + (frame - BODY_LOOP_FROM) % BODY_LOOP_FRAMES

private const val FRAME_INTERVAL_MS = 16L

/**
 * One moving part of the crane — the sheet of paper, or the crane — over the clip, a value for
 * every frame from the first: its SkelRoot's place, turn (degrees) and scale, and its mesh's shape
 * keys.
 */
internal class PartCurves(
    val shapes: List<String>,
    val weights: List<FloatArray>,
    val positions: List<Vector3>,
    val rotations: List<Vector3>,
    val scales: List<Vector3>,
)

/** The crane's animation by part, and the timeline it is on. */
internal class CraneAnimation(
    val fps: Float,
    val firstFrame: Float,
    private val parts: Map<String, PartCurves>,
) {
    /** The curves for the mesh carrying the keys [names] — whichever part shares the most of them. */
    fun curvesFor(names: List<String>): PartCurves? =
        parts.values.maxByOrNull { curves -> curves.shapes.count { it in names } }
            ?.takeIf { curves -> curves.shapes.any { it in names } }
}

internal suspend fun loadCraneAnimation(context: Context): CraneAnimation? =
    withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject(context.assets.open(CRANE_ANIMATION).bufferedReader().use { it.readText() })
            val parts = json.getJSONObject("parts")
            CraneAnimation(
                fps = json.getDouble("fps").toFloat(),
                firstFrame = json.getDouble("firstFrame").toFloat(),
                parts = parts.keys().asSequence().associateWith { name -> partCurves(parts.getJSONObject(name)) },
            )
        }.onFailure { Log.e(TAG, "Could not read $CRANE_ANIMATION", it) }.getOrNull()
    }

private fun partCurves(part: JSONObject): PartCurves {
    val shapes = part.getJSONArray("shapes").let { a -> List(a.length()) { a.getString(it) } }
    val weights = part.getJSONArray("weights")
    fun vectors(key: String) =
        part.getJSONArray(key).let { frames ->
            List(frames.length()) { f ->
                val v = frames.getJSONArray(f)
                Vector3(v.getDouble(0).toFloat(), v.getDouble(1).toFloat(), v.getDouble(2).toFloat())
            }
        }
    return PartCurves(
        shapes = shapes,
        weights =
            List(weights.length()) { f ->
                FloatArray(shapes.size).also { frame ->
                    val keys = weights.getJSONArray(f)
                    for (k in 0 until keys.length()) {
                        val key = keys.getJSONArray(k)
                        frame[key.getInt(0)] = key.getDouble(1).toFloat()
                    }
                }
            },
        positions = vectors("position"),
        rotations = vectors("rotation"),
        scales = vectors("scale"),
    )
}

/**
 * Brings the title's cranes in and keeps them flying.
 *
 * PICO imports the crane's clip as its skeleton alone — neither the sheet's and the crane's own
 * movement (their spin, scaling in and out, the sway) nor the shape keys (the folds and the flaps)
 * play — so every frame moves each part and sets its keys here, from [CraneAnimation], on each
 * crane's own clock.
 */
internal class TitleCranes {
    private class Part(
        /** The mesh's parent, the SkelRoot the export animates. */
        val transform: TransformComponent,
        val controller: BlendShapeControllerComponent,
        /** Index into the curves' keys, for each key this mesh has. */
        val keys: List<Pair<Int, String>>,
        val curves: PartCurves,
        /** What each key was last set to, so only changes are sent. */
        val shown: FloatArray,
    )

    private class Crane(
        val root: Entity,
        val scale: Vector3,
        val entrance: CraneEntrance,
        /** The frame a crane that does not fold starts flying from. */
        val idleFrom: Float,
        val parts: List<Part>,
    )

    private var cranes: List<Crane> = emptyList()
    private var animation: CraneAnimation? = null

    /** Seconds from the start of [play] until the last crane is in. */
    val settledAfter: Float
        get() = cranes.maxOfOrNull { it.entrance.delay + if (it.entrance.folds) FOLD_SECONDS else CRANE_POP_SECONDS } ?: 0f

    /**
     * Finds the cranes in [title] and hides them until their turn. Call it as soon as the title is
     * in the volume, before it has been drawn.
     */
    fun attach(title: Entity, animation: CraneAnimation?) {
        this.animation = animation
        val flock = title.findEntity(CRANES_NODE)
        if (flock == null) {
            Log.e(TAG, "'$CRANES_NODE' not found under the title")
            return
        }
        if (animation == null) return
        flock.addBlendShapeControllers()
        cranes =
            flock.getChildren().mapIndexedNotNull { i, root ->
                val transform = root.components[TransformComponent::class.java] ?: return@mapIndexedNotNull null
                val name = root.getName()
                Crane(
                    root = root,
                    scale = transform.scaleVector,
                    entrance = CRANE_ENTRANCES[name] ?: CraneEntrance(delay = 0.4f * i, folds = false),
                    idleFrom = WING_LOOP_FROM + Random(name.hashCode()).nextFloat() * WING_LOOP_FRAMES * 3f,
                    parts = parts(root, animation),
                ).also { transform.setScaleVector(Vector3(0f)) }
            }
    }

    /**
     * Plays the cranes in, from the start — the first of them [after] seconds in, once the letters
     * and the dust are — calling [onEntrance] as each comes in, and keeps them flying until
     * cancelled.
     */
    suspend fun play(after: Float = 0f, onEntrance: () -> Unit = {}) {
        val animation = animation ?: return
        if (cranes.isEmpty()) return
        cranes.forEach { crane ->
            crane.root.components[TransformComponent::class.java]?.setScaleVector(Vector3(0f))
            crane.parts.forEach { it.shown.fill(Float.NaN) }
        }
        val entered = BooleanArray(cranes.size)
        val start = System.nanoTime()
        while (true) {
            val t = (System.nanoTime() - start) / 1e9f
            cranes.forEachIndexed { i, crane ->
                val age = t - after - crane.entrance.delay
                if (age >= 0f && !entered[i]) {
                    entered[i] = true
                    onEntrance()
                }
                pose(crane, age, animation)
            }
            delay(FRAME_INTERVAL_MS)
        }
    }

    /** Poses [crane] [age] seconds into its entrance — before it, hidden. */
    private fun pose(crane: Crane, age: Float, animation: CraneAnimation) {
        val transform = crane.root.components[TransformComponent::class.java] ?: return
        if (age < 0f) return
        val frame: Float
        if (crane.entrance.folds) {
            frame = animation.firstFrame + age * animation.fps
            // The sheet and the crane come in from nothing by themselves.
            if (transform.scaleVector.x == 0f) transform.setScaleVector(crane.scale)
        } else {
            frame = crane.idleFrom + age * animation.fps
            transform.setScaleVector(crane.scale * backOut((age / CRANE_POP_SECONDS).coerceAtMost(1f)))
        }
        val body = bodyFrame(frame) - animation.firstFrame
        val wings = wingFrame(frame) - animation.firstFrame
        crane.parts.forEach { part ->
            movePart(part, body)
            setShapeKeys(part, wings)
        }
    }

    /** Places [part]'s SkelRoot where it is [frame] frames into the clip, between baked frames. */
    private fun movePart(part: Part, frame: Float) {
        val curves = part.curves
        val (from, to, mix) = between(frame, curves.positions.size)
        part.transform.setPosition(lerp(curves.positions[from], curves.positions[to], mix))
        val turn = lerp(curves.rotations[from], curves.rotations[to], mix)
        // Only ever turned about one axis at a time in the export, so the order does not matter.
        part.transform.setEulerAngles(EulerAngles(turn.x, turn.y, turn.z))
        part.transform.setScaleVector(lerp(curves.scales[from], curves.scales[to], mix))
    }

    /** Sets [part]'s keys to their weights [frame] frames into the clip, between baked frames. */
    private fun setShapeKeys(part: Part, frame: Float) {
        val weights = part.curves.weights
        val (from, to, mix) = between(frame, weights.size)
        part.keys.forEachIndexed { k, (index, name) ->
            val weight = weights[from][index] + (weights[to][index] - weights[from][index]) * mix
            val shown = part.shown[k]
            if (shown.isNaN() || abs(weight - shown) > 1e-3f) {
                part.controller.setBlendShapeWeight(name, weight)
                part.shown[k] = weight
            }
        }
    }

    /** The baked frames either side of [frame], of [count], and how far it is from one to the other. */
    private fun between(frame: Float, count: Int): Triple<Int, Int, Float> {
        val at = frame.coerceIn(0f, (count - 1).toFloat())
        val from = floor(at).toInt()
        return Triple(from, minOf(from + 1, count - 1), at - from)
    }

    /** Every mesh at or under [entity] with shape keys, matched to its part's curves. */
    private fun parts(entity: Entity, animation: CraneAnimation): List<Part> {
        val names = entity.components[ModelComponent::class.java]?.mesh?.getBlendShapeNames()?.toList()
        val controller = entity.components[BlendShapeControllerComponent::class.java]
        val curves = names?.let { animation.curvesFor(it) }
        val transform = entity.getParent()?.components?.get(TransformComponent::class.java)
        val own =
            if (controller != null && curves != null && transform != null) {
                val keys = curves.shapes.withIndex().filter { it.value in names }.map { it.index to it.value }
                listOf(Part(transform, controller, keys, curves, FloatArray(keys.size) { Float.NaN }))
            } else emptyList()
        return own + entity.getChildren().flatMap { parts(it, animation) }
    }
}

private fun lerp(a: Vector3, b: Vector3, t: Float) = a + (b - a) * t

/**
 * [from] turned [t] of the way to [to]. The SDK's slerp divides by the sine of the angle between
 * them, so for two (nearly) equal rotations it makes a zero quaternion, which Quat refuses with an
 * exception: there, where it makes no difference, nlerp is used instead.
 */
private fun turnBetween(from: Quat, to: Quat, t: Float): Quat =
    if (abs(Quat.dot(from, to)) > 0.9995f) Quat.nlerp(from, to, t) else Quat.slerp(from, to, t)

/** The point [t] of the way along the cubic curve from [a] to [d], with handles [b] and [c]. */
private fun bezier(a: Vector3, b: Vector3, c: Vector3, d: Vector3, t: Float): Vector3 {
    val u = 1f - t
    return a * (u * u * u) + b * (3f * u * u * t) + c * (3f * u * t * t) + d * (t * t * t)
}

/** Starts and ends gently, like a breath. */
private fun easeInOutSine(t: Float): Float = (1f - cos(PI.toFloat() * t)) / 2f

private fun easeInOutCubic(t: Float): Float =
    if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).let { it * it * it } / 2f

/** Eases out past 1 and back, as the crane's own clip brings it in. */
private fun backOut(t: Float): Float {
    val s = 1.70158f
    val u = t - 1f
    return 1f + (s + 1f) * u * u * u + s * u * u
}
