package com.pico.theelectricfactory.vibelab.content

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.AssetBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The packed scene, in `app/src/main/assets`. */
private const val SCENE_BUNDLE = "editor-asset.bundle"

/** The scene's key in that bundle: its file's path under `Sources`, without the extension. */
private const val SCENE_NAME = "Scenes/MyScene"

/**
 * Loads the scene authored in the `editor-asset` Spatial Editor project.
 *
 * The bundle is packed ahead of time and kept in the app's assets: the build does not repack it, so
 * after editing the scene in Spatial Editor, pack it again. Load off the main thread, and close the
 * bundle straight after — the [Entity] outlives the handle.
 */
internal suspend fun loadEditorScene(): Entity {
    val bundle = withContext(Dispatchers.IO) { AssetBundle.load("asset://$SCENE_BUNDLE") }
    val scene = Entity.loadSuspend(modelName = SCENE_NAME, bundle = bundle)
    bundle.close()
    return scene
}
