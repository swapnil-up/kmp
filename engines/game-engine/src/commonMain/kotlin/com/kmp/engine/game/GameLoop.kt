package com.kmp.engine.game

import kotlin.math.min

/**
 * The result of one call to [GameLoop.update].
 *
 * @property steps How many fixed steps were run.
 * @property alpha How far the renderer should interpolate between the
 *   previous state and the current one, from 0 to 1.
 * @property elapsed The time the steps covered, in seconds.
 */
data class FrameResult(
    val steps: Int,
    val alpha: Float,
    val elapsed: Float,
)

/**
 * Runs a game's systems at a fixed rate.
 *
 * **The simulation advances in fixed steps, no matter how long a frame took.**
 * This is the whole point of the loop. A system that moves something by
 * `speed * dt` produces a different result if `dt` is whatever the last
 * frame happened to take: a phone that drops a frame would move everything
 * further that frame, and a game would behave differently depending on how
 * busy the device is.
 *
 * With a fixed step, the simulation is the same on every device. A frame
 * that arrives early contributes nothing; a frame that arrives late
 * contributes several steps, or is dropped if it is late enough that
 * catching up would make things worse.
 *
 * **Drawing is not stepped.** The renderer draws the state as it stands,
 * but between two steps the screen shows the previous state blended
 * towards the current one by [alpha]. Without this, a game running at 60
 * steps per second on a 120 Hz screen would draw the same frame twice and
 * appear to judder.
 */
class GameLoop(
    /**
     * The length of one simulation step, in seconds.
     *
     * 1/60th of a second is the usual choice. The step does not have to
     * match the screen's refresh rate; it has to be small enough that the
     * simulation looks smooth and large enough that the arithmetic is
     * cheap.
     */
    val stepSeconds: Float = 1f / 60f,

    /**
     * The most steps one update may run.
     *
     * If a frame takes far too long — the app was backgrounded, the device
     * was asleep, the debugger was paused — catching up would mean running
     * thousands of steps at once, which would take longer than the next
     * frame and make things worse. The loop gives up on the excess instead.
     *
     * The time that is dropped is real time the game did not simulate, so
     * the game runs slower than real time after a long stall. That is the
     * right trade: a game that briefly slows down is better than a game
     * that freezes while it catches up.
     */
    val maxStepsPerFrame: Int = 5,
) {
    init {
        require(stepSeconds > 0f) { "the step must be longer than zero seconds" }
        require(maxStepsPerFrame > 0) { "a frame must be allowed at least one step" }
    }

    private val systems = mutableListOf<System>()
    private var accumulator = 0f

    /**
     * The time left over from the last update, less than one step.
     *
     * This is the fraction of a step that has been accumulated but not yet
     * run, and it is what the renderer interpolates by.
     */
    val alpha: Float get() = (accumulator / stepSeconds).coerceIn(0f, 1f)

    /**
     * The systems, in the order they run.
     */
    val systemList: List<System> get() = systems.toList()

    /**
     * Adds a system to the end of the list.
     *
     * The order is the order in which the systems run. A movement system
     * added after an acceleration system sees the new velocity; added
     * before it, it does not.
     */
    fun addSystem(system: System): GameLoop {
        systems += system
        return this
    }

    /**
     * Adds several systems at once, in order.
     */
    fun addSystems(vararg newSystems: System): GameLoop {
        newSystems.forEach(::addSystem)
        return this
    }

    /**
     * Adds several systems at once, in order.
     */
    fun addSystems(newSystems: List<System>): GameLoop {
        newSystems.forEach(::addSystem)
        return this
    }

    /**
     * Removes every system.
     */
    fun clearSystems() {
        systems.clear()
    }

    /**
     * Advances the simulation.
     *
     * @param world The world to update.
     * @param deltaSeconds How much time has passed since the last call.
     * @param input The player's input for this frame.
     * @return what the update did: how many steps ran, and how far to
     *   interpolate when drawing.
     */
    fun update(
        world: World,
        deltaSeconds: Float,
        input: InputState = InputState.EMPTY,
    ): FrameResult {
        if (deltaSeconds.isNaN() || deltaSeconds < 0f) return FrameResult(0, alpha, 0f)

        accumulator += deltaSeconds

        var steps = 0
        var elapsed = 0f
        while (accumulator >= stepSeconds && steps < maxStepsPerFrame) {
            systems.forEach { it.update(world, stepSeconds, input) }
            accumulator -= stepSeconds
            elapsed += stepSeconds
            steps++
        }

        // The frame was late enough that catching up would cost more than it
        // is worth. The excess time is dropped rather than simulated.
        //
        // The accumulator is left at just under a step, not at exactly a
        // step. An accumulator of exactly a step would make the
        // interpolation factor exactly 1, which tells the renderer to show
        // the next state in full — and there is no next state, because the
        // step that would have produced it was the one that was dropped.
        if (accumulator >= stepSeconds) {
            accumulator = stepSeconds * ALPHA_CEILING
        }

        return FrameResult(steps, alpha, elapsed)
    }

    private companion object {
        /**
         * How close to a whole step the accumulator is left when the excess
         * time is dropped.
         *
         * Just short of a step, so the interpolation factor stays below one.
         */
        const val ALPHA_CEILING = 0.999f
    }
}
