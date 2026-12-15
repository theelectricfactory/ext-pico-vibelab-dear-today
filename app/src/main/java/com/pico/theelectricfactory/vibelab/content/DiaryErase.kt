package com.pico.theelectricfactory.vibelab.content

import android.graphics.Bitmap
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/*
 * The diary erased, in 3D: once its pages have soaked away (on the page panels, in HomeVolume) and
 * it has closed, the book spins on itself, faster and faster, rising a little, and vanishes into a
 * whirl of its own dust — which slows, spreads and fades after it. The book's spin and the dust run
 * on one clock, started together, so the dust is thickest as the book goes. The sound (Sfx.Discard)
 * is made to the same clock: its puff lands on VANISH_AT.
 */

/**
 * Spins [diary], closed, about the vertical through [pivot] — a point in the book's own frame, its
 * middle — ever faster, rising [RISE_METERS], and from [VANISH_AT] shrinks it to nothing with a
 * last small swell. Returns once it has gone: hidden, and put back as it was for the next diary.
 */
internal suspend fun spinAway(diary: Entity, pivot: Vector3) {
    val transform = diary.components[TransformComponent::class.java] ?: return
    val parent = diary.getParent() ?: return
    val position = transform.position
    val rotation = transform.quaternion
    val scale = transform.scaleVector
    val center = diary.convertPositionTo(pivot, parent)
    val start = System.nanoTime()
    while (true) {
        val t = (System.nanoTime() - start) / 1e9f
        val gone = ((t - VANISH_AT) / VANISH_SECONDS).coerceIn(0f, 1f)
        val size = ((1f - gone) * (1f - gone) * (1f + 3f * gone)).coerceAtLeast(MIN_SIZE)
        val rise = RISE_METERS * smooth(0f, VANISH_END, t)
        transform.setQuaternion(Quat(Vector3.UP, Math.toRadians(turn(t).toDouble()).toFloat()) * rotation)
        transform.setScaleVector(scale * size)
        transform.setPosition(position)
        // The book turns and shrinks about its origin, which is not its middle: moved back so the
        // pivot stays where it was, it turns on itself instead of swinging round.
        val drifted = diary.convertPositionTo(pivot, parent)
        transform.setPosition(position + (center - drifted) + Vector3(0f, rise, 0f))
        if (gone >= 1f) break
        delay(FRAME_MS)
    }
    diary.enabled = false
    transform.setPosition(position)
    transform.setQuaternion(rotation)
    transform.setScaleVector(scale)
}

/** How far the book has turned at [t] seconds into [spinAway], in degrees: ever faster. */
private fun turn(t: Float): Float {
    val k = (t / VANISH_END).coerceAtMost(1f)
    return SPIN_DEGREES * k * k
}

/**
 * How far round the dust has been carried at [t] seconds, in degrees — the book's turn while it
 * spins; once it has gone, the speed it had then, dying away over [DUST_SLOWING_SECONDS].
 */
private fun whirled(t: Float): Float {
    if (t <= VANISH_END) return turn(t)
    val speed = 2f * SPIN_DEGREES / VANISH_END
    return SPIN_DEGREES + speed * DUST_SLOWING_SECONDS * (1f - exp(-(t - VANISH_END) / DUST_SLOWING_SECONDS))
}

/**
 * The dust the erased diary vanishes into: a cloud of soft, ragged puffs billowing larger as they
 * go, and fine motes of dust through it, circling the book's vertical as it spins — carried round
 * more slowly than it, drawn in as it speeds up — thickest as it goes, then flung out wider,
 * slowing, rising and fading. Unlit quads, moved by hand, as the shelf moves its books.
 */
internal class DustWhirl {
    /** The parent of every mote; add it to the scene once. [play] puts it where the book is. */
    val root = Entity().apply { setName("DustWhirl") }

    private val motes = mutableListOf<Mote>()

    private class Mote(
        val entity: Entity,
        val material: UnlitMaterial,
        /** Its distance from the vertical, its height and its angle round it, at the start. */
        val orbit: Float,
        val height: Float,
        val angle: Float,
        /** How much of the book's turn it is carried round by. */
        val carried: Float,
        val tumble: Float,
        /** Its size, and how much larger it billows over its life. */
        val size: Float,
        val billow: Float,
        val delay: Float,
        val end: Float,
        val peak: Float,
    )

    /**
     * Makes the motes, with nothing showing. Their textures and their one shared quad are made off
     * the main thread: making a mesh on it can stall waiting for the runtime.
     */
    suspend fun build() {
        val dot = withContext(Dispatchers.Default) { TextureResource.create(softDot()).apply { toGlobal() } }
        val puffs =
            withContext(Dispatchers.Default) {
                (0 until PUFF_LOOKS).map { TextureResource.create(cloudPuff(it)).apply { toGlobal() } }
            }
        val quad = withContext(Dispatchers.IO) { MeshResource.createPlane(1f, 1f).apply { toGlobal() } }
        val random = Random(11)
        repeat(WHIRL_PUFF_COUNT + WHIRL_DUST_COUNT) { i ->
            val isPuff = i < WHIRL_PUFF_COUNT
            val material =
                UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
                    setBaseColorTexture(if (isPuff) puffs[i % PUFF_LOOKS] else dot)
                    setBaseColor(
                        if (isPuff) CLOUD_COLORS[random.nextInt(CLOUD_COLORS.size)]
                        else DUST_COLORS[random.nextInt(DUST_COLORS.size)]
                    )
                    setOpacity(0f)
                    setDepthWrite(false)
                }
            val entity = ModelEntity(quad, material)
            root.addChild(entity)
            motes +=
                if (isPuff) {
                    // The cloud gathers close round the book, thickening up to the moment it goes.
                    Mote(
                        entity = entity,
                        material = material,
                        orbit = 0.05f + random.nextFloat() * 0.22f,
                        height = (random.nextFloat() - 0.5f) * 0.42f,
                        angle = random.nextFloat() * 360f,
                        carried = 0.2f + random.nextFloat() * 0.25f,
                        tumble = (random.nextFloat() - 0.5f) * 50f,
                        size = 0.07f + random.nextFloat() * 0.09f,
                        billow = 0.8f + random.nextFloat() * 0.9f,
                        delay = DUST_FROM + random.nextFloat() * (VANISH_AT - DUST_FROM - 0.2f),
                        end = VANISH_END + 0.6f + random.nextFloat() * 1.1f,
                        peak = 0.16f + random.nextFloat() * 0.18f,
                    )
                } else {
                    Mote(
                        entity = entity,
                        material = material,
                        orbit = 0.12f + random.nextFloat() * 0.24f,
                        height = (random.nextFloat() - 0.5f) * 0.55f,
                        angle = random.nextFloat() * 360f,
                        carried = 0.3f + random.nextFloat() * 0.3f,
                        tumble = 0f,
                        size = 0.003f + random.nextFloat() * random.nextFloat() * 0.007f,
                        billow = 0f,
                        delay = DUST_FROM + random.nextFloat() * DUST_SPREAD,
                        end = VANISH_END + 0.4f + random.nextFloat() * 1.1f,
                        peak = 0.45f + random.nextFloat() * 0.5f,
                    )
                }
        }
        root.enabled = false
    }

    /**
     * Whirls the dust round [center], in the coordinates of [root]'s parent, on the clock
     * [spinAway] started at the same moment; returns once the last mote has faded.
     */
    suspend fun play(center: Vector3) {
        if (motes.isEmpty()) return
        root.components[TransformComponent::class.java]?.setPosition(center)
        root.enabled = true
        val start = System.nanoTime()
        val last = motes.maxOf { it.end }
        val hidden = BooleanArray(motes.size)
        while (true) {
            val t = (System.nanoTime() - start) / 1e9f
            // Drawn in towards the book as it speeds up, flung out once it has gone.
            val pull = 1f - WHIRL_PULL * smooth(0f, VANISH_AT, t)
            val fling = 1f + WHIRL_FLING * smooth(VANISH_AT, VANISH_END + 1.2f, t)
            // A brief brightening as the book goes into it.
            val flare = 1f + DUST_FLARE * sin(PI.toFloat() * smooth(VANISH_AT - 0.1f, VANISH_END + 0.3f, t))
            val turned = whirled(t)
            motes.forEachIndexed { i, mote ->
                val alpha =
                    smooth(mote.delay, mote.delay + DUST_FADE_IN, t) *
                        (1f - smooth(mote.end - DUST_FADE_OUT, mote.end, t)) *
                        mote.peak *
                        flare
                // Nothing to show: left as it is, once it is out of sight.
                if (alpha <= 0f) {
                    if (!hidden[i]) mote.material.setOpacity(0f)
                    hidden[i] = true
                    return@forEachIndexed
                }
                hidden[i] = false
                mote.material.setOpacity(alpha.coerceAtMost(1f))
                val a = Math.toRadians((mote.angle + mote.carried * turned).toDouble())
                val r = mote.orbit * pull * fling
                val seconds = (t - mote.delay).coerceAtLeast(0f)
                mote.entity.components[TransformComponent::class.java]?.apply {
                    setPosition(
                        Vector3(
                            r * cos(a).toFloat(),
                            mote.height + DUST_RISE * seconds,
                            r * sin(a).toFloat(),
                        )
                    )
                    setEulerAngles(EulerAngles(0f, 0f, (mote.angle + mote.tumble * seconds) % 360f))
                    val age = ((t - mote.delay) / (mote.end - mote.delay)).coerceIn(0f, 1f)
                    setScaleVector(Vector3(mote.size * (1f + mote.billow * age)))
                }
            }
            if (t >= last) break
            delay(FRAME_MS)
        }
        root.enabled = false
    }
}

/**
 * The book's spin: [SPIN_DEGREES] in all, ever faster, by [VANISH_END]. It starts shrinking at
 * [VANISH_AT] — where Sfx.Discard puffs, timed to the same moment — and is gone
 * [VANISH_SECONDS] later, having risen [RISE_METERS] on the way.
 */
private const val SPIN_DEGREES = 1440f
private const val VANISH_AT = 1.5f
private const val VANISH_SECONDS = 0.4f
private const val VANISH_END = VANISH_AT + VANISH_SECONDS
private const val RISE_METERS = 0.05f

/** A scale a little above nothing: the renderer and the colliders are spared a zero scale. */
private const val MIN_SIZE = 0.001f

/** How many puffs of cloud and motes of dust the whirl is made of, and how many looks of puff. */
private const val WHIRL_PUFF_COUNT = 40
private const val WHIRL_DUST_COUNT = 50
private const val PUFF_LOOKS = 4

/** The cloud's colours: paper dust, warm and pale — linear, multiplied into the puff. */
private val CLOUD_COLORS =
    listOf(
        Color4(0.93f, 0.9f, 0.85f, 1f),
        Color4(0.86f, 0.82f, 0.76f, 1f),
        Color4(0.97f, 0.95f, 0.91f, 1f),
    )

/**
 * A puff of cloud: soft all round, its edge and its body broken up by noise — look [seed] of
 * [PUFF_LOOKS] — so overlapping puffs read as one billowing cloud, not as discs.
 */
private fun cloudPuff(seed: Int): Bitmap {
    val size = 96
    val random = Random(seed * 31 + 5)
    val lattice = FloatArray(LATTICE * LATTICE) { random.nextFloat() }
    fun noise(x: Float, y: Float): Float {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val fx = x - xi
        val fy = y - yi
        fun at(i: Int, j: Int) = lattice[(j.mod(LATTICE)) * LATTICE + i.mod(LATTICE)]
        val sx = fx * fx * (3 - 2 * fx)
        val sy = fy * fy * (3 - 2 * fy)
        val top = at(xi, yi) + (at(xi + 1, yi) - at(xi, yi)) * sx
        val bottom = at(xi, yi + 1) + (at(xi + 1, yi + 1) - at(xi, yi + 1)) * sx
        return top + (bottom - top) * sy
    }
    val pixels = IntArray(size * size) { i ->
        val x = (i % size + 0.5f) / size * 2 - 1
        val y = (i / size + 0.5f) / size * 2 - 1
        val n = 0.55f * noise(x * 2.2f + 4f, y * 2.2f + 4f) + 0.3f * noise(x * 4.6f + 9f, y * 4.6f + 9f) +
            0.15f * noise(x * 9f + 2f, y * 9f + 2f)
        // The edge pushed in and out by the noise, then softened all the way in.
        val d = sqrt(x * x + y * y) + (n - 0.5f) * 0.55f
        val a = (1f - smooth(0.05f, 0.95f, d)).let { it * it } * (0.55f + 0.45f * n)
        ((a * 255).toInt().coerceIn(0, 255) shl 24) or 0xFFFFFF
    }
    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        isPremultiplied = false
        setPixels(pixels, 0, size, 0, 0, size, size)
    }
}

/** The side of the noise lattice the puffs are drawn from; it wraps. */
private const val LATTICE = 16

/**
 * The motes come in from [DUST_FROM] seconds into the spin, over [DUST_SPREAD], each fading in over
 * [DUST_FADE_IN] and out over [DUST_FADE_OUT], rising [DUST_RISE] m/s all the while.
 */
private const val DUST_FROM = 0.3f
private const val DUST_SPREAD = 0.9f
private const val DUST_FADE_IN = 0.35f
private const val DUST_FADE_OUT = 0.8f
private const val DUST_RISE = 0.025f

/** How much nearer the dust is drawn as the book speeds up, and how much wider it is flung after. */
private const val WHIRL_PULL = 0.3f
private const val WHIRL_FLING = 0.9f

/** How much brighter the dust flares as the book goes into it. */
private const val DUST_FLARE = 0.5f

/** How quickly the dust's whirl dies away once the book has gone, in seconds. */
private const val DUST_SLOWING_SECONDS = 0.6f

private const val FRAME_MS = 16L

/** Warm motes in the light — linear colour, multiplied into a soft white dot. */
internal val DUST_COLORS =
    listOf(
        Color4(1f, 0.93f, 0.78f, 1f),
        Color4(1f, 0.86f, 0.62f, 1f),
        Color4(0.98f, 0.97f, 0.92f, 1f),
    )

internal fun smooth(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}

/** A round, soft-edged white dot: a mote, out of focus. */
internal fun softDot(): Bitmap {
    val size = 32
    val pixels = IntArray(size * size) { i ->
        val x = (i % size + 0.5f) / size * 2 - 1
        val y = (i / size + 0.5f) / size * 2 - 1
        val d = sqrt(x * x + y * y)
        val a = (1f - smooth(0.15f, 1f, d)).let { it * it }
        ((a * 255).toInt() shl 24) or 0xFFFFFF
    }
    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        isPremultiplied = false
        setPixels(pixels, 0, size, 0, 0, size, size)
    }
}
