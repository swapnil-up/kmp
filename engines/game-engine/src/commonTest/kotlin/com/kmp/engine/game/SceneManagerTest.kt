package com.kmp.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SceneManagerTest {

    @Test
    fun `the initial scene is the current one`() {
        val title = Scene("title")
        val manager = SceneManager(title)

        assertEquals(title, manager.currentScene)
    }

    @Test
    fun `switching changes the current scene`() {
        val manager = SceneManager(Scene("title"))
        val level = Scene("level")

        manager.add(level)
        manager.switchTo("level")

        assertEquals(level, manager.currentScene)
    }

    @Test
    fun `switching to a scene that does not exist fails with a helpful message`() {
        val manager = SceneManager(Scene("title"))

        val failure = assertFailsWith<IllegalArgumentException> {
            manager.switchTo("missing")
        }

        assertTrue(
            failure.message!!.contains("missing"),
            "the message should name the missing scene: ${failure.message}",
        )
        assertTrue(
            failure.message!!.contains("title"),
            "the message should list the scenes that do exist: ${failure.message}",
        )
    }

    @Test
    fun `switching to a scene object adds it if it is new`() {
        val manager = SceneManager(Scene("title"))

        manager.switchTo(Scene("level"))

        assertEquals("level", manager.currentScene.name)
        assertEquals(setOf("title", "level"), manager.sceneNames)
    }

    @Test
    fun `entering a scene runs its entry action`() {
        var entered = false
        val scene = Scene("level", onEnter = { entered = true })

        scene.enter()

        assertTrue(entered)
    }
}

class DrawCallsTest {

    private val atlas = SpriteAtlas.fromGrid(
        name = "tiles",
        textureWidth = 64,
        textureHeight = 64,
        frameWidth = 32,
        frameHeight = 32,
        frameNames = listOf("a", "b"),
    )

    @Test
    fun `an entity with a sprite becomes a draw call`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(10f, 20f))
        world.set(entity, SpriteComponent(atlas, "a"))

        val calls = world.drawCalls()

        assertEquals(1, calls.size)
        assertEquals(10f, calls.first().x)
        assertEquals(20f, calls.first().y)
    }

    @Test
    fun `an entity without a size is drawn at the sprite's own size`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(0f, 0f))
        world.set(entity, SpriteComponent(atlas, "a"))

        val call = world.drawCalls().first()

        assertEquals(32f, call.width)
        assertEquals(32f, call.height)
    }

    @Test
    fun `an entity with a size is drawn at that size`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(0f, 0f))
        world.set(entity, Size(64f, 64f))
        world.set(entity, SpriteComponent(atlas, "a"))

        val call = world.drawCalls().first()

        assertEquals(64f, call.width)
    }

    @Test
    fun `draw calls are ordered by layer`() {
        val world = World()
        val background = world.createEntity()
        val foreground = world.createEntity()
        world.set(background, Position(0f, 0f))
        world.set(background, SpriteComponent(atlas, "a", layer = 0))
        world.set(foreground, Position(0f, 0f))
        world.set(foreground, SpriteComponent(atlas, "b", layer = 10))

        val calls = world.drawCalls()

        assertEquals("a", calls.first().sprite.name)
        assertEquals("b", calls.last().sprite.name)
    }

    @Test
    fun `an entity whose sprite is missing from the atlas is not drawn`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(0f, 0f))
        world.set(entity, SpriteComponent(atlas, "missing"))

        assertEquals(0, world.drawCalls().size)
    }

    @Test
    fun `an entity without a position is not drawn`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, SpriteComponent(atlas, "a"))

        assertEquals(0, world.drawCalls().size)
    }
}

class ViewportTest {

    @Test
    fun `the scale is the ratio of the screen to the world`() {
        val viewport = Viewport(width = 800, height = 600, worldWidth = 400f, worldHeight = 300f)

        assertEquals(2f, viewport.scaleX)
        assertEquals(2f, viewport.scaleY)
    }

    @Test
    fun `a world position becomes a screen position`() {
        val viewport = Viewport(width = 800, height = 600, worldWidth = 400f, worldHeight = 300f)

        assertEquals(Vec2(200f, 100f), viewport.toScreen(Vec2(100f, 50f)))
    }

    @Test
    fun `a viewport must show a positive area`() {
        assertFailsWith<IllegalArgumentException> {
            Viewport(width = 800, height = 600, worldWidth = 0f, worldHeight = 300f)
        }
    }
}
