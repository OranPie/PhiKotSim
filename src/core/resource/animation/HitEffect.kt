package core.resource.animation

/**
 * RGB Color representation
 */
data class RGBA(
    val r: Int,
    val g: Int,
    val b: Int,
    val a: Int
) {
    companion object {
        val PERFECT = RGBA(255, 236, 160, 235)
        val GOOD = RGBA(180, 225, 255, 235)

        /**
         * Parse color from 0xAARRGGBB format
         */
        fun from0xAARRGGBB(value: Long): RGBA {
            val a = ((value shr 24) and 0xFF).toInt()
            val r = ((value shr 16) and 0xFF).toInt()
            val g = ((value shr 8) and 0xFF).toInt()
            val b = ((value shr 0) and 0xFF).toInt()
            return RGBA(r, g, b, a)
        }

        /**
         * Parse color from hex string (0xAARRGGBB or AARRGGBB)
         */
        fun fromHex(hex: String): RGBA? {
            return try {
                val cleaned = hex.trim().lowercase().removePrefix("0x")
                val value = cleaned.toLong(16)
                from0xAARRGGBB(value)
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Convert to 0xAARRGGBB format
     */
    fun to0xAARRGGBB(): Long {
        return ((a.toLong() and 0xFF) shl 24) or
               ((r.toLong() and 0xFF) shl 16) or
               ((g.toLong() and 0xFF) shl 8) or
               ((b.toLong() and 0xFF) shl 0)
    }
}

/**
 * Hit effect animation configuration
 */
data class HitEffectConfig(
    /**
     * Grid dimensions for sprite atlas (columns, rows)
     */
    val gridX: Int = 6,
    val gridY: Int = 10,

    /**
     * Animation duration in milliseconds
     */
    val durationMs: Int = 420,

    /**
     * Scale factor for the hit effect
     */
    val scale: Double = 1.0,

    /**
     * Whether to rotate hit effect with judge line
     */
    val rotate: Boolean = false,

    /**
     * Whether to tint hit effect based on judgment
     */
    val tinted: Boolean = true,

    /**
     * Whether to hide particle effects
     */
    val hideParticles: Boolean = false,

    /**
     * Color for perfect judgment
     */
    val colorPerfect: RGBA = RGBA.PERFECT,

    /**
     * Color for good judgment
     */
    val colorGood: RGBA = RGBA.GOOD
) {
    /**
     * Total number of frames in the animation
     */
    val totalFrames: Int
        get() = gridX * gridY

    /**
     * Duration per frame in milliseconds
     */
    val msPerFrame: Double
        get() = durationMs.toDouble() / totalFrames

    /**
     * Get frame index at given time
     */
    fun getFrameAt(elapsedMs: Double): Int {
        if (elapsedMs >= durationMs) return totalFrames - 1
        if (elapsedMs <= 0) return 0
        return (elapsedMs / msPerFrame).toInt().coerceIn(0, totalFrames - 1)
    }

    /**
     * Check if animation is complete
     */
    fun isComplete(elapsedMs: Double): Boolean {
        return elapsedMs >= durationMs
    }
}

/**
 * Active hit effect instance
 */
data class HitEffectInstance(
    /**
     * Time when the hit effect started (in milliseconds)
     */
    val startTimeMs: Double,

    /**
     * Position on screen (normalized 0.0-1.0)
     */
    val posX: Double,
    val posY: Double,

    /**
     * Rotation angle in degrees
     */
    val rotation: Double = 0.0,

    /**
     * Color tint based on judgment
     */
    val color: RGBA = RGBA.PERFECT,

    /**
     * Scale multiplier
     */
    val scale: Double = 1.0
) {
    /**
     * Get elapsed time in milliseconds
     */
    fun getElapsedMs(currentTimeMs: Double): Double {
        return currentTimeMs - startTimeMs
    }

    /**
     * Check if this instance should be removed
     */
    fun shouldRemove(currentTimeMs: Double, config: HitEffectConfig): Boolean {
        return config.isComplete(getElapsedMs(currentTimeMs))
    }

    /**
     * Get current frame index
     */
    fun getCurrentFrame(currentTimeMs: Double, config: HitEffectConfig): Int {
        return config.getFrameAt(getElapsedMs(currentTimeMs))
    }
}
