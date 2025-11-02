package core.timing

import core.chart.BPMList
import core.chart.BPMProvider

/**
 * Time manager for rhythm game timing synchronization
 *
 * Responsibilities:
 * - Synchronize game time with audio clock
 * - Apply global offset calibration
 * - Convert between time (ms) and beats
 * - Track current beat for chart evaluation
 * - Support pause/resume
 * - Handle playback speed adjustments
 *
 * @param audioClock Audio clock for time synchronization
 * @param bpmProvider BPM provider for beat/time conversion
 * @param globalOffsetMs Global timing offset in milliseconds (positive = delay game, negative = advance game)
 */
class TimeManager(
    private val audioClock: AudioClock,
    private val bpmProvider: BPMProvider,
    private var globalOffsetMs: Double = 0.0
) {
    /**
     * Current game time in milliseconds (with offset applied)
     */
    val currentTimeMs: Double
        get() {
            val audioTime = audioClock.getCurrentTimeMs()
            return audioTime + globalOffsetMs
        }

    /**
     * Current beat in the song
     */
    val currentBeat: Double
        get() {
            val timeSec = currentTimeMs / 1000.0
            return bpmProvider.sec2beat(timeSec)
        }

    /**
     * Check if time is currently running
     */
    val isPlaying: Boolean
        get() = audioClock.isPlaying()

    /**
     * Current playback speed
     */
    val playbackSpeed: Double
        get() = audioClock.getPlaybackSpeed()

    /**
     * Get global offset in milliseconds
     */
    fun getGlobalOffset(): Double = globalOffsetMs

    /**
     * Set global offset in milliseconds
     * Positive offset delays the game (notes hit later)
     * Negative offset advances the game (notes hit earlier)
     *
     * @param offsetMs Offset in milliseconds
     */
    fun setGlobalOffset(offsetMs: Double) {
        globalOffsetMs = offsetMs
    }

    /**
     * Adjust global offset by a delta
     *
     * @param deltaMs Offset delta in milliseconds
     */
    fun adjustGlobalOffset(deltaMs: Double) {
        globalOffsetMs += deltaMs
    }

    /**
     * Convert time in milliseconds to beat
     *
     * @param timeMs Time in milliseconds
     * @return Beat value
     */
    fun timeToBeats(timeMs: Double): Double {
        val timeSec = timeMs / 1000.0
        return bpmProvider.sec2beat(timeSec)
    }

    /**
     * Convert beat to time in milliseconds
     *
     * @param beat Beat value
     * @return Time in milliseconds
     */
    fun beatsToTime(beat: Double): Double {
        val timeSec = bpmProvider.beat2sec(beat)
        return timeSec * 1000.0
    }

    /**
     * Get time until a specific beat
     *
     * @param targetBeat Target beat
     * @return Time delta in milliseconds (positive = in future, negative = in past)
     */
    fun getTimeUntilBeat(targetBeat: Double): Double {
        val currentBeat = this.currentBeat
        val beatDelta = targetBeat - currentBeat

        val currentTimeSec = currentTimeMs / 1000.0
        val targetTimeSec = bpmProvider.beat2sec(targetBeat)

        return (targetTimeSec - currentTimeSec) * 1000.0
    }

    /**
     * Get beats until a specific time
     *
     * @param targetTimeMs Target time in milliseconds
     * @return Beat delta (positive = in future, negative = in past)
     */
    fun getBeatsUntilTime(targetTimeMs: Double): Double {
        val targetBeat = timeToBeats(targetTimeMs)
        return targetBeat - currentBeat
    }

    /**
     * Check if a specific beat has been reached
     *
     * @param beat Beat to check
     * @return true if current beat >= target beat
     */
    fun hasReachedBeat(beat: Double): Boolean {
        return currentBeat >= beat
    }

    /**
     * Check if a specific time has been reached
     *
     * @param timeMs Time to check in milliseconds
     * @return true if current time >= target time
     */
    fun hasReachedTime(timeMs: Double): Boolean {
        return currentTimeMs >= timeMs
    }
}

/**
 * Time manager builder for convenient creation
 */
class TimeManagerBuilder {
    private var audioClock: AudioClock = SystemClock()
    private var bpmList: BPMList? = null
    private var bpmProvider: BPMProvider? = null
    private var globalOffsetMs: Double = 0.0

    /**
     * Set audio clock
     */
    fun withAudioClock(clock: AudioClock) = apply {
        this.audioClock = clock
    }

    /**
     * Set BPM list (will create GlobalBPMProvider)
     */
    fun withBPMList(bpmList: BPMList, bpmFactor: Double = 1.0) = apply {
        this.bpmList = bpmList
        this.bpmProvider = core.chart.GlobalBPMProvider(bpmList, bpmFactor)
    }

    /**
     * Set constant BPM (will create SingleBPMProvider)
     */
    fun withConstantBPM(bpm: Double) = apply {
        this.bpmProvider = core.chart.SingleBPMProvider(bpm)
    }

    /**
     * Set BPM provider directly
     */
    fun withBPMProvider(provider: BPMProvider) = apply {
        this.bpmProvider = provider
    }

    /**
     * Set global offset
     */
    fun withGlobalOffset(offsetMs: Double) = apply {
        this.globalOffsetMs = offsetMs
    }

    /**
     * Build TimeManager
     */
    fun build(): TimeManager {
        val provider = bpmProvider ?: throw IllegalStateException("BPM provider must be set")
        return TimeManager(audioClock, provider, globalOffsetMs)
    }
}

/**
 * Extension function to create TimeManager from BPMList
 */
fun BPMList.createTimeManager(
    audioClock: AudioClock = SystemClock(),
    bpmFactor: Double = 1.0,
    globalOffsetMs: Double = 0.0
): TimeManager {
    val provider = core.chart.GlobalBPMProvider(this, bpmFactor)
    return TimeManager(audioClock, provider, globalOffsetMs)
}
