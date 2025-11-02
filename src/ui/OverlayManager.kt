package ui

import render.api.GameRenderer

/**
 * Manages multiple overlays and handles input routing
 *
 * Overlays are rendered in the order they are added (bottom to top)
 * Input is routed from top to bottom, stopping at the first overlay that consumes it
 *
 * Usage:
 * ```kotlin
 * val manager = OverlayManager()
 * manager.addOverlay("gameplay", gameplayOverlay)
 * manager.addOverlay("pause", pauseOverlay)
 * manager.addOverlay("debug", debugOverlay)
 *
 * // In game loop
 * manager.update(deltaMs)
 * manager.render(renderer, screenWidth, screenHeight)
 * manager.handleInput(inputEvent)
 * ```
 */
class OverlayManager {
    /**
     * Ordered list of overlays (render order: first to last)
     */
    private val overlays = mutableListOf<OverlayEntry>()

    /**
     * Map of overlay names to entries for quick lookup
     */
    private val overlayMap = mutableMapOf<String, OverlayEntry>()

    /**
     * Add an overlay to the manager
     *
     * @param name Unique identifier for the overlay
     * @param overlay The overlay instance
     * @param layer Render layer (higher = rendered on top)
     */
    fun addOverlay(name: String, overlay: Overlay, layer: Int = 0) {
        require(name !in overlayMap) { "Overlay with name '$name' already exists" }

        val entry = OverlayEntry(name, overlay, layer)
        overlays.add(entry)
        overlayMap[name] = entry

        // Sort by layer (ascending order)
        overlays.sortBy { it.layer }
    }

    /**
     * Remove an overlay from the manager
     *
     * @param name Name of the overlay to remove
     */
    fun removeOverlay(name: String) {
        val entry = overlayMap.remove(name) ?: return
        overlays.remove(entry)
        entry.overlay.dispose()
    }

    /**
     * Get an overlay by name
     *
     * @param name Name of the overlay
     * @return The overlay instance, or null if not found
     */
    fun <T : Overlay> getOverlay(name: String): T? {
        @Suppress("UNCHECKED_CAST")
        return overlayMap[name]?.overlay as? T
    }

    /**
     * Check if an overlay exists
     *
     * @param name Name of the overlay
     * @return true if the overlay exists
     */
    fun hasOverlay(name: String): Boolean = name in overlayMap

    /**
     * Show an overlay by name
     *
     * @param name Name of the overlay to show
     */
    fun showOverlay(name: String) {
        overlayMap[name]?.overlay?.let {
            it.isVisible = true
            it.onShow()
        }
    }

    /**
     * Hide an overlay by name
     *
     * @param name Name of the overlay to hide
     */
    fun hideOverlay(name: String) {
        overlayMap[name]?.overlay?.let {
            it.isVisible = false
            it.onHide()
        }
    }

    /**
     * Toggle overlay visibility
     *
     * @param name Name of the overlay to toggle
     */
    fun toggleOverlay(name: String) {
        overlayMap[name]?.overlay?.let {
            if (it.isVisible) {
                it.isVisible = false
                it.onHide()
            } else {
                it.isVisible = true
                it.onShow()
            }
        }
    }

    /**
     * Update all visible overlays
     *
     * @param deltaMs Time since last update in milliseconds
     */
    fun update(deltaMs: Double) {
        overlays.forEach { entry ->
            if (entry.overlay.isVisible) {
                entry.overlay.update(deltaMs)
            }
        }
    }

    /**
     * Render all visible overlays (bottom to top)
     *
     * @param renderer Game renderer
     * @param screenWidth Screen width in pixels
     * @param screenHeight Screen height in pixels
     */
    fun render(renderer: GameRenderer, screenWidth: Int, screenHeight: Int) {
        overlays.forEach { entry ->
            if (entry.overlay.isVisible) {
                entry.overlay.render(renderer, screenWidth, screenHeight)
            }
        }
    }

    /**
     * Handle input event (routes from top to bottom)
     *
     * @param event Input event to handle
     * @return true if event was consumed by an overlay
     */
    fun handleInput(event: InputEvent): Boolean {
        // Iterate in reverse order (top to bottom)
        for (i in overlays.lastIndex downTo 0) {
            val entry = overlays[i]

            // Only route to visible overlays
            if (!entry.overlay.isVisible) continue

            // Let overlay handle input
            val consumed = entry.overlay.onInput(event)

            // If consumed or overlay blocks input, stop propagation
            if (consumed || entry.overlay.blocksInput) {
                return true
            }
        }

        return false
    }

    /**
     * Hide all overlays
     */
    fun hideAll() {
        overlays.forEach { entry ->
            if (entry.overlay.isVisible) {
                entry.overlay.isVisible = false
                entry.overlay.onHide()
            }
        }
    }

    /**
     * Show all overlays
     */
    fun showAll() {
        overlays.forEach { entry ->
            if (!entry.overlay.isVisible) {
                entry.overlay.isVisible = true
                entry.overlay.onShow()
            }
        }
    }

    /**
     * Dispose all overlays and clear the manager
     */
    fun dispose() {
        overlays.forEach { entry ->
            entry.overlay.dispose()
        }
        overlays.clear()
        overlayMap.clear()
    }

    /**
     * Get list of all overlay names
     */
    fun getOverlayNames(): List<String> = overlayMap.keys.toList()

    /**
     * Get count of overlays
     */
    fun getOverlayCount(): Int = overlays.size

    /**
     * Check if any visible overlay blocks input
     *
     * @return true if any visible overlay blocks input
     */
    fun hasInputBlocker(): Boolean {
        return overlays.any { it.overlay.isVisible && it.overlay.blocksInput }
    }

    /**
     * Internal data class for overlay entries
     */
    private data class OverlayEntry(
        val name: String,
        val overlay: Overlay,
        val layer: Int
    )
}

/**
 * Standard overlay layers for organizing overlays
 */
object OverlayLayer {
    const val BACKGROUND = 0      // Background overlays (rarely used)
    const val GAMEPLAY = 10       // Gameplay UI (score, combo)
    const val DEBUG = 20          // Debug overlays
    const val PAUSE = 100         // Pause menu
    const val RESULTS = 110       // Results screen
    const val DIALOG = 200        // Dialogs and modals
    const val CRITICAL = 1000     // Critical system overlays
}
