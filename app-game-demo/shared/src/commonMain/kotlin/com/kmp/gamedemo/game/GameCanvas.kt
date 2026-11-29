package com.kmp.gamedemo.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import org.jetbrains.compose.resources.imageResource
import com.kmp.engine.game.DrawCall
import com.kmp.engine.game.Viewport
import com.kmp.engine.game.World
import com.kmp.engine.game.drawCalls
import kmp.app_game_demo.shared.generated.resources.Res
import kmp.app_game_demo.shared.generated.resources.sprites

/**
 * Draws the game on a Compose canvas.
 *
 * The engine decides what to draw and in what order; this decides how. The
 * engine's [com.kmp.engine.game.Renderer] interface is the seam between the
 * two, and this is one implementation of it — the Compose Canvas is another
 * one, and so is a list of draw calls in a test.
 *
 * The sheet is one image. Drawing a sprite means drawing a part of that
 * image, which is what [androidx.compose.ui.graphics.drawscope.DrawScope.drawImage]
 * with a source rectangle does.
 *
 * @param frame The frame counter. It is read so that Compose redraws the
 *   canvas when the game advances; the world itself is read directly.
 */
@Composable
fun GameCanvas(
    world: World,
    alpha: Float,
    modifier: Modifier = Modifier,
    frame: Int = 0,
) {
    val sheet: ImageBitmap = imageResource(Res.drawable.sprites)

    Canvas(modifier = modifier) {
        val viewport = Viewport(
            width = size.width.toInt().coerceAtLeast(1),
            height = size.height.toInt().coerceAtLeast(1),
            worldWidth = WORLD_WIDTH,
            worldHeight = WORLD_HEIGHT,
        )
        drawWorld(world, alpha, viewport, sheet)
    }
}

/**
 * Draws every sprite in the world.
 *
 * This is the part that does not depend on Compose, apart from the drawing
 * itself: it works out where each sprite goes and draws it.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWorld(
    world: World,
    alpha: Float,
    viewport: Viewport,
    sheet: ImageBitmap,
) {
    // The world's origin is the top-left of the visible area, which is the
    // same convention as the screen, so no flipping is needed.
    for (call in world.drawCalls()) {
        drawSprite(call, viewport, sheet)
    }
}

/**
 * Draws one sprite.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSprite(
    call: DrawCall,
    viewport: Viewport,
    sheet: ImageBitmap,
) {
    val sprite = call.sprite
    val region = sprite.region

    // The source rectangle within the sheet, in the sheet's own pixels. A
    // sprite's region is whole pixels — that is what a sheet is made of —
    // so the source is an integer rectangle.
    val sourceOffset = IntOffset(region.x, region.y)
    val sourceSize = IntSize(region.width, region.height)

    // Where the sprite goes on the screen.
    val screenX = call.x * viewport.scaleX
    val screenY = call.y * viewport.scaleY
    val screenWidth = call.width * viewport.scaleX
    val screenHeight = call.height * viewport.scaleY

    // The sprite's position is its centre, but a draw rectangle is drawn
    // from its top-left, so the size is taken off first.
    val destinationOffset = IntOffset(
        x = (screenX - screenWidth / 2f).toInt(),
        y = (screenY - screenHeight / 2f).toInt(),
    )
    val destinationSize = IntSize(
        width = screenWidth.toInt().coerceAtLeast(1),
        height = screenHeight.toInt().coerceAtLeast(1),
    )

    drawImage(
        image = sheet,
        srcOffset = sourceOffset,
        srcSize = sourceSize,
        dstOffset = destinationOffset,
        dstSize = destinationSize,
    )
}

/**
 * The width of the game world, in world units.
 *
 * The world is a fixed size and the screen scales to fit it, so the game
 * looks the same on every device.
 */
const val WORLD_WIDTH = 640f

/**
 * The height of the game world, in world units.
 */
const val WORLD_HEIGHT = 360f

/**
 * The colour of the sky behind the game.
 */
val SKY_COLOR = Color(0xFF16161E)

/**
 * The colour of the grid drawn over the floor.
 */
val GRID_COLOR = Color(0x22FFFFFF)
