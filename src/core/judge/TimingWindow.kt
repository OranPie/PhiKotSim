package core.judge

/**
 * Judgment type enumeration for hit accuracy
 */
enum class JudgmentType(val value: Int, val displayName: String) {
    PERFECT(0, "Perfect"),
    GOOD(1, "Good"),
    MISS(2, "Miss");

    /**
     * Whether this judgment breaks combo
     */
    val breaksCombo: Boolean
        get() = this == MISS

    /**
     * Whether this judgment counts as a hit (not a miss)
     */
    val isHit: Boolean
        get() = this != MISS
}

/**
 * Timing window configuration for hit detection
 * All windows are in milliseconds and represent the acceptable timing error
 *
 * Based on Phigros mechanics:
 * - Perfect: ±80ms (most accurate, full score)
 * - Good: ±160ms (less accurate, reduced score)
 * - Miss: Outside all windows or no input
 *
 * @param perfectWindow Maximum timing error for Perfect judgment (ms)
 * @param goodWindow Maximum timing error for Good judgment (ms)
 */
data class TimingWindow(
    val perfectWindow: Double = 80.0,  // ±80ms for Perfect
    val goodWindow: Double = 160.0     // ±160ms for Good
) {
    init {
        require(perfectWindow > 0.0) { "Perfect window must be positive" }
        require(goodWindow > 0.0) { "Good window must be positive" }
        require(goodWindow >= perfectWindow) {
            "Good window ($goodWindow ms) must be >= Perfect window ($perfectWindow ms)"
        }
    }

    /**
     * Determine judgment type based on timing delta
     *
     * @param deltaMs Timing delta in milliseconds (positive = late, negative = early)
     * @return JudgmentType (Perfect, Good, or Miss)
     */
    fun judge(deltaMs: Double): JudgmentType {
        val absDelta = kotlin.math.abs(deltaMs)

        return when {
            absDelta <= perfectWindow -> JudgmentType.PERFECT
            absDelta <= goodWindow -> JudgmentType.GOOD
            else -> JudgmentType.MISS
        }
    }

    /**
     * Check if a timing delta is within any hit window
     *
     * @param deltaMs Timing delta in milliseconds
     * @return true if within Good or Perfect window, false otherwise
     */
    fun isWithinHitWindow(deltaMs: Double): Boolean {
        return kotlin.math.abs(deltaMs) <= goodWindow
    }

    /**
     * Get the maximum window size (used for optimization)
     * Notes outside this window can't possibly be hit
     */
    val maxWindow: Double
        get() = goodWindow

    companion object {
        /**
         * Default Phigros-style timing windows
         */
        val DEFAULT = TimingWindow(
            perfectWindow = 80.0,
            goodWindow = 160.0
        )

        /**
         * Strict timing windows for higher difficulty
         */
        val STRICT = TimingWindow(
            perfectWindow = 60.0,
            goodWindow = 120.0
        )

        /**
         * Lenient timing windows for easier gameplay
         */
        val LENIENT = TimingWindow(
            perfectWindow = 100.0,
            goodWindow = 200.0
        )

        /**
         * Auto-play mode (always perfect)
         */
        val AUTO_PLAY = TimingWindow(
            perfectWindow = Double.MAX_VALUE,
            goodWindow = Double.MAX_VALUE
        )
    }
}

/**
 * Timing windows for hold notes
 * Hold notes have separate windows for press (head) and release (tail)
 *
 * @param pressWindow Timing window for hold note press
 * @param releaseWindow Timing window for hold note release
 */
data class HoldTimingWindow(
    val pressWindow: TimingWindow = TimingWindow.DEFAULT,
    val releaseWindow: TimingWindow = TimingWindow.DEFAULT
) {
    companion object {
        /**
         * Default hold note timing windows
         */
        val DEFAULT = HoldTimingWindow(
            pressWindow = TimingWindow.DEFAULT,
            releaseWindow = TimingWindow.DEFAULT
        )
    }
}
