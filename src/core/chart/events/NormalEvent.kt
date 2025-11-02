package core.chart.events

import core.chart.BPMList
import core.chart.Beat

/**
 * Base class for normal events (MoveX, MoveY, Alpha, Rotate, NoteSpeed)
 */
sealed class NormalEvent {
    abstract val bezier: Int
    abstract val bezierPoints: List<Double>
    abstract val easingLeft: Double
    abstract val easingRight: Double
    abstract val easingType: Int
    abstract val linkgroup: Int
    abstract val start: Double
    abstract val startTime: Beat
    abstract val end: Double
    abstract val endTime: Beat

    /**
     * Get value at a specific beat
     * @param beat The beat to query
     * @param bpmList BPM list for time conversions if needed
     * @return Pair of (covers: Boolean, value: Double)
     *         covers = true if this event covers the given beat
     */
    fun getValueAtBeat(beat: Double): Pair<Boolean, Double> {
        val startBeat = startTime.value
        val endBeat = endTime.value

        // Check if beat is within event range
        if (beat < startBeat || beat > endBeat) {
            return Pair(false, 0.0)
        }

        // If start and end are the same, return start value
        if (startBeat == endBeat) {
            return Pair(true, start)
        }

        // Calculate progress (0.0 to 1.0)
        val progress = (beat - startBeat) / (endBeat - startBeat)

        // Apply easing
        val easedProgress = if (bezier == 1) {
            // Use Bezier curve interpolation
            Bezier.bezierEasingWithBounds(progress, bezierPoints, easingLeft, easingRight)
        } else {
            // Use standard easing function
            Easing.easeWithBounds(progress, easingType, easingLeft, easingRight)
        }

        // Interpolate between start and end
        val value = start + (end - start) * easedProgress

        return Pair(true, value)
    }

    /**
     * Check if this event covers a specific beat
     */
    fun covers(beat: Double): Boolean {
        return beat in startTime.value..endTime.value
    }

    data class MoveXEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        override val start: Double,
        override val startTime: Beat,
        override val end: Double,
        override val endTime: Beat
    ) : NormalEvent()

    data class MoveYEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        override val start: Double,
        override val startTime: Beat,
        override val end: Double,
        override val endTime: Beat
    ) : NormalEvent()

    data class AlphaEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        override val start: Double,
        override val startTime: Beat,
        override val end: Double,
        override val endTime: Beat
    ) : NormalEvent()

    data class RotateEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        override val start: Double,
        override val startTime: Beat,
        override val end: Double,
        override val endTime: Beat
    ) : NormalEvent()

    data class NoteSpeedEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        override val start: Double,
        override val startTime: Beat,
        override val end: Double,
        override val endTime: Beat
    ) : NormalEvent()
}

/**
 * Extension function to get the latest value from a list of events at a specific beat
 * If no event covers the beat, returns the end value of the last event before this beat
 */
fun List<NormalEvent>.getValueAtBeat(beat: Double): Double? {
    if (this.isEmpty()) return null

    // Find all events that cover this beat
    val coveringEvents = this.filter { it.covers(beat) }

    if (coveringEvents.isNotEmpty()) {
        // Return the value from the last covering event (latest in the list)
        val (covers, value) = coveringEvents.last().getValueAtBeat(beat)
        return if (covers) value else null
    }

    // No event covers this beat, find the last event before this beat
    val previousEvents = this.filter { it.endTime.value <= beat }

    if (previousEvents.isNotEmpty()) {
        // Return the end value of the most recent previous event
        return previousEvents.maxByOrNull { it.endTime.value }?.end
    }

    // No previous events found, return null
    return null
}
