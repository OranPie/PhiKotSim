package core.resource.animation

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Single particle in a burst
 */
data class Particle(
    val startX: Double,
    val startY: Double,
    val velocityX: Double,
    val velocityY: Double,
    val color: RGBA,
    val size: Double = 3.0
) {
    /**
     * Get particle position at given time
     */
    fun getPosition(elapsedMs: Double): Pair<Double, Double> {
        val t = elapsedMs / 1000.0  // Convert to seconds
        val x = startX + velocityX * t
        val y = startY + velocityY * t
        return Pair(x, y)
    }

    /**
     * Get particle alpha (fade out over time)
     */
    fun getAlpha(elapsedMs: Double, durationMs: Double): Int {
        val progress = (elapsedMs / durationMs).coerceIn(0.0, 1.0)
        val alpha = (1.0 - progress) * color.a
        return alpha.toInt().coerceIn(0, 255)
    }
}

/**
 * Particle burst effect
 */
data class ParticleBurst(
    val centerX: Double,
    val centerY: Double,
    val startTimeMs: Double,
    val durationMs: Double,
    val color: RGBA,
    val particleCount: Int = 6
) {
    private val particles: List<Particle> = generateParticles()

    /**
     * Generate particles with random velocities
     */
    private fun generateParticles(): List<Particle> {
        val result = mutableListOf<Particle>()
        val angleStep = 360.0 / particleCount

        for (i in 0 until particleCount) {
            // Base angle with some randomness
            val angle = Math.toRadians(i * angleStep + Random.nextDouble(-15.0, 15.0))

            // Random speed
            val speed = Random.nextDouble(50.0, 150.0)  // pixels per second
            val vx = cos(angle) * speed
            val vy = sin(angle) * speed

            // Random size
            val size = Random.nextDouble(2.0, 5.0)

            result.add(
                Particle(
                    startX = centerX,
                    startY = centerY,
                    velocityX = vx,
                    velocityY = vy,
                    color = color,
                    size = size
                )
            )
        }

        return result
    }

    /**
     * Check if burst is still alive
     */
    fun isAlive(currentTimeMs: Double): Boolean {
        val elapsed = currentTimeMs - startTimeMs
        return elapsed >= 0 && elapsed < durationMs
    }

    /**
     * Get elapsed time
     */
    fun getElapsedMs(currentTimeMs: Double): Double {
        return currentTimeMs - startTimeMs
    }

    /**
     * Get all particle positions for rendering
     */
    fun getParticleStates(currentTimeMs: Double): List<ParticleState> {
        if (!isAlive(currentTimeMs)) return emptyList()

        val elapsed = getElapsedMs(currentTimeMs)
        return particles.map { particle ->
            val (x, y) = particle.getPosition(elapsed)
            val alpha = particle.getAlpha(elapsed, durationMs)
            ParticleState(
                x = x,
                y = y,
                size = particle.size,
                color = particle.color.copy(a = alpha)
            )
        }
    }

    /**
     * Particle render state
     */
    data class ParticleState(
        val x: Double,
        val y: Double,
        val size: Double,
        val color: RGBA
    )
}

/**
 * Particle burst manager
 */
class ParticleBurstManager {
    private val activeBursts = mutableListOf<ParticleBurst>()

    /**
     * Spawn a new particle burst
     */
    fun spawn(
        centerX: Double,
        centerY: Double,
        currentTimeMs: Double,
        durationMs: Double = 350.0,
        color: RGBA = RGBA.PERFECT,
        particleCount: Int = 6
    ): ParticleBurst {
        val burst = ParticleBurst(
            centerX = centerX,
            centerY = centerY,
            startTimeMs = currentTimeMs,
            durationMs = durationMs,
            color = color,
            particleCount = particleCount
        )
        activeBursts.add(burst)
        return burst
    }

    /**
     * Spawn burst for perfect judgment
     */
    fun spawnPerfect(
        centerX: Double,
        centerY: Double,
        currentTimeMs: Double,
        durationMs: Double = 350.0
    ) = spawn(centerX, centerY, currentTimeMs, durationMs, RGBA.PERFECT, 6)

    /**
     * Spawn burst for good judgment
     */
    fun spawnGood(
        centerX: Double,
        centerY: Double,
        currentTimeMs: Double,
        durationMs: Double = 350.0
    ) = spawn(centerX, centerY, currentTimeMs, durationMs, RGBA.GOOD, 4)

    /**
     * Update and remove dead bursts
     */
    fun update(currentTimeMs: Double): List<ParticleBurst> {
        activeBursts.removeIf { !it.isAlive(currentTimeMs) }
        return activeBursts
    }

    /**
     * Get all active bursts
     */
    fun getActiveBursts(): List<ParticleBurst> = activeBursts

    /**
     * Clear all bursts
     */
    fun clear() {
        activeBursts.clear()
    }

    /**
     * Get number of active bursts
     */
    val count: Int
        get() = activeBursts.size
}
