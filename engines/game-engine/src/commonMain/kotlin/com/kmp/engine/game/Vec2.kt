package com.kmp.engine.game

import kotlin.math.sqrt

/**
 * A point or a vector in two dimensions.
 *
 * This is the currency of the engine. Positions, velocities, sizes and input
 * directions are all [Vec2]s, so the arithmetic between them is written once
 * here rather than being re-derived in every system.
 *
 * The type is immutable. A system that moves an entity says so by returning
 * a new vector; it does not mutate one in place. That means a frame's worth
 * of state is a value that can be compared, stored in a snapshot, or handed
 * to another thread without a defensive copy.
 */
data class Vec2(
    val x: Float,
    val y: Float,
) {
    operator fun plus(other: Vec2): Vec2 = Vec2(x + other.x, y + other.y)

    operator fun minus(other: Vec2): Vec2 = Vec2(x - other.x, y - other.y)

    operator fun times(scale: Float): Vec2 = Vec2(x * scale, y * scale)

    operator fun div(scale: Float): Vec2 = Vec2(x / scale, y / scale)

    operator fun unaryMinus(): Vec2 = Vec2(-x, -y)

    /** The vector's length. */
    val length: Float get() = sqrt(x * x + y * y)

    /**
     * The unit vector pointing the same way, or [ZERO] if this vector has no
     * direction.
     *
     * Normalising a zero vector would divide by zero, so the zero vector is
     * returned unchanged. A system that normalises a velocity of zero gets a
     * velocity of zero, which is the right answer.
     */
    fun normalized(): Vec2 {
        val magnitude = length
        return if (magnitude == 0f) ZERO else this / magnitude
    }

    /** Whether the two vectors point the same way, ignoring magnitude. */
    fun sameDirection(other: Vec2): Boolean = normalized() == other.normalized()

    companion object {
        val ZERO = Vec2(0f, 0f)
        val UP = Vec2(0f, -1f)
        val DOWN = Vec2(0f, 1f)
        val LEFT = Vec2(-1f, 0f)
        val RIGHT = Vec2(1f, 0f)
    }
}
