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
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * One of the diary's entrances, in 3D: dust and paper fibres drifting round the
 * book as it grows and opens. The others are on panels: the pages writing themselves in
 * (PageTransition.kt) and the watercolour bloom under the book (InkBloomPanel.kt).
 */

// ---------------------------------------------------------------------------------------------
// Dust and paper fibres
// ---------------------------------------------------------------------------------------------

/**
 * Motes of warm dust and a few curls of paper fibre drifting round the book as it grows and opens,
 * caught in the light — the dust a book lets out when it is taken down and opened. Small unlit quads
 * in a parent the app places at the book; [play] sets them off on their own, and they settle and
 * fade by themselves. (Particles from the Spatial Editor cannot be made in code; these are few
 * enough to move by hand, as the shelf moves its books.)
 */
internal class PaperDust {
    /** The parent of every mote; add it to the scene once, where the book is. */
    val root = Entity().apply { setName("PaperDust") }

    private val motes = mutableListOf<Mote>()

    private class Mote(
        val entity: Entity,
        val material: UnlitMaterial,
        val from: Vector3,
        val drift: Vector3,
        val sway: Float,
        val phase: Float,
        val delay: Float,
        val life: Float,
        val peak: Float,
        /** A fibre curl, which shows its turn; a dust mote is a round dot, so turning it shows nothing. */
        val turns: Boolean,
    )

    /**
     * Makes the motes, with nothing showing. Their textures and their one shared quad are made off
     * the main thread: making a mesh on it can stall waiting for the runtime.
     */
    suspend fun build(width: Float, height: Float) {
        val dot = withContext(Dispatchers.Default) { TextureResource.create(softDot()).apply { toGlobal() } }
        val fibre = withContext(Dispatchers.Default) { TextureResource.create(fibreCurl()).apply { toGlobal() } }
        val quad = withContext(Dispatchers.IO) { MeshResource.createPlane(1f, 1f).apply { toGlobal() } }
        val random = Random(7)
        repeat(DUST_COUNT + FIBRE_COUNT) { i ->
            val isFibre = i >= DUST_COUNT
            val size =
                if (isFibre) 0.018f + random.nextFloat() * 0.02f
                else 0.003f + random.nextFloat() * random.nextFloat() * 0.009f
            val material =
                UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
                    setBaseColorTexture(if (isFibre) fibre else dot)
                    setBaseColor(if (isFibre) FIBRE_COLOR else DUST_COLORS[random.nextInt(DUST_COLORS.size)])
                    setOpacity(0f)
                    setDepthWrite(false)
                }
            val entity = ModelEntity(quad, material)
            entity.components[TransformComponent::class.java]?.setScaleVector(Vector3(size))
            root.addChild(entity)
            // Spread round the book's footprint and a little in front, a few behind.
            val from =
                Vector3(
                    (random.nextFloat() - 0.5f) * width * 1.3f,
                    (random.nextFloat() - 0.6f) * height * 1.2f,
                    (random.nextFloat() - 0.35f) * 0.25f,
                )
            motes +=
                Mote(
                    entity = entity,
                    material = material,
                    from = from,
                    drift =
                        Vector3(
                            (random.nextFloat() - 0.5f) * 0.05f,
                            0.03f + random.nextFloat() * 0.07f,
                            (random.nextFloat() - 0.5f) * 0.03f,
                        ),
                    sway = 0.004f + random.nextFloat() * 0.012f,
                    phase = random.nextFloat() * 2 * PI.toFloat(),
                    delay = random.nextFloat() * DUST_SPREAD_SECONDS,
                    life = DUST_LIFE_SECONDS * (0.6f + random.nextFloat() * 0.8f),
                    peak = if (isFibre) 0.75f else 0.35f + random.nextFloat() * 0.55f,
                    turns = isFibre,
                )
        }
        root.enabled = false
    }

    /**
     * Lets the dust out: each mote fades in at its own moment, drifts up and sways, and fades
     * away; returns once the last has gone.
     *
     * Once a frame, and only the motes that are out: each write crosses into the runtime, and
     * moving every mote, every tick, out or not, cost the main thread for nothing. A mote is
     * hidden once as it goes, and a round one is never turned.
     */
    suspend fun play() {
        if (motes.isEmpty()) return
        root.enabled = true
        val start = withFrameNanos { it }
        val end = motes.maxOf { it.delay + it.life }
        // Which motes were out last frame, to hide each once as it goes.
        val out = BooleanArray(motes.size)
        while (true) {
            val t = (withFrameNanos { it } - start) / 1e9f
            motes.forEachIndexed { i, mote ->
                val age = (t - mote.delay) / mote.life
                if (age <= 0f || age >= 1f) {
                    if (out[i]) mote.material.setOpacity(0f)
                    out[i] = false
                    return@forEachIndexed
                }
                out[i] = true
                val fade = sin(age * PI.toFloat())
                mote.material.setOpacity(fade * fade * mote.peak)
                val seconds = t - mote.delay
                val sway = sin(seconds * 1.7f + mote.phase) * mote.sway
                mote.entity.components[TransformComponent::class.java]?.apply {
                    setPosition(
                        Vector3(
                            mote.from.x + mote.drift.x * seconds + sway,
                            mote.from.y + mote.drift.y * seconds,
                            mote.from.z + mote.drift.z * seconds + cos(seconds * 1.3f + mote.phase) * mote.sway,
                        )
                    )
                    if (mote.turns) {
                        setEulerAngles(
                            com.pico.spatial.core.math.EulerAngles(0f, 0f, (mote.phase + seconds * 25f) % 360f)
                        )
                    }
                }
            }
            if (t >= end) break
        }
        root.enabled = false
    }
}

private const val DUST_COUNT = 46
private const val FIBRE_COUNT = 7

/** Over how long the motes are let out, and how long each one lasts, in seconds. */
private const val DUST_SPREAD_SECONDS = 1.6f
private const val DUST_LIFE_SECONDS = 2.8f

/** Warm motes in the light — linear colour, multiplied into a soft white dot. */
internal val DUST_COLORS =
    listOf(
        Color4(1f, 0.93f, 0.78f, 1f),
        Color4(1f, 0.86f, 0.62f, 1f),
        Color4(0.98f, 0.97f, 0.92f, 1f),
    )
private val FIBRE_COLOR = Color4(0.93f, 0.9f, 0.84f, 1f)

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

/** A curl of paper fibre: a thin soft arc, white. */
private fun fibreCurl(): Bitmap {
    val size = 64
    val pixels = IntArray(size * size) { i ->
        val x = (i % size + 0.5f) / size * 2 - 1
        val y = (i / size + 0.5f) / size * 2 - 1
        // Distance from an S-shaped curve running corner to corner.
        val curve = 0.35f * sin(x * 3.2f)
        val d = kotlin.math.abs(y - curve - x * 0.3f)
        val along = 1f - smooth(0.6f, 1f, kotlin.math.abs(x))
        val a = (1f - smooth(0.02f, 0.07f, d)) * along
        ((a * 255).toInt().coerceIn(0, 255) shl 24) or 0xFFFFFF
    }
    return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
        isPremultiplied = false
        setPixels(pixels, 0, size, 0, 0, size, size)
    }
}
