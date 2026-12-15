package com.pico.theelectricfactory.vibelab.content

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The watercolour bloom the picked diary grows out of (its entrance, with the pages writing in):
 * a stain of the diary's colour spreading over the paper-plane under the book as [spread] runs
 * 0 → 1, then lifting off as [dry] runs 0 → 1 — both read at draw time. Hung under the book on a
 * see-through panel, it takes no input.
 *
 * Drawn from its [baked] maps ([BakedWatercolourBloom], made off the main thread) when the cover's are
 * ready as it starts, and worked out whole ([WatercolourBloom], only made if it comes to that) when
 * they are not — chosen as it starts, so one bloom never changes from one to the other halfway.
 */
@Composable
internal fun InkBloomPanel(
    spread: () -> Float,
    dry: () -> Float,
    cover: DiaryCover?,
    baked: (seed: Float) -> BakedWatercolourBloom?,
) {
    val live = remember { lazy { WatercolourBloom() } }
    val tint = remember(cover) { bloomTint(cover) }
    val seed = remember(cover) { bloomSeed(cover) }
    val bakedBloom = baked(seed)
    val choice = remember { BloomChoice() }
    Spacer(
        modifier =
            Modifier.fillMaxSize().drawBehind {
                val at = spread()
                if (at <= 0f) {
                    choice.started = false
                    return@drawBehind
                }
                if (!choice.started) {
                    choice.started = true
                    choice.baked = bakedBloom
                }
                // Only as far as it can have reached: past that it is clear, and every pixel left
                // out is one the shader is not run for.
                val reach = bloomReach(size, at)
                if (reach.isEmpty) return@drawBehind
                val chosen = choice.baked
                if (chosen != null) {
                    chosen.update(size, density, at, dry(), tint)
                    drawRect(chosen.brush, topLeft = reach.topLeft, size = reach.size)
                } else {
                    val whole = live.value
                    whole.update(size, density, at, dry(), tint, seed)
                    drawRect(whole.brush, topLeft = reach.topLeft, size = reach.size)
                }
            }
    )
}

/** How the bloom under way is drawn, settled as it starts: from [baked] maps, or worked out whole. */
private class BloomChoice {
    var started = false
    var baked: BakedWatercolourBloom? = null
}

/** The seed the bloom under [cover] varies by — the same for its baked maps as for the live shader. */
internal fun bloomSeed(cover: DiaryCover?): Float = (cover?.ordinal ?: 0) * 5.3f + 1.7f

/** The bloom's colour: the diary's ribbon colour, muted towards sepia ink, as watercolour dries. */
private fun bloomTint(cover: DiaryCover?): Color {
    val ribbon = cover?.ribbon?.swatch ?: RibbonColour.Sand.swatch
    return lerp(ribbon, BLOOM_MUTE, BLOOM_MUTE_AMOUNT)
}

private val BLOOM_MUTE = Color(0xFF8A6A4E)
private const val BLOOM_MUTE_AMOUNT = 0.18f
