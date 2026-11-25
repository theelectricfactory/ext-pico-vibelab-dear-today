package com.pico.theelectricfactory.vibelab.content

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Picture
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.ceil

/*
 * The shaders that make what is on the pages look like it is on paper: ink that feathers into the
 * fibres and dries darker along its edge, writing that sweeps in with a wet front, a page that
 * soaks away into the paper, and the watercolour the diary and the stickers grow out of. All AGSL, run as `RenderEffect`s on Compose graphics layers.
 *
 * Every effect breaks up along the same paper fibre ([FIBRE]), so they all look like the same sheet.
 * Noise is sampled in dp, not pixels, so the fibre is the same size on any panel and density.
 *
 * The mechanics live here; how strong each effect is — the looks, the timings — lives in
 * `PanelStyle.kt` with the rest of the look.
 */

/** Value noise, fbm and the paper's fibre, shared by every shader below. */
private const val FIBRE =
    """
    float hash12(float2 p) {
        float3 p3 = fract(float3(p.xyx) * 0.1031);
        p3 += dot(p3, p3.yzx + 33.33);
        return fract((p3.x + p3.y) * p3.z);
    }

    float vnoise(float2 p) {
        float2 i = floor(p);
        float2 f = fract(p);
        float2 u = f * f * (3.0 - 2.0 * f);
        float a = hash12(i);
        float b = hash12(i + float2(1.0, 0.0));
        float c = hash12(i + float2(0.0, 1.0));
        float d = hash12(i + float2(1.0, 1.0));
        return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
    }

    float fbm(float2 p) {
        float v = 0.0;
        float a = 0.5;
        for (int i = 0; i < 4; i++) {
            v += a * vnoise(p);
            p = float2(p.x * 1.6 - p.y * 1.2, p.x * 1.2 + p.y * 1.6) + 7.3;
            a *= 0.5;
        }
        return v / 0.9375;
    }

    // The felted fibres of cotton paper: two layers of noise, each stretched along its own slant.
    // q is in dp.
    float fibre(float2 q) {
        float2 a = float2(q.x * 0.87 + q.y * 0.5, -q.x * 0.5 + q.y * 0.87);
        float2 b = float2(q.x * 0.34 - q.y * 0.94, q.x * 0.94 + q.y * 0.34);
        return 0.5 * fbm(a * float2(0.55, 0.12)) + 0.5 * fbm(b * float2(0.5, 0.11) + 19.7);
    }
    """

/**
 * Ink sitting in the paper. What the layer drew is feathered out along the fibre by [spread] dp,
 * its edge raggedness [rough]; the ink pools deeper in its own colour where it dries along its edge
 * ([pool]); and the paper's tooth pits it ([grain]) at the edges, where the pen skipped. Solid
 * fills (a sticker in a calendar square, a swatch, today's square) keep a clean body: neither the
 * pits nor the unevenness reach where the layer is opaque all round.
 *
 * [wet] is fresh ink: still tight to the line, not yet pitted or pooled — but already the colour it
 * dries to, so what is written is never paler than what was being written. As it falls to 0 the
 * ink soaks out into the fibre and, where it pools, settles deeper along its edge — it dries.
 */
private const val INK_ON_PAPER =
    FIBRE +
        """
    uniform shader content;
    uniform float unit;
    uniform float spread;
    uniform float rough;
    uniform float pool;
    uniform float grain;
    uniform float wet;
    uniform float level;

    half4 main(float2 p) {
        half4 c = content.eval(p);
        float2 q = p / unit;
        float n = fibre(q);
        float r = spread * (1.0 - 0.45 * wet) * unit;
        half4 acc = c * 2.0;
        for (int i = 0; i < 8; i++) {
            float a = float(i) * 0.7854 + n * 2.0;
            float d = r * (0.45 + 0.9 * hash12(p + float(i) * 13.1));
            acc += content.eval(p + float2(cos(a), sin(a)) * d);
        }
        half4 soft = acc / 10.0;
        if (soft.a < 0.004) {
            return half4(0.0);
        }
        float body = float(c.a);
        // How much of a full line is around, against [level], the alpha a line has on this layer.
        float full = float(soft.a) / level;
        // Out past the line, the ink reaches as far as the fibre carries it — never past the line's
        // own alpha, so a clear line stays as clear as it was drawn.
        float t = 0.42 + 0.12 * wet + (n - 0.5) * rough * 0.6;
        float reach = smoothstep(t - 0.12, t + 0.12, full);
        float a = max(body, reach * level);
        half3 ink = body > 0.02 ? c.rgb / c.a : soft.rgb / soft.a;
        // Pooled darker along the edge: just inside the line, and in what feathered out.
        float edge = clamp((body - float(soft.a)) * 2.2, 0.0, 1.0) + clamp(a - body, 0.0, 1.0) * 0.6;
        float dark = pool * clamp(edge, 0.0, 1.0) * (1.0 - 0.7 * wet);
        // A little uneven towards the edge, as ink never lies quite flat — but not in a solid fill.
        float solid = smoothstep(0.85, 1.0, full);
        dark += 0.10 * (vnoise(q * 0.7 + 5.0) - 0.5) * (1.0 - solid);
        // Deeper in its own colour, not greyer: more pigment, as two washes of one colour over
        // each other — each channel raised to a power, which keeps the hue and saturates it,
        // where scaling the colour down would draw it towards black.
        ink = clamp(pow(max(ink, half3(0.0)), half3(1.0 + 1.6 * dark)), 0.0, 1.0);
        // The paper's tooth, where the pen skipped — at the edges only, and less while wet.
        float tooth = vnoise(q * 1.9 + 3.1) * 0.6 + vnoise(q * 4.3) * 0.4;
        a *= 1.0 - grain * smoothstep(0.55, 0.85, tooth) * (1.0 - 0.6 * wet) * (1.0 - solid);
        return half4(ink * half(a), half(a));
    }
    """

/**
 * What the layer drew, coming or going. Coming ([soak] 0), it is written in: shown behind a front
 * that sweeps along [dir] as [progress] runs 0 → 1, ragged in blotches and fibre, the ink just
 * behind the front still wet and darker. Going ([soak] 1), it soaks into the paper: gone in
 * blotches following the fibre as [progress] runs 0 → 1, softening and paling as it goes.
 */
private const val INK_REVEAL =
    FIBRE +
        """
    uniform shader content;
    uniform float2 size;
    uniform float unit;
    uniform float progress;
    uniform float2 dir;
    uniform float soak;
    uniform float seed;

    half4 main(float2 p) {
        float2 q = p / unit;
        float big = fbm(q * 0.045 + seed);
        float fine = fibre(q);
        if (soak > 0.5) {
            float k = clamp((0.75 * big + 0.25 * fine - 0.25) / 0.5, 0.0, 1.0);
            float at = progress * 1.3 - 0.15;
            float left = smoothstep(at - 0.15, at + 0.15, k);
            if (left <= 0.0) {
                return half4(0.0);
            }
            float r = progress * 1.6 * unit;
            half4 c = content.eval(p) * 0.4;
            c += content.eval(p + float2(r, 0.0)) * 0.15;
            c += content.eval(p - float2(r, 0.0)) * 0.15;
            c += content.eval(p + float2(0.0, r)) * 0.15;
            c += content.eval(p - float2(0.0, r)) * 0.15;
            return c * half(left * (1.0 - 0.35 * progress));
        }
        float s = dot(p / size - 0.5, dir) + 0.5;
        float m = s + (big - 0.5) * 0.35 + (fine - 0.5) * 0.08;
        float front = progress * 1.5 - 0.25;
        float shown = smoothstep(front + 0.03, front - 0.03, m);
        if (shown <= 0.0) {
            return half4(0.0);
        }
        half4 c = content.eval(p);
        float behind = front - m;
        float fresh = smoothstep(0.0, 0.03, behind) * (1.0 - smoothstep(0.05, 0.16, behind));
        c.rgb *= half(1.0 - 0.35 * fresh);
        return c * half(shown);
    }
    """

/**
 * A watercolour bloom in [tint], spreading out from the middle of the area as [spread] runs 0 → 1:
 * its edge wandering in big lobes and small, the pigment pooled darker in the wet rim, granulating,
 * with paler backruns inside where it dries unevenly. As [dry] runs 0 → 1 it lifts off the paper in
 * blotches, the way it spread.
 */
private const val WATERCOLOUR_BLOOM =
    FIBRE +
        """
    uniform float2 size;
    uniform float unit;
    uniform float spread;
    uniform float dry;
    uniform half3 tint;
    uniform float seed;
    uniform float squash;

    half4 main(float2 p) {
        float2 q = p / unit;
        float2 d = (p - size * 0.5) / min(size.x, size.y);
        d.x *= squash;
        float r = length(d) * 2.0;
        float lobes = (fbm(q * 0.006 + seed) - 0.5) * 0.6 + (fbm(q * 0.03 + seed * 2.0) - 0.5) * 0.16;
        float rr = r + lobes;
        float front = spread * 0.95;
        float inside = smoothstep(front + 0.01, front - 0.025, rr);
        if (inside <= 0.0) {
            return half4(0.0);
        }
        float rim = 1.0 - clamp((front - rr) / 0.14, 0.0, 1.0);
        float backrun = smoothstep(0.55, 0.78, fbm(q * 0.02 + seed * 3.0)) * 0.3 * (1.0 - rim);
        float granules = vnoise(q * 0.8) * 0.5 + vnoise(q * 2.1 + 9.0) * 0.5;
        float pigment = 0.32 + 0.48 * rim * rim - backrun + (granules - 0.5) * 0.14 + (fibre(q) - 0.5) * 0.08;
        pigment *= inside * (0.7 + 0.3 * smoothstep(0.0, 0.7, r));
        float order = 0.7 * fbm(q * 0.012 + seed * 5.0) + 0.3 * fibre(q);
        pigment *= 1.0 - smoothstep(order - 0.12, order + 0.12, dry * 1.3 - 0.1);
        pigment = clamp(pigment, 0.0, 1.0);
        half3 colour = tint * half(1.0 - 0.3 * rim * rim);
        return half4(colour * half(pigment), half(pigment));
    }
    """

/**
 * A brush painting the watercolour bloom ([WATERCOLOUR_BLOOM]) over an area of [size], [spread] and
 * [dry] as given (0..1), in [tint]. Call it as the area is drawn, each frame of the bloom. [squash]
 * narrows the bloom across (above 1) or widens it (below); by default it runs a little wide of the
 * area, as under the book.
 */
internal class WatercolourBloom {
    private val shader = RuntimeShader(WATERCOLOUR_BLOOM)
    val brush = androidx.compose.ui.graphics.ShaderBrush(shader)

    fun update(
        size: androidx.compose.ui.geometry.Size,
        density: Float,
        spread: Float,
        dry: Float,
        tint: androidx.compose.ui.graphics.Color,
        seed: Float,
        squash: Float = size.height / size.width * 1.25f,
    ) {
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("unit", density)
        shader.setFloatUniform("spread", spread.coerceIn(0f, 1f))
        shader.setFloatUniform("dry", dry.coerceIn(0f, 1f))
        shader.setFloatUniform("tint", tint.red, tint.green, tint.blue)
        shader.setFloatUniform("seed", seed)
        shader.setFloatUniform("squash", squash)
    }
}

/*
 * The bloom under the book, baked. [WATERCOLOUR_BLOOM] works out some thirty noises a pixel, over a
 * panel a metre and a half wide, every frame of its three and a half seconds — the most the opening
 * costs. Most of that never changes while it plays: the lobes of its edge, its backruns and the
 * order it dries in are slow noise, the same for a cover every time; the paper's fibre is the same
 * for every cover. So they are drawn once, by the same shader code on the GPU, into two small maps
 * — the slow noise per cover every [BLOOM_FIELD_STEP_DP], the fibre every [BLOOM_FIBRE_STEP_DP] —
 * and [BAKED_WATERCOLOUR_BLOOM] reads them, working out only the fine granules itself.
 */

/** How far apart the bloom's maps are sampled, in dp: the slow noise, and the paper's fibre. */
private const val BLOOM_FIELD_STEP_DP = 4f
private const val BLOOM_FIBRE_STEP_DP = 2f

/** The lobes are stored as `lobes / BLOOM_LOBES_RANGE + 0.5`: they run within ±0.38. */
private const val BLOOM_LOBES_RANGE = 0.8f

/** [WATERCOLOUR_BLOOM], reading its slow noise and its fibre from the baked maps ([BakedBloom]). */
private const val BAKED_WATERCOLOUR_BLOOM =
    FIBRE +
        """
    uniform shader field;
    uniform shader paper;
    uniform float fieldStep;
    uniform float paperStep;
    uniform float lobesRange;
    uniform float2 size;
    uniform float unit;
    uniform float spread;
    uniform float dry;
    uniform half3 tint;
    uniform float squash;

    half4 main(float2 p) {
        float2 q = p / unit;
        float2 d = (p - size * 0.5) / min(size.x, size.y);
        d.x *= squash;
        float r = length(d) * 2.0;
        half4 slow = field.eval(q / fieldStep);
        float rr = r + (float(slow.r) - 0.5) * lobesRange;
        float front = spread * 0.95;
        float inside = smoothstep(front + 0.01, front - 0.025, rr);
        if (inside <= 0.0) {
            return half4(0.0);
        }
        float fib = float(paper.eval(q / paperStep).r);
        float rim = 1.0 - clamp((front - rr) / 0.14, 0.0, 1.0);
        float backrun = float(slow.g) * 0.3 * (1.0 - rim);
        float granules = vnoise(q * 0.8) * 0.5 + vnoise(q * 2.1 + 9.0) * 0.5;
        float pigment = 0.32 + 0.48 * rim * rim - backrun + (granules - 0.5) * 0.14 + (fib - 0.5) * 0.08;
        pigment *= inside * (0.7 + 0.3 * smoothstep(0.0, 0.7, r));
        float order = 0.7 * float(slow.b) + 0.3 * fib;
        pigment *= 1.0 - smoothstep(order - 0.12, order + 0.12, dry * 1.3 - 0.1);
        pigment = clamp(pigment, 0.0, 1.0);
        half3 colour = tint * half(1.0 - 0.3 * rim * rim);
        return half4(colour * half(pigment), half(pigment));
    }
    """

/**
 * The bloom's baked maps for one cover: its slow noise ([bakeBloomField]) and the paper's fibre
 * ([bakeBloomFibre]), shared by every cover.
 */
internal class BakedBloom(val field: Bitmap, val fibre: Bitmap)

/** Draws the bloom's slow noise for [seed] into a map: lobes, backruns, drying order. */
private const val BLOOM_FIELD_BAKE =
    FIBRE +
        """
    uniform float texel;
    uniform float seed;
    uniform float lobesRange;

    half4 main(float2 t) {
        float2 q = t * texel;
        float lobes = (fbm(q * 0.006 + seed) - 0.5) * 0.6 + (fbm(q * 0.03 + seed * 2.0) - 0.5) * 0.16;
        float backrun = smoothstep(0.55, 0.78, fbm(q * 0.02 + seed * 3.0));
        float order = fbm(q * 0.012 + seed * 5.0);
        return half4(half(lobes / lobesRange + 0.5), half(backrun), half(order), 1.0);
    }
    """

/** Draws the paper's fibre into a map. */
private const val BLOOM_FIBRE_BAKE =
    FIBRE +
        """
    uniform float texel;

    half4 main(float2 t) {
        return half4(half(fibre(t * texel)), 0.0, 0.0, 1.0);
    }
    """

/**
 * The slow noise of the bloom under the book for [seed], over an area [widthDp] × [heightDp]: per
 * texel, the lobes of its edge (red), its backruns (green) and the order it dries in (blue) — the
 * terms of [WATERCOLOUR_BLOOM] that do not change as it plays. Off the main thread.
 */
internal fun bakeBloomField(widthDp: Float, heightDp: Float, seed: Float): Bitmap =
    bakeMap(widthDp, heightDp, BLOOM_FIELD_STEP_DP, RuntimeShader(BLOOM_FIELD_BAKE).apply {
        setFloatUniform("seed", seed)
        setFloatUniform("lobesRange", BLOOM_LOBES_RANGE)
    })

/** The paper's fibre ([FIBRE]'s `fibre`) over an area [widthDp] × [heightDp], in red. Off the main thread. */
internal fun bakeBloomFibre(widthDp: Float, heightDp: Float): Bitmap =
    bakeMap(widthDp, heightDp, BLOOM_FIBRE_STEP_DP, RuntimeShader(BLOOM_FIBRE_BAKE))

/**
 * [shader] drawn once on the GPU over a map of [widthDp] × [heightDp], a texel every [step] dp — each
 * texel the shader at its middle — and read back.
 */
private fun bakeMap(widthDp: Float, heightDp: Float, step: Float, shader: RuntimeShader): Bitmap {
    val width = ceil(widthDp / step).toInt().coerceAtLeast(1)
    val height = ceil(heightDp / step).toInt().coerceAtLeast(1)
    shader.setFloatUniform("texel", step)
    val picture = Picture()
    picture
        .beginRecording(width, height)
        .drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { this.shader = shader })
    picture.endRecording()
    return Bitmap.createBitmap(picture, width, height, Bitmap.Config.HARDWARE)
        .copy(Bitmap.Config.ARGB_8888, false)
}

/**
 * [WatercolourBloom] drawn from [baked] maps ([BAKED_WATERCOLOUR_BLOOM]): the same bloom, a few
 * samples a pixel. The maps are read as data, not colour, so nothing converts them on the way in.
 */
internal class BakedWatercolourBloom(baked: BakedBloom) {
    private val shader =
        RuntimeShader(BAKED_WATERCOLOUR_BLOOM).apply {
            setInputBuffer("field", dataShader(baked.field))
            setInputBuffer("paper", dataShader(baked.fibre))
            setFloatUniform("fieldStep", BLOOM_FIELD_STEP_DP)
            setFloatUniform("paperStep", BLOOM_FIBRE_STEP_DP)
            setFloatUniform("lobesRange", BLOOM_LOBES_RANGE)
        }
    val brush = androidx.compose.ui.graphics.ShaderBrush(shader)

    fun update(
        size: androidx.compose.ui.geometry.Size,
        density: Float,
        spread: Float,
        dry: Float,
        tint: androidx.compose.ui.graphics.Color,
        squash: Float = size.height / size.width * 1.25f,
    ) {
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("unit", density)
        shader.setFloatUniform("spread", spread.coerceIn(0f, 1f))
        shader.setFloatUniform("dry", dry.coerceIn(0f, 1f))
        shader.setFloatUniform("tint", tint.red, tint.green, tint.blue)
        shader.setFloatUniform("squash", squash)
    }
}

/** A map sampled smoothly between its texels, held at its last texel past its edge. */
private fun dataShader(map: Bitmap): BitmapShader =
    BitmapShader(map, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        filterMode = BitmapShader.FILTER_MODE_LINEAR
    }

/**
 * What the layer drew, coming out of a watercolour bloom: shown from its middle outwards behind a
 * front that wanders in lobes as the bloom's edge does ([WATERCOLOUR_BLOOM]), as [spread] runs
 * 0 → 1, the colour just inside the front still wet and darker.
 */
private const val WATERCOLOUR_EMERGE =
    FIBRE +
        """
    uniform shader content;
    uniform float2 size;
    uniform float unit;
    uniform float spread;
    uniform float seed;

    half4 main(float2 p) {
        float2 q = p / unit;
        float r = length((p - size * 0.5) / min(size.x, size.y)) * 2.0;
        float lobes = (fbm(q * 0.02 + seed) - 0.5) * 0.45 + (fibre(q) - 0.5) * 0.1;
        float front = spread * 1.75 - 0.2;
        float rr = r + lobes;
        float shown = smoothstep(front + 0.03, front - 0.05, rr);
        if (shown <= 0.0) {
            return half4(0.0);
        }
        half4 c = content.eval(p);
        float behind = front - rr;
        float wet = smoothstep(0.0, 0.04, behind) * (1.0 - smoothstep(0.06, 0.3, behind));
        c.rgb *= half(1.0 - 0.3 * wet);
        return c * half(shown);
    }
    """

/**
 * Shows this layer coming out of a watercolour bloom (see [WATERCOLOUR_EMERGE]) as [progress] runs
 * 0 → 1, read at draw time; once it has come out in full it is drawn as it is, with no effect at
 * all. [seed] varies the front from one to the next.
 */
@Composable
internal fun Modifier.watercolourEmerge(progress: () -> Float, seed: Float = 0f): Modifier {
    val shader = remember { RuntimeShader(WATERCOLOUR_EMERGE) }
    return graphicsLayer {
        val at = progress().coerceIn(0f, 1f)
        if (size.width <= 0f || size.height <= 0f || at >= 1f) {
            renderEffect = null
            return@graphicsLayer
        }
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("unit", density)
        shader.setFloatUniform("spread", at)
        shader.setFloatUniform("seed", seed)
        renderEffect =
            AndroidRenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}

/** How ink of one kind sits in the paper — see [inkOnPaper]. Values are in `PanelStyle.kt`. */
internal class InkLook(
    /** How far the ink feathers out into the fibre, in dp. */
    val spread: Float,
    /** How ragged that feathered edge is, 0..1. */
    val rough: Float,
    /** How much darker the ink dries along its edge, 0..1. */
    val pool: Float,
    /** How much the paper's tooth pits the ink, 0..1. */
    val grain: Float,
)

/**
 * Draws this layer as ink in the paper, in [look]: feathered into the fibre, pooled along its edge,
 * pitted by the tooth. [wet] (0..1, read at draw time) is how fresh the ink is — wet ink spreads
 * less far. [level] is the alpha a line has on this layer: 1 for solid ink; less where each line
 * was put down clear already, so the ink keeps to it and is not made solid.
 */
@Composable
internal fun Modifier.inkOnPaper(look: InkLook, wet: () -> Float = { 0f }, level: Float = 1f): Modifier {
    val shader = remember { RuntimeShader(INK_ON_PAPER) }
    return graphicsLayer {
        if (size.width <= 0f || size.height <= 0f) return@graphicsLayer
        shader.setFloatUniform("unit", density)
        shader.setFloatUniform("spread", look.spread)
        shader.setFloatUniform("rough", look.rough)
        shader.setFloatUniform("pool", look.pool)
        shader.setFloatUniform("grain", look.grain.coerceIn(0f, 1f))
        shader.setFloatUniform("wet", wet().coerceIn(0f, 1f))
        shader.setFloatUniform("level", level.coerceIn(0.05f, 1f))
        renderEffect =
            AndroidRenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}

/**
 * Shows this layer coming or going (see [INK_REVEAL]): written in along [direction] — a unit vector
 * in the page's axes, y down — as [progress] runs 0 → 1, or, with [soak], soaking away into the
 * paper. [progress] is read at draw time; at rest (written in full, or not soaking) the layer is
 * drawn as it is, with no effect at all. [seed] varies the blotches from one page to the next.
 */
@Composable
internal fun Modifier.inkReveal(
    progress: () -> Float,
    direction: Offset = Offset(0f, 1f),
    soak: Boolean = false,
    seed: Float = 0f,
): Modifier {
    val shader = remember { RuntimeShader(INK_REVEAL) }
    return graphicsLayer {
        val at = progress().coerceIn(0f, 1f)
        if (size.width <= 0f || size.height <= 0f || (!soak && at >= 1f)) {
            renderEffect = null
            return@graphicsLayer
        }
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("unit", density)
        shader.setFloatUniform("progress", at)
        shader.setFloatUniform("dir", direction.x, direction.y)
        shader.setFloatUniform("soak", if (soak) 1f else 0f)
        shader.setFloatUniform("seed", seed)
        renderEffect =
            AndroidRenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }
}
