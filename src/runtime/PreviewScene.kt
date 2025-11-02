package runtime

import core.chart.NoteType
import core.resource.ResourceManager
import core.resource.animation.HitEffectManagerV2
import core.resource.animation.RGBA
import render.lwjgl.LWJGLGameRenderer
import render.lwjgl.LWJGLRenderer
import render.api.TextAlignment
import ui.InputEvent
import ui.tr
import ui.TranslationKeys

/**
 * Resource Pack Preview Scene
 *
 * Displays preview of:
 * - All note types (tap, drag, flick, hold)
 * - Hit effects animation
 * - Judge line
 * - Particle effects
 */
class PreviewScene(
    private val resourceManager: ResourceManager,
    private val onBack: () -> Unit
) : Scene {

    private var currentTab = 0 // 0 = Notes, 1 = Hit Effects, 2 = Judge Line

    // Cached screen dimensions for input handling
    private var cachedScreenWidth = 1920
    private var cachedScreenHeight = 1080

    private fun getTabs() = listOf(
        tr(TranslationKeys.PREVIEW_NOTES, "Notes"),
        tr(TranslationKeys.PREVIEW_HITFX, "Hit Effects"),
        tr(TranslationKeys.PREVIEW_LINE, "Judge Line")
    )

    // Hit effect animation state
    private var hitEffectTime = 0.0
    private lateinit var hitEffectManager: HitEffectManagerV2
    private var lastHitEffectSpawn = 0.0

    override fun onEnter() {
        // Initialize hit effect manager
        val hitFxConfig = resourceManager.getHitEffectConfig()
        if (hitFxConfig != null) {
            hitEffectManager = HitEffectManagerV2(
                width = 1920,
                height = 1080,
                config = hitFxConfig
            )
        }

        currentTab = 0
        hitEffectTime = 0.0
    }

    override fun onExit() {
    }

    override fun update(deltaMs: Double) {
        hitEffectTime += deltaMs

        // Spawn hit effects periodically
        if (currentTab == 1 && ::hitEffectManager.isInitialized) {
            if (hitEffectTime - lastHitEffectSpawn > 1000.0) {
                // Spawn hit effect in center
                hitEffectManager.addEffect(
                    x = 0.5,
                    y = 0.5,
                    kind = "Perfect",
                    angleDeg = 0.0,
                    startMs = hitEffectTime
                )

                hitEffectManager.addBurst(
                    x = 0.5,
                    y = 0.5,
                    kind = "Perfect",
                    count = 12,
                    startMs = hitEffectTime
                )

                lastHitEffectSpawn = hitEffectTime
            }
        }
    }

    override fun render(renderer: LWJGLRenderer, gameRenderer: LWJGLGameRenderer) {
        cachedRenderer = renderer
        val (screenWidth, screenHeight) = renderer.getWindowSize()

        // Cache screen dimensions for input handling
        cachedScreenWidth = screenWidth
        cachedScreenHeight = screenHeight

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
            text = tr(TranslationKeys.PREVIEW_TITLE, "Resource Pack Preview"),
            x = screenWidth / 2f,
            y = screenHeight - 80f,
            size = 48f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )

        // Tabs
        renderTabs(gameRenderer, screenWidth, screenHeight)

        // Content based on current tab
        when (currentTab) {
            0 -> renderNotesPreview(gameRenderer, screenWidth, screenHeight)
            1 -> renderHitEffectsPreview(gameRenderer, screenWidth, screenHeight)
            2 -> renderJudgeLinePreview(gameRenderer, screenWidth, screenHeight)
        }

        // Back button
        renderButton(
            gameRenderer,
            text = tr(TranslationKeys.BACK, "BACK"),
            x = 50f,
            y = 50f,
            width = 150f,
            height = 60f,
            color = 0xFFFF5722.toInt()
        )

        gameRenderer.end()
    }

    private fun renderTabs(gameRenderer: LWJGLGameRenderer, screenWidth: Int, screenHeight: Int) {
        val tabWidth = 200f
        val tabHeight = 50f
        val tabY = screenHeight - 200f
        val tabs = getTabs()
        val startX = (screenWidth / 2 - (tabs.size * tabWidth) / 2).toFloat()

        tabs.forEachIndexed { index, tabName ->
            val tabX = startX + index * tabWidth
            val isSelected = index == currentTab

            val bgColor = if (isSelected) 0xFF3F51B5.toInt() else 0xFF2d2d2d.toInt()
            val textColor = if (isSelected) 0xFFFFFFFF.toInt() else 0xFFAAAAAA.toInt()

            gameRenderer.renderRect(tabX, tabY, tabWidth, tabHeight, bgColor)
            gameRenderer.renderRectOutline(tabX, tabY, tabWidth, tabHeight, 2f, 0xFF555555.toInt())

            gameRenderer.renderText(
                text = tabName,
                x = tabX + tabWidth / 2,
                y = tabY + tabHeight / 2,
                size = 20f,
                color = textColor,
                alignment = TextAlignment.CENTER
            )
        }
    }

    private fun renderNotesPreview(gameRenderer: LWJGLGameRenderer, screenWidth: Int, screenHeight: Int) {
        val centerY = (screenHeight / 2).toFloat()
        val noteSize = 100f
        val spacing = 180f

        // Preview all note types
        val noteTypes = listOf(
            NoteType.TAP to "TAP",
            NoteType.DRAG to "DRAG",
            NoteType.FLICK to "FLICK",
            NoteType.HOLD to "HOLD"
        )

        val startX = (screenWidth / 2 - (noteTypes.size * spacing) / 2).toFloat()

        noteTypes.forEachIndexed { index, (noteType, label) ->
            val x = startX + index * spacing

            // Normal version
            if (noteType == NoteType.HOLD) {
                // For HOLD, show all three parts: head, body, tail
                // Respect holdAtlas configuration for proper sizing
                val head = resourceManager.getHoldHeadTexture(false)
                val body = resourceManager.getHoldBodyTexture(false)
                val tail = resourceManager.getHoldTailTexture(false)
                val meta = resourceManager.getMeta()

                val partWidth = noteSize * 0.6f
                var partY = centerY + 50f

                // Use configured heights from holdAtlas (tailH, headH)
                val tailH = meta?.holdAtlas?.first ?: 50
                val headH = meta?.holdAtlas?.second ?: 50

                // Tail (top)
                if (tail != null) {
                    val tailHeight = partWidth * (tailH / 50f) // Scale relative to default 50
                    gameRenderer.renderTexture(
                        texture = tail,
                        x = x - partWidth / 2,
                        y = partY - tailHeight,
                        width = partWidth,
                        height = tailHeight,
                        color = 0xFFFFFFFF.toInt()
                    )
                    partY -= tailHeight
                }

                // Body (middle) - can be repeated if holdRepeat is true
                if (body != null) {
                    val bodyHeight = partWidth // Square by default
                    val bodyRepeats = if (meta?.holdRepeat == true) 2 else 1

                    repeat(bodyRepeats) {
                        gameRenderer.renderTexture(
                            texture = body,
                            x = x - partWidth / 2,
                            y = partY - bodyHeight,
                            width = partWidth,
                            height = bodyHeight,
                            color = 0xFFFFFFFF.toInt()
                        )
                        partY -= bodyHeight
                    }
                }

                // Head (bottom) - may be hidden if !holdKeepHead
                if (head != null && meta?.holdKeepHead != false) {
                    val headHeight = partWidth * (headH / 50f)
                    gameRenderer.renderTexture(
                        texture = head,
                        x = x - partWidth / 2,
                        y = partY - headHeight,
                        width = partWidth,
                        height = headHeight,
                        color = 0xFFFFFFFF.toInt()
                    )
                }
            } else {
                val texture = when (noteType) {
                    NoteType.TAP -> resourceManager.getTapTexture(false)
                    NoteType.DRAG -> resourceManager.getDragTexture(false)
                    NoteType.FLICK -> resourceManager.getFlickTexture(false)
                    else -> null
                }

                if (texture != null) {
                    gameRenderer.renderTexture(
                        texture = texture,
                        x = x - noteSize / 2,
                        y = centerY + 50f - noteSize / 2,
                        width = noteSize,
                        height = noteSize,
                        color = 0xFFFFFFFF.toInt()
                    )
                }
            }

            // Label
            gameRenderer.renderText(
                text = label,
                x = x,
                y = centerY + 110f,
                size = 20f,
                color = 0xFFFFFFFF.toInt(),
                alignment = TextAlignment.CENTER
            )

            // Highlighted version
            if (noteType == NoteType.HOLD) {
                // For HOLD HL, show all three parts with holdAtlasMH config
                val headHL = resourceManager.getHoldHeadTexture(true)
                val bodyHL = resourceManager.getHoldBodyTexture(true)
                val tailHL = resourceManager.getHoldTailTexture(true)
                val meta = resourceManager.getMeta()

                val partWidth = noteSize * 0.6f
                var partY = centerY - 80f

                // Use configured heights from holdAtlasMH for highlighted version
                val tailH = meta?.holdAtlasMH?.first ?: 50
                val headH = meta?.holdAtlasMH?.second ?: 110

                // Tail (top)
                if (tailHL != null) {
                    val tailHeight = partWidth * (tailH / 50f)
                    gameRenderer.renderTexture(
                        texture = tailHL,
                        x = x - partWidth / 2,
                        y = partY - tailHeight,
                        width = partWidth,
                        height = tailHeight,
                        color = 0xFFFFFFFF.toInt()
                    )
                    partY -= tailHeight
                }

                // Body (middle) - can be repeated if holdRepeat is true
                if (bodyHL != null) {
                    val bodyHeight = partWidth
                    val bodyRepeats = if (meta?.holdRepeat == true) 2 else 1

                    repeat(bodyRepeats) {
                        gameRenderer.renderTexture(
                            texture = bodyHL,
                            x = x - partWidth / 2,
                            y = partY - bodyHeight,
                            width = partWidth,
                            height = bodyHeight,
                            color = 0xFFFFFFFF.toInt()
                        )
                        partY -= bodyHeight
                    }
                }

                // Head (bottom) - may be hidden if !holdKeepHead
                if (headHL != null && meta?.holdKeepHead != false) {
                    val headHeight = partWidth * (headH / 50f)
                    gameRenderer.renderTexture(
                        texture = headHL,
                        x = x - partWidth / 2,
                        y = partY - headHeight,
                        width = partWidth,
                        height = headHeight,
                        color = 0xFFFFFFFF.toInt()
                    )
                }

                // Calculate label position based on actual total height
                val labelY = partY - 20f

                // HL label
                gameRenderer.renderText(
                    text = "$label (HL)",
                    x = x,
                    y = labelY,
                    size = 16f,
                    color = 0xFFFFD700.toInt(),
                    alignment = TextAlignment.CENTER
                )
            } else {
                val textureHL = when (noteType) {
                    NoteType.TAP -> resourceManager.getTapTexture(true)
                    NoteType.DRAG -> resourceManager.getDragTexture(true)
                    NoteType.FLICK -> resourceManager.getFlickTexture(true)
                    else -> null
                }

                if (textureHL != null) {
                    gameRenderer.renderTexture(
                        texture = textureHL,
                        x = x - noteSize / 2,
                        y = centerY - 100f - noteSize / 2,
                        width = noteSize,
                        height = noteSize,
                        color = 0xFFFFFFFF.toInt()
                    )

                    // HL label
                    gameRenderer.renderText(
                        text = "$label (HL)",
                        x = x,
                        y = centerY - 50f,
                        size = 16f,
                        color = 0xFFFFD700.toInt(),
                        alignment = TextAlignment.CENTER
                    )
                }
            }
        }

        // Info text
        val infoKey = "ui.noteTexturesInfo"
        gameRenderer.renderText(
            text = tr(infoKey, "Note Textures - Normal (bottom) and Highlighted (top)"),
            x = screenWidth / 2f,
            y = 200f,
            size = 24f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.CENTER
        )

        // Hold configuration info
        val meta = resourceManager.getMeta()
        if (meta != null) {
            val holdInfo = buildString {
                append("Hold Config: ")
                append("Compact=${meta.holdCompact}  ")
                append("KeepHead=${meta.holdKeepHead}  ")
                append("Repeat=${meta.holdRepeat}  ")
                append("Atlas=(${meta.holdAtlas.first},${meta.holdAtlas.second})  ")
                append("HL=(${meta.holdAtlasMH.first},${meta.holdAtlasMH.second})")
            }
            gameRenderer.renderText(
                text = holdInfo,
                x = screenWidth / 2f,
                y = 160f,
                size = 16f,
                color = 0xFF888888.toInt(),
                alignment = TextAlignment.CENTER
            )
        }
    }

    private var cachedRenderer: LWJGLRenderer? = null

    private fun renderHitEffectsPreview(gameRenderer: LWJGLGameRenderer, screenWidth: Int, screenHeight: Int) {
        if (!::hitEffectManager.isInitialized) {
            gameRenderer.renderText(
                text = tr("ui.noHitEffectConfig", "No hit effect configuration available"),
                x = screenWidth / 2f,
                y = screenHeight / 2f,
                size = 24f,
                color = 0xFFFF4444.toInt(),
                alignment = TextAlignment.CENTER
            )
            return
        }

        val hitFxAtlas = resourceManager.getHitEffectAtlas()
        val hitFxConfig = resourceManager.getHitEffectConfig()

        if (hitFxAtlas != null && hitFxConfig != null) {
            // Render active hit effects
            hitEffectManager.getActiveEffects(hitEffectTime).forEach { effect ->
                gameRenderer.renderHitEffect(effect, hitFxAtlas, hitFxConfig)
            }

            // Render active particles
            val whiteTexture = cachedRenderer?.getContext()?.getTexture("white_pixel")
            if (whiteTexture != null) {
                hitEffectManager.getActiveParticles(hitEffectTime).forEach { particle ->
                    gameRenderer.renderParticle(particle, whiteTexture)
                }
            }

            // Info
            gameRenderer.renderText(
                text = tr("ui.hitEffectsSpawn", "Hit effects spawn every second in center"),
                x = screenWidth / 2f,
                y = 150f,
                size = 24f,
                color = 0xFFAAAAAA.toInt(),
                alignment = TextAlignment.CENTER
            )

            // Config info
            gameRenderer.renderText(
                text = tr("ui.hitEffectConfig", "Grid: ${hitFxConfig.gridX}x${hitFxConfig.gridY}  Duration: ${hitFxConfig.durationMs}ms  Frames: ${hitFxConfig.totalFrames}"),
                x = screenWidth / 2f,
                y = 110f,
                size = 18f,
                color = 0xFF888888.toInt(),
                alignment = TextAlignment.CENTER
            )
        } else {
            gameRenderer.renderText(
                text = tr("ui.noHitEffectAtlas", "No hit effect atlas loaded"),
                x = screenWidth / 2f,
                y = screenHeight / 2f,
                size = 24f,
                color = 0xFFFF4444.toInt(),
                alignment = TextAlignment.CENTER
            )
        }
    }

    private fun renderJudgeLinePreview(gameRenderer: LWJGLGameRenderer, screenWidth: Int, screenHeight: Int) {
        val centerY = (screenHeight / 2).toFloat()

        // Draw sample judge line
        gameRenderer.renderRect(
            x = 0f,
            y = centerY - 2f,
            width = screenWidth.toFloat(),
            height = 4f,
            color = 0xFFFFFFFF.toInt()
        )

        // Rotating judge line
        val rotation = ((hitEffectTime / 20.0) % 360.0).toFloat()
        val lineWidth = 600f
        val lineHeight = 4f

        gameRenderer.renderRect(
            x = screenWidth / 2f - lineWidth / 2,
            y = centerY - 200f - lineHeight / 2,
            width = lineWidth,
            height = lineHeight,
            color = 0xFF00BFFF.toInt()
        )

        // Info
        gameRenderer.renderText(
            text = tr("ui.judgeLinesTitle", "Judge Lines"),
            x = screenWidth / 2f,
            y = 150f,
            size = 24f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.CENTER
        )

        gameRenderer.renderText(
            text = tr("ui.judgeLinesInfo", "Static (center) and Rotating (top)"),
            x = screenWidth / 2f,
            y = 110f,
            size = 18f,
            color = 0xFF888888.toInt(),
            alignment = TextAlignment.CENTER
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
        gameRenderer.renderRect(x, y, width, height, color)
        gameRenderer.renderRectOutline(x, y, width, height, 2f, 0xFFFFFFFF.toInt())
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
                    // Left/Right to switch tabs
                    263 -> { // Left
                        currentTab = (currentTab - 1 + getTabs().size) % getTabs().size
                        return true
                    }
                    262 -> { // Right
                        currentTab = (currentTab + 1) % getTabs().size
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

                // Tab clicks
                val tabsList = getTabs()
                val tabWidth = 200f
                val tabHeight = 50f
                val tabY = cachedScreenHeight - 200f
                val startX = (cachedScreenWidth / 2 - (tabsList.size * tabWidth) / 2).toFloat()

                tabsList.forEachIndexed { index, _ ->
                    val tabX = startX + index * tabWidth
                    if (isPointInRect(event.x.toFloat(), event.y.toFloat(), tabX, tabY, tabWidth, tabHeight)) {
                        currentTab = index
                        return true
                    }
                }
            }
            else -> {}
        }

        return false
    }

    private fun isPointInRect(x: Float, y: Float, rectX: Float, rectY: Float, width: Float, height: Float): Boolean {
        return x >= rectX && x <= rectX + width && y >= rectY && y <= rectY + height
    }
}
