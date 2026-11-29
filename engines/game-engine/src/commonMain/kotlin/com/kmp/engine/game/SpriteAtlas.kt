package com.kmp.engine.game

/**
 * A rectangular region of a texture.
 *
 * The coordinates are in pixels, measured from the top-left of the texture,
 * which is how image files are addressed everywhere else. [u0], [v0], [u1]
 * and [v1] are the same region expressed as normalised texture
 * coordinates, in the range 0 to 1.
 *
 * @property x The left edge of the region, in pixels.
 * @property y The top edge of the region, in pixels.
 * @property width The width of the region, in pixels.
 * @property height The height of the region, in pixels.
 */
data class SpriteRegion(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
) {
    init {
        require(width > 0 && height > 0) {
            "a sprite region must have a positive size, was ${width}x$height"
        }
        require(x >= 0 && y >= 0) {
            "a sprite region cannot start before the texture, was at $x,$y"
        }
    }

    /** The right edge of the region, in pixels. */
    val right: Int get() = x + width

    /** The bottom edge of the region, in pixels. */
    val bottom: Int get() = y + height
}

/**
 * The coordinates of a region within a texture, normalised.
 *
 * A renderer samples a texture with these rather than with pixels, so the
 * same sprite can be drawn at any size without the texture being resized.
 *
 * @property u0 The left edge, as a fraction of the texture's width.
 * @property v0 The top edge, as a fraction of the texture's height.
 * @property u1 The right edge, as a fraction of the texture's width.
 * @property v1 The bottom edge, as a fraction of the texture's height.
 */
data class TextureCoords(
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float,
) {
    companion object {
        /** The whole texture. */
        val FULL = TextureCoords(0f, 0f, 1f, 1f)
    }
}

/**
 * A named image in a texture.
 *
 * A sprite is what an entity refers to. It names a region of a texture
 * rather than carrying pixels, so the same sprite can be used by many
 * entities and the texture is loaded once.
 */
data class Sprite(
    val name: String,
    val region: SpriteRegion,
    val coords: TextureCoords,
    /** Whether the sprite is drawn mirrored left to right. */
    val flipped: Boolean = false,
) {
    init {
        require(name.isNotBlank()) { "a sprite must be named" }
    }
}

/**
 * A texture and the sprites cut out of it.
 *
 * An atlas is one image holding many sprites. Packing them together means
 * one texture bind per frame instead of one per sprite, and it keeps the
 * number of images an app ships small.
 *
 * The atlas knows the size of its texture and where each sprite is, but it
 * does not hold the pixels. The pixels are loaded by a [TextureLoader],
 * which is a platform mechanism — the engine says what it needs and the
 * platform says how to get it.
 */
class SpriteAtlas(
    val name: String,
    val textureWidth: Int,
    val textureHeight: Int,
    private val sprites: Map<String, Sprite>,
) {
    init {
        require(name.isNotBlank()) { "an atlas must be named" }
        require(textureWidth > 0 && textureHeight > 0) {
            "an atlas's texture must have a positive size, " +
                "was ${textureWidth}x$textureHeight"
        }
    }

    /**
     * The names of every sprite in the atlas.
     */
    val spriteNames: Set<String> get() = sprites.keys

    /**
     * The sprite called [name], or null if the atlas has no such sprite.
     */
    fun sprite(name: String): Sprite? = sprites[name]

    /**
     * The sprite called [name].
     *
     * @throws IllegalArgumentException if the atlas has no such sprite. A
     *   missing sprite is a mistake in the asset, not something to be
     *   handled at runtime.
     */
    fun requireSprite(name: String): Sprite = sprite(name)
        ?: throw IllegalArgumentException(
            "the atlas '$this.name' has no sprite called '$name'; " +
                "it has ${spriteNames.sorted().joinToString(", ")}",
        )

    companion object {

        /**
         * Builds an atlas from a sheet of equally sized cells.
         *
         * This is the common case: one image, a grid of frames, and the
         * frame names given in reading order. A sprite sheet of a running
         * character is eight frames in a row, and this is how it is cut.
         *
         * @param name The atlas's name.
         * @param textureWidth The width of the sheet, in pixels.
         * @param textureHeight The height of the sheet, in pixels.
         * @param frameWidth The width of one cell, in pixels.
         * @param frameHeight The height of one cell, in pixels.
         * @param frameNames The names of the frames, in reading order.
         */
        fun fromGrid(
            name: String,
            textureWidth: Int,
            textureHeight: Int,
            frameWidth: Int,
            frameHeight: Int,
            frameNames: List<String>,
        ): SpriteAtlas {
            require(frameWidth > 0 && frameHeight > 0) {
                "a cell must have a positive size, was ${frameWidth}x$frameHeight"
            }
            require(frameNames.isNotEmpty()) { "an atlas must have at least one frame" }

            val columns = textureWidth / frameWidth
            val rows = textureHeight / frameHeight
            require(frameNames.size <= columns * rows) {
                "the atlas '$name' has ${columns * rows} cells but " +
                    "${frameNames.size} frame names were given"
            }

            val sprites = frameNames.mapIndexed { index, frameName ->
                val column = index % columns
                val row = index / columns
                val x = column * frameWidth
                val y = row * frameHeight
                frameName to Sprite(
                    name = frameName,
                    region = SpriteRegion(x, y, frameWidth, frameHeight),
                    coords = TextureCoords(
                        u0 = x.toFloat() / textureWidth,
                        v0 = y.toFloat() / textureHeight,
                        u1 = (x + frameWidth).toFloat() / textureWidth,
                        v1 = (y + frameHeight).toFloat() / textureHeight,
                    ),
                )
            }.toMap()

            return SpriteAtlas(name, textureWidth, textureHeight, sprites)
        }
    }
}
