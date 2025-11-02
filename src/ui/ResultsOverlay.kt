package ui

import core.chart.Chart
import core.judge.JudgeEngine
import render.api.GameRenderer
import render.api.TextAlignment

/**
 * Results overlay showing end-game statistics
 *
 * Displays after song completes:
 * - Final score with grade (φ, S, A, B, C, F)
 * - Accuracy percentage
 * - Perfect/Good/Miss counts
 * - Max combo
 * - Chart information
 * - Options to retry or return to menu
 *
 * Font: cmdysj.ttf (must be loaded by renderer)
 */
class ResultsOverlay(
    private val chart: Chart,
    private val judgeEngine: JudgeEngine,
    private val onRetry: () -> Unit,
    private val onQuit: () -> Unit
) : Overlay {

    override var isVisible: Boolean = false
    override val blocksInput: Boolean = true

    // Animation state
    private var fadeAlpha: Double = 0.0
    private var scoreCountUp: Int = 0
    private var targetScore: Int = 0
    private var showTime: Double = 0.0
    private var currentTime: Double = 0.0

    private val fadeDuration = 300.0 // ms
    private val scoreAnimDuration = 1000.0 // ms

    // Menu state
    private var selectedIndex: Int = 0
    private val menuItems = listOf("Retry", "Quit")

    override fun update(deltaMs: Double) {
        if (!isVisible) return

        currentTime += deltaMs
        val timeSinceShow = currentTime - showTime

        // Fade in animation
        if (timeSinceShow < fadeDuration) {
            fadeAlpha = (timeSinceShow / fadeDuration).coerceIn(0.0, 1.0)
        } else {
            fadeAlpha = 1.0
        }

        // Score count-up animation
        if (timeSinceShow < scoreAnimDuration && targetScore > 0) {
            val progress = (timeSinceShow / scoreAnimDuration).coerceIn(0.0, 1.0)
            scoreCountUp = (targetScore * progress).toInt()
        } else {
            scoreCountUp = targetScore
        }
    }

    override fun render(renderer: GameRenderer, screenWidth: Int, screenHeight: Int) {
        if (!isVisible || fadeAlpha <= 0.0) return

        val centerX = screenWidth / 2f
        val stats = judgeEngine.statistics

        // Semi-transparent background
        val bgAlpha = (fadeAlpha * 0.8 * 255).toInt().coerceIn(0, 255)
        val bgColor = (bgAlpha shl 24) or 0x000000
        renderer.renderRect(
            x = 0f,
            y = 0f,
            width = screenWidth.toFloat(),
            height = screenHeight.toFloat(),
            color = bgColor
        )

        val textAlpha = (fadeAlpha * 255).toInt().coerceIn(0, 255)

        // Chart title
        val titleColor = (textAlpha shl 24) or 0xFFFFFF
        renderer.renderText(
            text = chart.meta.name,
            x = centerX,
            y = screenHeight - 100f,
            size = 48f,
            color = titleColor,
            alignment = TextAlignment.CENTER
        )

        // Chart difficulty and level
        val difficultyText = "${chart.meta.composer} - ${chart.meta.charter}"
        val difficultyColor = ((textAlpha * 0.8).toInt() shl 24) or 0xAAAAAA
        renderer.renderText(
            text = difficultyText,
            x = centerX,
            y = screenHeight - 140f,
            size = 24f,
            color = difficultyColor,
            alignment = TextAlignment.CENTER
        )

        // Grade (large, center)
        val grade = judgeEngine.getGrade()
        val gradeColor = when (grade) {
            "φ" -> (textAlpha shl 24) or 0xFFD700  // Gold
            "S" -> (textAlpha shl 24) or 0xFFFFFF  // White
            "A" -> (textAlpha shl 24) or 0x00BFFF  // Deep Sky Blue
            "B" -> (textAlpha shl 24) or 0x32CD32  // Lime Green
            "C" -> (textAlpha shl 24) or 0xFFA500  // Orange
            else -> (textAlpha shl 24) or 0xFF4444 // Red
        }
        renderer.renderText(
            text = grade,
            x = centerX,
            y = screenHeight - 300f,
            size = 128f,
            color = gradeColor,
            alignment = TextAlignment.CENTER
        )

        // Score (with count-up animation)
        val scoreText = String.format("%07d", scoreCountUp)
        renderer.renderText(
            text = scoreText,
            x = centerX,
            y = screenHeight - 420f,
            size = 64f,
            color = titleColor,
            alignment = TextAlignment.CENTER
        )

        // Accuracy
        val accuracy = stats.accuracy * 100.0
        val accuracyText = String.format("Accuracy: %.2f%%", accuracy)
        renderer.renderText(
            text = accuracyText,
            x = centerX,
            y = screenHeight - 480f,
            size = 32f,
            color = titleColor,
            alignment = TextAlignment.CENTER
        )

        // Perfect accuracy
        val perfectAcc = stats.perfectAccuracy * 100.0
        val perfectAccText = String.format("Perfect: %.2f%%", perfectAcc)
        val perfectColor = ((textAlpha * 0.9).toInt() shl 24) or 0xFFD700
        renderer.renderText(
            text = perfectAccText,
            x = centerX,
            y = screenHeight - 520f,
            size = 24f,
            color = perfectColor,
            alignment = TextAlignment.CENTER
        )

        // Judgment counts (side by side)
        val countsY = screenHeight - 600f
        val spacing = 200f

        // Perfect count
        renderer.renderText(
            text = "Perfect",
            x = centerX - spacing,
            y = countsY,
            size = 24f,
            color = ((textAlpha * 0.7).toInt() shl 24) or 0xFFD700,
            alignment = TextAlignment.CENTER
        )
        renderer.renderText(
            text = stats.perfectCount.toString(),
            x = centerX - spacing,
            y = countsY - 35f,
            size = 40f,
            color = (textAlpha shl 24) or 0xFFD700,
            alignment = TextAlignment.CENTER
        )

        // Good count
        renderer.renderText(
            text = "Good",
            x = centerX,
            y = countsY,
            size = 24f,
            color = ((textAlpha * 0.7).toInt() shl 24) or 0x00BFFF,
            alignment = TextAlignment.CENTER
        )
        renderer.renderText(
            text = stats.goodCount.toString(),
            x = centerX,
            y = countsY - 35f,
            size = 40f,
            color = (textAlpha shl 24) or 0x00BFFF,
            alignment = TextAlignment.CENTER
        )

        // Miss count
        renderer.renderText(
            text = "Miss",
            x = centerX + spacing,
            y = countsY,
            size = 24f,
            color = ((textAlpha * 0.7).toInt() shl 24) or 0xFF4444,
            alignment = TextAlignment.CENTER
        )
        renderer.renderText(
            text = stats.missCount.toString(),
            x = centerX + spacing,
            y = countsY - 35f,
            size = 40f,
            color = (textAlpha shl 24) or 0xFF4444,
            alignment = TextAlignment.CENTER
        )

        // Max combo
        val comboText = "Max Combo: ${stats.maxCombo}"
        renderer.renderText(
            text = comboText,
            x = centerX,
            y = countsY - 80f,
            size = 28f,
            color = titleColor,
            alignment = TextAlignment.CENTER
        )

        // Menu items
        val menuY = 200f
        menuItems.forEachIndexed { index, item ->
            val xOffset = centerX + ((index - 0.5f) * 250f)
            val isSelected = index == selectedIndex

            // Selection background
            if (isSelected) {
                val selectionAlpha = (fadeAlpha * 0.3 * 255).toInt().coerceIn(0, 255)
                val selectionColor = (selectionAlpha shl 24) or 0xFFFFFF
                renderer.renderRect(
                    x = xOffset - 75f,
                    y = menuY - 35f,
                    width = 150f,
                    height = 50f,
                    color = selectionColor
                )
            }

            // Menu item text
            val menuTextColor = if (isSelected) {
                (textAlpha shl 24) or 0xFFD700
            } else {
                (textAlpha shl 24) or 0xFFFFFF
            }

            renderer.renderText(
                text = item,
                x = xOffset,
                y = menuY,
                size = if (isSelected) 40f else 32f,
                color = menuTextColor,
                alignment = TextAlignment.CENTER
            )
        }

        // Help text
        val helpAlpha = ((fadeAlpha * 0.7) * 255).toInt().coerceIn(0, 255)
        val helpColor = (helpAlpha shl 24) or 0xAAAAAA
        renderer.renderText(
            text = "Arrow Keys: Navigate  |  Enter: Select",
            x = centerX,
            y = 100f,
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
                    KEY_LEFT, KEY_A -> {
                        selectedIndex = (selectedIndex - 1 + menuItems.size) % menuItems.size
                        return true
                    }
                    KEY_RIGHT, KEY_D -> {
                        selectedIndex = (selectedIndex + 1) % menuItems.size
                        return true
                    }
                    KEY_ENTER, KEY_SPACE -> {
                        executeCurrentSelection()
                        return true
                    }
                }
            }
            is InputEvent.MousePress -> {
                // Check if clicking on menu items
                val screenWidth = 1920 // TODO: Get from renderer context
                val centerX = screenWidth / 2f
                val menuY = 200f

                menuItems.forEachIndexed { index, _ ->
                    val xOffset = centerX + ((index - 0.5f) * 250f)
                    val xMin = xOffset - 75f
                    val xMax = xOffset + 75f
                    val yMin = menuY - 35f
                    val yMax = menuY + 15f

                    if (event.x.toFloat() in xMin..xMax && event.y.toFloat() in yMin..yMax) {
                        selectedIndex = index
                        executeCurrentSelection()
                        return true
                    }
                }
            }
            else -> {}
        }

        return true // Block all input
    }

    override fun onShow() {
        showTime = currentTime
        fadeAlpha = 0.0
        targetScore = judgeEngine.calculateFinalScore()
        scoreCountUp = 0
        selectedIndex = 0
    }

    override fun onHide() {
        fadeAlpha = 0.0
    }

    /**
     * Show the results overlay
     */
    fun show() {
        isVisible = true
        onShow()
    }

    /**
     * Hide the results overlay
     */
    fun hide() {
        isVisible = false
        onHide()
    }

    /**
     * Execute the currently selected menu option
     */
    private fun executeCurrentSelection() {
        when (selectedIndex) {
            0 -> { // Retry
                hide()
                onRetry()
            }
            1 -> { // Quit
                hide()
                onQuit()
            }
        }
    }

    companion object {
        // Key codes (GLFW standard)
        private const val KEY_LEFT = 263
        private const val KEY_RIGHT = 262
        private const val KEY_A = 65
        private const val KEY_D = 68
        private const val KEY_ENTER = 257
        private const val KEY_SPACE = 32
    }
}
