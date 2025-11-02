import core.resource.ResourceManager
import render.lwjgl.LWJGLGameRenderer
import render.lwjgl.LWJGLRenderer
import runtime.*
import ui.InputEvent
import org.lwjgl.glfw.GLFW.*

/**
 * PhiKotSim Main Entry Point
 *
 * Main loop that orchestrates:
 * - Window and renderer initialization
 * - Scene management (Menu, Play, Settings)
 * - Input handling
 * - Resource management
 */
fun main() {
    println("=".repeat(50))
    println("PhiKotSim - Phigros Chart Simulator")
    println("=".repeat(50))

    // Initialize renderer
    println("Initializing renderer...")
    val renderer = LWJGLRenderer()
    renderer.initialize(1920, 1080)
    renderer.setWindowTitle("PhiKotSim - Phigros Chart Simulator")
    renderer.setClearColor(0.1f, 0.1f, 0.1f, 1.0f)

    val gameRenderer = LWJGLGameRenderer(renderer)

    // Initialize resource manager
    println("Initializing resource manager...")
    val resourceManager = ResourceManager(
        renderContext = renderer.getContext(),
        audioPlayer = null // TODO: Implement audio player
    )

    // Try to load default resource pack
    val defaultPackFile = java.io.File("packs/default.zip")
    if (defaultPackFile.exists()) {
        println("Loading default resource pack...")
        val success = resourceManager.loadPack(defaultPackFile)
        if (success) {
            println("✓ Default resource pack loaded")
        } else {
            println("✗ Failed to load default resource pack")
        }
    } else {
        println("⚠ No default resource pack found at ${defaultPackFile.absolutePath}")
        println("  Place resource pack at packs/default.zip")
    }

    // Initialize chart library
    println("Initializing chart library...")
    val chartLibrary = ChartLibrary()
    println("✓ Found ${chartLibrary.getChartCount()} charts")

    // Initialize scene manager
    val sceneManager = SceneManager()

    // Initialize game settings
    val gameSettings = GameSettings.loadOrDefault()

    // Apply display settings
    println("Applying display settings...")
    renderer.setWindowSize(gameSettings.resolutionWidth, gameSettings.resolutionHeight)
    renderer.setVSync(gameSettings.vsync)
    if (gameSettings.fullscreen) {
        renderer.setFullscreen(true)
    }
    println("✓ Display settings applied: ${gameSettings.resolutionWidth}x${gameSettings.resolutionHeight}")

    // Initialize L10n with settings language
    println("Initializing localization...")
    ui.L10n.init(gameSettings.language)
    println("✓ L10n initialized with locale: ${gameSettings.language}")

    // Create scenes
    lateinit var menuScene: MenuScene
    lateinit var settingsScene: SettingsSceneV2
    lateinit var previewScene: PreviewScene

    // Preview scene
    previewScene = PreviewScene(
        resourceManager = resourceManager,
        onBack = {
            sceneManager.setScene(settingsScene)
        }
    )

    // Settings scene
    settingsScene = SettingsSceneV2(
        settings = gameSettings,
        resourceManager = resourceManager,
        renderer = renderer,
        onBack = {
            sceneManager.setScene(menuScene)
        },
        onPreviewPack = {
            sceneManager.setScene(previewScene)
        }
    )

    // Menu scene
    menuScene = MenuScene(
        chartLibrary = chartLibrary,
        onPlayChart = { chartEntry ->
            // Load chart
            val chart = chartEntry.loadChart()
            if (chart != null) {
                println("Starting playback: ${chartEntry.name}")
                val playScene = PlayScene(
                    chart = chart,
                    resourceManager = resourceManager,
                    settings = gameSettings,
                    onBack = {
                        sceneManager.setScene(menuScene)
                    }
                )
                sceneManager.setScene(playScene)
            } else {
                println("Failed to load chart: ${chartEntry.name}")
            }
        },
        onOpenSettings = {
            sceneManager.setScene(settingsScene)
        }
    )

    // Start with menu scene
    sceneManager.setScene(menuScene)

    println("\n" + "=".repeat(50))
    println("Starting main loop...")
    println("=".repeat(50))
    println("\nControls:")
    println("  Arrow Keys    - Navigate menu/adjust settings")
    println("  Enter         - Select/Confirm")
    println("  ESC           - Back/Pause")
    println("  Space         - Pause/Resume (in game)")
    println("\n" + "=".repeat(50) + "\n")

    // Setup input callbacks
    setupInputCallbacks(renderer, sceneManager)

    // Main loop
    var lastTime = System.currentTimeMillis()

    while (!renderer.shouldClose()) {
        val currentTime = System.currentTimeMillis()
        val deltaMs = (currentTime - lastTime).toDouble()
        lastTime = currentTime

        // Update scene
        sceneManager.update(deltaMs)

        // Render
        renderer.beginFrame()
        sceneManager.render(renderer, gameRenderer)
        renderer.endFrame()
    }

    // Cleanup
    println("\nShutting down...")

    // Save settings before exit
    println("Saving settings...")
    gameSettings.save()

    sceneManager.dispose()
    gameRenderer.dispose()
    resourceManager.dispose()
    renderer.dispose()

    println("✓ Shutdown complete")
}

/**
 * Setup GLFW input callbacks
 */
private fun setupInputCallbacks(renderer: LWJGLRenderer, sceneManager: SceneManager) {
    val window = renderer.getWindow()

    // Window close callback - Allow X button to close window
    glfwSetWindowCloseCallback(window) { _ ->
        glfwSetWindowShouldClose(window, true)
    }

    // Key callback
    glfwSetKeyCallback(window) { _, key, scancode, action, mods ->
        if (action == GLFW_PRESS) {
            val event = InputEvent.KeyPress(key, scancode, mods)
            sceneManager.handleInput(event)
        } else if (action == GLFW_RELEASE) {
            val event = InputEvent.KeyRelease(key, scancode, mods)
            sceneManager.handleInput(event)
        }
    }

    // Mouse button callback
    glfwSetMouseButtonCallback(window) { _, button, action, mods ->
        // Get cursor position
        val xPos = DoubleArray(1)
        val yPos = DoubleArray(1)
        glfwGetCursorPos(window, xPos, yPos)

        // Convert to screen coordinates (flip Y)
        val (_, height) = renderer.getWindowSize()
        val x = xPos[0]
        val y = height - yPos[0]

        if (action == GLFW_PRESS) {
            val event = InputEvent.MousePress(button, x, y, mods)
            sceneManager.handleInput(event)
        } else if (action == GLFW_RELEASE) {
            val event = InputEvent.MouseRelease(button, x, y, mods)
            sceneManager.handleInput(event)
        }
    }

    // Mouse move callback
    glfwSetCursorPosCallback(window) { _, xPos, yPos ->
        // Convert to screen coordinates (flip Y)
        val (_, height) = renderer.getWindowSize()
        val x = xPos
        val y = height - yPos

        // TODO: Track previous position for delta
        val event = InputEvent.MouseMove(x, y, 0.0, 0.0)
        sceneManager.handleInput(event)
    }
}
