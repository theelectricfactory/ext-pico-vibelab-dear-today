package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshInstancesResource
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Transform
import com.pico.spatial.core.math.Vector3
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/*
 * The title's entrance, overlapping: its letters are written in, from left to right; halfway through,
 * its dust starts to come out; halfway through that — TitleCranes — the cranes.
 *
 * The letters are revealed through their texture's alpha: the paper texture is redrawn with, in its
 * alpha, when each point of the letters arrives — a field from 1 (first) to 0 (last) — and the
 * material is put in MASKED mode, where everything under the opacity threshold is not drawn. Sliding
 * the threshold from 1 to 0 lets the letters in along that field. The UVs are a front projection of
 * the logo, so u runs across the title from left to right. Behind the letters lies a copy of them,
 * unlit and warm gold, let in a little ahead: where the letters have not come in yet it shows, so the
 * front of the reveal glows.
 *
 * The dust is a single mesh, so it cannot be moved mote by mote: it is hidden, and its motes are
 * drawn instead as GPU instances of one octahedron, in the same material. Moving thousands of
 * instances from code is far too slow (each update crosses into the runtime), so the motes come in
 * clumps of neighbours, baked ahead of time, each clump's instances laid down once and the clump moved as a
 * whole: it scales in from its middle like a puff, then breathes and drifts a little.
 */

/** How long the letters take to come in, in seconds. */
private const val REVEAL_SECONDS = 2.8f

/** How far ahead of the letters, in the field, their glowing front runs. */
private const val REVEAL_GLOW_BAND = 0.045f

/** The glowing front's colour, over the paper's own: a warm cream, a shade from the letters' own. */
private val REVEAL_GLOW = Color4(1f, 0.92f, 0.78f, 1f)

/** How far behind the letters, in meters of the volume, their glowing copy lies. */
private const val REVEAL_GLOW_DEPTH = 0.004f

/**
 * The dust starts to come out while the letters are still being painted — [DUST_START] of the way
 * through their reveal — clump by clump over [DUST_SPREAD_SECONDS], roughly following the writing
 * from left to right; each clump grows in over [DUST_POP_SECONDS], past its size and back. The cranes
 * come [CRANES_INTO_DUST] of the way through the dust's coming out.
 */
private const val DUST_START = 0.5f
private const val DUST_SPREAD_SECONDS = 1.8f
private const val DUST_POP_SECONDS = 0.6f
private const val CRANES_INTO_DUST = 0.5f

/*
 * Once in, each clump breathes — grows and shrinks round its middle by [DUST_BREATH] every
 * [DUST_BREATH_MIN_SECONDS]..[DUST_BREATH_MAX_SECONDS] — and drifts round its place by up to
 * [DUST_DRIFT], in the dust mesh's own units (about a fifth of a meter each, as the title rests).
 */
private const val DUST_BREATH = 0.12f
private const val DUST_BREATH_MIN_SECONDS = 2.5f
private const val DUST_BREATH_MAX_SECONDS = 5f
private const val DUST_DRIFT = 0.012f

/** The resolution the arrival field is worked out at, before it is stretched over the texture. */
private const val FIELD_WIDTH = 512
private const val FIELD_HEIGHT = 256

private const val LETTERS_MESH = "titulo_dear_today_letras"
private const val DUST_MESH = "titulo_dear_today_polvo"
private const val PAPER_TEXTURE = "title/titulo_dear_today_papel.png"
private const val DUST_MOTES = "title/title_dust.bin"
private const val FRAME_MS = 16L

/** A scale too small to see, but not zero, which the transform would not invert. */
private const val HIDDEN = 1e-5f
private const val TAG = "TitleEffects"

/**
 * The letters' paper texture, redrawn with the writing in its alpha, off the main thread. Reading and
 * drawing it takes a moment, so start it with the scene rather than after.
 */
internal suspend fun loadTitleWriting(context: Context): TextureResource? {
    val (pixels, size) =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = context.assets.open(PAPER_TEXTURE).use { BitmapFactory.decodeStream(it) }
                val pixels = IntArray(bitmap.width * bitmap.height)
                bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                pixels to (bitmap.width to bitmap.height)
            }.onFailure { Log.e(TAG, "Could not read $PAPER_TEXTURE", it) }.getOrNull()
        } ?: return null
    val (width, height) = size
    return withContext(Dispatchers.Default) {
        // Worked out coarse, then stretched: the field is smooth but for its fibre, which a
        // quarter of the resolution still carries.
        val field = FloatArray(FIELD_WIDTH * FIELD_HEIGHT)
        for (y in 0 until FIELD_HEIGHT) {
            for (x in 0 until FIELD_WIDTH) {
                field[y * FIELD_WIDTH + x] =
                    arrival((x + 0.5f) / FIELD_WIDTH, (y + 0.5f) / FIELD_HEIGHT).coerceIn(0f, 1f)
            }
        }
        val out = IntArray(pixels.size)
        for (y in 0 until height) {
            val fy = ((y + 0.5f) / height * FIELD_HEIGHT - 0.5f).coerceIn(0f, FIELD_HEIGHT - 1f)
            val y0 = fy.toInt()
            val y1 = minOf(y0 + 1, FIELD_HEIGHT - 1)
            val ty = fy - y0
            for (x in 0 until width) {
                val fx = ((x + 0.5f) / width * FIELD_WIDTH - 0.5f).coerceIn(0f, FIELD_WIDTH - 1f)
                val x0 = fx.toInt()
                val x1 = minOf(x0 + 1, FIELD_WIDTH - 1)
                val tx = fx - x0
                val top = field[y0 * FIELD_WIDTH + x0] * (1 - tx) + field[y0 * FIELD_WIDTH + x1] * tx
                val bottom = field[y1 * FIELD_WIDTH + x0] * (1 - tx) + field[y1 * FIELD_WIDTH + x1] * tx
                val arrives = top * (1 - ty) + bottom * ty
                val i = y * width + x
                out[i] = (pixels[i] and 0xFFFFFF) or (((1f - arrives) * 255f).toInt().coerceIn(0, 255) shl 24)
            }
        }
        val bitmap =
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
                isPremultiplied = false
                setPixels(out, 0, width, 0, 0, width, height)
            }
        TextureResource.create(bitmap).apply { toGlobal() }
    }
}

/**
 * The dust's clumps, ready to hang in the scene: one octahedron, each clump's middle and its motes
 * as instances of it, and when each clump comes out and how it breathes. Made by [loadTitleDust].
 */
internal class TitleDust(
    val octahedron: MeshResource,
    val centres: List<Vector3>,
    val instances: List<MeshInstancesResource>,
    val appears: FloatArray,
    val breathPeriods: FloatArray,
    val phases: FloatArray,
)

/**
 * Reads the dust's clumps and makes their instances, off the main thread. None of it needs the
 * scene, and reading the motes alone takes about a second, so start it with the scene rather than
 * after.
 */
internal suspend fun loadTitleDust(context: Context): TitleDust? =
    withContext(Dispatchers.IO) {
        runCatching {
            // Each clump: its middle, and its motes as x, y, z from it and radius — raw little-endian
            // floats.
            val data =
                ByteBuffer.wrap(context.assets.open(DUST_MOTES).use { it.readBytes() }).order(ByteOrder.LITTLE_ENDIAN)
            val clumps =
                List(data.getInt()) {
                    val centre = Vector3(data.getFloat(), data.getFloat(), data.getFloat())
                    centre to List(data.getInt()) { FloatArray(4) { data.getFloat() } }
                }
            val random = Random(5)
            val centres = clumps.map { it.first }
            val left = centres.minOf { it.x }
            val right = centres.maxOf { it.x }
            TitleDust(
                // One octahedron for every mote; its bounds take in the widest clump, so none is culled.
                octahedron =
                    MeshResource.createWithMeshModel(octahedron(), BoundingBox(Vector3(0f), Vector3(0.5f)), "TitleDustMote")
                        .apply { toGlobal() },
                centres = centres,
                instances =
                    clumps.mapIndexed { i, (_, motes) ->
                        val list =
                            motes.mapIndexed { k, m ->
                                MeshInstancesResource.Instance(
                                    "mote$k",
                                    Transform(Vector3(m[0], m[1], m[2]), randomTurn(random), Vector3(m[3])),
                                )
                            }
                        MeshInstancesResource.create("TitleDust$i", list).apply { toGlobal() }
                    },
                // Left to right, loosely: the writing's way, scattered.
                appears =
                    FloatArray(centres.size) {
                        val across = (centres[it].x - left) / (right - left)
                        (across * 0.6f + random.nextFloat() * 0.4f) * DUST_SPREAD_SECONDS
                    },
                breathPeriods =
                    FloatArray(centres.size) {
                        DUST_BREATH_MIN_SECONDS + random.nextFloat() * (DUST_BREATH_MAX_SECONDS - DUST_BREATH_MIN_SECONDS)
                    },
                phases = FloatArray(centres.size * 3) { random.nextFloat() * 2f * PI.toFloat() },
            )
        }.onFailure { Log.e(TAG, "Could not read $DUST_MOTES", it) }.getOrNull()
    }

private fun randomTurn(random: Random): Quat {
    val axis = Vector3(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f)
    val length = sqrt(axis.x * axis.x + axis.y * axis.y + axis.z * axis.z).coerceAtLeast(1e-3f)
    return Quat(axis / length, random.nextFloat() * 2f * PI.toFloat())
}

internal class TitleEffects private constructor(
    /** The letters' texture with the writing in its alpha; without it, they are simply there. */
    private val writing: TextureResource?,
    private val letters: PhysicallyBasedMaterial,
    private val paperTexture: TextureResource,
    private val glow: Entity,
    private val glowMaterial: UnlitMaterial,
    private val title: Entity,
) {
    /** The dust, once [addDust] has hung it; until then the letters go on without it. */
    private var dust: Dust? = null
    /** The dust's clumps, each its own entity of octahedron instances, moved as a whole. */
    private class Dust(
        val clumps: List<TransformComponent>,
        val centres: List<Vector3>,
        /** When each clump comes out, in seconds from the dust's start. */
        val appears: FloatArray,
        val breathPeriods: FloatArray,
        /** Three phases per clump: its breath, and its drift across and up. */
        val phases: FloatArray,
    )

    /** Seconds from the start of [play] until the cranes come: partway through the dust's coming out. */
    val cranesAfter: Float
        get() = dustStart + (DUST_SPREAD_SECONDS + DUST_POP_SECONDS) * CRANES_INTO_DUST

    /** When the dust starts to come out: partway through the writing, or at once without it. */
    private val dustStart: Float
        get() = if (writing == null) 0f else REVEAL_SECONDS * DUST_START

    /**
     * Hides the letters and the dust, ready for [play] to write them in. Call it before the title is
     * shown: [play] runs as a coroutine, a frame or more later, and until then the letters would
     * show whole.
     */
    fun hide() {
        reset()
        val texture = writing ?: return
        letters.setBaseColorTexture(texture)
        letters.setBlendingMode(BlendingMode.MASKED)
        letters.setOpacityThreshold(1.01f)
        glowMaterial.setBaseColorTexture(texture)
        glowMaterial.setOpacityThreshold(1.01f)
        glow.enabled = true
    }

    /**
     * Writes the letters in, then lets the dust out — calling [onDust] as it starts to — and keeps
     * it breathing until cancelled.
     */
    suspend fun play(onDust: () -> Unit = {}) {
        hide()
        val texture = writing
        val dustFrom = dustStart
        // When the dust's clock starts: on time, or — made late — when it is hung.
        var dustClock = -1f
        val start = System.nanoTime()
        var revealing = texture != null
        while (true) {
            val now = System.nanoTime()
            val seconds = (now - start) / 1e9f
            if (revealing) {
                val progress = (seconds / REVEAL_SECONDS).coerceIn(0f, 1f)
                // Eased so it sets off gently and lands gently; the front leaves no gap at either end.
                val front = progress * progress * (3f - 2f * progress)
                letters.setOpacityThreshold(1.01f - front * 1.02f)
                glowMaterial.setOpacityThreshold(1.01f - front * 1.02f - REVEAL_GLOW_BAND)
                if (progress >= 1f) {
                    restoreLetters()
                    revealing = false
                }
            }
            if (seconds >= dustFrom) {
                dust?.let { d ->
                    if (dustClock < 0f) {
                        dustClock = seconds
                        onDust()
                    }
                    moveDust(d, seconds - dustClock)
                }
            }
            delay(FRAME_MS)
        }
    }

    /**
     * Hangs [parts] — made by [loadTitleDust] — where the scene's dust mesh was, out of sight
     * until [play] lets it out. It can come while [play] is under way: the dust then comes out late.
     */
    fun addDust(parts: TitleDust) {
        val dustMesh = findMesh(title, DUST_MESH)
        dust = dustMesh?.let { makeDust(it, parts) }
        if (dust == null) Log.w(TAG, "'$DUST_MESH' not found, or its motes could not be made")
    }

    /** Back as the scene has it, but for the dust, which waits out of sight for [play]. */
    fun reset() {
        restoreLetters()
        dust?.clumps?.forEach { it.setScaleVector(Vector3(HIDDEN)) }
    }

    private fun restoreLetters() {
        letters.setBaseColorTexture(paperTexture)
        letters.setBlendingMode(BlendingMode.OPAQUE)
        glow.enabled = false
    }

    /** Every clump [seconds] after the dust started: out of sight, growing in, or breathing. */
    private fun moveDust(dust: Dust, seconds: Float) {
        val tau = 2f * PI.toFloat()
        dust.clumps.forEachIndexed { i, clump ->
            val age = seconds - dust.appears[i]
            if (age < 0f) return@forEachIndexed
            val grow = if (age < DUST_POP_SECONDS) backOut(age / DUST_POP_SECONDS) else 1f
            // The breath and the drift fade in as the clump settles, so it pops in still.
            val settle = ((age - DUST_POP_SECONDS * 0.5f) / DUST_POP_SECONDS).coerceIn(0f, 1f)
            val p = i * 3
            val breath = 1f + DUST_BREATH * settle * sin(tau * seconds / dust.breathPeriods[i] + dust.phases[p])
            val drift = DUST_DRIFT * settle
            val centre = dust.centres[i]
            clump.setPosition(
                Vector3(
                    centre.x + drift * sin(seconds * 0.9f + dust.phases[p + 1]),
                    centre.y + drift * sin(seconds * 0.7f + dust.phases[p + 2]),
                    centre.z + drift * 0.5f * sin(seconds * 0.8f + dust.phases[p]),
                )
            )
            clump.setScaleVector(Vector3(maxOf(grow * breath, HIDDEN)))
        }
    }

    companion object {
        /**
         * Finds the letters in [title] and lays the glowing copy behind them, out of sight, and
         * hides the scene's dust mesh: its clumps come later, with [addDust]. Null, with an error, if the letters are not found.
         */
        fun attach(title: Entity, writing: TextureResource?): TitleEffects? {
            val lettersMesh = findMesh(title, LETTERS_MESH)
            val letters = lettersMesh?.let { firstMaterial(it) } as? PhysicallyBasedMaterial
            if (lettersMesh == null || letters == null) {
                Log.e(TAG, "'$LETTERS_MESH' not found, or not a PBR material")
                return null
            }
            val paperTexture = letters.getBaseColorTexture().apply { toGlobal() }

            // The glowing copy: a sibling of the letters, so it sits where they do, just behind
            // them in the volume — offset in their parent's space, whatever its scale and turn.
            val glowMaterial = UnlitMaterial.create(BlendingMode.MASKED).apply { setBaseColor(REVEAL_GLOW) }
            val parent = lettersMesh.getParent() ?: title
            val back =
                parent.convertPositionFrom(Vector3(0f, 0f, -REVEAL_GLOW_DEPTH), null) -
                    parent.convertPositionFrom(Vector3(0f, 0f, 0f), null)
            val lettersTransform = lettersMesh.components[TransformComponent::class.java]
            val glow =
                ModelEntity(lettersMesh.components[ModelComponent::class.java]!!.mesh, glowMaterial).apply {
                    setName("TitleRevealGlow")
                    components[TransformComponent::class.java]?.apply {
                        setPosition((lettersTransform?.position ?: Vector3(0f)) + back)
                        lettersTransform?.let { setQuaternion(it.quaternion); setScaleVector(it.scaleVector) }
                    }
                    enabled = false
                }
            parent.addChild(glow)
            // The scene's own dust goes now, not when its clumps are hung: they may come after the
            // title is out, and it would show whole until then.
            findMesh(title, DUST_MESH)?.enabled = false

            return TitleEffects(writing, letters, paperTexture, glow, glowMaterial, title)
        }

        /** Hangs the clumps made by [loadTitleDust] where [dustMesh] — hidden by [attach] — was. */
        private fun makeDust(dustMesh: Entity, parts: TitleDust): Dust? {
            val material = firstMaterial(dustMesh) ?: return null
            val parent = dustMesh.getParent() ?: dustMesh
            val from = dustMesh.components[TransformComponent::class.java]
            // All the clumps under one entity standing where the dust mesh stood, in its space.
            val dustRoot =
                Entity().apply {
                    setName("TitleDust")
                    components[TransformComponent::class.java]?.apply {
                        from?.let { setPosition(it.position); setQuaternion(it.quaternion); setScaleVector(it.scaleVector) }
                    }
                }
            parent.addChild(dustRoot)
            val clumps =
                parts.instances.mapIndexed { i, instances ->
                    val entity =
                        ModelEntity(parts.octahedron, material).apply {
                            setName("TitleDustClump$i")
                            components[ModelComponent::class.java]?.meshInstances = instances
                            components[TransformComponent::class.java]?.apply {
                                setPosition(parts.centres[i])
                                setScaleVector(Vector3(HIDDEN))
                            }
                        }
                    dustRoot.addChild(entity)
                    entity.components[TransformComponent::class.java]!!
                }
            return Dust(clumps, parts.centres, parts.appears, parts.breathPeriods, parts.phases)
        }

        private fun firstMaterial(entity: Entity): Material? =
            entity.components[ModelComponent::class.java]?.materials?.takeIf { it.size > 0 }?.get(0)

        fun findMesh(entity: Entity, name: String): Entity? {
            if (entity.getName() == name && entity.components[ModelComponent::class.java] != null) return entity
            return entity.getChildren().firstNotNullOfOrNull { findMesh(it, name) }
        }
    }
}

/** An octahedron of radius 1, faceted: each face its own three corners, with its own normal. */
private fun octahedron(): MeshModel {
    val positions = mutableListOf<Vector3>()
    val normals = mutableListOf<Vector3>()
    for (sx in listOf(1f, -1f)) for (sy in listOf(1f, -1f)) for (sz in listOf(1f, -1f)) {
        val a = Vector3(sx, 0f, 0f)
        val b = Vector3(0f, sy, 0f)
        val c = Vector3(0f, 0f, sz)
        // Wound to face outwards whichever octant it is in.
        positions += if (sx * sy * sz > 0) listOf(a, b, c) else listOf(a, c, b)
        val n = Vector3(sx, sy, sz) / sqrt(3f)
        repeat(3) { normals += n }
    }
    return MeshModel(positions, List(positions.size) { it }, normals)
}

/**
 * When the point at [u], [v] of the letters' texture arrives, 0 (first) to 1 (last): left to right,
 * leaning a little as handwriting does, broken up by paper fibre so the front is ragged, never a
 * clean line.
 */
private fun arrival(u: Float, v: Float): Float {
    // The logo's letters span about u 0.05–0.86 and v 0.17–0.66 of the texture.
    val across = ((u - 0.05f) / 0.81f).coerceIn(0f, 1f)
    val fibre = fbm(u * 90f, v * 45f, octaves = 3)
    return across * 0.86f + (0.42f - v) * 0.06f + fibre * 0.1f
}

/** Fractal value noise, 0..1. */
private fun fbm(x: Float, y: Float, octaves: Int): Float {
    var sum = 0f
    var amplitude = 0.5f
    var frequency = 1f
    var total = 0f
    repeat(octaves) {
        sum += valueNoise(x * frequency, y * frequency) * amplitude
        total += amplitude
        amplitude *= 0.5f
        frequency *= 2.03f
    }
    return sum / total
}

private fun valueNoise(x: Float, y: Float): Float {
    val xi = floor(x).toInt()
    val yi = floor(y).toInt()
    val fx = x - xi
    val fy = y - yi
    val sx = fx * fx * (3f - 2f * fx)
    val sy = fy * fy * (3f - 2f * fy)
    val a = hash(xi, yi)
    val b = hash(xi + 1, yi)
    val c = hash(xi, yi + 1)
    val d = hash(xi + 1, yi + 1)
    return a + (b - a) * sx + (c - a) * sy + (a - b - c + d) * sx * sy
}

private fun hash(x: Int, y: Int): Float {
    var h = x * 374761393 + y * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFFFF) / 16777215f
}

/** Eases out past 1 and back. */
private fun backOut(t: Float): Float {
    val s = 1.70158f
    val u = t - 1f
    return 1f + (s + 1f) * u * u * u + s * u * u
}
