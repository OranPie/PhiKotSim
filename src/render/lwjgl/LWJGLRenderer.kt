package render.lwjgl

import org.lwjgl.glfw.Callbacks.glfwFreeCallbacks
import org.lwjgl.glfw.GLFW.*
import org.lwjgl.glfw.GLFWErrorCallback
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL20.*
import org.lwjgl.opengl.GL30.*
import org.lwjgl.system.MemoryUtil.NULL
import render.api.RenderContext
import render.api.RenderStats
import render.api.Renderer

/**
 * LWJGL-based OpenGL renderer
 *
 * Provides:
 * - Window creation and management (GLFW)
 * - OpenGL context initialization
 * - Frame lifecycle management
 * - Resource management via GLContext
 */
class LWJGLRenderer : Renderer {

    private var window: Long = 0
    private lateinit var context: GLContext
    private var initialized = false

    private var clearR = 0f
    private var clearG = 0f
    private var clearB = 0f
    private var clearA = 1f

    private var windowWidth = 0
    private var windowHeight = 0

    val stats = RenderStats()

    override fun initialize(width: Int, height: Int) {
        windowWidth = width
        windowHeight = height

        // Setup error callback
        GLFWErrorCallback.createPrint(System.err).set()

        // Initialize GLFW
        if (!glfwInit()) {
            throw RuntimeException("Failed to initialize GLFW")
        }

        // Configure GLFW for OpenGL 3.3 Core Profile
        glfwDefaultWindowHints()
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3)
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3)
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE)
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE) // Required on macOS
        glfwWindowHint(GLFW_VISIBLE, GLFW_TRUE)
        glfwWindowHint(GLFW_RESIZABLE, GLFW_FALSE) // Disable user resizing (programmatic resize still allowed)

        // Create window
        window = glfwCreateWindow(width, height, "PhiKotSim", NULL, NULL)
        if (window == NULL) {
            throw RuntimeException("Failed to create GLFW window")
        }

        // Setup resize callback
        glfwSetFramebufferSizeCallback(window) { _, w, h ->
            resize(w, h)
        }

        // Make OpenGL context current
        glfwMakeContextCurrent(window)

        // Enable v-sync
        glfwSwapInterval(1)

        // Initialize OpenGL bindings
        GL.createCapabilities()

        // Create GL context
        context = GLContext(width, height)

        // Setup OpenGL state
        glEnable(GL_BLEND)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)

        initialized = true

        println("LWJGL Renderer initialized:")
        println("  OpenGL Version: ${glGetString(GL_VERSION)}")
        println("  GLSL Version: ${glGetString(GL_SHADING_LANGUAGE_VERSION)}")
        println("  Renderer: ${glGetString(GL_RENDERER)}")
        println("  Vendor: ${glGetString(GL_VENDOR)}")
    }

    override fun beginFrame() {
        if (!initialized) throw IllegalStateException("Renderer not initialized")

        stats.reset()

        // Clear screen
        glClearColor(clearR, clearG, clearB, clearA)
        glClear(GL_COLOR_BUFFER_BIT or GL_DEPTH_BUFFER_BIT)
    }

    override fun endFrame() {
        if (!initialized) throw IllegalStateException("Renderer not initialized")

        // Swap buffers
        glfwSwapBuffers(window)

        // Poll events
        glfwPollEvents()
    }

    override fun resize(width: Int, height: Int) {
        windowWidth = width
        windowHeight = height

        if (initialized) {
            context.resize(width, height)
        }
    }

    override fun getContext(): RenderContext {
        if (!initialized) throw IllegalStateException("Renderer not initialized")
        return context
    }

    override fun setClearColor(r: Float, g: Float, b: Float, a: Float) {
        clearR = r
        clearG = g
        clearB = b
        clearA = a
    }

    override fun shouldClose(): Boolean {
        return glfwWindowShouldClose(window)
    }

    override fun dispose() {
        if (!initialized) return

        context.dispose()

        glfwFreeCallbacks(window)
        glfwDestroyWindow(window)
        glfwTerminate()
        glfwSetErrorCallback(null)?.free()

        initialized = false
    }

    /**
     * Get GLFW window handle
     */
    fun getWindow(): Long = window

    /**
     * Get GL context
     */
    fun getGLContext(): GLContext {
        if (!initialized) throw IllegalStateException("Renderer not initialized")
        return context
    }

    /**
     * Get window size
     */
    fun getWindowSize(): Pair<Int, Int> = Pair(windowWidth, windowHeight)

    /**
     * Set window title
     */
    fun setWindowTitle(title: String) {
        glfwSetWindowTitle(window, title)
    }

    /**
     * Check if window is focused
     */
    fun isWindowFocused(): Boolean {
        return glfwGetWindowAttrib(window, GLFW_FOCUSED) == GLFW_TRUE
    }

    /**
     * Request window close
     */
    fun close() {
        glfwSetWindowShouldClose(window, true)
    }

    /**
     * Set window size programmatically
     */
    fun setWindowSize(width: Int, height: Int) {
        glfwSetWindowSize(window, width, height)
        // Update internal tracking
        windowWidth = width
        windowHeight = height
        // Resize context
        if (initialized) {
            context.resize(width, height)
        }
    }

    /**
     * Set fullscreen mode
     */
    fun setFullscreen(fullscreen: Boolean) {
        if (fullscreen) {
            // Get primary monitor
            val monitor = glfwGetPrimaryMonitor()
            val vidMode = glfwGetVideoMode(monitor)
            if (vidMode != null) {
                glfwSetWindowMonitor(window, monitor, 0, 0, vidMode.width(), vidMode.height(), vidMode.refreshRate())
                windowWidth = vidMode.width()
                windowHeight = vidMode.height()
            }
        } else {
            // Restore windowed mode
            glfwSetWindowMonitor(window, NULL, 100, 100, windowWidth, windowHeight, GLFW_DONT_CARE)
        }
    }

    /**
     * Set VSync enabled
     */
    fun setVSync(enabled: Boolean) {
        glfwSwapInterval(if (enabled) 1 else 0)
    }
}
