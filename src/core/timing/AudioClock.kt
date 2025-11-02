package core.timing

/**
 * Audio clock interface for time synchronization
 * Provides the current playback time from an audio source
 */
interface AudioClock {
    /**
     * Get current playback time in milliseconds
     * @return Current audio position in ms, or 0.0 if not playing
     */
    fun getCurrentTimeMs(): Double

    /**
     * Check if audio is currently playing
     * @return true if audio is playing, false otherwise
     */
    fun isPlaying(): Boolean

    /**
     * Get audio playback speed multiplier
     * @return Speed multiplier (1.0 = normal speed, 0.5 = half speed, 2.0 = double speed)
     */
    fun getPlaybackSpeed(): Double
}

/**
 * System clock implementation (no audio sync)
 * Uses system time for timing, useful for testing or when no audio is available
 */
class SystemClock : AudioClock {
    private var startTimeMs: Long = 0
    private var pausedTimeMs: Double = 0.0
    private var isRunning: Boolean = false
    private var playbackSpeed: Double = 1.0

    /**
     * Start the clock
     */
    fun start() {
        if (!isRunning) {
            startTimeMs = System.currentTimeMillis()
            isRunning = true
        }
    }

    /**
     * Pause the clock
     */
    fun pause() {
        if (isRunning) {
            pausedTimeMs = getCurrentTimeMs()
            isRunning = false
        }
    }

    /**
     * Resume the clock
     */
    fun resume() {
        if (!isRunning) {
            startTimeMs = System.currentTimeMillis() - (pausedTimeMs / playbackSpeed).toLong()
            isRunning = true
        }
    }

    /**
     * Reset the clock to zero
     */
    fun reset() {
        startTimeMs = System.currentTimeMillis()
        pausedTimeMs = 0.0
        isRunning = false
    }

    /**
     * Set playback speed
     * @param speed Speed multiplier (1.0 = normal)
     */
    fun setPlaybackSpeed(speed: Double) {
        require(speed > 0.0) { "Playback speed must be positive" }

        // Adjust start time to maintain current position
        if (isRunning) {
            val currentTime = getCurrentTimeMs()
            pausedTimeMs = currentTime
            playbackSpeed = speed
            startTimeMs = System.currentTimeMillis() - (pausedTimeMs / playbackSpeed).toLong()
        } else {
            playbackSpeed = speed
        }
    }

    override fun getCurrentTimeMs(): Double {
        return if (isRunning) {
            val elapsed = System.currentTimeMillis() - startTimeMs
            elapsed * playbackSpeed
        } else {
            pausedTimeMs
        }
    }

    override fun isPlaying(): Boolean = isRunning

    override fun getPlaybackSpeed(): Double = playbackSpeed
}

/**
 * Dummy audio clock that always returns 0
 * Useful for testing or when time management is not needed
 */
class DummyAudioClock : AudioClock {
    override fun getCurrentTimeMs(): Double = 0.0
    override fun isPlaying(): Boolean = false
    override fun getPlaybackSpeed(): Double = 1.0
}

/**
 * Manual audio clock for testing
 * Allows manual control of time
 */
class ManualAudioClock(
    private var currentTimeMs: Double = 0.0,
    private var playing: Boolean = false,
    private var speed: Double = 1.0
) : AudioClock {
    /**
     * Set the current time manually
     */
    fun setCurrentTimeMs(time: Double) {
        currentTimeMs = time
    }

    /**
     * Advance time by a delta
     */
    fun advance(deltaMs: Double) {
        currentTimeMs += deltaMs * speed
    }

    /**
     * Set playing state
     */
    fun setPlaying(playing: Boolean) {
        this.playing = playing
    }

    /**
     * Set playback speed
     */
    fun setSpeed(speed: Double) {
        require(speed > 0.0) { "Speed must be positive" }
        this.speed = speed
    }

    override fun getCurrentTimeMs(): Double = currentTimeMs
    override fun isPlaying(): Boolean = playing
    override fun getPlaybackSpeed(): Double = speed
}
