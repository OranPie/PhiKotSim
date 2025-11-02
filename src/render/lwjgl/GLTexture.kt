package render.lwjgl

import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL12.*
import org.lwjgl.opengl.GL13.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*
import org.lwjgl.stb.STBImage.*
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import render.api.Texture
import java.nio.ByteBuffer

/**
 * OpenGL texture implementation
 *
 * Wraps OpenGL texture object with RAII lifecycle
 * Supports PNG, JPG, and other formats via STB Image
 */
class GLTexture(
    override val width: Int,
    override val height: Int,
    override val id: Any  // OpenGL texture ID (Int)
) : Texture {

    private val textureId: Int
        get() = id as Int

    private var disposed = false

    override fun bind() {
        if (disposed) {
            throw IllegalStateException("Cannot bind disposed texture")
        }
        glBindTexture(GL_TEXTURE_2D, textureId)
    }

    override fun unbind() {
        glBindTexture(GL_TEXTURE_2D, 0)
    }

    override fun dispose() {
        if (!disposed) {
            glDeleteTextures(textureId)
            disposed = true
        }
    }

    /**
     * Bind texture to specific texture unit
     *
     * @param unit Texture unit (0-31)
     */
    fun bind(unit: Int) {
        if (disposed) {
            throw IllegalStateException("Cannot bind disposed texture")
        }
        glActiveTexture(GL_TEXTURE0 + unit)
        glBindTexture(GL_TEXTURE_2D, textureId)
    }

    companion object {
        /**
         * Create texture from byte array (PNG, JPG, etc.)
         *
         * @param data Image file bytes
         * @param minFilter Minification filter (GL_LINEAR, GL_NEAREST, etc.)
         * @param magFilter Magnification filter (GL_LINEAR, GL_NEAREST, etc.)
         * @param wrapS Wrap mode S (GL_REPEAT, GL_CLAMP_TO_EDGE, etc.)
         * @param wrapT Wrap mode T (GL_REPEAT, GL_CLAMP_TO_EDGE, etc.)
         * @return Loaded texture
         */
        fun fromBytes(
            data: ByteArray,
            minFilter: Int = GL_LINEAR,
            magFilter: Int = GL_LINEAR,
            wrapS: Int = GL_CLAMP_TO_EDGE,
            wrapT: Int = GL_CLAMP_TO_EDGE
        ): GLTexture {
            // Use heap allocation for large image data (not stack)
            val buffer = MemoryUtil.memAlloc(data.size)
            try {
                buffer.put(data)
                buffer.flip()

                MemoryStack.stackPush().use { stack ->
                    val w = stack.mallocInt(1)
                    val h = stack.mallocInt(1)
                    val channels = stack.mallocInt(1)

                    // Load image using STB
                    stbi_set_flip_vertically_on_load(false) // OpenGL expects bottom-left origin
                    val imageBuffer = stbi_load_from_memory(buffer, w, h, channels, 4) // Force RGBA
                        ?: throw RuntimeException("Failed to load texture: ${stbi_failure_reason()}")

                    val width = w.get(0)
                    val height = h.get(0)

                    // Create OpenGL texture
                    val textureId = createTexture(imageBuffer, width, height, minFilter, magFilter, wrapS, wrapT)

                    // Free STB image buffer
                    stbi_image_free(imageBuffer)

                    return GLTexture(width, height, textureId)
                }
            } finally {
                MemoryUtil.memFree(buffer)
            }
        }

        /**
         * Create texture from file path
         *
         * @param path Path to image file
         * @param minFilter Minification filter
         * @param magFilter Magnification filter
         * @param wrapS Wrap mode S
         * @param wrapT Wrap mode T
         * @return Loaded texture
         */
        fun fromFile(
            path: String,
            minFilter: Int = GL_LINEAR,
            magFilter: Int = GL_LINEAR,
            wrapS: Int = GL_CLAMP_TO_EDGE,
            wrapT: Int = GL_CLAMP_TO_EDGE
        ): GLTexture {
            MemoryStack.stackPush().use { stack ->
                val w = stack.mallocInt(1)
                val h = stack.mallocInt(1)
                val channels = stack.mallocInt(1)

                stbi_set_flip_vertically_on_load(false)
                val imageBuffer = stbi_load(path, w, h, channels, 4)
                    ?: throw RuntimeException("Failed to load texture from file: $path - ${stbi_failure_reason()}")

                val width = w.get(0)
                val height = h.get(0)

                val textureId = createTexture(imageBuffer, width, height, minFilter, magFilter, wrapS, wrapT)

                stbi_image_free(imageBuffer)

                return GLTexture(width, height, textureId)
            }
        }

        /**
         * Create texture from raw pixel data (no image decoding)
         *
         * @param data Raw pixel data (RGBA format)
         * @param width Texture width
         * @param height Texture height
         * @param format Pixel format (GL_RGBA, GL_RGB, etc.)
         * @param minFilter Minification filter
         * @param magFilter Magnification filter
         * @return Created texture
         */
        fun fromRawPixels(
            data: ByteArray,
            width: Int,
            height: Int,
            format: Int = GL_RGBA,
            minFilter: Int = GL_NEAREST,
            magFilter: Int = GL_NEAREST
        ): GLTexture {
            val buffer = MemoryUtil.memAlloc(data.size)
            try {
                buffer.put(data)
                buffer.flip()

                val textureId = glGenTextures()
                glBindTexture(GL_TEXTURE_2D, textureId)

                glTexImage2D(
                    GL_TEXTURE_2D,
                    0,
                    format,
                    width,
                    height,
                    0,
                    format,
                    GL_UNSIGNED_BYTE,
                    buffer
                )

                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, minFilter)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, magFilter)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
                glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)

                glBindTexture(GL_TEXTURE_2D, 0)

                return GLTexture(width, height, textureId)
            } finally {
                MemoryUtil.memFree(buffer)
            }
        }

        /**
         * Create empty texture (for framebuffers, etc.)
         *
         * @param width Texture width
         * @param height Texture height
         * @param format Internal format (GL_RGBA, GL_RGB, etc.)
         * @param type Data type (GL_UNSIGNED_BYTE, etc.)
         * @param minFilter Minification filter
         * @param magFilter Magnification filter
         * @return Created texture
         */
        fun createEmpty(
            width: Int,
            height: Int,
            format: Int = GL_RGBA,
            type: Int = GL_UNSIGNED_BYTE,
            minFilter: Int = GL_LINEAR,
            magFilter: Int = GL_LINEAR
        ): GLTexture {
            val textureId = glGenTextures()
            glBindTexture(GL_TEXTURE_2D, textureId)

            glTexImage2D(GL_TEXTURE_2D, 0, format, width, height, 0, format, type, null as ByteBuffer?)

            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, minFilter)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, magFilter)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)

            glBindTexture(GL_TEXTURE_2D, 0)

            return GLTexture(width, height, textureId)
        }

        /**
         * Create OpenGL texture from image buffer
         */
        private fun createTexture(
            imageBuffer: ByteBuffer,
            width: Int,
            height: Int,
            minFilter: Int,
            magFilter: Int,
            wrapS: Int,
            wrapT: Int
        ): Int {
            val textureId = glGenTextures()
            glBindTexture(GL_TEXTURE_2D, textureId)

            // Upload texture data
            glTexImage2D(
                GL_TEXTURE_2D,
                0,
                GL_RGBA,
                width,
                height,
                0,
                GL_RGBA,
                GL_UNSIGNED_BYTE,
                imageBuffer
            )

            // Set texture parameters
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, minFilter)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, magFilter)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrapS)
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrapT)

            // Unbind
            glBindTexture(GL_TEXTURE_2D, 0)

            return textureId
        }
    }
}
