package runtime

import core.resource.ResourceManager
import render.lwjgl.LWJGLGameRenderer
import render.lwjgl.LWJGLRenderer
import render.api.TextAlignment
import ui.InputEvent
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * Settings scene
 *
 * Features:
 * - Resource pack management
 * - Volume settings
 * - Display settings
 * - Back to menu
 */
class SettingsScene(
    private val resourceManager: ResourceManager,
    private val onBack: () -> Unit
) : Scene {

    // Settings values
    private var masterVolume = 1.0
    private var musicVolume = 1.0
    private var effectsVolume = 1.0
    private var currentResourcePack = "None"

    private var selectedSetting = 0
    private val settingLabels = listOf(
        "Master Volume",
        "Music Volume",
        "Effects Volume",
        "Resource Pack"
    )

    override fun onEnter() {
        // Load current settings
        updateResourcePackInfo()
    }

    override fun onExit() {
    }

    override fun update(deltaMs: Double) {
        // No continuous updates needed
    }

    override fun render(renderer: LWJGLRenderer, gameRenderer: LWJGLGameRenderer) {
        val (screenWidth, screenHeight) = renderer.getWindowSize()

        gameRenderer.begin()

        // Background
        gameRenderer.renderRect(
            x = 0f,
            y = 0f,
            width = screenWidth.toFloat(),
            height = screenHeight.toFloat(),
            color = 0xFF1a1a1a.toInt()
        )

        // Title
        gameRenderer.renderText(
            text = "Settings",
            x = screenWidth / 2f,
            y = screenHeight - 80f,
            size = 48f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )

        // Settings panel
        renderSettingsPanel(gameRenderer, screenWidth, screenHeight)

        // Back button
        renderButton(
            gameRenderer,
            text = "BACK",
            x = 50f,
            y = 50f,
            width = 150f,
            height = 60f,
            color = 0xFFFF5722.toInt()
        )

        gameRenderer.end()
    }

    private fun renderSettingsPanel(gameRenderer: LWJGLGameRenderer, screenWidth: Int, screenHeight: Int) {
        val panelX = (screenWidth / 2 - 400).toFloat()
        val panelY = 200f
        val panelWidth = 800f
        val panelHeight = 600f

        // Panel background
        gameRenderer.renderRect(
            x = panelX,
            y = panelY,
            width = panelWidth,
            height = panelHeight,
            color = 0xFF2d2d2d.toInt()
        )

        // Panel border
        gameRenderer.renderRectOutline(
            x = panelX,
            y = panelY,
            width = panelWidth,
            height = panelHeight,
            thickness = 2f,
            color = 0xFF555555.toInt()
        )

        // Settings items
        var currentY = panelY + panelHeight - 80f

        // Master Volume
        renderSliderSetting(
            gameRenderer,
            label = "Master Volume",
            value = masterVolume,
            x = panelX + 50f,
            y = currentY,
            width = panelWidth - 100f,
            isSelected = selectedSetting == 0
        )

        currentY -= 100f

        // Music Volume
        renderSliderSetting(
            gameRenderer,
            label = "Music Volume",
            value = musicVolume,
            x = panelX + 50f,
            y = currentY,
            width = panelWidth - 100f,
            isSelected = selectedSetting == 1
        )

        currentY -= 100f

        // Effects Volume
        renderSliderSetting(
            gameRenderer,
            label = "Effects Volume",
            value = effectsVolume,
            x = panelX + 50f,
            y = currentY,
            width = panelWidth - 100f,
            isSelected = selectedSetting == 2
        )

        currentY -= 100f

        // Resource Pack
        renderResourcePackSetting(
            gameRenderer,
            x = panelX + 50f,
            y = currentY,
            width = panelWidth - 100f,
            isSelected = selectedSetting == 3
        )

        // Instructions
        gameRenderer.renderText(
            text = "Use Arrow Keys to navigate, Left/Right to adjust",
            x = screenWidth / 2f,
            y = 150f,
            size = 20f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.CENTER
        )
    }

    private fun renderSliderSetting(
        gameRenderer: LWJGLGameRenderer,
        label: String,
        value: Double,
        x: Float,
        y: Float,
        width: Float,
        isSelected: Boolean
    ) {
        val labelColor = if (isSelected) 0xFFFFD700.toInt() else 0xFFFFFFFF.toInt()

        // Label
        gameRenderer.renderText(
            text = label,
            x = x,
            y = y + 20f,
            size = 24f,
            color = labelColor,
            alignment = TextAlignment.LEFT
        )

        // Value
        gameRenderer.renderText(
            text = String.format("%.0f%%", value * 100),
            x = x + width,
            y = y + 20f,
            size = 24f,
            color = labelColor,
            alignment = TextAlignment.RIGHT
        )

        // Slider background
        gameRenderer.renderRect(
            x = x,
            y = y - 15f,
            width = width,
            height = 10f,
            color = 0xFF555555.toInt()
        )

        // Slider fill
        gameRenderer.renderRect(
            x = x,
            y = y - 15f,
            width = (width * value).toFloat(),
            height = 10f,
            color = if (isSelected) 0xFF4CAF50.toInt() else 0xFF2196F3.toInt()
        )

        // Slider handle
        val handleX = x + (width * value).toFloat()
        gameRenderer.renderRect(
            x = handleX - 5f,
            y = y - 20f,
            width = 10f,
            height = 20f,
            color = 0xFFFFFFFF.toInt()
        )
    }

    private fun renderResourcePackSetting(
        gameRenderer: LWJGLGameRenderer,
        x: Float,
        y: Float,
        width: Float,
        isSelected: Boolean
    ) {
        val labelColor = if (isSelected) 0xFFFFD700.toInt() else 0xFFFFFFFF.toInt()

        // Label
        gameRenderer.renderText(
            text = "Resource Pack",
            x = x,
            y = y + 20f,
            size = 24f,
            color = labelColor,
            alignment = TextAlignment.LEFT
        )

        // Current pack
        gameRenderer.renderText(
            text = currentResourcePack,
            x = x + width,
            y = y + 20f,
            size = 20f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.RIGHT
        )

        // Load button
        val buttonWidth = 200f
        val buttonHeight = 40f
        val buttonX = x + width - buttonWidth
        val buttonY = y - 25f

        renderButton(
            gameRenderer,
            text = "Load Pack",
            x = buttonX,
            y = buttonY,
            width = buttonWidth,
            height = buttonHeight,
            color = if (isSelected) 0xFF4CAF50.toInt() else 0xFF2196F3.toInt()
        )
    }

    private fun renderButton(
        gameRenderer: LWJGLGameRenderer,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int
    ) {
        // Button background
        gameRenderer.renderRect(x, y, width, height, color)

        // Button border
        gameRenderer.renderRectOutline(x, y, width, height, 2f, 0xFFFFFFFF.toInt())

        // Button text
        gameRenderer.renderText(
            text = text,
            x = x + width / 2,
            y = y + height / 2,
            size = 24f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )
    }

    override fun onInput(event: InputEvent): Boolean {
        when (event) {
            is InputEvent.KeyPress -> {
                when (event.keyCode) {
                    // Up/Down to navigate
                    265 -> { // Up
                        selectedSetting = (selectedSetting - 1 + settingLabels.size) % settingLabels.size
                        return true
                    }
                    264 -> { // Down
                        selectedSetting = (selectedSetting + 1) % settingLabels.size
                        return true
                    }
                    // Left/Right to adjust
                    263 -> { // Left
                        adjustSetting(-0.1)
                        return true
                    }
                    262 -> { // Right
                        adjustSetting(0.1)
                        return true
                    }
                    // Enter to activate
                    257 -> {
                        if (selectedSetting == 3) {
                            loadResourcePack()
                        }
                        return true
                    }
                    // ESC to go back
                    256 -> {
                        onBack()
                        return true
                    }
                }
            }
            is InputEvent.MousePress -> {
                // Back button
                if (isPointInRect(event.x.toFloat(), event.y.toFloat(), 50f, 50f, 150f, 60f)) {
                    onBack()
                    return true
                }

                // Load pack button
                val panelX = (1920 / 2 - 400).toFloat() // TODO: Get screen size
                val buttonX = panelX + 650f
                val buttonY = 395f

                if (isPointInRect(event.x.toFloat(), event.y.toFloat(), buttonX, buttonY, 200f, 40f)) {
                    loadResourcePack()
                    return true
                }
            }
            else -> {}
        }

        return false
    }

    private fun adjustSetting(delta: Double) {
        when (selectedSetting) {
            0 -> masterVolume = (masterVolume + delta).coerceIn(0.0, 1.0)
            1 -> musicVolume = (musicVolume + delta).coerceIn(0.0, 1.0)
            2 -> effectsVolume = (effectsVolume + delta).coerceIn(0.0, 1.0)
        }
    }

    private fun loadResourcePack() {
        val chooser = JFileChooser()
        chooser.dialogTitle = "Load Resource Pack"
        chooser.fileFilter = FileNameExtensionFilter("Resource Pack Files (*.zip)", "zip")
        chooser.currentDirectory = File("packs")

        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            val success = resourceManager.loadPack(file)

            if (success) {
                currentResourcePack = file.nameWithoutExtension
                println("Loaded resource pack: $currentResourcePack")
            } else {
                println("Failed to load resource pack")
                currentResourcePack = "Error loading pack"
            }

            updateResourcePackInfo()
        }
    }

    private fun updateResourcePackInfo() {
        val meta = resourceManager.getMeta()
        currentResourcePack = meta?.name ?: "None"
    }

    private fun isPointInRect(x: Float, y: Float, rectX: Float, rectY: Float, width: Float, height: Float): Boolean {
        return x >= rectX && x <= rectX + width && y >= rectY && y <= rectY + height
    }
}
