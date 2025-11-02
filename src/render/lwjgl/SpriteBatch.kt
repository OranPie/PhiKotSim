package render.lwjgl

import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL15.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*
import org.lwjgl.system.MemoryUtil
import render.api.RenderStats
import render.api.Texture
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

/**
 * Efficient sprite batch renderer
 *
 * Batches sprite draw calls to minimize OpenGL state changes
 * Supports:
 * - Texture batching (auto-flush on texture change)
 * - Color tinting
 * - Rotation
 * - Scaling
 *
 * Vertex format (8 floats per vertex):
 * - position (x, y)
 * - tex coords (u, v)
 * - color (r, g, b, a)
 */
class SpriteBatch(
    private val context: GLContext,
    private val maxSprites: Int = 10000
) {
    private val maxVertices = maxSprites * 4 // 4 vertices per sprite
    private val maxIndices = maxSprites * 6  // 6 indices per sprite (2 triangles)

    // Vertex data: [x, y, u, v, r, g, b, a] * 4 vertices per sprite
    private val vertexData: FloatBuffer = MemoryUtil.memAllocFloat(maxVertices * 8)

    // OpenGL objects
    private val vao: Int
    private val vbo: Int
    private val ebo: Int

    // Current batch state
    private var spriteCount = 0
    private var currentTexture: GLTexture? = null
    private var drawing = false

    // Shader
    private val shader: GLShader = context.getDefaultSpriteShader()

    // Statistics
    private var stats: RenderStats? = null

    init {
        // Create VAO
        vao = glGenVertexArrays()
        glBindVertexArray(vao)

        // Create VBO
        vbo = glGenBuffers()
        glBindBuffer(GL_ARRAY_BUFFER, vbo)
        glBufferData(GL_ARRAY_BUFFER, (maxVertices * 8 * 4).toLong(), GL_DYNAMIC_DRAW) // 4 bytes per float

        // Setup vertex attributes
        // Position (location = 0)
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 8 * 4, 0)

        // Tex coords (location = 1)
        glEnableVertexAttribArray(1)
        glVertexAttribPointer(1, 2, GL_FLOAT, false, 8 * 4, 2 * 4L)

        // Color (location = 2)
        glEnableVertexAttribArray(2)
        glVertexAttribPointer(2, 4, GL_FLOAT, false, 8 * 4, 4 * 4L)

        // Create EBO (index buffer)
        ebo = glGenBuffers()
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo)

        // Generate indices for all sprites
        val indices = IntArray(maxIndices)
        var j = 0
        for (i in 0 until maxSprites) {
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
     * Begin batch rendering
     */
    fun begin(stats: RenderStats? = null) {
        if (drawing) throw IllegalStateException("SpriteBatch.end() must be called before begin()")
        drawing = true
        this.stats = stats

        // Setup shader
        shader.bind()
        shader.setUniform("u_projection", context.getProjectionMatrix())
        shader.setUniform("u_texture", 0) // Texture unit 0
    }

    /**
     * End batch rendering and flush
     */
    fun end() {
        if (!drawing) throw IllegalStateException("SpriteBatch.begin() must be called before end()")
        flush()
        drawing = false
        shader.unbind()
    }

    /**
     * Draw sprite
     *
     * @param texture Sprite texture
     * @param x X position (bottom-left)
     * @param y Y position (bottom-left)
     * @param width Sprite width
     * @param height Sprite height
     * @param color Color tint (ARGB format)
     * @param rotation Rotation in degrees (counter-clockwise)
     * @param originX Origin X for rotation (relative to position)
     * @param originY Origin Y for rotation (relative to position)
     * @param u UV left
     * @param v UV top
     * @param u2 UV right
     * @param v2 UV bottom
     */
    fun draw(
        texture: Texture,
        x: Float, y: Float,
        width: Float, height: Float,
        color: Int = 0xFFFFFFFF.toInt(),
        rotation: Float = 0f,
        originX: Float = width / 2f,
        originY: Float = height / 2f,
        u: Float = 0f, v: Float = 0f,
        u2: Float = 1f, v2: Float = 1f
    ) {
        if (!drawing) throw IllegalStateException("SpriteBatch.begin() must be called before draw()")

        val glTexture = texture as GLTexture

        // Check if we need to flush (texture change or batch full)
        if (currentTexture != glTexture || spriteCount >= maxSprites) {
            flush()
            currentTexture = glTexture
        }

        // Extract color components
        val a = ((color shr 24) and 0xFF) / 255f
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f

        // Calculate corners with rotation
        val cos = cos(Math.toRadians(rotation.toDouble())).toFloat()
        val sin = sin(Math.toRadians(rotation.toDouble())).toFloat()

        // Four corners relative to origin
        val x1 = -originX
        val y1 = -originY
        val x2 = width - originX
        val y2 = -originY
        val x3 = width - originX
        val y3 = height - originY
        val x4 = -originX
        val y4 = height - originY

        // Apply rotation and translation
        fun transformX(lx: Float, ly: Float) = x + lx * cos - ly * sin + originX
        fun transformY(lx: Float, ly: Float) = y + lx * sin + ly * cos + originY

        val p1x = transformX(x1, y1)
        val p1y = transformY(x1, y1)
        val p2x = transformX(x2, y2)
        val p2y = transformY(x2, y2)
        val p3x = transformX(x3, y3)
        val p3y = transformY(x3, y3)
        val p4x = transformX(x4, y4)
        val p4y = transformY(x4, y4)

        // Add vertices to buffer
        // Vertex 0 (bottom-left)
        vertexData.put(p1x).put(p1y).put(u).put(v2).put(r).put(g).put(b).put(a)

        // Vertex 1 (bottom-right)
        vertexData.put(p2x).put(p2y).put(u2).put(v2).put(r).put(g).put(b).put(a)

        // Vertex 2 (top-right)
        vertexData.put(p3x).put(p3y).put(u2).put(v).put(r).put(g).put(b).put(a)

        // Vertex 3 (top-left)
        vertexData.put(p4x).put(p4y).put(u).put(v).put(r).put(g).put(b).put(a)

        spriteCount++
    }

    /**
     * Draw sprite without rotation (faster)
     */
    fun drawSimple(
        texture: Texture,
        x: Float, y: Float,
        width: Float, height: Float,
        color: Int = 0xFFFFFFFF.toInt(),
        u: Float = 0f, v: Float = 0f,
        u2: Float = 1f, v2: Float = 1f
    ) {
        if (!drawing) throw IllegalStateException("SpriteBatch.begin() must be called before draw()")

        val glTexture = texture as GLTexture

        if (currentTexture != glTexture || spriteCount >= maxSprites) {
            flush()
            currentTexture = glTexture
        }

        val a = ((color shr 24) and 0xFF) / 255f
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f

        val x2 = x + width
        val y2 = y + height

        // Vertex 0 (bottom-left)
        vertexData.put(x).put(y).put(u).put(v2).put(r).put(g).put(b).put(a)

        // Vertex 1 (bottom-right)
        vertexData.put(x2).put(y).put(u2).put(v2).put(r).put(g).put(b).put(a)

        // Vertex 2 (top-right)
        vertexData.put(x2).put(y2).put(u2).put(v).put(r).put(g).put(b).put(a)

        // Vertex 3 (top-left)
        vertexData.put(x).put(y2).put(u).put(v).put(r).put(g).put(b).put(a)

        spriteCount++
    }

    /**
     * Flush current batch to GPU
     */
    fun flush() {
        if (spriteCount == 0) return

        currentTexture?.bind(0) // Bind to texture unit 0

        // Upload vertex data
        vertexData.flip()
        glBindBuffer(GL_ARRAY_BUFFER, vbo)
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertexData)

        // Draw
        glBindVertexArray(vao)
        glDrawElements(GL_TRIANGLES, spriteCount * 6, GL_UNSIGNED_INT, 0)
        glBindVertexArray(0)

        // Update stats
        stats?.let {
            it.drawCalls++
            it.verticesRendered += spriteCount * 4
            it.batchFlushes++
        }

        // Reset batch
        vertexData.clear()
        spriteCount = 0
    }

    /**
     * Dispose of batch resources
     */
    fun dispose() {
        MemoryUtil.memFree(vertexData)
        glDeleteVertexArrays(vao)
        glDeleteBuffers(vbo)
        glDeleteBuffers(ebo)
    }
}
