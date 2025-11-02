package core.resource.animation

/**
 * Hit effect manager (renderer-agnostic)
 *
 * Manages hit effect animations and particle bursts.
 * Time is provided by the caller - no internal clock.
 * Image operations are delegated to the rendering backend.
 */
class HitEffectManagerV2(
    val width: Int,
    val height: Int,
    val config: HitEffectConfig
) {
    private data class HitEffectGroup(
        val id: Int,
        val x: Double,
        val y: Double,
        val kind: String,  // "Perfect", "Good", or other
        val angle: Double,
        val startMs: Double,
        val durationMs: Double
    )

    private val activeEffects = mutableListOf<HitEffectGroup>()
    private val particleManager = ParticleBurstManager()
    private var nextId = 1

    /**
     * Add a hit effect
     *
     * @param x X position (screen coordinates)
     * @param y Y position (screen coordinates)
     * @param kind Effect kind ("Perfect", "Good", or other)
     * @param durationMs Override duration (uses config.durationMs if null)
     * @param angleDeg Rotation angle in degrees (only used if config.rotate is true)
     * @param startMs Start time in milliseconds
     * @return Effect ID
     */
    fun addEffect(
        x: Double,
        y: Double,
        kind: String,
        durationMs: Double? = null,
        angleDeg: Double = 0.0,
        startMs: Double
    ): Int {
        val id = nextId++
        activeEffects.add(
            HitEffectGroup(
                id = id,
                x = x,
                y = y,
                kind = kind,
                angle = angleDeg,
                startMs = startMs,
                durationMs = durationMs ?: config.durationMs.toDouble()
            )
        )
        return id
    }

    /**
     * Add a particle burst
     *
     * @param x X position (screen coordinates)
     * @param y Y position (screen coordinates)
     * @param kind Effect kind ("Perfect", "Good", or other)
     * @param durationMs Override duration
     * @param count Particle count
     * @param startMs Start time in milliseconds
     */
    fun addBurst(
        x: Double,
        y: Double,
        kind: String,
        durationMs: Double? = null,
        count: Int? = null,
        startMs: Double
    ) {
        if (config.hideParticles) return

        val color = when (kind) {
            "Perfect" -> config.colorPerfect
            "Good" -> config.colorGood
            else -> RGBA(255, 255, 255, 255)
        }

        val dur = durationMs ?: 350.0
        val particleCount = count ?: if (kind == "Perfect") 6 else 4

        particleManager.spawn(
            centerX = x,
            centerY = y,
            currentTimeMs = startMs,
            durationMs = dur,
            color = color,
            particleCount = particleCount
        )
    }

    /**
     * Update and get active effects to render
     *
     * @param nowMs Current time in milliseconds
     * @return List of effects with their current state
     */
    fun updateEffects(nowMs: Double): List<EffectRenderState> {
        val states = mutableListOf<EffectRenderState>()
        val alive = mutableListOf<HitEffectGroup>()

        for (effect in activeEffects) {
            val elapsed = nowMs - effect.startMs

            // Skip not-yet-started effects
            if (elapsed < 0) {
                alive.add(effect)
                continue
            }

            // Skip completed effects
            if (elapsed >= effect.durationMs) {
                continue
            }

            // Calculate frame index
            val progress = elapsed / effect.durationMs
            val frameIndex = (progress * config.totalFrames).toInt()
                .coerceIn(0, config.totalFrames - 1)

            // Determine color
            val color = when (effect.kind) {
                "Perfect" -> config.colorPerfect
                "Good" -> config.colorGood
                else -> null  // No tinting
            }

            states.add(
                EffectRenderState(
                    frameIndex = frameIndex,
                    x = effect.x,
                    y = effect.y,
                    rotation = if (config.rotate) effect.angle else 0.0,
                    scale = config.scale,
                    color = if (config.tinted) color else null
                )
            )

            alive.add(effect)
        }

        activeEffects.clear()
        activeEffects.addAll(alive)

        return states
    }

    /**
     * Update and get active particle bursts
     *
     * @param nowMs Current time in milliseconds
     * @return List of active particle bursts
     */
    fun updateBursts(nowMs: Double): List<ParticleBurst> {
        return particleManager.update(nowMs)
    }

    /**
     * Get active effects as HitEffectInstance list (for compatibility with GameRenderer)
     *
     * @param nowMs Current time in milliseconds
     * @return List of active hit effect instances
     */
    fun getActiveEffects(nowMs: Double): List<HitEffectInstance> {
        val instances = mutableListOf<HitEffectInstance>()

        for (effect in activeEffects) {
            val elapsed = nowMs - effect.startMs

            // Skip not-yet-started or completed effects
            if (elapsed < 0 || elapsed >= effect.durationMs) continue

            val color = when (effect.kind) {
                "Perfect" -> if (config.tinted) config.colorPerfect else RGBA(255, 255, 255, 255)
                "Good" -> if (config.tinted) config.colorGood else RGBA(255, 255, 255, 255)
                else -> RGBA(255, 255, 255, 255)
            }

            instances.add(
                HitEffectInstance(
                    startTimeMs = effect.startMs,
                    posX = effect.x,
                    posY = effect.y,
                    rotation = if (config.rotate) effect.angle else 0.0,
                    color = color,
                    scale = config.scale
                )
            )
        }

        return instances
    }

    /**
     * Get active particles as Particle list (for compatibility with GameRenderer)
     *
     * @param nowMs Current time in milliseconds
     * @return List of active particles
     */
    fun getActiveParticles(nowMs: Double): List<render.api.Particle> {
        val particles = mutableListOf<render.api.Particle>()

        for (burst in particleManager.update(nowMs)) {
            for (particleState in burst.getParticleStates(nowMs)) {
                particles.add(
                    render.api.Particle(
                        x = particleState.x,
                        y = particleState.y,
                        velocityX = 0.0,  // Not exposed in ParticleState
                        velocityY = 0.0,  // Not exposed in ParticleState
                        size = particleState.size,
                        color = particleState.color,
                        alpha = particleState.color.a / 255.0  // Convert to 0-1 range
                    )
                )
            }
        }

        return particles
    }

    /**
     * Clear all effects and bursts
     */
    fun clear() {
        activeEffects.clear()
        particleManager.clear()
    }

    /**
     * Get active effect count
     */
    val effectCount: Int
        get() = activeEffects.size

    /**
     * Get active burst count
     */
    val burstCount: Int
        get() = particleManager.count

    /**
     * Effect render state
     */
    data class EffectRenderState(
        val frameIndex: Int,
        val x: Double,
        val y: Double,
        val rotation: Double,
        val scale: Double,
        val color: RGBA?  // Null means no tinting
    )
}

/**
 * Hit effect renderer interface
 *
 * Implement this in your rendering backend (JavaFX, LWJGL, etc.)
 */
interface HitEffectRenderer {
    /**
     * Render a hit effect frame
     *
     * @param frameIndex Index of the frame to render (0 to totalFrames-1)
     * @param x X position (screen coordinates)
     * @param y Y position (screen coordinates)
     * @param rotation Rotation in degrees
     * @param scale Scale multiplier
     * @param tintColor Color to tint the frame (null = no tinting)
     */
    fun renderFrame(
        frameIndex: Int,
        x: Double,
        y: Double,
        rotation: Double,
        scale: Double,
        tintColor: RGBA?
    )

    /**
     * Render a particle
     *
     * @param x X position (screen coordinates)
     * @param y Y position (screen coordinates)
     * @param size Particle size
     * @param color Particle color (includes alpha)
     */
    fun renderParticle(
        x: Double,
        y: Double,
        size: Double,
        color: RGBA
    )
}

/**
 * Render all effects and particles using the provided renderer
 */
fun HitEffectManagerV2.render(
    currentTimeMs: Double,
    renderer: HitEffectRenderer
) {
    // Render hit effects
    for (state in updateEffects(currentTimeMs)) {
        renderer.renderFrame(
            frameIndex = state.frameIndex,
            x = state.x,
            y = state.y,
            rotation = state.rotation,
            scale = state.scale,
            tintColor = state.color
        )
    }

    // Render particle bursts
    for (burst in updateBursts(currentTimeMs)) {
        for (particle in burst.getParticleStates(currentTimeMs)) {
            renderer.renderParticle(
                x = particle.x,
                y = particle.y,
                size = particle.size,
                color = particle.color
            )
        }
    }
}
