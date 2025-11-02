package render.lwjgl

import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL15.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*
import org.lwjgl.system.MemoryUtil
import render.api.TextAlignment
import java.nio.FloatBuffer

/**
 * Text renderer using font atlas
 *
 * Renders text with proper glyph positioning, kerning, and alignment
 */
class TextRenderer(
    private val context: GLContext,
    private val fontAtlas: FontAtlas
) {
    private val maxChars = 1000
    private val maxVertices = maxChars * 4 // 4 vertices per char
    private val maxIndices = maxChars * 6  // 6 indices per char

    // Vertex data: [x, y, u, v] * 4 vertices per char
    private val vertexData: FloatBuffer = MemoryUtil.memAllocFloat(maxVertices * 4)

    // OpenGL objects
    private val vao: Int
    private val vbo: Int
    private val ebo: Int

    // Current batch state
    private var charCount = 0
    private var drawing = false

    // Shader (uses text-specific shader)
    private val shader: GLShader = context.getTextShader()

    init {
        // Create VAO
        vao = glGenVertexArrays()
        glBindVertexArray(vao)

        // Create VBO
        vbo = glGenBuffers()
        glBindBuffer(GL_ARRAY_BUFFER, vbo)
        glBufferData(GL_ARRAY_BUFFER, (maxVertices * 4 * 4).toLong(), GL_DYNAMIC_DRAW)

        // Setup vertex attributes
        // Position (location = 0)
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 4 * 4, 0)

        // Tex coords (location = 1)
        glEnableVertexAttribArray(1)
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 4 * 4, 2 * 4L)

        // Create EBO (index buffer)
        ebo = glGenBuffers()
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo)

        // Generate indices
        val indices = IntArray(maxIndices)
        var j = 0
        for (i in 0 until maxChars) {
            val offset = i * 4
            indices[j++] = offset + 0
            indices[j++] = offset + 1
            indices[j++] = offset + 2
            indices[j++] = offset + 2
            indices[j++] = offset + 3
            indices[j++] = offset + 0
        }
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STATIC_DRAW)

        // Unbind
        glBindVertexArray(0)
        glBindBuffer(GL_ARRAY_BUFFER, 0)
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    /**
     * Render text
     *
     * @param text Text to render
     * @param x X position
     * @param y Y position (baseline)
     * @param scale Scale factor (1.0 = fontSize)
     * @param color ARGB color
     * @param alignment Text alignment
     */
    fun renderText(
        text: String,
        x: Float,
        y: Float,
        scale: Float = 1.0f,
        color: Int = 0xFFFFFFFF.toInt(),
        alignment: TextAlignment = TextAlignment.LEFT
    ) {
        if (text.isEmpty()) return

        // Calculate text width for alignment
        val textWidth = fontAtlas.getTextWidth(text) * scale
        val alignedX = when (alignment) {
            TextAlignment.LEFT -> x
            TextAlignment.CENTER -> x - textWidth / 2
            TextAlignment.RIGHT -> x - textWidth
        }

        // Begin rendering
        begin()

        // Extract color components
        val a = ((color shr 24) and 0xFF) / 255f
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f

        shader.setUniform("u_color", floatArrayOf(r, g, b, a))

        // Render each character
        var cursorX = alignedX
        text.forEach { ch ->
            val glyph = fontAtlas.getGlyph(ch)
            if (glyph != null) {
                addGlyph(glyph, cursorX, y, scale)
                cursorX += glyph.xAdvance * scale
            }
        }

        // Flush and end
        flush()
        end()
    }

    /**
     * Begin text rendering
     */
    private fun begin() {
        if (drawing) throw IllegalStateException("TextRenderer.end() must be called before begin()")
        drawing = true

        // Enable blending for text
        glEnable(GL_BLEND)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

        // Setup shader
        shader.bind()
        shader.setUniform("u_projection", context.getProjectionMatrix())
        shader.setUniform("u_texture", 0)

        // Bind font atlas
        fontAtlas.atlasTexture.bind(0)
    }

    /**
     * End text rendering
     */
    private fun end() {
        if (!drawing) throw IllegalStateException("TextRenderer.begin() must be called before end()")
        drawing = false
        shader.unbind()
    }

    /**
     * Add glyph to batch
     */
    private fun addGlyph(glyph: FontAtlas.GlyphData, x: Float, y: Float, scale: Float) {
        if (charCount >= maxChars) {
            flush()
        }

        // Calculate glyph position
        // y is the baseline. yOffset is relative to baseline (negative = above, positive = below)
        val baseY = y  // Use y directly as baseline
        val x0 = x + glyph.xOffset * scale
        val y0 = baseY - glyph.height * scale - glyph.yOffset * scale
        val x1 = x0 + glyph.width * scale
        val y1 = baseY - glyph.yOffset * scale

        // Calculate UV coordinates (flip V to match OpenGL's bottom-left origin)
        val u0 = glyph.x.toFloat() / fontAtlas.atlasWidth
        val v0 = glyph.y.toFloat() / fontAtlas.atlasHeight
        val u1 = (glyph.x + glyph.width).toFloat() / fontAtlas.atlasWidth
        val v1 = (glyph.y + glyph.height).toFloat() / fontAtlas.atlasHeight

        // Add vertices (bottom-left, bottom-right, top-right, top-left)
        // Swap v0 and v1 to flip vertically
        vertexData.put(x0).put(y0).put(u0).put(v1) // BL
        vertexData.put(x1).put(y0).put(u1).put(v1) // BR
        vertexData.put(x1).put(y1).put(u1).put(v0) // TR
        vertexData.put(x0).put(y1).put(u0).put(v0) // TL

        charCount++
    }

    /**
     * Flush current batch to GPU
     */
    private fun flush() {
        if (charCount == 0) return

        // Upload vertex data
        vertexData.flip()
        glBindBuffer(GL_ARRAY_BUFFER, vbo)
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertexData)

        // Draw
        glBindVertexArray(vao)
        glDrawElements(GL_TRIANGLES, charCount * 6, GL_UNSIGNED_INT, 0)
        glBindVertexArray(0)

        // Reset batch
        vertexData.clear()
        charCount = 0
    }

    /**
     * Dispose renderer resources
     */
    fun dispose() {
        MemoryUtil.memFree(vertexData)
        glDeleteVertexArrays(vao)
        glDeleteBuffers(vbo)
        glDeleteBuffers(ebo)
    }
}
