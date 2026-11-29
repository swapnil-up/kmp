package com.kmp.engine.game

/**
 * The scenes in a game, and which one is running.
 *
 * A scene is a named state — the title screen, the level, the game over
 * screen. Switching between them is how a game changes what it shows without
 * every screen having to know about every other screen.
 *
 * The manager owns the current scene's world and the systems that run
 * against it. Switching scenes replaces the world and the systems.
 */
class SceneManager(
    private val initialScene: Scene,
) {
    private val scenes = linkedMapOf<String, Scene>()
    private var current: Scene = initialScene

    init {
        scenes[initialScene.name] = initialScene
    }

    /** The scene that is running. */
    val currentScene: Scene get() = current

    /**
     * The names of every scene, in the order they were added.
     */
    val sceneNames: Set<String> get() = scenes.keys

    /**
     * Adds a scene.
     *
     * Adding a scene with a name that already exists replaces it. The
     * current scene is left alone unless it is the one being replaced.
     */
    fun add(scene: Scene): SceneManager {
        scenes[scene.name] = scene
        return this
    }

    /**
     * Switches to the scene called [name].
     *
     * @return the scene that is now running.
     * @throws IllegalArgumentException if there is no such scene.
     */
    fun switchTo(name: String): Scene {
        val scene = scenes[name]
            ?: throw IllegalArgumentException(
                "there is no scene called '$name'; " +
                    "there are ${sceneNames.sorted().joinToString(", ")}",
            )
        current = scene
        return scene
    }

    /**
     * Switches to [scene], adding it if it is not already known.
     */
    fun switchTo(scene: Scene): Scene {
        scenes[scene.name] = scene
        current = scene
        return scene
    }
}

/**
 * A scene: a world, the systems that run against it, and how it is drawn.
 */
class Scene(
    val name: String,
    val world: World = World(),
    val systems: List<System> = emptyList(),
    val onEnter: (World) -> Unit = {},
    val onExit: (World) -> Unit = {},
) {
    init {
        require(name.isNotBlank()) { "a scene must be named" }
    }

    /**
     * Called when the scene becomes the current one.
     */
    fun enter() = onEnter(world)

    /**
     * Called when the scene stops being the current one.
     */
    fun exit() = onExit(world)
}

/**
 * Collects the entities that have a sprite into a list of draw calls.
 *
 * This is the part of the renderer that does not depend on the platform: it
 * decides what to draw and in what order. A platform renderer takes the
 * list and draws it.
 *
 * The list is sorted by layer, so an entity on a higher layer is drawn later
 * and therefore appears on top.
 */
fun World.drawCalls(): List<DrawCall> =
    entitiesWith(SpriteComponent::class)
        .mapNotNull { entity ->
            val spriteComponent = component(entity, SpriteComponent::class) ?: return@mapNotNull null
            val sprite = spriteComponent.atlas.sprite(spriteComponent.spriteName)
                ?: return@mapNotNull null
            val position = component(entity, Position::class) ?: return@mapNotNull null
            val size = component(entity, Size::class)

            DrawCall(
                sprite = sprite,
                atlas = spriteComponent.atlas,
                x = position.x,
                y = position.y,
                width = size?.width ?: sprite.region.width.toFloat(),
                height = size?.height ?: sprite.region.height.toFloat(),
                layer = spriteComponent.layer,
            )
        }
        .sortedBy { it.layer }
