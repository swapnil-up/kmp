package com.kmp.gamedemo.game

import com.kmp.engine.game.BounceSystem
import com.kmp.engine.game.Component
import com.kmp.engine.game.EntityId
import com.kmp.engine.game.GameButton
import com.kmp.engine.game.InputMovement
import com.kmp.engine.game.InputMovementSystem
import com.kmp.engine.game.InputState
import com.kmp.engine.game.MovementSystem
import com.kmp.engine.game.Position
import com.kmp.engine.game.Size
import com.kmp.engine.game.SpriteComponent
import com.kmp.engine.game.System
import com.kmp.engine.game.Velocity
import com.kmp.engine.game.World

/**
 * Marks the player: the entity the camera follows and the one that collects
 * things.
 */
data class Player(val score: Int = 0) : Component

/**
 * Marks something the player can pick up.
 *
 * @property points What the player scores for picking it up.
 */
data class Collectible(val points: Int) : Component

/**
 * The player's current walk frame.
 */
data class WalkAnimation(
    val frame: Int = 0,
    val elapsed: Float = 0f,
) : Component

/**
 * How long each walk frame is shown, in seconds.
 */
private const val FRAME_SECONDS = 0.12f

/**
 * Picks up the things the player walks over.
 *
 * A collectible is removed when the player's box overlaps it. The overlap
 * is tested on the centres and the sizes rather than on the exact pixels,
 * so a player standing next to a coin still collects it — a game that
 * demands pixel precision makes players feel the game is wrong.
 */
class CollectSystem : System {

    override fun update(world: World, deltaSeconds: Float, input: InputState) {
        val player = world.entitiesWith(Player::class).firstOrNull() ?: return
        val playerPosition = world.component(player, Position::class) ?: return
        val playerSize = world.component(player, Size::class)

        val collected = mutableListOf<EntityId>()
        for (entity in world.entitiesWith(Collectible::class)) {
            val collectible = world.component(entity, Collectible::class) ?: continue
            val position = world.component(entity, Position::class) ?: continue
            val size = world.component(entity, Size::class)

            if (overlaps(playerPosition, playerSize, position, size)) {
                collected += entity
                world.set(player, Player(world.component(player, Player::class)!!.score + collectible.points))
            }
        }
        collected.forEach(world::destroy)
    }

    private fun overlaps(
        a: Position,
        aSize: Size?,
        b: Position,
        bSize: Size?,
    ): Boolean {
        val aHalfWidth = (aSize?.width ?: GameSprites.CELL.toFloat()) / 2f
        val aHalfHeight = (aSize?.height ?: GameSprites.CELL.toFloat()) / 2f
        val bHalfWidth = (bSize?.width ?: GameSprites.CELL.toFloat()) / 2f
        val bHalfHeight = (bSize?.height ?: GameSprites.CELL.toFloat()) / 2f

        // The positions are the centres of the boxes.
        val distanceX = kotlin.math.abs(a.x - b.x)
        val distanceY = kotlin.math.abs(a.y - b.y)

        return distanceX <= (aHalfWidth + bHalfWidth) &&
            distanceY <= (aHalfHeight + bHalfHeight)
    }
}

/**
 * Advances the player's walk animation.
 *
 * The animation only advances while the player is moving. A player who
 * stops stands still, rather than continuing to walk on the spot.
 */
class WalkAnimationSystem : System {

    override fun update(world: World, deltaSeconds: Float, input: InputState) {
        val player = world.entitiesWith(Player::class).firstOrNull() ?: return
        val animation = world.component(player, WalkAnimation::class) ?: return
        val velocity = world.component(player, Velocity::class)

        val moving = velocity != null && velocity.speed > 0f
        if (!moving) {
            // The player stands still, facing the way it was facing, rather
            // than continuing to walk on the spot.
            world.set(player, animation.copy(elapsed = 0f))
            setPlayerSprite(world, player, animation.frame)
            return
        }

        val elapsed = animation.elapsed + deltaSeconds
        val frame = (elapsed / FRAME_SECONDS).toInt() % GameSprites.WALK_FRAMES.size
        world.set(player, animation.copy(frame = frame, elapsed = elapsed))
        setPlayerSprite(world, player, frame)
    }

    /**
     * Points the player's sprite at the frame of the walk cycle.
     */
    private fun setPlayerSprite(world: World, player: EntityId, frame: Int) {
        val sprite = world.component(player, SpriteComponent::class) ?: return
        val name = GameSprites.WALK_FRAMES[frame % GameSprites.WALK_FRAMES.size]
        if (sprite.spriteName != name) {
            world.set(player, sprite.copy(spriteName = name))
        }
    }
}

/**
 * Builds the game world.
 *
 * The world is small and fixed: a floor to walk on, a few things to collect,
 * and the player. It is built in code rather than loaded from a level file
 * because a demo exists to show the engine works, not to show a level
 * format.
 *
 * @param worldWidth The width of the world, in world units.
 * @param worldHeight The height of the world, in world units.
 */
fun buildDemoWorld(worldWidth: Float, worldHeight: Float): World {
    val world = World()
    val atlas = GameSprites.atlas

    // The floor, as a grid of tiles.
    //
    // One tile stretched over the whole world would be cheaper, but a floor
    // made of many tiles is what a real game draws, and the demo exists to
    // show the engine doing the real thing.
    val tileSize = GameSprites.CELL.toFloat()
    val columns = (worldWidth / tileSize).toInt()
    val rows = (worldHeight / tileSize).toInt()
    for (column in 0 until columns) {
        for (row in 0 until rows) {
            val entity = world.createEntity()
            world.set(
                entity,
                Position(
                    x = (column + 0.5f) * tileSize,
                    y = (row + 0.5f) * tileSize,
                ),
            )
            world.set(entity, Size(tileSize, tileSize))
            world.set(entity, SpriteComponent(atlas, GameSprites.FLOOR, layer = 0))
        }
    }

    // The player.
    val player = world.createEntity()
    world.set(player, Position(worldWidth / 2f, worldHeight / 2f))
    world.set(player, Size(tileSize, tileSize))
    world.set(player, Velocity(0f, 0f))
    world.set(player, InputMovement(speed = 220f))
    world.set(player, Player())
    world.set(player, WalkAnimation())
    world.set(player, SpriteComponent(atlas, GameSprites.WALK_FRAMES.first(), layer = 10))

    // Things to collect.
    val collectibles = listOf(
        Triple(0.18f, 0.25f, 10),
        Triple(0.82f, 0.25f, 10),
        Triple(0.18f, 0.75f, 10),
        Triple(0.82f, 0.75f, 10),
        Triple(0.5f, 0.15f, 25),
        Triple(0.5f, 0.85f, 25),
    )
    collectibles.forEach { (fx, fy, points) ->
        val entity = world.createEntity()
        world.set(entity, Position(worldWidth * fx, worldHeight * fy))
        world.set(entity, Size(GameSprites.CELL.toFloat(), GameSprites.CELL.toFloat()))
        world.set(entity, Collectible(points))
        world.set(
            entity,
            SpriteComponent(
                atlas = atlas,
                spriteName = if (points >= 25) GameSprites.GEM else GameSprites.COIN,
                layer = 5,
            ),
        )
    }

    return world
}

/**
 * The systems the demo game runs, in order.
 *
 * The order matters. The input system sets the velocity, the movement
 * system uses it, the bounce system keeps the player inside the world, and
 * the collect system checks what the player has reached.
 */
fun demoSystems(worldWidth: Float, worldHeight: Float): List<System> = listOf(
    InputMovementSystem(),
    MovementSystem(),
    BounceSystem(worldWidth, worldHeight),
    CollectSystem(),
    WalkAnimationSystem(),
)

/**
 * The sprite the player should be drawn with, given their animation state.
 */
fun playerSpriteName(animation: WalkAnimation?): String =
    if (animation == null) {
        GameSprites.WALK_FRAMES.first()
    } else {
        GameSprites.WALK_FRAMES[animation.frame % GameSprites.WALK_FRAMES.size]
    }

/**
 * Whether the player is holding the fire button.
 */
fun isFiring(input: InputState): Boolean = input.isPressed(GameButton.FIRE)
