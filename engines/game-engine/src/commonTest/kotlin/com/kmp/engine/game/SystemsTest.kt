package com.kmp.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SystemsTest {

    private fun worldWithMover(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
    ): Pair<World, EntityId> {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(x, y))
        world.set(entity, Velocity(vx, vy))
        return world to entity
    }

    @Test
    fun `movement moves an entity by its velocity`() {
        val (world, entity) = worldWithMover(0f, 0f, 100f, 50f)

        MovementSystem().update(world, 0.5f, InputState.EMPTY)

        assertEquals(Position(50f, 25f), world.get<Position>(entity))
    }

    @Test
    fun `movement leaves an entity without a position alone`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Velocity(100f, 0f))

        MovementSystem().update(world, 0.5f, InputState.EMPTY)

        assertEquals(null, world.get<Position>(entity))
    }

    @Test
    fun `input movement sets the velocity to the input direction`() {
        val (world, entity) = worldWithMover(0f, 0f, 0f, 0f)
        world.set(entity, InputMovement(speed = 100f))

        val input = InputState(buttons = setOf(GameButton.RIGHT))
        InputMovementSystem().update(world, 1f / 60f, input)

        assertEquals(Velocity(100f, 0f), world.get<Velocity>(entity))
    }

    @Test
    fun `input movement is the same speed in every direction`() {
        fun speedFor(button: GameButton): Float {
            val (world, entity) = worldWithMover(0f, 0f, 0f, 0f)
            world.set(entity, InputMovement(speed = 100f))

            InputMovementSystem().update(
                world,
                1f / 60f,
                InputState(buttons = setOf(button)),
            )
            return world.get<Velocity>(entity)!!.speed
        }

        // A diagonal must not be faster than a straight line.
        assertEquals(100f, speedFor(GameButton.RIGHT))
        assertEquals(100f, speedFor(GameButton.UP))
    }

    @Test
    fun `input movement does nothing when no direction is held`() {
        val (world, entity) = worldWithMover(0f, 0f, 0f, 0f)
        world.set(entity, InputMovement(speed = 100f))

        InputMovementSystem().update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(Velocity(0f, 0f), world.get<Velocity>(entity))
    }

    @Test
    fun `an entity bounces off the left edge`() {
        val (world, entity) = worldWithMover(-10f, 50f, 100f, 0f)

        BounceSystem(width = 200f, height = 200f).update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(Position(0f, 50f), world.get<Position>(entity))
        assertEquals(Velocity(-100f, 0f), world.get<Velocity>(entity))
    }

    @Test
    fun `an entity bounces off the right edge`() {
        val (world, entity) = worldWithMover(210f, 50f, 100f, 0f)

        BounceSystem(width = 200f, height = 200f).update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(Position(200f, 50f), world.get<Position>(entity))
        assertEquals(Velocity(-100f, 0f), world.get<Velocity>(entity))
    }

    @Test
    fun `an entity bounces off the bottom edge`() {
        val (world, entity) = worldWithMover(50f, 210f, 0f, 100f)

        BounceSystem(width = 200f, height = 200f).update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(Position(50f, 200f), world.get<Position>(entity))
        assertEquals(Velocity(0f, -100f), world.get<Velocity>(entity))
    }

    @Test
    fun `an entity inside the world is not touched`() {
        val (world, entity) = worldWithMover(50f, 50f, 100f, 0f)

        BounceSystem(width = 200f, height = 200f).update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(Position(50f, 50f), world.get<Position>(entity))
        assertEquals(Velocity(100f, 0f), world.get<Velocity>(entity))
    }

    @Test
    fun `a bouncing entity is pushed inside the edge it hit`() {
        // An entity that has already crossed the edge — because it moved
        // fast enough to go past it in one step — would otherwise end up
        // outside the world, reverse, and cross straight back.
        val (world, entity) = worldWithMover(250f, 50f, 1000f, 0f)

        BounceSystem(width = 200f, height = 200f).update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(200f, world.get<Position>(entity)!!.x)
    }

    @Test
    fun `a sized entity bounces off the edge by its half size`() {
        val world = World()
        val entity = world.createEntity()
        world.set(entity, Position(5f, 50f))
        world.set(entity, Velocity(-100f, 0f))
        world.set(entity, Size(20f, 20f))

        BounceSystem(width = 200f, height = 200f).update(world, 1f / 60f, InputState.EMPTY)

        assertEquals(10f, world.get<Position>(entity)!!.x)
    }
}

class InputStateTest {

    @Test
    fun `no input means no movement`() {
        assertEquals(0f, InputState.EMPTY.movementDirection.length)
    }

    @Test
    fun `a held button gives a direction`() {
        val input = InputState(buttons = setOf(GameButton.RIGHT))

        assertEquals(Vec2.RIGHT, input.movementDirection)
    }

    @Test
    fun `opposite buttons cancel out`() {
        val input = InputState(buttons = setOf(GameButton.LEFT, GameButton.RIGHT))

        assertEquals(0f, input.movementDirection.length)
    }

    @Test
    fun `the stick and the buttons agree`() {
        val fromStick = InputState(axes = mapOf(GameAxis.HORIZONTAL to 1f))
        val fromButton = InputState(buttons = setOf(GameButton.RIGHT))

        assertEquals(fromButton.movementDirection, fromStick.movementDirection)
    }

    @Test
    fun `a button is pressed when it is held`() {
        val input = InputState(buttons = setOf(GameButton.FIRE))

        assertTrue(input.isPressed(GameButton.FIRE))
        assertTrue(!input.isPressed(GameButton.ACTION))
    }

    @Test
    fun `an axis that is not being moved reads as zero`() {
        assertEquals(0f, InputState.EMPTY.axis(GameAxis.HORIZONTAL))
    }
}
