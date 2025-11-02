package render.lwjgl

import core.chart.JudgeLine
import core.chart.Note
import core.chart.NoteRenderInfo
import core.resource.animation.HitEffectConfig
import core.resource.animation.HitEffectInstance
import render.api.GameRenderer
import render.api.Particle
import render.api.Texture
import render.api.TextAlignment
import kotlin.math.abs

/**
 * LWJGL implementation of GameRenderer
 *
 * Provides high-level rendering for game objects:
 * - Notes (tap, drag, flick, hold)
 * - Judge lines
 * - Hit effects
 * - Particles
 * - UI elements (text, rectangles)
 */
class LWJGLGameRenderer(
    private val renderer: LWJGLRenderer
) : GameRenderer {

    private val context = renderer.getGLContext()
    private val spriteBatch = SpriteBatch(context, maxSprites = 10000)

    // Text rendering
    private val fontAtlas: FontAtlas? by lazy {
        try {
            // Try to load default font from embedded resources
            val fontStream = this::class.java.classLoader.getResourceAsStream("fonts/default.ttf")
            if (fontStream != null) {
                FontAtlas.fromBytes(fontStream.readBytes(), 32f)
            } else {
                println("Warning: Default font not found, text rendering disabled")
                null
            }
        } catch (e: Exception) {
            println("Warning: Failed to load font: ${e.message}")
            null
        }
    }
    private val textRenderer: TextRenderer? by lazy {
        fontAtlas?.let { TextRenderer(context, it) }
    }

    private var isRendering = false

    /**
     * Begin rendering (call before any render operations)
     */
    fun begin() {
        if (isRendering) throw IllegalStateException("Already rendering")
        isRendering = true
        spriteBatch.begin(renderer.stats)
    }

    /**
     * End rendering (call after all render operations)
     */
    fun end() {
        if (!isRendering) throw IllegalStateException("Not rendering")
        spriteBatch.end()
        isRendering = false
    }

    override fun renderNote(
        note: Note,
        renderInfo: NoteRenderInfo,
        texture: Texture,
        isHighlighted: Boolean
    ) {
        renderNoteWithScale(note, renderInfo, texture, isHighlighted, 1.0, 1.0)
    }

    /**
     * Render a note with custom scale factors
     * Used to apply ResourcePack noteScale parameter
     */
    fun renderNoteWithScale(
        note: Note,
        renderInfo: NoteRenderInfo,
        texture: Texture,
        isHighlighted: Boolean,
        scaleX: Double,
        scaleY: Double
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        // Convert position from normalized (0-1) to screen coordinates
        val (screenWidth, screenHeight) = context.getViewportSize()
        val x = (renderInfo.position.x * screenWidth).toFloat()
        val y = (renderInfo.position.y * screenHeight).toFloat()

        // Note size with ResourcePack scale applied
        val baseSize = (renderInfo.size * 100).toFloat()
        val width = (baseSize * scaleX).toFloat()
        val height = (baseSize * scaleY).toFloat()

        // Color from render info (RGB) with alpha
        val color = argbFromRGBA(
            renderInfo.color.r,
            renderInfo.color.g,
            renderInfo.color.b,
            renderInfo.alpha
        )

        // Render sprite
        spriteBatch.drawSimple(
            texture = texture,
            x = x - width / 2,
            y = y - height / 2,
            width = width,
            height = height,
            color = color
        )
    }

    override fun renderHoldNote(
        note: Note,
        headInfo: NoteRenderInfo,
        tailInfo: NoteRenderInfo,
        headTexture: Texture,
        bodyTexture: Texture,
        tailTexture: Texture,
        isHighlighted: Boolean
    ) {
        // Use default configuration (no ResourcePack customization)
        renderHoldNoteWithConfig(
            note = note,
            headInfo = headInfo,
            tailInfo = tailInfo,
            headTexture = headTexture,
            bodyTexture = bodyTexture,
            tailTexture = tailTexture,
            isHighlighted = isHighlighted,
            tailHeightRatio = 1.0,
            headHeightRatio = 1.0,
            bodyRepeats = 1,
            showHead = true,
            noteScale = Pair(1.0, 1.0)
        )
    }

    /**
     * Render a hold note with ResourcePack configuration
     *
     * @param tailHeightRatio Height ratio for tail (from holdAtlas)
     * @param headHeightRatio Height ratio for head (from holdAtlas)
     * @param bodyRepeats Number of times to repeat body texture (from holdRepeat)
     * @param showHead Whether to show head (from holdKeepHead)
     * @param noteScale Note scale from ResourcePack
     */
    fun renderHoldNoteWithConfig(
        note: Note,
        headInfo: NoteRenderInfo,
        tailInfo: NoteRenderInfo,
        headTexture: Texture,
        bodyTexture: Texture,
        tailTexture: Texture,
        isHighlighted: Boolean,
        tailHeightRatio: Double,
        headHeightRatio: Double,
        bodyRepeats: Int,
        showHead: Boolean,
        noteScale: Pair<Double, Double>
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        val (screenWidth, screenHeight) = context.getViewportSize()

        // Apply ResourcePack noteScale
        val scaleX = noteScale.first
        val scaleY = noteScale.second

        // Base size from note
        val baseSize = (tailInfo.size * 100).toFloat()

        // Calculate positions
        val tailX = (tailInfo.position.x * screenWidth).toFloat()
        val tailY = (tailInfo.position.y * screenHeight).toFloat()
        val headX = (headInfo.position.x * screenWidth).toFloat()
        val headY = (headInfo.position.y * screenHeight).toFloat()

        // Calculate total distance between head and tail
        val totalDistance = kotlin.math.sqrt(
            (headX - tailX) * (headX - tailX) + (headY - tailY) * (headY - tailY)
        )

        // Calculate rotation angle
        val bodyRotation = Math.toDegrees(kotlin.math.atan2(
            (headY - tailY).toDouble(),
            (headX - tailX).toDouble()
        )).toFloat() + 90f

        // Colors
        val tailColor = argbFromRGBA(tailInfo.color.r, tailInfo.color.g, tailInfo.color.b, tailInfo.alpha)
        val bodyColor = argbFromRGBA(headInfo.color.r, headInfo.color.g, headInfo.color.b, headInfo.alpha)
        val headColor = argbFromRGBA(headInfo.color.r, headInfo.color.g, headInfo.color.b, headInfo.alpha)

        // Calculate part dimensions with ResourcePack scaling
        val tailWidth = (baseSize * scaleX).toFloat()
        val tailHeight = (baseSize * scaleY * tailHeightRatio).toFloat()

        val headWidth = (baseSize * scaleX).toFloat()
        val headHeight = (baseSize * scaleY * headHeightRatio).toFloat()

        val bodyWidth = (baseSize * scaleX * 0.5).toFloat()

        // Render tail at tail position
        spriteBatch.draw(
            texture = tailTexture,
            x = tailX,
            y = tailY,
            width = tailWidth,
            height = tailHeight,
            color = tailColor,
            rotation = bodyRotation,
            originX = tailWidth / 2,
            originY = tailHeight / 2
        )

        // Calculate body dimensions
        // Account for tail and head heights when calculating body length
        val partsTotalHeight = tailHeight + (if (showHead) headHeight else 0f)
        val bodyLength = (totalDistance - partsTotalHeight).coerceAtLeast(0f)

        // Render body (can be repeated based on holdRepeat)
        if (bodyLength > 0f && bodyRepeats > 0) {
            val bodySegmentHeight = bodyLength / bodyRepeats

            for (i in 0 until bodyRepeats) {
                // Calculate position for this body segment
                // Start from tail, offset by tail height and current segment
                val segmentProgress = (tailHeight + bodySegmentHeight * i + bodySegmentHeight / 2) / totalDistance
                val bodyX = tailX + (headX - tailX) * segmentProgress
                val bodyY = tailY + (headY - tailY) * segmentProgress

                spriteBatch.draw(
                    texture = bodyTexture,
                    x = bodyX,
                    y = bodyY,
                    width = bodyWidth,
                    height = bodySegmentHeight,
                    color = bodyColor,
                    rotation = bodyRotation,
                    originX = bodyWidth / 2,
                    originY = bodySegmentHeight / 2
                )
            }
        }

        // Render head at head position (if showHead is true)
        if (showHead) {
            spriteBatch.draw(
                texture = headTexture,
                x = headX,
                y = headY,
                width = headWidth,
                height = headHeight,
                color = headColor,
                rotation = bodyRotation,
                originX = headWidth / 2,
                originY = headHeight / 2
            )
        }
    }

    override fun renderJudgeLine(
        state: JudgeLine.State,
        texture: Texture
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        val (screenWidth, screenHeight) = context.getViewportSize()
        val x = (state.centerX * screenWidth).toFloat()
        val y = (state.centerY * screenHeight).toFloat()

        // Judge line dimensions (typically a thin horizontal line)
        val width = screenWidth.toFloat()
        val height = 4f

        val color = argbFromRGBA(255, 255, 255, state.alpha)

        spriteBatch.draw(
            texture = texture,
            x = x,
            y = y,
            width = width,
            height = height,
            color = color,
            rotation = state.rotation.toFloat(),
            originX = width / 2,
            originY = height / 2
        )
    }

    override fun renderHitEffect(
        effect: HitEffectInstance,
        atlas: Texture,
        config: HitEffectConfig
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        // Calculate current frame
        val currentTimeMs = System.currentTimeMillis().toDouble() // TODO: Get from time manager
        val frameIndex = effect.getCurrentFrame(currentTimeMs, config)

        if (frameIndex < 0 || frameIndex >= config.totalFrames) return

        // Calculate UV coordinates for frame in atlas
        val gridX = config.gridX
        val col = frameIndex % gridX
        val row = frameIndex / gridX

        val u = col.toFloat() / gridX
        val v = row.toFloat() / config.gridY
        val u2 = (col + 1).toFloat() / gridX
        val v2 = (row + 1).toFloat() / config.gridY

        // Position and size
        val (screenWidth, screenHeight) = context.getViewportSize()
        val x = (effect.posX * screenWidth).toFloat()
        val y = (effect.posY * screenHeight).toFloat()
        val size = (config.scale * 150).toFloat()

        // Color
        val color = argbFromRGBA(
            effect.color.r,
            effect.color.g,
            effect.color.b,
            effect.color.a
        )

        // Rotation
        val rotation = if (config.rotate) effect.rotation.toFloat() else 0f

        spriteBatch.draw(
            texture = atlas,
            x = x,
            y = y,
            width = size,
            height = size,
            color = color,
            rotation = rotation,
            originX = size / 2,
            originY = size / 2,
            u = u,
            v = v,
            u2 = u2,
            v2 = v2
        )
    }

    override fun renderParticle(
        particle: Particle,
        texture: Texture
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        val (screenWidth, screenHeight) = context.getViewportSize()
        val x = (particle.x * screenWidth).toFloat()
        val y = (particle.y * screenHeight).toFloat()
        val size = (particle.size * 10).toFloat()

        val color = argbFromRGBA(
            particle.color.r,
            particle.color.g,
            particle.color.b,
            (particle.alpha * 255).toInt()
        )

        spriteBatch.drawSimple(
            texture = texture,
            x = x - size / 2,
            y = y - size / 2,
            width = size,
            height = size,
            color = color
        )
    }

    override fun renderText(
        text: String,
        x: Float,
        y: Float,
        size: Float,
        color: Int,
        alignment: TextAlignment
    ) {
        // Use TextRenderer if available
        textRenderer?.let {
            // End sprite batch temporarily
            if (isRendering) {
                spriteBatch.end()
            }

            // Render text (TextRenderer manages its own state)
            val scale = size / 32f // 32f is the default font size
            it.renderText(text, x, y, scale, color, alignment)

            // Resume sprite batch
            if (isRendering) {
                spriteBatch.begin(renderer.stats)
            }
        }
    }

    override fun renderRect(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        // Create a 1x1 white texture if needed
        val whiteTexture = context.getTexture("white_pixel") ?: run {
            // Create white pixel texture from raw RGBA data
            val pixel = byteArrayOf(
                0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()
            )
            val texture = GLTexture.fromRawPixels(pixel, 1, 1)
            // Cache it in context
            (context as GLContext).cacheTexture("white_pixel", texture)
            texture
        }

        spriteBatch.drawSimple(
            texture = whiteTexture,
            x = x,
            y = y,
            width = width,
            height = height,
            color = color
        )
    }

    override fun renderRectOutline(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        thickness: Float,
        color: Int
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        // Render as four rectangles (top, bottom, left, right)
        // Top
        renderRect(x, y + height - thickness, width, thickness, color)
        // Bottom
        renderRect(x, y, width, thickness, color)
        // Left
        renderRect(x, y, thickness, height, color)
        // Right
        renderRect(x + width - thickness, y, thickness, height, color)
    }

    /**
     * Render a texture at the specified position
     * Simple convenience method for texture rendering
     */
    fun renderTexture(
        texture: Texture,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int = 0xFFFFFFFF.toInt()
    ) {
        if (!isRendering) throw IllegalStateException("Must call begin() before rendering")

        spriteBatch.drawSimple(
            texture = texture,
            x = x,
            y = y,
            width = width,
            height = height,
            color = color
        )
    }

    /**
     * Convert RGBA to ARGB format for sprite batch
     */
    private fun argbFromRGBA(r: Int, g: Int, b: Int, a: Int): Int {
        return ((a and 0xFF) shl 24) or
                ((r and 0xFF) shl 16) or
                ((g and 0xFF) shl 8) or
                (b and 0xFF)
    }

    /**
     * Convert RGBA to ARGB format for sprite batch (alpha as Double in 0-255 range)
     */
    private fun argbFromRGBA(r: Int, g: Int, b: Int, a: Double): Int {
        return argbFromRGBA(r, g, b, a.toInt())
    }

    /**
     * Dispose of resources
     */
    fun dispose() {
        spriteBatch.dispose()
        textRenderer?.dispose()
        fontAtlas?.dispose()
    }
}
