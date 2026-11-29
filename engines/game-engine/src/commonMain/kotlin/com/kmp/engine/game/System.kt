package com.kmp.engine.game

/**
 * A piece of behaviour that runs against the world.
 *
 * A system reads components, decides what should change, and writes the
 * changes back. It owns no state of its own beyond what it needs between
 * frames; if it needs to remember something, that something is a component
 * on an entity, so it is saved and restored with the rest of the world.
 *
 * Systems run in the order they were added to the [GameLoop]. The order
 * matters: movement reads a position and writes a new one, so it must run
 * after the systems that change velocity, and before the systems that
 * collide things.
 *
 * The input is passed in rather than reached for, so that a system can be
 * driven by a recorded input in a test without the loop being involved.
 */
interface System {

    /**
     * Advances the system by [deltaSeconds].
     *
     * The delta is the fixed timestep, not the time since the last frame.
     * A fixed timestep is what makes the simulation deterministic: the same
     * inputs produce the same result on a fast phone and a slow one.
     */
    fun update(world: World, deltaSeconds: Float, input: InputState)
}

/**
 * Where an entity is, in world units.
 *
 * The world origin is the top-left corner, x grows to the right and y grows
 * downwards. This matches screen coordinates, so a renderer can draw a
 * position without flipping it, and it matches the way sprites are laid out
 * in an atlas.
 */
data class Position(val x: Float, val y: Float) : Component {

    /** This position as a vector. */
    val vector: Vec2 get() = Vec2(x, y)
}

/**
 * How fast an entity is moving, in world units per second.
 */
data class Velocity(val x: Float, val y: Float) : Component {

    /** This velocity as a vector. */
    val vector: Vec2 get() = Vec2(x, y)

    /** The speed, regardless of direction. */
    val speed: Float get() = vector.length
}

/**
 * The size of an entity, in world units.
 *
 * The size is used for collision and for drawing a sprite whose texture has
 * no intrinsic size of its own.
 */
data class Size(val width: Float, val height: Float) : Component {
    init {
        require(width >= 0f && height >= 0f) {
            "a size cannot be negative, was ${width}x$height"
        }
    }

    /** The centre of a box of this size whose top-left is at the origin. */
    val center: Vec2 get() = Vec2(width / 2f, height / 2f)
}
