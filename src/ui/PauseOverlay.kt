package ui

import render.api.GameRenderer
import render.api.TextAlignment

/**
 * Pause menu overlay
 *
 * Displays when game is paused with options to:
 * - Resume game
 * - Restart level
 * - Return to menu
 *
 * Blocks input to game while visible
 *
 * Font: cmdysj.ttf (must be loaded by renderer)
 */
class PauseOverlay(
    private val onResume: () -> Unit,
    private val onRestart: () -> Unit,
    private val onQuit: () -> Unit
) : Overlay {

    override var isVisible: Boolean = false
    override val blocksInput: Boolean = true

    // Menu state
    private var selectedIndex: Int = 0
    private val menuItems = listOf("Resume", "Restart", "Quit")

    // Animation
    private var fadeAlpha: Double = 0.0
    private val fadeDuration = 200.0 // ms
    private var showTime: Double = 0.0
    private var currentTime: Double = 0.0

    override fun update(deltaMs: Double) {
        if (!isVisible) return

        currentTime += deltaMs

        // Fade in animation
        val timeSinceShow = currentTime - showTime
        if (timeSinceShow < fadeDuration) {
            fadeAlpha = (timeSinceShow / fadeDuration).coerceIn(0.0, 1.0)
        } else {
            fadeAlpha = 1.0
        }
    }

    override fun render(renderer: GameRenderer, screenWidth: Int, screenHeight: Int) {
        if (!isVisible || fadeAlpha <= 0.0) return

        val centerX = screenWidth / 2f
        val centerY = screenHeight / 2f

        // Semi-transparent background overlay
        val bgAlpha = (fadeAlpha * 0.7 * 255).toInt().coerceIn(0, 255)
        val bgColor = (bgAlpha shl 24) or 0x000000
        renderer.renderRect(
            x = 0f,
            y = 0f,
            width = screenWidth.toFloat(),
            height = screenHeight.toFloat(),
            color = bgColor
        )

        // Pause title
        val titleAlpha = (fadeAlpha * 255).toInt().coerceIn(0, 255)
        val titleColor = (titleAlpha shl 24) or 0xFFFFFF
        renderer.renderText(
            text = "PAUSED",
            x = centerX,
            y = centerY + 200f,
            size = 64f,
            color = titleColor,
            alignment = TextAlignment.CENTER
        )

        // Menu items
        menuItems.forEachIndexed { index, item ->
            val yOffset = centerY + 50f - (index * 60f)
            val isSelected = index == selectedIndex

            // Selection background
            if (isSelected) {
                val selectionAlpha = (fadeAlpha * 0.3 * 255).toInt().coerceIn(0, 255)
                val selectionColor = (selectionAlpha shl 24) or 0xFFFFFF
                renderer.renderRect(
                    x = centerX - 150f,
                    y = yOffset - 35f,
                    width = 300f,
                    height = 50f,
                    color = selectionColor
                )
            }

            // Menu item text
            val textAlpha = (fadeAlpha * 255).toInt().coerceIn(0, 255)
            val textColor = if (isSelected) {
                (textAlpha shl 24) or 0xFFD700 // Gold when selected
            } else {
                (textAlpha shl 24) or 0xFFFFFF // White otherwise
            }

            renderer.renderText(
                text = item,
                x = centerX,
                y = yOffset,
                size = if (isSelected) 48f else 40f,
                color = textColor,
                alignment = TextAlignment.CENTER
            )
        }

        // Help text at bottom
        val helpAlpha = ((fadeAlpha * 0.7) * 255).toInt().coerceIn(0, 255)
        val helpColor = (helpAlpha shl 24) or 0xAAAAAA
        renderer.renderText(
            text = "Arrow Keys: Navigate  |  Enter: Select  |  ESC: Resume",
            x = centerX,
            y = 50f,
            size = 20f,
            color = helpColor,
            alignment = TextAlignment.CENTER
        )
    }

    override fun onInput(event: InputEvent): Boolean {
        if (!isVisible) return false

        when (event) {
            is InputEvent.KeyPress -> {
                when (event.keyCode) {
                    KEY_UP, KEY_W -> {
                        selectedIndex = (selectedIndex - 1 + menuItems.size) % menuItems.size
                        return true
                    }
                    KEY_DOWN, KEY_S -> {
                        selectedIndex = (selectedIndex + 1) % menuItems.size
                        return true
                    }
                    KEY_ENTER, KEY_SPACE -> {
                        executeCurrentSelection()
                        return true
                    }
                    KEY_ESCAPE -> {
                        hide()
                        onResume()
                        return true
                    }
                }
            }
            is InputEvent.MousePress -> {
                // Check if clicking on menu items
                val screenHeight = 1080 // TODO: Get from renderer context
                val centerY = screenHeight / 2f

                menuItems.forEachIndexed { index, _ ->
                    val yOffset = centerY + 50f - (index * 60f)
                    val yMin = yOffset - 35f
                    val yMax = yOffset + 15f

                    if (event.y.toFloat() in yMin..yMax) {
                        selectedIndex = index
                        executeCurrentSelection()
                        return true
                    }
                }
            }
            else -> {}
        }

        return true // Block all input when pause menu is visible
    }

    override fun onShow() {
        showTime = currentTime
        fadeAlpha = 0.0
        selectedIndex = 0 // Reset to "Resume"
    }

    override fun onHide() {
        fadeAlpha = 0.0
    }

    /**
     * Show the pause menu
     */
    fun show() {
        isVisible = true
        onShow()
    }

    /**
     * Hide the pause menu
     */
    fun hide() {
        isVisible = false
        onHide()
    }

    /**
     * Toggle pause menu visibility
     */
    fun toggle() {
        if (isVisible) {
            hide()
        } else {
            show()
        }
    }

    /**
     * Execute the currently selected menu option
     */
    private fun executeCurrentSelection() {
        when (selectedIndex) {
            0 -> { // Resume
                hide()
                onResume()
            }
            1 -> { // Restart
                hide()
                onRestart()
            }
            2 -> { // Quit
                hide()
                onQuit()
            }
        }
    }

    companion object {
        // Key codes (GLFW standard)
        private const val KEY_UP = 265
        private const val KEY_DOWN = 264
        private const val KEY_W = 87
        private const val KEY_S = 83
        private const val KEY_ENTER = 257
        private const val KEY_SPACE = 32
        private const val KEY_ESCAPE = 256
    }
}
