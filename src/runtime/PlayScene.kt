package runtime

import core.chart.Chart
import core.chart.calculateNoteRenderInfo
import core.judge.JudgeEngine
import core.judge.ScoreMode
import core.resource.ResourceManager
import core.timing.SystemClock
import core.timing.TimeManager
import render.lwjgl.LWJGLGameRenderer
import render.lwjgl.LWJGLRenderer
import render.api.TextAlignment
import ui.*
import core.resource.animation.HitEffectManagerV2
import core.resource.animation.HitEffectInstance
import kotlin.math.abs

/**
 * Play scene with autoplay simulation
 *
 * Features:
 * - Autoplay simulation
 * - Note rendering
 * - Judge line rendering
 * - Hit effect rendering
 * - Score/combo display
 * - Detailed info display (if enabled in settings)
 * - Back to menu
 */
class PlayScene(
    private val chart: Chart,
    private val resourceManager: ResourceManager,
    private val settings: GameSettings? = null,
    private val onBack: () -> Unit
) : Scene {

    private lateinit var judgeEngine: JudgeEngine
    private lateinit var timeManager: TimeManager
    private lateinit var audioClock: SystemClock
    private lateinit var hitEffectManager: HitEffectManagerV2
    private lateinit var overlayManager: OverlayManager

    private var isPlaying = false
    private var isPaused = false
    private var startTimeMs = 0.0
    private var currentTimeMs = 0.0

    // Cached screen dimensions
    private var currentScreenWidth = 1920
    private var currentScreenHeight = 1080

    // Autoplay state
    private val judgedNotes = mutableSetOf<String>()

    override fun onEnter() {
        // Initialize systems
        audioClock = SystemClock()
        timeManager = TimeManager(audioClock, chart.getBPMProviderForLine(0))

        judgeEngine = JudgeEngine(
            chart = chart,
            scoreMode = ScoreMode.V2
        )

        val hitFxConfig = resourceManager.getHitEffectConfig()
        if (hitFxConfig != null) {
            hitEffectManager = HitEffectManagerV2(
                width = 1920,
                height = 1080,
                config = hitFxConfig
            )
        }

        // Initialize overlay manager
        overlayManager = OverlayManager()

        // Add gameplay overlay (score, combo, judgment text, detailed info if enabled)
        val gameplayOverlay = GameplayOverlay(judgeEngine, settings)
        overlayManager.addOverlay("gameplay", gameplayOverlay, OverlayLayer.GAMEPLAY)

        // Add pause overlay
        val pauseOverlay = PauseOverlay(
            onResume = { resumeGame() },
            onRestart = { restartGame() },
            onQuit = { onBack() }
        )
        overlayManager.addOverlay("pause", pauseOverlay, OverlayLayer.PAUSE)

        // Add debug overlay (F3 to toggle)
        val debugOverlay = DebugOverlay(
            timeManager = timeManager,
            renderStats = null // Will be set when renderer is available
        )
        overlayManager.addOverlay("debug", debugOverlay, OverlayLayer.DEBUG)

        // Start playing
        startTimeMs = System.currentTimeMillis().toDouble()
        audioClock.start()
        isPlaying = true
        isPaused = false

        println("Play scene started: ${chart.meta.name}")
    }

    override fun onExit() {
        audioClock.pause()
        overlayManager.dispose()
    }

    override fun update(deltaMs: Double) {
        // Always update overlays
        overlayManager.update(deltaMs)

        if (!isPlaying || isPaused) return

        currentTimeMs = System.currentTimeMillis().toDouble() - startTimeMs

        // Update judge engine
        judgeEngine.update(currentTimeMs)

        // Autoplay: judge all visible notes
        performAutoplay()

        // Check if finished (all notes judged)
        val allNotes = chart.getAllNotes()
        if (judgedNotes.size >= allNotes.size) {
            // Song finished
            // Could show results here
        }
    }

    private fun performAutoplay() {
        val currentBeat = timeManager.currentBeat

        chart.getAllNotes().forEach { (lineIndex, note) ->
            val noteKey = "${note.id}"

            // Skip if already judged
            if (noteKey in judgedNotes) return@forEach

            // Skip fake notes
            if (note.isFakeNote) {
                judgedNotes.add(noteKey)
                return@forEach
            }

            // Calculate note timing
            val bpmProvider = chart.getBPMProviderForLine(lineIndex)
            val noteTimeMs = bpmProvider.beat2sec(note.startTime.value) * 1000.0
            val deltaMs = currentTimeMs - noteTimeMs

            // Auto-hit when note reaches perfect timing
            if (abs(deltaMs) <= 10.0) { // Perfect window ±10ms
                // Get note position for hit effect
                val lineState = chart.evaluateJudgeLineState(lineIndex, currentBeat)
                val renderInfo = calculateNoteRenderInfo(
                    note,
                    currentBeat,
                    lineState.toJudgeLineState(),
                    bpmProvider
                )

                if (renderInfo != null) {
                    // Judge the note
                    if (note.isHold) {
                        // For hold notes, press and immediately release
                        judgeEngine.pressHold(
                            renderInfo.position.x,
                            renderInfo.position.y,
                            currentTimeMs,
                            currentBeat
                        )

                        // Release at end time
                        val endTimeMs = bpmProvider.beat2sec(note.endTime.value) * 1000.0
                        if (currentTimeMs >= endTimeMs) {
                            judgeEngine.releaseHold(note.id, currentTimeMs)
                        }
                    } else {
                        // Regular note
                        judgeEngine.checkHit(
                            renderInfo.position.x,
                            renderInfo.position.y,
                            currentTimeMs,
                            currentBeat
                        )
                    }

                    // Spawn hit effect
                    if (::hitEffectManager.isInitialized) {
                        hitEffectManager.addEffect(
                            x = renderInfo.position.x,
                            y = renderInfo.position.y,
                            kind = "Perfect",
                            angleDeg = lineState.rotation,
                            startMs = currentTimeMs
                        )

                        hitEffectManager.addBurst(
                            x = renderInfo.position.x,
                            y = renderInfo.position.y,
                            kind = "Perfect",
                            count = 8,
                            startMs = currentTimeMs
                        )
                    }

                    // Play sound
                    resourceManager.playSoundForNoteType(note.type, volume = 1.0)

                    judgedNotes.add(noteKey)
                }
            }
        }
    }

    override fun render(renderer: LWJGLRenderer, gameRenderer: LWJGLGameRenderer) {
        val (screenWidth, screenHeight) = renderer.getWindowSize()
        // Update cached dimensions
        currentScreenWidth = screenWidth
        currentScreenHeight = screenHeight
        val currentBeat = timeManager.currentBeat

        gameRenderer.begin()

        // Background
        gameRenderer.renderRect(
            x = 0f,
            y = 0f,
            width = screenWidth.toFloat(),
            height = screenHeight.toFloat(),
            color = 0xFF000000.toInt()
        )

        // Render judge lines
        chart.judgeLines.forEachIndexed { index, judgeLine ->
            val lineState = chart.evaluateJudgeLineState(index, currentBeat)

            // Render judge line (white line texture needed)
            // For now, render as a simple rectangle
            val centerX = (lineState.centerX * screenWidth).toFloat()
            val centerY = (lineState.centerY * screenHeight).toFloat()

            gameRenderer.renderRect(
                x = centerX - screenWidth / 2,
                y = centerY - 2f,
                width = screenWidth.toFloat(),
                height = 4f,
                color = 0xFFFFFFFF.toInt()
            )

            // Render notes on this line
            judgeLine.notes.forEach { note ->
                if (note.id.toString() !in judgedNotes) {
                    renderNote(gameRenderer, note, index, currentBeat, lineState, screenWidth, screenHeight)
                }
            }
        }

        // Render hit effects
        if (::hitEffectManager.isInitialized) {
            val hitFxAtlas = resourceManager.getHitEffectAtlas()
            val hitFxConfig = resourceManager.getHitEffectConfig()

            if (hitFxAtlas != null && hitFxConfig != null) {
                hitEffectManager.getActiveEffects(currentTimeMs).forEach { effect ->
                    gameRenderer.renderHitEffect(effect, hitFxAtlas, hitFxConfig)
                }

                hitEffectManager.getActiveParticles(currentTimeMs).forEach { particle ->
                    // Use a simple white texture for particles
                    val whiteTexture = renderer.getContext().getTexture("white_pixel")
                    if (whiteTexture != null) {
                        gameRenderer.renderParticle(particle, whiteTexture)
                    }
                }
            }
        }

        gameRenderer.end()

        // Render overlays (after gameRenderer.end())
        overlayManager.render(gameRenderer, screenWidth, screenHeight)
    }

    private fun renderNote(
        gameRenderer: LWJGLGameRenderer,
        note: core.chart.Note,
        lineIndex: Int,
        currentBeat: Double,
        lineState: core.chart.JudgeLine.State,
        screenWidth: Int,
        screenHeight: Int
    ) {
        val bpmProvider = chart.getBPMProviderForLine(lineIndex)
        val renderInfo = calculateNoteRenderInfo(
            note,
            currentBeat,
            lineState.toJudgeLineState(),
            bpmProvider
        ) ?: return

        // Determine if note is highlighted (multi-press)
        val isHighlighted = false // TODO: Implement multi-press detection from settings

        // Handle Hold notes differently
        if (note.isHold) {
            renderHoldNote(gameRenderer, note, lineIndex, currentBeat, lineState, screenWidth, screenHeight, isHighlighted)
        } else {
            // Regular note (TAP, DRAG, FLICK)
            val texture = resourceManager.getTextureForNoteType(note.type, isHighlighted)
                ?: return

            // Get ResourcePack noteScale parameter
            val meta = resourceManager.getMeta()
            val noteScale = meta?.noteScale ?: Pair(1.0, 1.0)

            // Use GameRenderer's renderNote method with ResourcePack scale applied
            gameRenderer.renderNoteWithScale(
                note = note,
                renderInfo = renderInfo,
                texture = texture,
                isHighlighted = isHighlighted,
                scaleX = noteScale.first,
                scaleY = noteScale.second
            )
        }
    }

    private fun renderHoldNote(
        gameRenderer: LWJGLGameRenderer,
        note: core.chart.Note,
        lineIndex: Int,
        currentBeat: Double,
        lineState: core.chart.JudgeLine.State,
        screenWidth: Int,
        screenHeight: Int,
        isHighlighted: Boolean
    ) {
        val bpmProvider = chart.getBPMProviderForLine(lineIndex)

        // Calculate render info for head
        val headInfo = calculateNoteRenderInfo(
            note,
            currentBeat,
            lineState.toJudgeLineState(),
            bpmProvider
        ) ?: return

        // Calculate render info for tail (using endTime)
        val tailNote = note.copy(startTime = note.endTime)
        val tailInfo = calculateNoteRenderInfo(
            tailNote,
            currentBeat,
            lineState.toJudgeLineState(),
            bpmProvider
        ) ?: return

        // Get textures
        val headTexture = resourceManager.getHoldHeadTexture(isHighlighted) ?: return
        val bodyTexture = resourceManager.getHoldBodyTexture(isHighlighted) ?: return
        val tailTexture = resourceManager.getHoldTailTexture(isHighlighted) ?: return

        // Get ResourcePack metadata for hold configuration
        val meta = resourceManager.getMeta()

        // Apply ResourcePack hold parameters
        val holdAtlas = if (isHighlighted) meta?.holdAtlasMH else meta?.holdAtlas
        val tailHeightPx = holdAtlas?.first ?: 50
        val headHeightPx = holdAtlas?.second ?: 50

        // Calculate height ratios (relative to default 50px square note)
        val tailHeightRatio = tailHeightPx / 50.0
        val headHeightRatio = headHeightPx / 50.0

        // Get other hold parameters
        val bodyRepeats = if (meta?.holdRepeat == true) 2 else 1
        val keepHead = meta?.holdKeepHead ?: false
        val noteScale = meta?.noteScale ?: Pair(1.0, 1.0)

        // Determine if head should be shown
        // Head is shown if: holdKeepHead is true OR the note hasn't been judged yet
        val noteKey = "${note.id}"
        val isJudged = noteKey in judgedNotes
        val showHead = keepHead || !isJudged

        // Use GameRenderer's renderHoldNoteWithConfig method with ResourcePack parameters
        gameRenderer.renderHoldNoteWithConfig(
            note = note,
            headInfo = headInfo,
            tailInfo = tailInfo,
            headTexture = headTexture,
            bodyTexture = bodyTexture,
            tailTexture = tailTexture,
            isHighlighted = isHighlighted,
            tailHeightRatio = tailHeightRatio,
            headHeightRatio = headHeightRatio,
            bodyRepeats = bodyRepeats,
            showHead = showHead,
            noteScale = noteScale
        )
    }

    private fun resumeGame() {
        isPaused = false
        audioClock.resume()
    }

    private fun restartGame() {
        // Reset state
        judgedNotes.clear()
        startTimeMs = System.currentTimeMillis().toDouble()
        audioClock.start()
        isPlaying = true
        isPaused = false
        judgeEngine.reset()
    }

    override fun onInput(event: InputEvent): Boolean {
        // Route input to overlays first
        if (overlayManager.handleInput(event)) {
            return true
        }

        // Handle game input (if not blocked by overlays)
        when (event) {
            is InputEvent.KeyPress -> {
                when (event.keyCode) {
                    // ESC to show pause menu or go back
                    256 -> {
                        togglePause()
                        return true
                    }
                    // Space to toggle pause
                    32 -> {
                        togglePause()
                        return true
                    }
                }
            }
            else -> {}
        }

        return false
    }

    private fun togglePause() {
        isPaused = !isPaused
        if (isPaused) {
            audioClock.pause()
            overlayManager.showOverlay("pause")
        } else {
            audioClock.resume()
            overlayManager.hideOverlay("pause")
        }
    }
}
