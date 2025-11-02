package runtime

import render.lwjgl.LWJGLGameRenderer
import render.lwjgl.LWJGLRenderer
import render.api.TextAlignment
import ui.InputEvent
import ui.TranslationKeys
import ui.tr
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * Main menu scene with chart grid view
 *
 * Features:
 * - Grid view of available charts
 * - Import song packs (chart + music + background as a bundle)
 * - Settings button
 * - Chart selection and preview
 * - Play button for selected charts
 */
class MenuScene(
    private val chartLibrary: ChartLibrary,
    private val onPlayChart: (ChartEntry) -> Unit,
    private val onOpenSettings: () -> Unit
) : Scene {

    private var selectedChartIndex = 0
    private var gridScrollOffset = 0

    private val chartsPerRow = 3
    private val chartCardWidth = 300f
    private val chartCardHeight = 200f
    private val cardPadding = 20f

    // UI layout
    private var screenWidth = 1920
    private var screenHeight = 1080

    override fun onEnter() {
        // Reload charts when entering menu
        chartLibrary.loadChartsFromDirectory()
        selectedChartIndex = 0
        gridScrollOffset = 0
    }

    override fun onExit() {
    }

    override fun update(deltaMs: Double) {
        // Update animations, etc.
    }

    override fun render(renderer: LWJGLRenderer, gameRenderer: LWJGLGameRenderer) {
        val (width, height) = renderer.getWindowSize()
        screenWidth = width
        screenHeight = height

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
            text = tr(TranslationKeys.MENU_TITLE, "PhiKotSim - Chart Selection"),
            x = screenWidth / 2f,
            y = screenHeight - 80f,
            size = 48f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )

        // Button bar (top)
        renderButtonBar(gameRenderer)

        // Chart grid
        renderChartGrid(gameRenderer)

        // Chart info panel (right side)
        if (chartLibrary.getChartCount() > 0) {
            renderChartInfo(gameRenderer)
        } else {
            renderEmptyState(gameRenderer)
        }

        gameRenderer.end()
    }

    private fun renderButtonBar(gameRenderer: LWJGLGameRenderer) {
        val buttonY = screenHeight - 150f
        val buttonHeight = 50f

        // Import Song Pack button (left side)
        renderButton(
            gameRenderer,
            text = tr(TranslationKeys.IMPORT_SONGPACK, "Import Song Pack"),
            x = 50f,
            y = buttonY,
            width = 250f,
            height = buttonHeight,
            color = 0xFF4CAF50.toInt()
        )

        // Settings button (right side)
        val settingsButtonWidth = 200f
        val settingsButtonX = screenWidth - settingsButtonWidth - 50f
        renderButton(
            gameRenderer,
            text = tr(TranslationKeys.SETTINGS, "Settings"),
            x = settingsButtonX,
            y = buttonY,
            width = settingsButtonWidth,
            height = buttonHeight,
            color = 0xFF9C27B0.toInt()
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

        // Button text (vertically centered)
        gameRenderer.renderText(
            text = text,
            x = x + width / 2,
            y = y + height / 2,
            size = 24f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )
    }

    private fun renderChartGrid(gameRenderer: LWJGLGameRenderer) {
        val charts = chartLibrary.getAllCharts()
        if (charts.isEmpty()) return

        val gridStartY = screenHeight - 250f
        val gridEndY = 100f
        val gridX = 50f

        var currentY = gridStartY - gridScrollOffset

        charts.forEachIndexed { index, chart ->
            val row = index / chartsPerRow
            val col = index % chartsPerRow

            val cardX = gridX + col * (chartCardWidth + cardPadding)
            val cardY = currentY - row * (chartCardHeight + cardPadding)

            // Skip if off screen
            if (cardY < gridEndY - chartCardHeight || cardY > gridStartY + chartCardHeight) {
                return@forEachIndexed
            }

            val isSelected = index == selectedChartIndex

            // Card background
            val bgColor = if (isSelected) 0xFF3F51B5.toInt() else 0xFF2d2d2d.toInt()
            gameRenderer.renderRect(cardX, cardY, chartCardWidth, chartCardHeight, bgColor)

            // Card border
            val borderColor = if (isSelected) 0xFFFFFFFF.toInt() else 0xFF555555.toInt()
            gameRenderer.renderRectOutline(cardX, cardY, chartCardWidth, chartCardHeight, 2f, borderColor)

            // Chart name
            gameRenderer.renderText(
                text = chart.name,
                x = cardX + chartCardWidth / 2,
                y = cardY + chartCardHeight - 30f,
                size = 20f,
                color = 0xFFFFFFFF.toInt(),
                alignment = TextAlignment.CENTER
            )

            // Composer
            gameRenderer.renderText(
                text = chart.composer,
                x = cardX + chartCardWidth / 2,
                y = cardY + chartCardHeight - 60f,
                size = 16f,
                color = 0xFFAAAAAA.toInt(),
                alignment = TextAlignment.CENTER
            )

            // Difficulty badge
            gameRenderer.renderRect(
                x = cardX + 10f,
                y = cardY + chartCardHeight - 50f,
                width = 80f,
                height = 30f,
                color = 0xFFFF5722.toInt()
            )
            gameRenderer.renderText(
                text = chart.difficulty,
                x = cardX + 50f,
                y = cardY + chartCardHeight - 32f,
                size = 16f,
                color = 0xFFFFFFFF.toInt(),
                alignment = TextAlignment.CENTER
            )
        }
    }

    private fun renderChartInfo(gameRenderer: LWJGLGameRenderer) {
        val chart = chartLibrary.getChartByIndex(selectedChartIndex) ?: return

        val panelX = screenWidth - 450f
        val panelY = 100f
        val panelWidth = 400f
        val panelHeight = screenHeight - 350f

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

        // Title
        var textY = panelY + panelHeight - 40f
        gameRenderer.renderText(
            text = tr(TranslationKeys.CHART_INFO, "Chart Info"),
            x = panelX + panelWidth / 2,
            y = textY,
            size = 28f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )

        // Chart details
        textY -= 60f
        renderInfoRow(gameRenderer, tr(TranslationKeys.CHART_NAME, "Name") + ":", chart.name, panelX + 20f, textY, panelWidth - 40f)

        textY -= 40f
        renderInfoRow(gameRenderer, tr(TranslationKeys.COMPOSER, "Composer") + ":", chart.composer, panelX + 20f, textY, panelWidth - 40f)

        textY -= 40f
        renderInfoRow(gameRenderer, tr(TranslationKeys.CHARTER, "Charter") + ":", chart.charter, panelX + 20f, textY, panelWidth - 40f)

        textY -= 40f
        renderInfoRow(gameRenderer, tr(TranslationKeys.DIFFICULTY, "Difficulty") + ":", chart.difficulty, panelX + 20f, textY, panelWidth - 40f)

        textY -= 40f
        renderInfoRow(gameRenderer, tr(TranslationKeys.MUSIC, "Music") + ":", if (chart.musicFile != null) tr(TranslationKeys.YES, "Yes") else tr(TranslationKeys.NO, "No"), panelX + 20f, textY, panelWidth - 40f)

        textY -= 40f
        renderInfoRow(gameRenderer, tr(TranslationKeys.BACKGROUND, "Background") + ":", if (chart.backgroundFile != null) tr(TranslationKeys.YES, "Yes") else tr(TranslationKeys.NO, "No"), panelX + 20f, textY, panelWidth - 40f)

        // Play button
        val playButtonY = panelY + 30f
        renderButton(
            gameRenderer,
            text = tr(TranslationKeys.PLAY, "PLAY"),
            x = panelX + 50f,
            y = playButtonY,
            width = panelWidth - 100f,
            height = 60f,
            color = 0xFF4CAF50.toInt()
        )
    }

    private fun renderInfoRow(
        gameRenderer: LWJGLGameRenderer,
        label: String,
        value: String,
        x: Float,
        y: Float,
        width: Float
    ) {
        gameRenderer.renderText(
            text = label,
            x = x,
            y = y,
            size = 18f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.LEFT
        )

        gameRenderer.renderText(
            text = value,
            x = x + width,
            y = y,
            size = 18f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.RIGHT
        )
    }

    private fun renderEmptyState(gameRenderer: LWJGLGameRenderer) {
        val centerX = screenWidth / 2f
        val centerY = screenHeight / 2f

        gameRenderer.renderText(
            text = tr(TranslationKeys.UI_NO_CHARTS_FOUND, "No Charts Found"),
            x = centerX,
            y = centerY + 80f,
            size = 36f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.CENTER
        )

        gameRenderer.renderText(
            text = tr(TranslationKeys.UI_IMPORT_SONGPACK_PROMPT, "Click 'Import Song Pack' to add songs"),
            x = centerX,
            y = centerY + 30f,
            size = 24f,
            color = 0xFF888888.toInt(),
            alignment = TextAlignment.CENTER
        )

        gameRenderer.renderText(
            text = tr(TranslationKeys.UI_SONGPACK_INFO, "Song Pack = Folder with chart.json + music + background"),
            x = centerX,
            y = centerY - 20f,
            size = 18f,
            color = 0xFF666666.toInt(),
            alignment = TextAlignment.CENTER
        )
    }

    override fun onInput(event: InputEvent): Boolean {
        when (event) {
            is InputEvent.KeyPress -> {
                when (event.keyCode) {
                    // Arrow keys for navigation
                    262 -> { // Right
                        selectedChartIndex = (selectedChartIndex + 1).coerceAtMost(chartLibrary.getChartCount() - 1)
                        return true
                    }
                    263 -> { // Left
                        selectedChartIndex = (selectedChartIndex - 1).coerceAtLeast(0)
                        return true
                    }
                    264 -> { // Down
                        selectedChartIndex = (selectedChartIndex + chartsPerRow).coerceAtMost(chartLibrary.getChartCount() - 1)
                        return true
                    }
                    265 -> { // Up
                        selectedChartIndex = (selectedChartIndex - chartsPerRow).coerceAtLeast(0)
                        return true
                    }
                    // Enter to play
                    257 -> {
                        chartLibrary.getChartByIndex(selectedChartIndex)?.let { chart ->
                            onPlayChart(chart)
                        }
                        return true
                    }
                }
            }
            is InputEvent.MousePress -> {
                val mouseX = event.x.toFloat()
                val mouseY = event.y.toFloat()

                // Use current screen dimensions, not cached values
                val currentWidth = screenWidth
                val currentHeight = screenHeight

                val buttonY = currentHeight - 150f
                val buttonHeight = 50f

                // Import Song Pack button
                if (isPointInRect(mouseX, mouseY, 50f, buttonY, 250f, buttonHeight)) {
                    try {
                        importSongPack()
                    } catch (e: Exception) {
                        println("Error importing song pack: ${e.message}")
                        e.printStackTrace()
                    }
                    return true
                }

                // Settings button (calculate exact same way as in render)
                val settingsButtonWidth = 200f
                val settingsButtonX = currentWidth - settingsButtonWidth - 50f
                if (isPointInRect(mouseX, mouseY, settingsButtonX, buttonY, settingsButtonWidth, buttonHeight)) {
                    println("Settings button clicked at ($mouseX, $mouseY), button at ($settingsButtonX, $buttonY)")
                    onOpenSettings()
                    return true
                }

                // Play button (in info panel)
                if (chartLibrary.getChartCount() > 0) {
                    val panelX = currentWidth - 450f
                    val panelY = 100f
                    val panelWidth = 400f
                    val playButtonX = panelX + 50f
                    val playButtonY = panelY + 30f
                    val playButtonWidth = panelWidth - 100f
                    val playButtonHeight = 60f

                    if (isPointInRect(mouseX, mouseY, playButtonX, playButtonY, playButtonWidth, playButtonHeight)) {
                        chartLibrary.getChartByIndex(selectedChartIndex)?.let { chart ->
                            onPlayChart(chart)
                        }
                        return true
                    }
                }

                // Check chart card clicks
                checkChartCardClick(mouseX, mouseY)
                return true
            }
            else -> {}
        }

        return false
    }

    private fun checkChartCardClick(mouseX: Float, mouseY: Float) {
        val charts = chartLibrary.getAllCharts()
        val gridStartY = screenHeight - 250f
        val gridX = 50f

        charts.forEachIndexed { index, _ ->
            val row = index / chartsPerRow
            val col = index % chartsPerRow

            val cardX = gridX + col * (chartCardWidth + cardPadding)
            val cardY = gridStartY - gridScrollOffset - row * (chartCardHeight + cardPadding)

            if (isPointInRect(mouseX, mouseY, cardX, cardY, chartCardWidth, chartCardHeight)) {
                selectedChartIndex = index
            }
        }
    }

    private fun isPointInRect(x: Float, y: Float, rectX: Float, rectY: Float, width: Float, height: Float): Boolean {
        // Add 3px tolerance to handle coordinate conversion rounding errors
        val tolerance = 3f
        return x >= rectX - tolerance &&
               x <= rectX + width + tolerance &&
               y >= rectY - tolerance &&
               y <= rectY + height + tolerance
    }

    /**
     * Import a song pack (folder containing chart, music, and background)
     */
    private fun importSongPack() {
        // Run file chooser in background thread to avoid freezing the render loop
        Thread {
            try {
                val chooser = JFileChooser()
                chooser.dialogTitle = "Select Song Pack Folder"
                chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
                chooser.isAcceptAllFileFilterUsed = false

                val result = chooser.showOpenDialog(null)
                println("JFileChooser result: $result")

                if (result == JFileChooser.APPROVE_OPTION) {
                    val selectedFolder = chooser.selectedFile
                    println("Selected folder: ${selectedFolder.absolutePath}")

                    val success = chartLibrary.importSongPack(selectedFolder)
                    println("Import success: $success")

                    if (success) {
                        println("Song pack imported successfully!")
                        // Refresh the chart list
                        chartLibrary.loadChartsFromDirectory()
                    } else {
                        println("Failed to import song pack")
                    }
                } else {
                    println("User cancelled import")
                }
            } catch (e: Exception) {
                println("Exception in importSongPack: ${e.message}")
                e.printStackTrace()
            }
        }.start()
    }
}
