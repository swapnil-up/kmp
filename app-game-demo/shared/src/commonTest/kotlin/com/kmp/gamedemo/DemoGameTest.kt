package com.kmp.gamedemo

import com.kmp.engine.game.GameButton
import com.kmp.engine.game.GameLoop
import com.kmp.engine.game.InputState
import com.kmp.engine.game.Position
import com.kmp.gamedemo.game.Collectible
import com.kmp.gamedemo.game.GameSprites
import com.kmp.gamedemo.game.Player
import com.kmp.gamedemo.game.WalkAnimation
import com.kmp.gamedemo.game.buildDemoWorld
import com.kmp.gamedemo.game.demoSystems
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DemoGameTest {

    private val worldWidth = 640f
    private val worldHeight = 360f

    private fun loop(): GameLoop = GameLoop().apply {
        addSystems(demoSystems(worldWidth, worldHeight))
    }

    @Test
    fun `the world has a player and the collectibles`() {
        val world = buildDemoWorld(worldWidth, worldHeight)

        assertEquals(1, world.entitiesWith(Player::class).size)
        assertEquals(6, world.entitiesWith(Collectible::class).size)
    }

    @Test
    fun `the atlas cuts the sheet into the frames the sprite script draws`() {
        val atlas = GameSprites.atlas

        // The coin is the fifth cell of the first row.
        assertEquals(128, atlas.requireSprite(GameSprites.COIN).region.x)
        assertEquals(0, atlas.requireSprite(GameSprites.COIN).region.y)

        // The gem is the sixth.
        assertEquals(160, atlas.requireSprite(GameSprites.GEM).region.x)

        // The wall and the floor are on the second row.
        assertEquals(32, atlas.requireSprite(GameSprites.WALL).region.y)
        assertEquals(32, atlas.requireSprite(GameSprites.FLOOR).region.y)
    }

    @Test
    fun `holding right moves the player right`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()
        val startX = world.get<Position>(player)!!.x

        repeat(30) {
            loop.update(world, 1f / 60f, InputState(buttons = setOf(GameButton.RIGHT)))
        }

        assertTrue(world.get<Position>(player)!!.x > startX, "the player should have moved right, from $startX to ${world.get<Position>(player)!!.x}")
    }

    @Test
    fun `holding left moves the player left`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()
        val startX = world.get<Position>(player)!!.x

        repeat(30) {
            loop.update(world, 1f / 60f, InputState(buttons = setOf(GameButton.LEFT)))
        }

        assertTrue(world.get<Position>(player)!!.x < startX, "the player should have moved left, from $startX to ${world.get<Position>(player)!!.x}")
    }

    @Test
    fun `the player stays inside the world`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()

        // Hold right for long enough to run into the right-hand wall.
        repeat(300) {
            loop.update(world, 1f / 60f, InputState(buttons = setOf(GameButton.RIGHT)))
        }

        val position = world.get<Position>(player)!!
        assertTrue(position.x <= worldWidth, "the player should not be past the right edge, was at ${position.x}")
        assertTrue(position.x >= 0f, "the player should not be past the left edge, was at ${position.x}")
    }

    @Test
    fun `walking over a collectible collects it`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()

        // The top-left coin is at 18% across and 25% down.
        val coin = world.entitiesWith(Collectible::class).first()
        val coinPosition = world.get<Position>(coin)!!

        // Put the player on the coin and run one step.
        world.set(player, Position(coinPosition.x, coinPosition.y))
        loop.update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(5, world.entitiesWith(Collectible::class).size)
        assertEquals(10, world.get<Player>(player)!!.score)
    }

    @Test
    fun `a gem is worth more than a coin`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()

        val gem = world.entitiesWith(Collectible::class)
            .first { world.get<Collectible>(it)!!.points == 25 }
        val gemPosition = world.get<Position>(gem)!!

        world.set(player, Position(gemPosition.x, gemPosition.y))
        loop.update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(25, world.get<Player>(player)!!.score)
    }

    @Test
    fun `the player walks while it is moving`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()

        val startFrame = world.get<WalkAnimation>(player)!!.frame
        repeat(10) {
            loop.update(world, 1f / 60f, InputState(buttons = setOf(GameButton.RIGHT)))
        }

        assertTrue(world.get<WalkAnimation>(player)!!.frame != startFrame, "the walk animation should have advanced")
    }

    @Test
    fun `the player stands still when there is no input`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()
        val start = world.get<Position>(player)!!

        repeat(30) {
            loop.update(world, 1f / 60f, InputState.EMPTY)
        }

        assertEquals(start, world.get<Position>(player))
    }

    @Test
    fun `the player has a sprite`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val player = world.entitiesWith(Player::class).first()

        val sprite = world.get<com.kmp.engine.game.SpriteComponent>(player)
        assertNotNull(sprite)
        assertTrue(sprite.spriteName in GameSprites.ALL_FRAMES, "the player's sprite should be one of the sheet's frames, was ${sprite.spriteName}")
    }

    @Test
    fun `a collected item is gone from the world`() {
        val world = buildDemoWorld(worldWidth, worldHeight)
        val loop = loop()
        val player = world.entitiesWith(Player::class).first()

        val coin = world.entitiesWith(Collectible::class).first()
        val coinPosition = world.get<Position>(coin)!!
        world.set(player, Position(coinPosition.x, coinPosition.y))

        loop.update(world, 1f / 60f, InputState.EMPTY)

        assertNull(world.get<Collectible>(coin))
    }
}
