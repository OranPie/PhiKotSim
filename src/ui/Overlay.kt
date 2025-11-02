package ui

import render.api.GameRenderer

/**
 * Base interface for all UI overlays
 *
 * Overlays are UI elements that render on top of the game scene
 * Examples: score display, combo counter, pause menu, results screen
 */
interface Overlay {
    /**
     * Whether this overlay is currently visible
     */
    var isVisible: Boolean

    /**
     * Whether this overlay blocks input to elements below it
     * (e.g., pause menu blocks game input)
     */
    val blocksInput: Boolean

    /**
     * Update overlay state
     * Called every frame
     *
     * @param deltaMs Time since last update in milliseconds
     */
    fun update(deltaMs: Double)

    /**
     * Render overlay to screen
     * Called every frame after update
     *
     * @param renderer Game renderer for drawing
     * @param screenWidth Screen width in pixels
     * @param screenHeight Screen height in pixels
     */
    fun render(renderer: GameRenderer, screenWidth: Int, screenHeight: Int)

    /**
     * Handle input events
     *
     * @param event Input event
     * @return true if event was consumed, false to pass to next overlay
     */
    fun onInput(event: InputEvent): Boolean = false

    /**
     * Called when overlay is shown
     */
    fun onShow() {}

    /**
     * Called when overlay is hidden
     */
    fun onHide() {}

    /**
     * Called when overlay is destroyed
     * Should clean up resources
     */
    fun dispose() {}
}

/**
 * Input event for overlay interaction
 */
sealed class InputEvent {
    /**
     * Key press event
     */
    data class KeyPress(val keyCode: Int, val scanCode: Int, val mods: Int) : InputEvent()

    /**
     * Key release event
     */
    data class KeyRelease(val keyCode: Int, val scanCode: Int, val mods: Int) : InputEvent()

    /**
     * Mouse button press event
     */
    data class MousePress(val button: Int, val x: Double, val y: Double, val mods: Int) : InputEvent()

    /**
     * Mouse button release event
     */
    data class MouseRelease(val button: Int, val x: Double, val y: Double, val mods: Int) : InputEvent()

    /**
     * Mouse move event
     */
    data class MouseMove(val x: Double, val y: Double, val deltaX: Double, val deltaY: Double) : InputEvent()

    /**
     * Touch event (for mobile)
     */
    data class Touch(val id: Int, val x: Double, val y: Double, val phase: TouchPhase) : InputEvent()
}

/**
 * Touch event phase
 */
enum class TouchPhase {
    BEGAN,
    MOVED,
    ENDED,
    CANCELLED
}
