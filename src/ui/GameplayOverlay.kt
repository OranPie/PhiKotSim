package ui

import core.judge.JudgeEngine
import core.judge.JudgmentType
import render.api.GameRenderer
import render.api.TextAlignment
import runtime.GameSettings
import kotlin.math.abs

/**
 * Gameplay overlay showing game statistics during play
 *
 * Displays:
 * - Score (top center)
 * - Combo (center, animated)
 * - Accuracy percentage (top right)
 * - Perfect/Good/Miss counts (top left)
 * - Judgment text ("Perfect", "Good", "Miss") with fade-out animation
 * - Detailed info (FPS, note count, timing) if enabled in settings
 *
 * Font: cmdysj.ttf (must be loaded by renderer)
 */
class GameplayOverlay(
    private val judgeEngine: JudgeEngine,
    private val settings: GameSettings? = null
) : Overlay {

    override var isVisible: Boolean = true
    override val blocksInput: Boolean = false

    // Judgment text animation
    private var judgmentText: String = ""
    private var judgmentColor: Int = 0xFFFFFFFF.toInt()
    private var judgmentAlpha: Double = 0.0
    private var judgmentScale: Double = 1.0
    private val judgmentFadeDuration = 500.0 // ms

    // Combo animation
    private var comboScale: Double = 1.0
    private var comboAnimationTime: Double = 0.0
    private val comboPulseDuration = 200.0 // ms

    // Last judgment time for animations
    private var lastJudgmentTime: Double = 0.0
    private var currentTime: Double = 0.0

    // FPS tracking for detailed info
    private var frameCount = 0
    private var fpsUpdateTime = 0.0
    private var currentFPS = 0.0

    init {
        // Listen to judgment events
        judgeEngine.onJudgment = { result ->
            // Update judgment text
            judgmentText = when (result.judgment) {
                JudgmentType.PERFECT -> "Perfect"
                JudgmentType.GOOD -> "Good"
                JudgmentType.MISS -> "Miss"
            }

            // Set judgment color
            judgmentColor = when (result.judgment) {
                JudgmentType.PERFECT -> 0xFFFFD700.toInt() // Gold
                JudgmentType.GOOD -> 0xFF00BFFF.toInt()    // Deep Sky Blue
                JudgmentType.MISS -> 0xFFFF4444.toInt()    // Red
            }

            // Reset animations
            judgmentAlpha = 1.0
            judgmentScale = 1.2
            lastJudgmentTime = currentTime

            // Combo pulse on perfect/good
            if (result.judgment != JudgmentType.MISS) {
                comboScale = 1.3
                comboAnimationTime = 0.0
            }
        }
    }

    override fun update(deltaMs: Double) {
        currentTime += deltaMs

        // Update judgment text fade
        val timeSinceJudgment = currentTime - lastJudgmentTime
        if (timeSinceJudgment < judgmentFadeDuration) {
            val progress = timeSinceJudgment / judgmentFadeDuration
            judgmentAlpha = 1.0 - progress
            judgmentScale = 1.2 - (0.2 * progress) // Shrink from 1.2 to 1.0
        } else {
            judgmentAlpha = 0.0
        }

        // Update combo pulse
        if (comboScale > 1.0) {
            comboAnimationTime += deltaMs
            val progress = (comboAnimationTime / comboPulseDuration).coerceIn(0.0, 1.0)
            comboScale = 1.0 + (0.3 * (1.0 - progress))
        }

        // Update FPS counter
        frameCount++
        fpsUpdateTime += deltaMs
        if (fpsUpdateTime >= 1000.0) {
            currentFPS = frameCount / (fpsUpdateTime / 1000.0)
            frameCount = 0
            fpsUpdateTime = 0.0
        }
    }

    override fun render(renderer: GameRenderer, screenWidth: Int, screenHeight: Int) {
        if (!isVisible) return

        val stats = judgeEngine.statistics
        val centerX = screenWidth / 2f
        val centerY = screenHeight / 2f

        // 1. Score (top center)
        val scoreText = String.format("%07d", stats.currentScore)
        renderer.renderText(
            text = scoreText,
            x = centerX,
            y = screenHeight - 80f,
            size = 48f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )

        // 2. Accuracy (top right)
        val accuracy = stats.accuracy * 100.0
        val accuracyText = String.format("%.2f%%", accuracy)
        renderer.renderText(
            text = accuracyText,
            x = screenWidth - 20f,
            y = screenHeight - 80f,
            size = 32f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.RIGHT
        )

        // 3. Perfect/Good/Miss counts (top left)
        val perfectText = "Perfect: ${stats.perfectCount}"
        val goodText = "Good: ${stats.goodCount}"
        val missText = "Miss: ${stats.missCount}"

        renderer.renderText(
            text = perfectText,
            x = 20f,
            y = screenHeight - 80f,
            size = 24f,
            color = 0xFFFFD700.toInt(), // Gold
            alignment = TextAlignment.LEFT
        )
        renderer.renderText(
            text = goodText,
            x = 20f,
            y = screenHeight - 110f,
            size = 24f,
            color = 0xFF00BFFF.toInt(), // Deep Sky Blue
            alignment = TextAlignment.LEFT
        )
        renderer.renderText(
            text = missText,
            x = 20f,
            y = screenHeight - 140f,
            size = 24f,
            color = 0xFFFF4444.toInt(), // Red
            alignment = TextAlignment.LEFT
        )

        // 4. Combo (center, with animation)
        val combo = stats.currentCombo
        if (combo > 0) {
            val comboSize = (64f * comboScale).toFloat()
            renderer.renderText(
                text = combo.toString(),
                x = centerX,
                y = centerY + 100f,
                size = comboSize,
                color = 0xFFFFFFFF.toInt(),
                alignment = TextAlignment.CENTER
            )

            // "COMBO" text below the number
            renderer.renderText(
                text = "COMBO",
                x = centerX,
                y = centerY + 60f,
                size = 24f,
                color = 0xFFAAAAAA.toInt(),
                alignment = TextAlignment.CENTER
            )
        }

        // 5. Judgment text (center, with fade animation)
        if (judgmentAlpha > 0.0) {
            val alpha = (judgmentAlpha * 255).toInt().coerceIn(0, 255)
            val colorWithAlpha = (judgmentColor and 0x00FFFFFF) or (alpha shl 24)
            val judgmentSize = (72f * judgmentScale).toFloat()

            renderer.renderText(
                text = judgmentText,
                x = centerX,
                y = centerY,
                size = judgmentSize,
                color = colorWithAlpha,
                alignment = TextAlignment.CENTER
            )
        }

        // 6. Max combo indicator (top left, below counts)
        if (stats.maxCombo > 0) {
            val maxComboText = "Max Combo: ${stats.maxCombo}"
            renderer.renderText(
                text = maxComboText,
                x = 20f,
                y = screenHeight - 180f,
                size = 20f,
                color = 0xFFFFFFFF.toInt(),
                alignment = TextAlignment.LEFT
            )
        }

        // 7. Detailed/Verbose Info (bottom left, if enabled)
        if (settings?.showDetailedInfo == true) {
            renderDetailedInfo(renderer, screenWidth, screenHeight, stats)
        }
    }

    /**
     * Render detailed debugging/verbose information
     */
    private fun renderDetailedInfo(
        renderer: GameRenderer,
        screenWidth: Int,
        screenHeight: Int,
        stats: core.judge.JudgeStatistics
    ) {
        var y = 220f
        val x = 20f
        val lineHeight = 25f
        val textSize = 18f
        val textColor = 0xFF00FF00.toInt() // Green for debug info

        // FPS
        renderer.renderText(
            text = String.format("FPS: %.1f", currentFPS),
            x = x,
            y = y,
            size = textSize,
            color = textColor,
            alignment = TextAlignment.LEFT
        )
        y -= lineHeight

        // Total notes hit
        val totalHit = stats.totalJudgments
        renderer.renderText(
            text = "Notes Hit: $totalHit",
            x = x,
            y = y,
            size = textSize,
            color = textColor,
            alignment = TextAlignment.LEFT
        )
        y -= lineHeight

        // Note Speed
        settings?.let {
            renderer.renderText(
                text = String.format("Speed: %.2fx", it.noteSpeed),
                x = x,
                y = y,
                size = textSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight

            // Global Offset
            renderer.renderText(
                text = String.format("Offset: %.0fms", it.globalOffset),
                x = x,
                y = y,
                size = textSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight

            // Timing Windows
            renderer.renderText(
                text = String.format("Perfect: %.0fms  Good: %.0fms", it.timingWindowPerfect, it.timingWindowGood),
                x = x,
                y = y,
                size = textSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight
        }

        // Current time
        renderer.renderText(
            text = String.format("Time: %.2fs", currentTime / 1000.0),
            x = x,
            y = y,
            size = textSize,
            color = textColor,
            alignment = TextAlignment.LEFT
        )
    }

    override fun dispose() {
        // Clear judgment callback
        judgeEngine.onJudgment = null
    }
}
