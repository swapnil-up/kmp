package com.kmp.engine.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpriteAtlasTest {

    @Test
    fun `a grid atlas cuts its sheet into cells`() {
        val atlas = SpriteAtlas.fromGrid(
            name = "hero",
            textureWidth = 128,
            textureHeight = 64,
            frameWidth = 32,
            frameHeight = 64,
            frameNames = listOf("walk0", "walk1", "walk2", "walk3"),
        )

        assertEquals(setOf("walk0", "walk1", "walk2", "walk3"), atlas.spriteNames)
        assertEquals(SpriteRegion(0, 0, 32, 64), atlas.requireSprite("walk0").region)
        assertEquals(SpriteRegion(32, 0, 32, 64), atlas.requireSprite("walk1").region)
        assertEquals(SpriteRegion(96, 0, 32, 64), atlas.requireSprite("walk3").region)
    }

    @Test
    fun `a grid atlas wraps onto the next row`() {
        val atlas = SpriteAtlas.fromGrid(
            name = "tiles",
            textureWidth = 64,
            textureHeight = 64,
            frameWidth = 32,
            frameHeight = 32,
            frameNames = listOf("a", "b", "c", "d"),
        )

        // Two cells per row, so the third frame starts the second row.
        assertEquals(SpriteRegion(0, 0, 32, 32), atlas.requireSprite("a").region)
        assertEquals(SpriteRegion(32, 0, 32, 32), atlas.requireSprite("b").region)
        assertEquals(SpriteRegion(0, 32, 32, 32), atlas.requireSprite("c").region)
        assertEquals(SpriteRegion(32, 32, 32, 32), atlas.requireSprite("d").region)
    }

    @Test
    fun `texture coordinates are the fraction of the texture`() {
        val atlas = SpriteAtlas.fromGrid(
            name = "hero",
            textureWidth = 128,
            textureHeight = 64,
            frameWidth = 32,
            frameHeight = 64,
            frameNames = listOf("first", "second"),
        )

        assertEquals(
            TextureCoords(0f, 0f, 0.25f, 1f),
            atlas.requireSprite("first").coords,
        )
        assertEquals(
            TextureCoords(0.25f, 0f, 0.5f, 1f),
            atlas.requireSprite("second").coords,
        )
    }

    @Test
    fun `a missing sprite is null rather than an error`() {
        val atlas = SpriteAtlas.fromGrid(
            name = "hero",
            textureWidth = 32,
            textureHeight = 32,
            frameWidth = 32,
            frameHeight = 32,
            frameNames = listOf("only"),
        )

        assertNull(atlas.sprite("missing"))
    }

    @Test
    fun `requiring a missing sprite fails with a helpful message`() {
        val atlas = SpriteAtlas.fromGrid(
            name = "hero",
            textureWidth = 32,
            textureHeight = 32,
            frameWidth = 32,
            frameHeight = 32,
            frameNames = listOf("only"),
        )

        val failure = assertFailsWith<IllegalArgumentException> {
            atlas.requireSprite("missing")
        }

        assertTrue(
            failure.message!!.contains("missing"),
            "the message should name the missing sprite: ${failure.message}",
        )
        assertTrue(
            failure.message!!.contains("only"),
            "the message should list the sprites that do exist: ${failure.message}",
        )
    }

    @Test
    fun `more frame names than cells is refused`() {
        val failure = assertFailsWith<IllegalArgumentException> {
            SpriteAtlas.fromGrid(
                name = "hero",
                textureWidth = 32,
                textureHeight = 32,
                frameWidth = 32,
                frameHeight = 32,
                frameNames = listOf("one", "two"),
            )
        }

        assertTrue(
            failure.message!!.contains("cells"),
            "the message should say how many cells there are: ${failure.message}",
        )
    }

    @Test
    fun `a sprite region must have a positive size`() {
        assertFailsWith<IllegalArgumentException> {
            SpriteRegion(0, 0, 0, 10)
        }
    }

    @Test
    fun `a sprite region cannot start before the texture`() {
        assertFailsWith<IllegalArgumentException> {
            SpriteRegion(-1, 0, 10, 10)
        }
    }
}
