package com.kmp.engine.game

/**
 * The sprite an entity is drawn with.
 *
 * @property atlas The atlas the sprite belongs to.
 * @property spriteName The name of the sprite within that atlas.
 * @property layer The layer the entity is drawn on. Entities on a higher
 *   layer are drawn over entities on a lower one.
 */
data class SpriteComponent(
    val atlas: SpriteAtlas,
    val spriteName: String,
    val layer: Int = 0,
) : Component

/**
 * Moves entities by their velocity.
 *
 * This is the system that turns a position and a velocity into motion:
 *
 * ```
 * position += velocity * dt
 * ```
 *
 * The world units are whatever the game chooses. The engine does not know
 * about pixels, so a game whose world is in metres and a game whose world is
 * in pixels both work.
 */
class MovementSystem : System {

    override fun update(world: World, deltaSeconds: Float, input: InputState) {
        for (entity in world.entitiesWith(Velocity::class)) {
            val velocity = world.component(entity, Velocity::class) ?: continue
            val position = world.component(entity, Position::class) ?: continue

            world.set(
                entity,
                Position(
                    x = position.x + velocity.x * deltaSeconds,
                    y = position.y + velocity.y * deltaSeconds,
                ),
            )
        }
    }
}

/**
 * Marks an entity as steered by the player's input.
 *
 * @property speed How fast the entity moves, in world units per second.
 */
data class InputMovement(val speed: Float) : Component

/**
 * Steers entities from the player's input.
 *
 * Entities with an [InputMovement] component are pushed in the direction the
 * player is holding, at the component's own speed. The speed is on the
 * component rather than on the system so that different entities can move
 * at different speeds — a fast player and a slow one, say — without needing
 * two systems.
 *
 * The direction is normalised, so holding up and up-right both move an
 * entity at the same speed. Without that, a diagonal would be faster than a
 * straight line, which is the classic bug in a diagonal movement scheme.
 *
 * The entity's velocity is set rather than accumulated, so it moves at
 * exactly the component's speed while the player is holding a direction and
 * stops when they let go. A game that wants inertia adds a second system
 * that eases the velocity towards the target instead of setting it.
 */
class InputMovementSystem : System {

    override fun update(world: World, deltaSeconds: Float, input: InputState) {
        val direction = input.movementDirection
        if (direction.length == 0f) return

        val normalized = direction.normalized()
        for (entity in world.entitiesWith(InputMovement::class)) {
            val movement = world.component(entity, InputMovement::class) ?: continue
            val velocity = normalized * movement.speed

            world.set(entity, Velocity(velocity.x, velocity.y))
        }
    }
}

/**
 * Bounces entities off the edges of the world.
 *
 * An entity that reaches an edge has its velocity reversed, and is pushed
 * back inside so it cannot get stuck outside. The push matters: without it,
 * an entity moving fast enough to cross the whole world in one step would
 * end up just outside the edge, reverse, and cross back — forever.
 *
 * @property width The width of the world, in world units.
 * @property height The height of the world, in world units.
 */
class BounceSystem(
    private val width: Float,
    private val height: Float,
) : System {

    init {
        require(width > 0f && height > 0f) {
            "the world must have a positive size, was ${width}x$height"
        }
    }

    override fun update(world: World, deltaSeconds: Float, input: InputState) {
        for (entity in world.entitiesWith(Velocity::class)) {
            val position = world.component(entity, Position::class) ?: continue
            val velocity = world.component(entity, Velocity::class) ?: continue
            val size = world.component(entity, Size::class)

            val halfWidth = size?.let { it.width / 2f } ?: 0f
            val halfHeight = size?.let { it.height / 2f } ?: 0f

            var newX = position.x
            var newY = position.y
            var newVx = velocity.x
            var newVy = velocity.y

            if (newX < halfWidth) {
                newX = halfWidth
                newVx = -newVx
            } else if (newX > width - halfWidth) {
                newX = width - halfWidth
                newVx = -newVx
            }

            if (newY < halfHeight) {
                newY = halfHeight
                newVy = -newVy
            } else if (newY > height - halfHeight) {
                newY = height - halfHeight
                newVy = -newVy
            }

            if (newX != position.x || newY != position.y) {
                world.set(entity, Position(newX, newY))
            }
            if (newVx != velocity.x || newVy != velocity.y) {
                world.set(entity, Velocity(newVx, newVy))
            }
        }
    }
}
