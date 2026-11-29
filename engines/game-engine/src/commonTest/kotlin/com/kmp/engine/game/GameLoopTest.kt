package com.kmp.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameLoopTest {

    /**
     * A system that counts how many times it ran and how much time it was
     * given.
     */
    private class CountingSystem : System {
        var calls = 0
        var totalDelta = 0f

        override fun update(world: World, deltaSeconds: Float, input: InputState) {
            calls++
            totalDelta += deltaSeconds
        }
    }

    // The step and the frame lengths below are all multiples of a quarter of
    // a second. Those are exact in binary floating point, so a frame that is
    // meant to be exactly twice a step is exactly twice a step, and the tests
    // measure the loop rather than the rounding of the arithmetic.
    private val step = 0.25f

    @Test
    fun `a frame shorter than a step runs no steps`() {
        val loop = GameLoop(stepSeconds = step)
        val system = CountingSystem()
        loop.addSystem(system)

        val result = loop.update(World(), 0.125f)

        assertEquals(0, system.calls)
        assertEquals(0, result.steps)
    }

    @Test
    fun `a frame longer than a step runs as many steps as it covers`() {
        val loop = GameLoop(stepSeconds = step)
        val system = CountingSystem()
        loop.addSystem(system)

        // Half a second covers two quarter-second steps.
        val result = loop.update(World(), 0.5f)

        assertEquals(2, system.calls)
        assertEquals(2, result.steps)
    }

    @Test
    fun `a late frame runs several steps to catch up`() {
        val loop = GameLoop(stepSeconds = step)
        val system = CountingSystem()
        loop.addSystem(system)

        // Three steps' worth of time arrives in one frame.
        val result = loop.update(World(), 0.75f)

        assertEquals(3, system.calls)
        assertEquals(3, result.steps)
    }

    @Test
    fun `the simulation advances by a fixed amount however long the frame took`() {
        val loop = GameLoop(stepSeconds = step)
        val system = CountingSystem()
        loop.addSystem(system)

        loop.update(World(), 1.25f)

        // Five steps of a quarter of a second each: the same total, whatever
        // the frame length was.
        assertEquals(5 * step, system.totalDelta)
    }

    @Test
    fun `a very late frame does not run more than the maximum number of steps`() {
        val loop = GameLoop(stepSeconds = step, maxStepsPerFrame = 5)
        val system = CountingSystem()
        loop.addSystem(system)

        // Ten seconds of time in one frame. Catching up would run forty steps,
        // which would take longer than the next frame.
        val result = loop.update(World(), 10f)

        assertEquals(5, system.calls)
        assertEquals(5, result.steps)
    }

    @Test
    fun `the excess time of a very late frame is dropped`() {
        val loop = GameLoop(stepSeconds = step, maxStepsPerFrame = 5)

        loop.update(World(), 10f)

        // After dropping the excess, the accumulator holds less than a step.
        assertTrue(loop.alpha < 1f)
    }

    @Test
    fun `the leftover time carries over to the next frame`() {
        val loop = GameLoop(stepSeconds = step)
        val system = CountingSystem()
        loop.addSystem(system)

        // Half a step, then half a step. Together they make one step.
        loop.update(World(), 0.125f)
        assertEquals(0, system.calls)

        loop.update(World(), 0.125f)
        assertEquals(1, system.calls)
    }

    @Test
    fun `alpha reports how far into the next step the loop is`() {
        val loop = GameLoop(stepSeconds = step)

        loop.update(World(), 0.125f)

        assertEquals(0.5f, loop.alpha)
    }

    @Test
    fun `a negative delta runs no steps`() {
        val loop = GameLoop()
        val system = CountingSystem()
        loop.addSystem(system)

        val result = loop.update(World(), -1f)

        assertEquals(0, system.calls)
        assertEquals(0, result.steps)
    }

    @Test
    fun `a delta of zero runs no steps`() {
        val loop = GameLoop()
        val system = CountingSystem()
        loop.addSystem(system)

        loop.update(World(), 0f)

        assertEquals(0, system.calls)
    }

    @Test
    fun `systems run in the order they were added`() {
        val order = mutableListOf<String>()
        val loop = GameLoop(stepSeconds = step)
        loop.addSystem(RecordingSystem("first", order))
        loop.addSystem(RecordingSystem("second", order))
        loop.addSystem(RecordingSystem("third", order))

        loop.update(World(), 0.25f)

        assertEquals(listOf("first", "second", "third"), order)
    }

    @Test
    fun `the input is passed to the systems`() {
        val seen = mutableListOf<InputState>()
        val loop = GameLoop(stepSeconds = step)
        loop.addSystem(CapturingSystem(seen))

        val input = InputState(buttons = setOf(GameButton.FIRE))
        loop.update(World(), 0.25f, input)

        assertEquals(1, seen.size)
        assertTrue(seen.first().isPressed(GameButton.FIRE))
    }

    @Test
    fun `the same input produces the same result on a fast and a slow frame`() {
        fun run(frameSeconds: Float): Float {
            val world = World()
            val entity = world.createEntity()
            world.set(entity, Position(0f, 0f))
            world.set(entity, Velocity(100f, 0f))

            val loop = GameLoop(stepSeconds = step)
            loop.addSystem(MovementSystem())

            // The same total time, delivered in different frame lengths.
            var elapsed = 0f
            while (elapsed < 2f) {
                loop.update(world, frameSeconds)
                elapsed += frameSeconds
            }
            return world.get<Position>(entity)!!.x
        }

        // Two seconds of movement at 100 units per second is 200 units, no
        // matter how the time was divided up into frames.
        assertEquals(200f, run(0.25f))
        assertEquals(200f, run(0.5f))
        assertEquals(200f, run(0.125f))
    }

    private class RecordingSystem(
        private val label: String,
        private val order: MutableList<String>,
    ) : System {
        override fun update(world: World, deltaSeconds: Float, input: InputState) {
            order += label
        }
    }

    private class CapturingSystem(
        private val seen: MutableList<InputState>,
    ) : System {
        override fun update(world: World, deltaSeconds: Float, input: InputState) {
            seen += input
        }
    }
}
