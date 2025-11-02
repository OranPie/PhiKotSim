package render.lwjgl

import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*
import render.api.RenderContext
import render.api.Shader
import render.api.ShaderSource
import render.api.Texture

/**
 * OpenGL render context implementation
 *
 * Manages OpenGL resources (textures, shaders)
 * Provides orthographic projection matrix for 2D rendering
 */
class GLContext(
    private var viewportWidth: Int,
    private var viewportHeight: Int
) : RenderContext {

    private val textures = mutableMapOf<String, GLTexture>()
    private val shaders = mutableMapOf<String, GLShader>()
    private var projectionMatrix: FloatArray = FloatArray(16)

    init {
        updateProjectionMatrix()
        // Set initial viewport
        glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun loadTexture(data: ByteArray, name: String): Texture {
        // Remove old texture if exists
        textures.remove(name)?.dispose()

        // Load new texture
        val texture = GLTexture.fromBytes(data)
        textures[name] = texture
        return texture
    }

    /**
     * Cache an existing texture with a name
     */
    fun cacheTexture(name: String, texture: GLTexture) {
        textures.remove(name)?.dispose()
        textures[name] = texture
    }

    override fun loadTextureFromFile(path: String, name: String): Texture {
        // Remove old texture if exists
        textures.remove(name)?.dispose()

        // Load new texture
        val texture = GLTexture.fromFile(path)
        textures[name] = texture
        return texture
    }

    override fun getTexture(name: String): Texture? {
        return textures[name]
    }

    override fun unloadTexture(name: String) {
        textures.remove(name)?.dispose()
    }

    override fun createShader(vertexSource: String, fragmentSource: String): Shader {
        return GLShader(vertexSource, fragmentSource)
    }

    override fun createShader(source: ShaderSource): Shader {
        return createShader(source.vertexSource, source.fragmentSource)
    }

    override fun getProjectionMatrix(): FloatArray {
        return projectionMatrix.clone()
    }

    override fun getViewportSize(): Pair<Int, Int> {
        return Pair(viewportWidth, viewportHeight)
    }

    override fun dispose() {
        // Dispose all textures
        textures.values.forEach { it.dispose() }
        textures.clear()

        // Dispose all shaders
        shaders.values.forEach { it.dispose() }
        shaders.clear()
    }

    /**
     * Update viewport size and recalculate projection matrix
     */
    fun resize(width: Int, height: Int) {
        viewportWidth = width
        viewportHeight = height
        updateProjectionMatrix()
        glViewport(0, 0, width, height)
    }

    /**
     * Get or create default sprite shader
     */
    fun getDefaultSpriteShader(): GLShader {
        return shaders.getOrPut("sprite_default") {
            GLShader.createDefaultSpriteShader()
        }
    }

    /**
     * Get or create text shader
     */
    fun getTextShader(): GLShader {
        return shaders.getOrPut("text_default") {
            GLShader.createTextShader()
        }
    }

    /**
     * Create named shader and cache it
     */
    fun createNamedShader(name: String, vertexSource: String, fragmentSource: String): GLShader {
        // Remove old shader if exists
        shaders.remove(name)?.dispose()

        // Create and cache new shader
        val shader = GLShader(vertexSource, fragmentSource)
        shaders[name] = shader
        return shader
    }

    /**
     * Get cached shader by name
     */
    fun getShader(name: String): GLShader? {
        return shaders[name]
    }

    /**
     * Update orthographic projection matrix
     * Creates a 2D projection with origin at bottom-left
     */
    private fun updateProjectionMatrix() {
        // Orthographic projection matrix (column-major)
        // Maps (0, 0) to bottom-left, (width, height) to top-right
        val left = 0f
        val right = viewportWidth.toFloat()
        val bottom = 0f
        val top = viewportHeight.toFloat()
        val near = -1f
        val far = 1f

        projectionMatrix = floatArrayOf(
            2f / (right - left), 0f, 0f, 0f,
            0f, 2f / (top - bottom), 0f, 0f,
            0f, 0f, -2f / (far - near), 0f,
            -(right + left) / (right - left),
            -(top + bottom) / (top - bottom),
            -(far + near) / (far - near),
            1f
        )
    }

    /**
     * Get statistics about loaded resources
     */
    fun getStats(): ContextStats {
        return ContextStats(
            texturesLoaded = textures.size,
            shadersLoaded = shaders.size,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight
        )
    }
}

/**
 * GL context statistics
 */
data class ContextStats(
    val texturesLoaded: Int,
    val shadersLoaded: Int,
    val viewportWidth: Int,
    val viewportHeight: Int
) {
    fun toDebugString(): String {
        return """
            GL Context Stats:
              Textures: $texturesLoaded
              Shaders: $shadersLoaded
              Viewport: ${viewportWidth}x${viewportHeight}
        """.trimIndent()
    }
}
