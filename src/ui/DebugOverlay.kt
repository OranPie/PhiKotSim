package ui

import core.timing.TimeManager
import render.api.GameRenderer
import render.api.RenderStats
import render.api.TextAlignment

/**
 * Debug overlay showing performance and timing information
 *
 * Displays:
 * - FPS (frames per second)
 * - Frame time (ms)
 * - Render statistics (draw calls, vertices, texture swaps, batch flushes)
 * - Current beat and time
 * - BPM information
 * - Memory usage
 *
 * Toggle visibility with F3 key
 * Lightweight and always running in background
 *
 * Font: cmdysj.ttf (must be loaded by renderer)
 */
class DebugOverlay(
    private val timeManager: TimeManager? = null,
    private val renderStats: RenderStats? = null
) : Overlay {

    override var isVisible: Boolean = false
    override val blocksInput: Boolean = false

    // FPS tracking
    private var frameCount: Int = 0
    private var fpsAccumulator: Double = 0.0
    private var currentFps: Int = 0
    private var avgFrameTime: Double = 0.0

    // Memory tracking
    private val runtime = Runtime.getRuntime()

    // Graph data for frame time visualization
    private val frameTimeHistory = ArrayDeque<Double>(100)

    override fun update(deltaMs: Double) {
        // Update FPS counter
        frameCount++
        fpsAccumulator += deltaMs

        // Update FPS every 500ms
        if (fpsAccumulator >= 500.0) {
            currentFps = ((frameCount / fpsAccumulator) * 1000.0).toInt()
            avgFrameTime = fpsAccumulator / frameCount
            frameCount = 0
            fpsAccumulator = 0.0
        }

        // Update frame time history
        frameTimeHistory.addLast(deltaMs)
        if (frameTimeHistory.size > 100) {
            frameTimeHistory.removeFirst()
        }
    }

    override fun render(renderer: GameRenderer, screenWidth: Int, screenHeight: Int) {
        if (!isVisible) return

        val x = 10f
        var y = screenHeight - 30f
        val lineHeight = 20f
        val fontSize = 16f
        val textColor = 0xFFFFFFFF.toInt()
        val warningColor = 0xFFFFAA00.toInt()
        val errorColor = 0xFFFF4444.toInt()

        // FPS with color coding
        val fpsColor = when {
            currentFps >= 60 -> 0xFF00FF00.toInt() // Green (good)
            currentFps >= 30 -> warningColor         // Orange (ok)
            else -> errorColor                       // Red (bad)
        }
        renderer.renderText(
            text = "FPS: $currentFps",
            x = x,
            y = y,
            size = fontSize,
            color = fpsColor,
            alignment = TextAlignment.LEFT
        )
        y -= lineHeight

        // Frame time
        val frameTimeText = String.format("Frame: %.2f ms", avgFrameTime)
        val frameTimeColor = if (avgFrameTime > 16.67) warningColor else textColor
        renderer.renderText(
            text = frameTimeText,
            x = x,
            y = y,
            size = fontSize,
            color = frameTimeColor,
            alignment = TextAlignment.LEFT
        )
        y -= lineHeight

        // Render stats (if available)
        if (renderStats != null) {
            y -= lineHeight / 2 // Small gap

            renderer.renderText(
                text = "Draw Calls: ${renderStats.drawCalls}",
                x = x,
                y = y,
                size = fontSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight

            renderer.renderText(
                text = "Vertices: ${renderStats.verticesRendered}",
                x = x,
                y = y,
                size = fontSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight

            renderer.renderText(
                text = "Texture Swaps: ${renderStats.texturesSwapped}",
                x = x,
                y = y,
                size = fontSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight

            renderer.renderText(
                text = "Batch Flushes: ${renderStats.batchFlushes}",
                x = x,
                y = y,
                size = fontSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight
        }

        // Time manager info (if available)
        if (timeManager != null) {
            y -= lineHeight / 2 // Small gap

            val currentTimeMs = timeManager.currentTimeMs
            val currentBeat = timeManager.currentBeat
            val timeText = String.format("Time: %.2f s", currentTimeMs / 1000.0)
            val beatText = String.format("Beat: %.2f", currentBeat)

            renderer.renderText(
                text = timeText,
                x = x,
                y = y,
                size = fontSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight

            renderer.renderText(
                text = beatText,
                x = x,
                y = y,
                size = fontSize,
                color = textColor,
                alignment = TextAlignment.LEFT
            )
            y -= lineHeight
        }

        // Memory usage
        y -= lineHeight / 2 // Small gap

        val maxMemoryMB = runtime.maxMemory() / 1024 / 1024
        val totalMemoryMB = runtime.totalMemory() / 1024 / 1024
        val usedMemoryMB = totalMemoryMB - (runtime.freeMemory() / 1024 / 1024)
        val memoryPercent = (usedMemoryMB.toDouble() / maxMemoryMB * 100).toInt()

        val memoryText = String.format("Memory: %d / %d MB (%d%%)", usedMemoryMB, maxMemoryMB, memoryPercent)
        val memoryColor = when {
            memoryPercent >= 90 -> errorColor
            memoryPercent >= 75 -> warningColor
            else -> textColor
        }

        renderer.renderText(
            text = memoryText,
            x = x,
            y = y,
            size = fontSize,
            color = memoryColor,
            alignment = TextAlignment.LEFT
        )
        y -= lineHeight

        // Frame time graph (simple bar chart)
        if (frameTimeHistory.isNotEmpty()) {
            y -= lineHeight / 2
            val graphWidth = 200f
            val graphHeight = 50f
            val graphX = x
            val graphY = y - graphHeight

            // Background
            renderer.renderRect(
                x = graphX,
                y = graphY,
                width = graphWidth,
                height = graphHeight,
                color = 0x80000000.toInt() // Semi-transparent black
            )

            // Border
            renderer.renderRectOutline(
                x = graphX,
                y = graphY,
                width = graphWidth,
                height = graphHeight,
                thickness = 1f,
                color = 0xFFFFFFFF.toInt()
            )

            // Target 60fps line (16.67ms)
            val targetY = graphY + graphHeight - (16.67f / 33.33f * graphHeight)
            renderer.renderRect(
                x = graphX,
                y = targetY,
                width = graphWidth,
                height = 1f,
                color = 0xFF00FF00.toInt() // Green line
            )

            // Frame time bars
            val barWidth = graphWidth / frameTimeHistory.size
            frameTimeHistory.forEachIndexed { index, frameTime ->
                val barHeight = (frameTime.toFloat() / 33.33f * graphHeight).coerceIn(0f, graphHeight)
                val barX = graphX + (index * barWidth)
                val barY = graphY + graphHeight - barHeight

                val barColor = when {
                    frameTime > 16.67 -> warningColor
                    else -> 0xFF00AAFF.toInt() // Blue
                }

                renderer.renderRect(
                    x = barX,
                    y = barY,
                    width = barWidth.coerceAtLeast(1f),
                    height = barHeight,
                    color = barColor
                )
            }

            y = graphY - lineHeight / 2
        }

        // Toggle hint
        renderer.renderText(
            text = "F3: Toggle Debug",
            x = x,
            y = y,
            size = 14f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.LEFT
        )
    }

    override fun onInput(event: InputEvent): Boolean {
        // F3 toggles debug overlay
        if (event is InputEvent.KeyPress && event.keyCode == KEY_F3) {
            isVisible = !isVisible
            return true
        }
        return false
    }

    companion object {
        private const val KEY_F3 = 292 // GLFW_KEY_F3
    }
}
