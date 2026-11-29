package com.kmp.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Vec2Test {

    @Test
    fun `vectors add and subtract`() {
        assertEquals(Vec2(3f, 4f), Vec2(1f, 2f) + Vec2(2f, 2f))
        assertEquals(Vec2(-1f, 0f), Vec2(1f, 2f) - Vec2(2f, 2f))
    }

    @Test
    fun `a vector scales`() {
        assertEquals(Vec2(2f, 4f), Vec2(1f, 2f) * 2f)
        assertEquals(Vec2(0.5f, 1f), Vec2(1f, 2f) / 2f)
    }

    @Test
    fun `the length of a vector`() {
        assertEquals(5f, Vec2(3f, 4f).length)
        assertEquals(0f, Vec2.ZERO.length)
    }

    @Test
    fun `normalising gives a unit vector`() {
        val normalized = Vec2(3f, 4f).normalized()

        assertEquals(1f, normalized.length)
        assertEquals(0.6f, normalized.x)
        assertEquals(0.8f, normalized.y)
    }

    @Test
    fun `normalising a zero vector leaves it alone`() {
        // Dividing by zero would give NaN, which would then spread through
        // every position in the game.
        assertEquals(Vec2.ZERO, Vec2.ZERO.normalized())
    }

    @Test
    fun `two vectors point the same way`() {
        assertTrue(Vec2(1f, 0f).sameDirection(Vec2(100f, 0f)))
        assertTrue(!Vec2(1f, 0f).sameDirection(Vec2(0f, 1f)))
    }

    @Test
    fun `negating a vector reverses it`() {
        assertEquals(Vec2(-1f, -2f), -Vec2(1f, 2f))
    }
}
