package render.api

/**
 * Backend-agnostic shader program
 * Abstracts shader compilation and uniform management
 */
interface Shader {
    /**
     * Activate this shader program for rendering
     */
    fun bind()

    /**
     * Deactivate this shader program
     */
    fun unbind()

    /**
     * Set a uniform variable value
     *
     * Supported types:
     * - Int: Single integer
     * - Float: Single float
     * - FloatArray(2): vec2
     * - FloatArray(3): vec3
     * - FloatArray(4): vec4
     * - FloatArray(16): mat4 (4x4 matrix)
     *
     * @param name Uniform variable name in shader
     * @param value Uniform value
     */
    fun setUniform(name: String, value: Any)

    /**
     * Set integer uniform
     */
    fun setInt(name: String, value: Int) = setUniform(name, value)

    /**
     * Set float uniform
     */
    fun setFloat(name: String, value: Float) = setUniform(name, value)

    /**
     * Set vec2 uniform
     */
    fun setVec2(name: String, x: Float, y: Float) = setUniform(name, floatArrayOf(x, y))

    /**
     * Set vec3 uniform
     */
    fun setVec3(name: String, x: Float, y: Float, z: Float) = setUniform(name, floatArrayOf(x, y, z))

    /**
     * Set vec4 uniform
     */
    fun setVec4(name: String, x: Float, y: Float, z: Float, w: Float) =
        setUniform(name, floatArrayOf(x, y, z, w))

    /**
     * Set mat4 uniform (4x4 matrix)
     */
    fun setMat4(name: String, matrix: FloatArray) {
        require(matrix.size == 16) { "Matrix must have 16 elements" }
        setUniform(name, matrix)
    }

    /**
     * Dispose of shader resources
     */
    fun dispose()
}

/**
 * Shader source code
 */
data class ShaderSource(
    val vertexSource: String,
    val fragmentSource: String
) {
    companion object {
        /**
         * Load shader from resource files
         */
        fun fromResources(vertexPath: String, fragmentPath: String): ShaderSource {
            val vertexSource = object {}.javaClass.getResource(vertexPath)?.readText()
                ?: error("Vertex shader not found: $vertexPath")
            val fragmentSource = object {}.javaClass.getResource(fragmentPath)?.readText()
                ?: error("Fragment shader not found: $fragmentPath")

            return ShaderSource(vertexSource, fragmentSource)
        }
    }
}
