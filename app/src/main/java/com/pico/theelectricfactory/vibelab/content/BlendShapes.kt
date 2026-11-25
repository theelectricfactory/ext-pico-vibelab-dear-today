package com.pico.theelectricfactory.vibelab.content

import com.pico.spatial.core.ecs.BlendShapeControllerComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent

/**
 * Gives every mesh under this entity that carries blend shapes a [BlendShapeControllerComponent].
 *
 * A clip's blend-shape curves only bind to entities that have one — without it the animator logs
 * "BlendWeights binding failed" and the shape keys (the cranes' folds, the diary's page curl) stay
 * frozen while the rest of the clip plays. Call it once after loading, before playing a clip.
 */
internal fun Entity.addBlendShapeControllers() {
    val names = components[ModelComponent::class.java]?.mesh?.getBlendShapeNames()
    if (!names.isNullOrEmpty() && components[BlendShapeControllerComponent::class.java] == null) {
        components.set(BlendShapeControllerComponent())
    }
    getChildren().forEach { it.addBlendShapeControllers() }
}
