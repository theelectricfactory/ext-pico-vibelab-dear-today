package com.pico.theelectricfactory.vibelab.content

import android.util.Log
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.BlendShapeControllerComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.animation.AnimationPlaybackController
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.ecs.resource.ShapeResource
import kotlinx.coroutines.delay

/** The opening clip exported from Blender with the diary. */
private const val OPEN_CLIP = "Open"

/** The closed book's front cover mesh — the node name is the contract with the Blender export. */
private const val FRONT_COVER = "JR_FrontCover_C"

/** Name of the invisible tap target added over the closed cover; see [isDiaryTapTarget]. */
private const val TAP_TARGET = "DiaryTapTarget"

private const val TAG = "DiaryBook"

/**
 * Makes the closed book tappable: an invisible box collider the size of the front cover, which is
 * what a controller or hand ray needs to hit a 3D entity (panels need nothing — they are Compose).
 *
 * The box sits on its own child entity so it can be centred on the cover's bounds without moving
 * the cover. Tap detection itself lives on the `SpatialView`, filtered with [isDiaryTapTarget] —
 * or, for a target given another [name], with whatever matches that name.
 */
internal fun addDiaryTapTarget(diary: Entity, name: String = TAP_TARGET): Entity? {
    val cover = diary.findEntity(FRONT_COVER)
    if (cover == null) {
        Log.w(TAG, "'$FRONT_COVER' not found")
        return null
    }
    // The cover's mesh is on the cover node itself in the GLB, and on a child of it in a USD
    // export (`JR_FrontCover_C_mesh_001`), so take the first one found from the cover down.
    val found = cover.firstMeshBounds()
    if (found == null) {
        Log.w(TAG, "'$FRONT_COVER' has no mesh")
        return null
    }
    val (meshEntity, bounds) = found
    val target =
        Entity().apply {
            setName(name)
            components[TransformComponent::class.java]?.setPosition(bounds.center)
            components.set(InteractableComponent())
            components.set(
                CollisionComponent(
                    collisionShape = listOf(ShapeResource.createBox(bounds.size)),
                    physicsMaterial = PhysicsMaterialResource(),
                )
            )
        }
    meshEntity.addChild(target)
    return target
}

private fun Entity.firstMeshBounds(): Pair<Entity, BoundingBox>? {
    components[ModelComponent::class.java]?.mesh?.getBoundingBox()?.let { return this to it }
    return getChildren().firstNotNullOfOrNull { it.firstMeshBounds() }
}

internal fun isDiaryTapTarget(entity: Entity): Boolean = entity.getName() == TAP_TARGET

/**
 * The index tabs on the book's right edge, top to bottom — the last one is the gear. The node names
 * are the contract with the Blender export.
 */
internal enum class DiaryTab(val node: String) {
    Today("JR_Tab_1_C"),
    Week("JR_Tab_2_C"),
    Month("JR_Tab_3_C"),
    Settings("JR_Tab_4_C"),
}

/**
 * The tab whose material, as exported, marks the selected tab — the light parchment one. Both looks
 * are read before any tab is selected, so swapping materials afterwards does not change them.
 */
private val SELECTED_TAB_LOOK = DiaryTab.Today.node

/** The tab whose material, as exported, marks the others — the dark leather one. */
private val UNSELECTED_TAB_LOOK = DiaryTab.Settings.node

/** The tab [entity] is — its node, which takes the taps — or null if it is none; see [DiaryTabs]. */
internal fun diaryTabOf(entity: Entity): DiaryTab? = DiaryTab.entries.firstOrNull { it.node == entity.getName() }

/**
 * The diary's [DiaryTab]s as one toggle group: the selected one wears the light parchment material
 * while the rest wear the dark leather, both taken from the book itself so the look stays whatever
 * the export (or the Editor) gives them.
 *
 * **Each tab's own node takes the taps**, with the system's hover highlight on it, so a tab lights
 * up as it is looked at — with gaze, the only way to see it is about to be the one tapped. Its box
 * is the tab's, thickened to catch a ray grazing the label standing just off it, and reaching a
 * little further out past the book's edge, where nothing else is.
 */
internal class DiaryTabs private constructor(
    private val meshes: Map<DiaryTab, ModelComponent>,
    private val targets: List<TabTarget>,
    private val selectedLook: Material,
    private val unselectedLook: Material,
) {
    /** Tabs only answer taps while [enabled] — the closed book's cover sits under them. */
    var enabled: Boolean = false
        set(value) {
            field = value
            targets.forEach { it.take(value) }
        }

    /** Shows [tab] as the selected one; null shows none — a day other than today on Today. */
    fun select(tab: DiaryTab?) {
        meshes.forEach { (each, model) ->
            val look = if (each == tab) selectedLook else unselectedLook
            for (i in 0 until model.materials.size) model.materials[i] = look
        }
    }

    /**
     * The middle of [tab]'s outer edge — the one sticking out past the book — in [frame]'s space:
     * where something pointing at the tab points.
     */
    fun outerEdgeOf(tab: DiaryTab, frame: Entity): Vector3 {
        val target = targets[tab.ordinal]
        return target.node.convertPositionTo(target.outerEdge, frame)
    }

    /** Releases the two looks; the tabs keep whatever they wear. */
    fun close() {
        selectedLook.close()
        unselectedLook.close()
    }

    /**
     * A tab's node and the box that takes its taps — [size], at [centre] — put on it and taken off as
     * the tabs are [enabled]. The box is made afresh each time: taking the collision off releases
     * the shape it was made with, and putting a released one back throws. [outerEdge] is the middle
     * of the tab's own outer edge, without the reach.
     */
    private class TabTarget(val node: Entity, val size: Vector3, val centre: Vector3, val outerEdge: Vector3) {
        fun take(taps: Boolean) {
            if (taps) {
                val box = ShapeResource.createBox(size).offsetByTranslation(centre)
                node.components.set(InteractableComponent())
                node.components.set(CollisionComponent(listOf(box), PhysicsMaterialResource()))
                node.components.set(HoverEffectComponent())
            } else {
                node.components.remove(HoverEffectComponent::class.java)
                node.components.remove(CollisionComponent::class.java)
                node.components.remove(InteractableComponent::class.java)
            }
        }
    }

    companion object {
        /** Null, with a warning, if any tab or either look is missing from [diary]. */
        fun attach(diary: Entity): DiaryTabs? {
            fun meshOf(node: String): Pair<Entity, BoundingBox>? {
                val found = diary.findEntity(node)?.firstMeshBounds()
                if (found == null) Log.w(TAG, "'$node' not found, or has no mesh")
                return found
            }

            // A material read off a loaded model is released with whatever it was loaded from —
            // here the Editor bundle, closed straight after loading — so it is made global to
            // outlive it, and released in [close].
            fun lookOf(node: String): Material? =
                meshOf(node)?.first?.components?.get(ModelComponent::class.java)
                    ?.materials?.takeIf { it.size > 0 }?.get(0)?.apply { toGlobal() }

            val selectedLook = lookOf(SELECTED_TAB_LOOK) ?: return null
            val unselectedLook = lookOf(UNSELECTED_TAB_LOOK) ?: return null
            val meshes = mutableMapOf<DiaryTab, ModelComponent>()
            val targets = mutableListOf<TabTarget>()
            for (tab in DiaryTab.entries) {
                val node = diary.findEntity(tab.node) ?: return null
                val (meshEntity, bounds) = meshOf(tab.node) ?: return null
                meshes[tab] = meshEntity.components[ModelComponent::class.java] ?: return null
                // The mesh sits on the node or untransformed under it, so its bounds are the node's.
                val size =
                    bounds.size.let {
                        Vector3(it.x + TAB_TARGET_REACH, it.y + TAB_TARGET_SPAN, maxOf(it.z, TAB_TARGET_DEPTH))
                    }
                val centre = bounds.center.let { Vector3(it.x + TAB_TARGET_REACH / 2, it.y, it.z) }
                val outerEdge = bounds.center.let { Vector3(it.x + bounds.size.x / 2, it.y, it.z) }
                targets += TabTarget(node, size, centre, outerEdge)
            }
            return DiaryTabs(meshes, targets, selectedLook, unselectedLook)
        }
    }
}

/** How thick a tab's tap target is, in the book's units (meters at scale 1). */
private const val TAB_TARGET_DEPTH = 0.03f

/**
 * How much further a tab's tap target reaches out past the book's edge than the tab, and how much
 * longer it is along the edge — under half the gap to the next tab.
 */
private const val TAB_TARGET_REACH = 0.012f
private const val TAB_TARGET_SPAN = 0.006f

/**
 * Opens a diary by playing its opening animation once, and leaves it open.
 *
 * Exports carry that animation in different shapes — one clip on a GLB's root, or one clip per
 * animated node in a USD brought in through the Spatial Editor — so every entity that carries a
 * clip plays one ([OPEN_CLIP] if it has it, its first otherwise), all started together, each at
 * its own length, exactly as the Editor previews them.
 *
 * The clips loop, and left to run they would come round to the closed pose again at their end —
 * a timer meant to pause them there can fire a frame late and show the book shut for an instant. So
 * they are paused as soon as they start and driven frame by frame instead, each stopping on its own
 * last frame, the open pose; [close] drives them back the same way.
 */
internal class DiaryAnimator {
    private var controllers: List<AnimationPlaybackController> = emptyList()

    /**
     * Returns once the book is open. Does nothing if it already is. The diary must be enabled: the
     * animator refuses to play on a disabled entity.
     */
    suspend fun open(diary: Entity) {
        if (controllers.isNotEmpty()) return
        diary.addBlendShapeControllers()
        val started =
            clipOwners(diary).mapNotNull { owner ->
                val clips = owner.getAnimationResources()
                val clip = clips.firstOrNull { it.getName() == OPEN_CLIP } ?: clips.firstOrNull()
                clip?.let { owner.playAnimation(it) }
            }
        if (started.isEmpty()) {
            Log.w(TAG, "No animation found on '${diary.getName()}'")
            return
        }
        val begin = System.nanoTime()
        fun elapsed() = (System.nanoTime() - begin) / 1e9f
        controllers = started
        // A controller reports 0 s until the animation system has ticked once.
        var polls = 0
        while (started.maxOf { it.getDuration() } <= 0f && polls++ < DURATION_POLLS) {
            delay(POLL_INTERVAL_MS)
        }
        // From here on the clips are scrubbed, never left to run into their loop.
        started.forEach { it.pause() }
        val ends = started.map { it.getDuration() - HOLD_LEAD_SECONDS }
        val meshes = shapeKeyMeshes(diary)
        val shapeKeysEnd = (SHAPE_KEY_LAST_FRAME - 1f) / SHAPE_KEY_FPS
        val end = maxOf(ends.maxOrNull() ?: 0f, shapeKeysEnd)
        while (true) {
            val t = elapsed().coerceAtMost(end)
            started.forEachIndexed { i, clip -> clip.setTime(t.coerceAtMost(ends[i])) }
            setShapeKeys(meshes, 1f + t * SHAPE_KEY_FPS)
            if (t >= end) break
            delay(POLL_INTERVAL_MS)
        }
    }

    /**
     * Poses the opening's shape keys — the page curl and the ribbon falling into the gutter — at
     * [frame] of the file's 24 fps timeline. The clips carry them but PICO does not apply them (a
     * skeleton's blend-shape weights are left at 0), so they are set here, following the curves in
     * the file (see [curlWeight] and [liftWeight]).
     */
    private fun setShapeKeys(
        meshes: List<Pair<BlendShapeControllerComponent, List<String>>>,
        frame: Float,
    ) {
        val f = frame.coerceIn(1f, SHAPE_KEY_LAST_FRAME)
        meshes.forEach { (controller, names) ->
            names.forEach { name ->
                val weight = if (name == LIFT_SHAPE) liftWeight(f) else curlWeight(f)
                controller.setBlendShapeWeight(name, weight)
            }
        }
    }

    /** Every mesh at or under [entity] with shape keys, with its controller and the keys' names. */
    private fun shapeKeyMeshes(entity: Entity): List<Pair<BlendShapeControllerComponent, List<String>>> {
        val names = entity.components[ModelComponent::class.java]?.mesh?.getBlendShapeNames()
        val controller = entity.components[BlendShapeControllerComponent::class.java]
        val own =
            if (controller != null && !names.isNullOrEmpty()) listOf(controller to names.toList())
            else emptyList()
        return own + entity.getChildren().flatMap { shapeKeyMeshes(it) }
    }

    /** Every entity at or under [entity] that carries animation clips. */
    private fun clipOwners(entity: Entity): List<Entity> =
        (if (entity.getAnimationResources().isNotEmpty()) listOf(entity) else emptyList()) +
            entity.getChildren().flatMap { clipOwners(it) }

    /**
     * Closes a diary [open] left open: the opening played backwards, then let go, so the next
     * [open] plays it afresh. Returns once the book is shut. Does nothing if it is not open.
     *
     * The SDK documents no reverse playback, so the clips — paused on their last frame since the
     * opening — are scrubbed back to their start frame by frame, and the shape keys with them.
     */
    suspend fun close(diary: Entity) {
        val clips = controllers
        if (clips.isEmpty()) return
        val meshes = shapeKeyMeshes(diary)
        val ends = clips.map { it.getDuration() - HOLD_LEAD_SECONDS }
        val seconds = (SHAPE_KEY_LAST_FRAME - 1f) / SHAPE_KEY_FPS
        val start = System.nanoTime()
        while (true) {
            // 1 = open, 0 = shut.
            val left = (1f - (System.nanoTime() - start) / 1e9f / seconds).coerceAtLeast(0f)
            clips.forEachIndexed { i, clip -> clip.setTime(ends[i] * left) }
            setShapeKeys(meshes, 1f + left * (SHAPE_KEY_LAST_FRAME - 1f))
            if (left <= 0f) break
            delay(POLL_INTERVAL_MS)
        }
        stop()
    }

    fun stop() {
        controllers.forEach { it.stop() }
        controllers = emptyList()
    }
}

/**
 * How long before the end of the animation the clips are held, in seconds — a frame, so they rest
 * on the open pose rather than on the instant they loop back to the start.
 */
private const val HOLD_LEAD_SECONDS = 1f / 30f

private const val DURATION_POLLS = 60
private const val POLL_INTERVAL_MS = 16L


/*
 * The opening's shape-key curves, as exported from Blender (24 fps, frames 1–42) — redo these if the
 * animation is re-timed there. Every key but the ribbon's Lift ("Curl" on each page, the ribbon's
 * "Open") eases from 0 to 1 over frames 8–42; Lift eases up over 10–17, holds, and eases back down
 * over 31–40.
 */
private const val SHAPE_KEY_FPS = 24f
private const val SHAPE_KEY_LAST_FRAME = 42f
private const val LIFT_SHAPE = "Lift"

private fun curlWeight(frame: Float) = smoothstep(8f, 42f, frame)

private fun liftWeight(frame: Float) = smoothstep(10f, 17f, frame) - smoothstep(31f, 40f, frame)

private fun smoothstep(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
