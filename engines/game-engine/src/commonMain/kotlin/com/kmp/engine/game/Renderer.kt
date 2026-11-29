package com.kmp.engine.game

/**
 * Draws the world.
 *
 * The engine says what should be on screen — an entity at a position, with a
 * sprite from an atlas, at a size — and the renderer decides how. On Android
 * that is a Compose canvas; on iOS it would be a UIKit view or Metal; in a
 * test it is a list of draw calls that can be inspected.
 *
 * The renderer is given the interpolation factor [alpha], so it can draw the
 * state between two simulation steps rather than only the state at the last
 * step. See [GameLoop] for why.
 */
interface Renderer {

    /**
     * Draws everything in [world].
     *
     * @param world The world to draw.
     * @param alpha How far to interpolate towards the current state, from 0
     *   to 1.
     * @param view The area being drawn, in pixels.
     */
    fun draw(world: World, alpha: Float, view: Viewport)
}

/**
 * The area being drawn.
 *
 * The world and the screen are different sizes. The world has whatever
 * units the game chose — metres, tiles, pixels at some fixed resolution —
 * and the screen has actual pixels. The viewport says how the world maps
 * onto the screen.
 *
 * @property width The width of the screen, in pixels.
 * @property height The height of the screen, in pixels.
 * @property worldWidth The width of the visible world, in world units.
 * @property worldHeight The height of the visible world, in world units.
 */
data class Viewport(
    val width: Int,
    val height: Int,
    val worldWidth: Float,
    val worldHeight: Float,
) {
    init {
        require(width > 0 && height > 0) {
            "a viewport must have a positive size, was ${width}x$height"
        }
        require(worldWidth > 0f && worldHeight > 0f) {
            "a viewport must show a positive area of the world, " +
                "was ${worldWidth}x$worldHeight"
        }
    }

    /** How many screen pixels one world unit is wide. */
    val scaleX: Float get() = width / worldWidth

    /** How many screen pixels one world unit is tall. */
    val scaleY: Float get() = height / worldHeight

    /**
     * Converts a world position to a position on the screen.
     *
     * The world origin is the top-left of the visible area, which is the
     * same convention as [Position], so no flipping is needed.
     */
    fun toScreen(world: Vec2): Vec2 = Vec2(
        x = world.x * scaleX,
        y = world.y * scaleY,
    )
}

/**
 * One thing to draw.
 *
 * The engine's renderer turns entities into these, and the platform's
 * renderer draws them. It is a plain description rather than a callback, so
 * that a renderer can sort, batch or cull the list before drawing.
 */
data class DrawCall(
    val sprite: Sprite,
    val atlas: SpriteAtlas,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val layer: Int,
)
