package render.api

/**
 * Render context for managing rendering resources
 * Handles texture/shader loading and lifecycle management
 */
interface RenderContext {
    /**
     * Load texture from byte array (PNG, JPG, etc.)
     *
     * @param data Image file data
     * @param name Texture identifier for later retrieval
     * @return Loaded texture
     */
    fun loadTexture(data: ByteArray, name: String): Texture

    /**
     * Load texture from file path
     *
     * @param path Path to image file
     * @param name Texture identifier for later retrieval
     * @return Loaded texture
     */
    fun loadTextureFromFile(path: String, name: String): Texture

    /**
     * Get previously loaded texture by name
     *
     * @param name Texture identifier
     * @return Texture if found, null otherwise
     */
    fun getTexture(name: String): Texture?

    /**
     * Check if texture is loaded
     */
    fun hasTexture(name: String): Boolean = getTexture(name) != null

    /**
     * Unload texture and free resources
     *
     * @param name Texture identifier to unload
     */
    fun unloadTexture(name: String)

    /**
     * Create shader program from source code
     *
     * @param vertexSource GLSL vertex shader source
     * @param fragmentSource GLSL fragment shader source
     * @return Compiled shader program
     */
    fun createShader(vertexSource: String, fragmentSource: String): Shader

    /**
     * Create shader program from ShaderSource
     */
    fun createShader(source: ShaderSource): Shader =
        createShader(source.vertexSource, source.fragmentSource)

    /**
     * Get current projection matrix (orthographic or perspective)
     * Used for UI rendering and coordinate transformation
     *
     * @return 4x4 projection matrix (16 floats, column-major)
     */
    fun getProjectionMatrix(): FloatArray

    /**
     * Get viewport dimensions
     *
     * @return Pair of (width, height) in pixels
     */
    fun getViewportSize(): Pair<Int, Int>

    /**
     * Dispose all resources managed by this context
     */
    fun dispose()
}
