package runtime

import render.lwjgl.LWJGLGameRenderer
import render.lwjgl.LWJGLRenderer
import ui.InputEvent

/**
 * Base interface for all scenes
 *
 * Scenes represent different states of the application:
 * - MenuScene: Chart selection grid
 * - PlayScene: Gameplay simulation
 * - SettingsScene: Settings and resource pack management
 */
interface Scene {
    /**
     * Called when scene becomes active
     */
    fun onEnter()

    /**
     * Called when scene becomes inactive
     */
    fun onExit()

    /**
     * Update scene state
     *
     * @param deltaMs Time since last update in milliseconds
     */
    fun update(deltaMs: Double)

    /**
     * Render scene
     *
     * @param renderer LWJGL renderer
     * @param gameRenderer Game object renderer
     */
    fun render(renderer: LWJGLRenderer, gameRenderer: LWJGLGameRenderer)

    /**
     * Handle input event
     *
     * @param event Input event
     * @return true if event was consumed
     */
    fun onInput(event: InputEvent): Boolean = false

    /**
     * Dispose scene resources
     */
    fun dispose() {}
}

/**
 * Scene manager for transitioning between scenes
 */
class SceneManager {
    private var currentScene: Scene? = null
    private var pendingScene: Scene? = null

    /**
     * Set current scene
     */
    fun setScene(scene: Scene) {
        pendingScene = scene
    }

    /**
     * Update current scene
     */
    fun update(deltaMs: Double) {
        // Handle scene transition
        if (pendingScene != null) {
            currentScene?.onExit()
            currentScene = pendingScene
            pendingScene = null
            currentScene?.onEnter()
        }

        // Update current scene
        currentScene?.update(deltaMs)
    }

    /**
     * Render current scene
     */
    fun render(renderer: LWJGLRenderer, gameRenderer: LWJGLGameRenderer) {
        currentScene?.render(renderer, gameRenderer)
    }

    /**
     * Handle input
     */
    fun handleInput(event: InputEvent): Boolean {
        return currentScene?.onInput(event) ?: false
    }

    /**
     * Get current scene
     */
    fun getCurrentScene(): Scene? = currentScene

    /**
     * Dispose all scenes
     */
    fun dispose() {
        currentScene?.dispose()
        pendingScene?.dispose()
    }
}
