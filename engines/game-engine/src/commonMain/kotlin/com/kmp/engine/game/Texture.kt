package com.kmp.engine.game

/**
 * An image that has been loaded and can be drawn.
 *
 * The engine does not know what a texture *is* — a bitmap, a GPU texture, a
 * pair of Kotlin/Native image objects. It knows only that a texture has an
 * identifier and a size, and that a renderer can ask for the pixels behind
 * it.
 *
 * A platform's implementation decides how to hold the pixels. The engine
 * passes the handle to the renderer and lets it cast.
 */
interface Texture {
    /** A name for the texture, used in error messages. */
    val name: String

    /** The width of the texture, in pixels. */
    val width: Int

    /** The height of the texture, in pixels. */
    val height: Int
}

/**
 * Loads textures from somewhere the platform can reach.
 *
 * This is the seam between the engine and the platform. The engine says what
 * an atlas needs — a texture of a given name, with a given size — and the
 * platform says how to get it: from the filesystem, from Android resources,
 * from a bundle in the APK.
 *
 * Keeping this an interface means the atlas code can be tested without a
 * device, and it means a game can swap in its own loader — one that loads
 * from a downloaded pack, say — without the engine changing.
 */
interface TextureLoader {

    /**
     * Loads the texture called [name].
     *
     * The loader is given the size the atlas expects, so it can check what
     * it loaded against what was asked for. A sheet that is the wrong size
     * would otherwise be discovered as sprites drawn in the wrong places.
     *
     * @throws TextureLoadException if the texture cannot be loaded, or is not
     *   the size that was asked for.
     */
    suspend fun load(name: String, expectedWidth: Int, expectedHeight: Int): Texture
}

/**
 * A texture could not be loaded.
 */
class TextureLoadException(
    val textureName: String,
    message: String,
    cause: Throwable? = null,
) : Exception("could not load the texture '$textureName': $message", cause)
