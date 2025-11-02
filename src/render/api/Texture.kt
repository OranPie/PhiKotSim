package render.api

/**
 * Backend-agnostic texture handle
 * Abstracts texture representation across different rendering backends
 *
 * Implementations:
 * - LWJGL: OpenGL texture ID (Int)
 * - JavaFX: Image object
 * - Android: Bitmap
 */
interface Texture {
    /**
     * Texture width in pixels
     */
    val width: Int

    /**
     * Texture height in pixels
     */
    val height: Int

    /**
     * Backend-specific texture ID/handle
     * - OpenGL: Int (texture ID)
     * - JavaFX: Image
     * - Others: Any implementation-specific type
     */
    val id: Any

    /**
     * Bind this texture for rendering
     * Makes this texture active for subsequent draw calls
     */
    fun bind()

    /**
     * Unbind this texture
     * Deactivates this texture
     */
    fun unbind()

    /**
     * Dispose of texture resources
     * Must be called when texture is no longer needed
     */
    fun dispose()
}

/**
 * Texture region for atlas/sprite sheet support
 * Represents a sub-rectangle within a larger texture
 */
data class TextureRegion(
    val texture: Texture,
    val u: Float,      // Left UV coordinate (0.0 - 1.0)
    val v: Float,      // Top UV coordinate (0.0 - 1.0)
    val u2: Float,     // Right UV coordinate (0.0 - 1.0)
    val v2: Float,     // Bottom UV coordinate (0.0 - 1.0)
    val regionWidth: Int = ((u2 - u) * texture.width).toInt(),
    val regionHeight: Int = ((v2 - v) * texture.height).toInt()
) {
    companion object {
        /**
         * Create a texture region from pixel coordinates
         */
        fun fromPixels(
            texture: Texture,
            x: Int, y: Int,
            width: Int, height: Int
        ): TextureRegion {
            return TextureRegion(
                texture = texture,
                u = x.toFloat() / texture.width,
                v = y.toFloat() / texture.height,
                u2 = (x + width).toFloat() / texture.width,
                v2 = (y + height).toFloat() / texture.height,
                regionWidth = width,
                regionHeight = height
            )
        }
    }
}
