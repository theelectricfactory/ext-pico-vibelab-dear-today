package com.pico.theelectricfactory.vibelab.content

import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.TextureColorSpace
import com.pico.spatial.core.ecs.resource.TextureCreateOption
import com.pico.spatial.core.ecs.resource.TextureEncoding
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.math.Color4
import com.pico.theelectricfactory.vibelab.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "DiaryCovers"

/** Where the build copies the cover textures to in the APK's assets; see app/build.gradle.kts. */
private const val COVERS_DIR = "covers"

/**
 * The book's materials, as named in the export. The cover one covers the front, back and spine; the
 * ribbon one is a flat colour, no texture.
 */
private const val COVER_MATERIAL = "JR_CoverDesign"
private const val RIBBON_MATERIAL = "JR_Ribbon"

/**
 * The colours a ribbon — the bookmark — comes in: each diary wears one of them ([DiaryCover.ribbon]),
 * and the Settings page offers them all. [swatch] is the colour as you would pick it, in sRGB hex —
 * change it here and both the swatch and the ribbon in 3D follow.
 */
internal enum class RibbonColour(@StringRes val label: Int, val swatch: Color) {
    Burgundy(R.string.ribbon_burgundy, Color(0xFFB65C6C)),
    Blue(R.string.ribbon_blue, Color(0xFF7696CE)),
    Sand(R.string.ribbon_sand, Color(0xFFFCE48F)),
    Magenta(R.string.ribbon_magenta, Color(0xFFDA70BF)),
    Green(R.string.ribbon_green, Color(0xFF709668));

    /** [swatch] in linear, as the ribbon's material takes it. */
    val material: Color4
        get() = Color4(linear(swatch.red), linear(swatch.green), linear(swatch.blue), 1f)

    /** The ribbon's own faint glow, [RIBBON_GLOW] of its colour — so it is never a dead black. */
    val glow: Color4
        get() {
            fun glow(c: Float) = linear(c) * RIBBON_GLOW
            return Color4(glow(swatch.red), glow(swatch.green), glow(swatch.blue), 1f)
        }
}

/**
 * How much the ribbon glows its own colour, as a share of it. The export sets a fixed glow of the
 * exported ribbon's red at this share; left as it was, it tinted every other colour red, the dark
 * ones most. 0 = no glow; raise it for ribbons that show closer to their swatch in a dim room.
 */
private const val RIBBON_GLOW = 0.12f

/**
 * The diaries on offer, in shelf order — four to a row, left to right, top row first. Each is the
 * same book with its own cover textures — from `editor-asset/.../Sources/Models/textures` — and
 * one of the [RibbonColour]s. Navy & Gold is the book as exported. The Settings page can give the
 * ribbon another colour, leaving the cover as it is.
 */
internal enum class DiaryCover(
    val title: String,
    val color: String,
    val metal: String,
    val rough: String,
    val normal: String,
    val ribbon: RibbonColour,
) {
    ForestGold(
        "Earthy Forest & Gold",
        "JR_Cover_Forest_Color.png",
        "JR_Cover_Vines_Metal.png", "JR_Cover_Vines_Rough.png", "JR_Cover_Vines_Normal.png",
        RibbonColour.Sand,
    ),
    BurgundyGold(
        "Burgundy & Gold",
        "JR_Cover_Burgundy_Color.png",
        "JR_Cover_Galaxy_Metal.png", "JR_Cover_Galaxy_Rough.png", "JR_Cover_Galaxy_Normal.png",
        RibbonColour.Burgundy,
    ),
    NavyGold(
        "Navy & Gold",
        "JR_Cover_Color.png", "JR_Cover_Metal.png", "JR_Cover_Rough.png", "JR_Cover_Normal.png",
        RibbonColour.Burgundy,
    ),
    DarkTealSilverGold(
        "Dark Teal & Silver-Gold",
        "JR_Cover_Teal_Color.png",
        "JR_Cover_Zodiac_Metal.png", "JR_Cover_Zodiac_Rough.png", "JR_Cover_Zodiac_Normal.png",
        RibbonColour.Green,
    ),
    TangerineSilver(
        "Tangerine & Silver",
        "JR_Cover_Tangerine_Color.png",
        "JR_Cover_Zodiac_Metal.png", "JR_Cover_Zodiac_Rough.png", "JR_Cover_Zodiac_Normal.png",
        RibbonColour.Burgundy,
    ),
    BananaGold(
        "Banana Yellow & Gold",
        "JR_Cover_Banana_Color.png", "JR_Cover_Metal.png", "JR_Cover_Rough.png", "JR_Cover_Normal.png",
        RibbonColour.Sand,
    ),
    LavenderGold(
        "Lavender & Gold",
        "JR_Cover_Lavender_Color.png",
        "JR_Cover_Galaxy_Metal.png", "JR_Cover_Galaxy_Rough.png", "JR_Cover_Galaxy_Normal.png",
        RibbonColour.Magenta,
    ),
    TurquoiseRoseGold(
        "Turquoise & Rose Gold",
        "JR_Cover_Turquoise_Color.png",
        "JR_Cover_Vines_Metal.png", "JR_Cover_Vines_Rough.png", "JR_Cover_Vines_Normal.png",
        RibbonColour.Blue,
    ),
}

/** One cover's textures, loaded. */
internal class CoverLook(
    val cover: DiaryCover,
    val color: TextureResource,
    val metal: TextureResource,
    val rough: TextureResource,
    val normal: TextureResource,
)

/**
 * Loads cover textures off the main thread, once each — several covers share their metal, rough and
 * normal maps. Loaded textures are made global so they live until [close]; a material that wears
 * one keeps it alive after that on its own.
 */
internal class DiaryCoverTextures {
    private val cache = mutableMapOf<String, TextureResource>()
    // The shelf and a pick can ask for the same texture at once; it is still loaded only once.
    private val loading = Mutex()

    suspend fun load(cover: DiaryCover): CoverLook =
        CoverLook(
            cover,
            color = texture(cover.color, isColor = true),
            metal = texture(cover.metal, isColor = false),
            rough = texture(cover.rough, isColor = false),
            normal = texture(cover.normal, isColor = false),
        )

    private suspend fun texture(file: String, isColor: Boolean): TextureResource =
        loading.withLock { cache.getOrPut(file) {
            withContext(Dispatchers.IO) {
                // Colour maps are sRGB; metal, rough and normal maps hold data, read as is.
                val option =
                    TextureCreateOption().apply {
                        name = file
                        if (!isColor) {
                            textureEncoding = TextureEncoding.LINEAR
                            colorSpace = TextureColorSpace.RAW
                        }
                    }
                TextureResource.load("$COVERS_DIR/$file", option = option).apply { toGlobal() }
            }
        } }

    fun close() {
        cache.values.forEach { it.close() }
        cache.clear()
    }
}

/**
 * Dresses every cover and ribbon material at or under [entity] in [look]. The materials are changed
 * in place, so [entity] must own its own — a clone made without sharing material instances.
 */
internal fun Entity.wearCover(look: CoverLook) {
    var dressed = 0
    forEachModel { model ->
        for (i in 0 until model.materials.size) {
            val material = model.materials[i] as? PhysicallyBasedMaterial ?: continue
            when (material.getName()) {
                COVER_MATERIAL -> {
                    material.setBaseColorTexture(look.color)
                    material.setMetallicTexture(look.metal)
                    material.setRoughnessTexture(look.rough)
                    material.setNormalTexture(look.normal)
                    // The export wires the colour map into emission too, at full strength, so the
                    // cover glowed its own colour — the exported Navy one, on every book — and
                    // drowned the light, normal and roughness maps included. It is not meant to
                    // glow: emission is switched off.
                    material.setEmissiveColor(NO_EMISSION)
                    dressed++
                }
                RIBBON_MATERIAL -> {
                    material.setBaseColor(look.cover.ribbon.material)
                    material.setEmissiveColor(look.cover.ribbon.glow)
                    dressed++
                }
            }
        }
    }
    if (dressed == 0) Log.w(TAG, "No '$COVER_MATERIAL' or '$RIBBON_MATERIAL' under '${getName()}'")
}

private val NO_EMISSION = Color4(0f, 0f, 0f, 1f)

/** Colours the ribbon of the book at or under this entity [colour]. */
internal fun Entity.tintRibbon(colour: RibbonColour) {
    forEachModel { model ->
        for (i in 0 until model.materials.size) {
            val material = model.materials[i] as? PhysicallyBasedMaterial ?: continue
            if (material.getName() == RIBBON_MATERIAL) {
                material.setBaseColor(colour.material)
                material.setEmissiveColor(colour.glow)
            }
        }
    }
}

/** Runs [action] on every model at or under this entity. */
internal fun Entity.forEachModel(action: (ModelComponent) -> Unit) {
    components[ModelComponent::class.java]?.let(action)
    getChildren().forEach { it.forEachModel(action) }
}
