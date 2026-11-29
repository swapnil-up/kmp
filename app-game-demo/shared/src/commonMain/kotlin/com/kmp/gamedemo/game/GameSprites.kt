package com.kmp.gamedemo.game

import com.kmp.engine.game.SpriteAtlas

/**
 * The game's sprite sheet.
 *
 * The sheet is a grid of 32 by 32 cells, laid out as the sprite script
 * draws it:
 *
 * ```
 *   walk0 walk1 walk2 walk3 coin  gem
 *   walk4 walk5 walk6 walk7 wall  floor
 * ```
 *
 * The second row repeats the walk cycle with the legs swapped, so the
 * animation reads as a cycle rather than as a jump.
 *
 * The atlas is built in code rather than loaded from a file. The sheet's
 * layout is fixed and known, and an atlas is a map from a name to a region —
 * building it in code means a typo in a sprite name is a compile error
 * rather than an invisible sprite.
 */
object GameSprites {

    /** The width of one cell in the sheet, in pixels. */
    const val CELL = 32

    /** The width of the whole sheet, in pixels. */
    const val TEXTURE_WIDTH = 192

    /** The height of the whole sheet, in pixels. */
    const val TEXTURE_HEIGHT = 64

    /** The frames of the walk cycle, in order. */
    val WALK_FRAMES = listOf("walk0", "walk1", "walk2", "walk3")

    /** The coin. */
    const val COIN = "coin"

    /** The gem. */
    const val GEM = "gem"

    /** The wall tile. */
    const val WALL = "wall"

    /** The floor tile. */
    const val FLOOR = "floor"

    /**
     * The sheet's frames, in the order the sprite script draws them.
     *
     * The sheet is six cells wide and two cells tall, so the frames go
     * across the first row and then along the second:
     *
     * ```
     *   walk0 walk1 walk2 walk3 coin  gem
     *   walk4 walk5 walk6 walk7 wall  floor
     * ```
     *
     * The order has to match the sheet exactly. `SpriteAtlas.fromGrid`
     * lays the frames out in reading order, so a frame listed in the wrong
     * place is a frame cut from the wrong part of the image.
     */
    val ALL_FRAMES = listOf(
        "walk0", "walk1", "walk2", "walk3",
        COIN, GEM,
        "walk4", "walk5", "walk6", "walk7",
        WALL, FLOOR,
    )

    /**
     * The atlas for the sheet.
     */
    val atlas: SpriteAtlas = SpriteAtlas.fromGrid(
        name = "game-demo",
        textureWidth = TEXTURE_WIDTH,
        textureHeight = TEXTURE_HEIGHT,
        frameWidth = CELL,
        frameHeight = CELL,
        frameNames = ALL_FRAMES,
    )
}
