package render.api

/**
 * Backend-agnostic renderer interface
 *
 * Implementations:
 * - LWJGLRenderer: OpenGL 3.3+ via LWJGL
 * - JavaFXRenderer: JavaFX Canvas
 * - AndroidRenderer: Android Canvas/OpenGL ES
 */
interface Renderer {
    /**
     * Initialize the renderer
     * Sets up rendering context, creates window if needed
     *
     * @param width Viewport width in pixels
     * @param height Viewport height in pixels
     */
    fun initialize(width: Int, height: Int)

    /**
     * Begin a new rendering frame
     * Clears buffers and prepares for drawing
     *
     * Must be called before any draw operations
     */
    fun beginFrame()

    /**
     * End the current rendering frame
     * Flips buffers and presents the frame to screen
     *
     * Must be called after all draw operations
     */
    fun endFrame()

    /**
     * Resize the viewport
     * Updates projection matrix and viewport dimensions
     *
     * @param width New width in pixels
     * @param height New height in pixels
     */
    fun resize(width: Int, height: Int)

    /**
     * Get render context for resource management
     * Used to load textures, create shaders, etc.
     *
     * @return Active render context
     */
    fun getContext(): RenderContext

    /**
     * Set clear color (background color)
     *
     * @param r Red component (0.0 - 1.0)
     * @param g Green component (0.0 - 1.0)
     * @param b Blue component (0.0 - 1.0)
     * @param a Alpha component (0.0 - 1.0)
     */
    fun setClearColor(r: Float, g: Float, b: Float, a: Float = 1.0f)

    /**
     * Check if window should close (for main loop)
     *
     * @return true if window close requested
     */
    fun shouldClose(): Boolean

    /**
     * Clean up all rendering resources
     * Must be called when renderer is no longer needed
     */
    fun dispose()
}

/**
 * Render statistics for debugging and optimization
 */
data class RenderStats(
    var drawCalls: Int = 0,
    var verticesRendered: Int = 0,
    var texturesSwapped: Int = 0,
    var batchFlushes: Int = 0
) {
    /**
     * Reset all statistics to zero
     */
    fun reset() {
        drawCalls = 0
        verticesRendered = 0
        texturesSwapped = 0
        batchFlushes = 0
    }

    /**
     * Get formatted statistics string
     */
    fun toDebugString(): String {
        return """
            Render Stats:
              Draw Calls: $drawCalls
              Vertices: $verticesRendered
              Texture Swaps: $texturesSwapped
              Batch Flushes: $batchFlushes
        """.trimIndent()
    }
}
