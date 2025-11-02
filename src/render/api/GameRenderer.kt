package render.api

import core.chart.*
import core.resource.animation.*

/**
 * High-level game renderer interface
 * Provides convenient methods for rendering game objects
 * Built on top of low-level Renderer
 */
interface GameRenderer {
    /**
     * Render a note at its current position
     *
     * @param note The note data (type, properties)
     * @param renderInfo Calculated rendering information (position, alpha, etc.)
     * @param texture Note texture (TAP, DRAG, FLICK)
     * @param isHighlighted Whether note is highlighted (multi-hit)
     */
    fun renderNote(
        note: Note,
        renderInfo: NoteRenderInfo,
        texture: Texture,
        isHighlighted: Boolean = false
    )

    /**
     * Render a hold note (head, body, tail)
     *
     * @param note The hold note data
     * @param headInfo Head position and properties
     * @param tailInfo Tail position and properties
     * @param headTexture Texture for hold head
     * @param bodyTexture Texture for hold body (stretched)
     * @param tailTexture Texture for hold tail
     * @param isHighlighted Whether note is highlighted
     */
    fun renderHoldNote(
        note: Note,
        headInfo: NoteRenderInfo,
        tailInfo: NoteRenderInfo,
        headTexture: Texture,
        bodyTexture: Texture,
        tailTexture: Texture,
        isHighlighted: Boolean = false
    )

    /**
     * Render a judge line at its current state
     *
     * @param state Full judge line state (position, rotation, alpha, etc.)
     * @param texture Judge line texture
     */
    fun renderJudgeLine(
        state: JudgeLine.State,
        texture: Texture
    )

    /**
     * Render a hit effect animation frame
     *
     * @param effect Hit effect instance (position, frame, rotation)
     * @param atlas Hit effect sprite sheet atlas
     * @param config Hit effect configuration (grid size, scale)
     */
    fun renderHitEffect(
        effect: HitEffectInstance,
        atlas: Texture,
        config: HitEffectConfig
    )

    /**
     * Render a particle
     *
     * @param particle Particle instance (position, velocity, color, alpha)
     * @param texture Particle texture
     */
    fun renderParticle(
        particle: Particle,
        texture: Texture
    )

    /**
     * Render text (for UI, debug)
     *
     * @param text Text to render
     * @param x X position (screen coordinates)
     * @param y Y position (screen coordinates)
     * @param size Font size in pixels
     * @param color Text color (ARGB format)
     * @param alignment Text alignment (LEFT, CENTER, RIGHT)
     */
    fun renderText(
        text: String,
        x: Float,
        y: Float,
        size: Float = 24f,
        color: Int = 0xFFFFFFFF.toInt(),
        alignment: TextAlignment = TextAlignment.LEFT
    )

    /**
     * Render filled rectangle (for UI backgrounds, debug)
     */
    fun renderRect(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        color: Int = 0xFFFFFFFF.toInt()
    )

    /**
     * Render outlined rectangle (for UI borders, debug)
     */
    fun renderRectOutline(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        thickness: Float = 2f,
        color: Int = 0xFFFFFFFF.toInt()
    )
}

/**
 * Text alignment options
 */
enum class TextAlignment {
    LEFT,
    CENTER,
    RIGHT
}

/**
 * Particle data for rendering
 * Used by ParticleBurst system
 */
data class Particle(
    val x: Double,
    val y: Double,
    val velocityX: Double,
    val velocityY: Double,
    val size: Double,
    val color: core.resource.animation.RGBA,
    val alpha: Double
)
