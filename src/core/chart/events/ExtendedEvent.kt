package core.chart.events

import core.chart.BPMList
import core.chart.Beat
import kotlin.math.roundToInt

/**
 * RGB color representation
 */
data class RGB(
    val r: Int,
    val g: Int,
    val b: Int
) {
    init {
        require(r in 0..255) { "Red must be in range 0-255" }
        require(g in 0..255) { "Green must be in range 0-255" }
        require(b in 0..255) { "Blue must be in range 0-255" }
    }

    /**
     * Interpolate between two RGB colors
     */
    fun interpolate(other: RGB, t: Double): RGB {
        val clampedT = t.coerceIn(0.0, 1.0)
        return RGB(
            r = (r + (other.r - r) * clampedT).roundToInt(),
            g = (g + (other.g - g) * clampedT).roundToInt(),
            b = (b + (other.b - b) * clampedT).roundToInt()
        )
    }
}

/**
 * Base class for extended events
 */
sealed class ExtendedEvent {
    abstract val bezier: Int
    abstract val bezierPoints: List<Double>
    abstract val easingLeft: Double
    abstract val easingRight: Double
    abstract val easingType: Int
    abstract val linkgroup: Int
    abstract val startTime: Beat
    abstract val endTime: Beat

    /**
     * Check if this event covers a specific beat
     */
    fun covers(beat: Double): Boolean {
        return beat in startTime.value..endTime.value
    }

    /**
     * Calculate eased progress for a given beat
     */
    protected fun calculateProgress(beat: Double): Double? {
        val startBeat = startTime.value
        val endBeat = endTime.value

        // Check if beat is within event range
        if (beat < startBeat || beat > endBeat) {
            return null
        }

        // If start and end are the same, return 1.0 (full progress)
        if (startBeat == endBeat) {
            return 1.0
        }

        // Calculate progress (0.0 to 1.0)
        val progress = (beat - startBeat) / (endBeat - startBeat)

        // Apply easing
        return if (bezier == 1) {
            // Use Bezier curve interpolation
            Bezier.bezierEasingWithBounds(progress, bezierPoints, easingLeft, easingRight)
        } else {
            // Use standard easing function
            Easing.easeWithBounds(progress, easingType, easingLeft, easingRight)
        }
    }

    /**
     * Color event
     */
    data class ColorEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        val start: RGB,
        override val startTime: Beat,
        val end: RGB,
        override val endTime: Beat
    ) : ExtendedEvent() {

        /**
         * Get color at a specific beat
         * @param beat The beat to query
         * @return Pair of (covers: Boolean, color: RGB)
         */
        fun getValueAtBeat(beat: Double, bpmList: BPMList? = null): Pair<Boolean, RGB> {
            val progress = calculateProgress(beat) ?: return Pair(false, start)
            val color = start.interpolate(end, progress)
            return Pair(true, color)
        }
    }

    /**
     * ScaleX event
     */
    data class ScaleXEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        val start: Double,
        override val startTime: Beat,
        val end: Double,
        override val endTime: Beat
    ) : ExtendedEvent() {

        /**
         * Get scale value at a specific beat
         * @param beat The beat to query
         * @return Pair of (covers: Boolean, scale: Double)
         */
        fun getValueAtBeat(beat: Double, bpmList: BPMList? = null): Pair<Boolean, Double> {
            val progress = calculateProgress(beat) ?: return Pair(false, 0.0)
            val value = start + (end - start) * progress
            return Pair(true, value)
        }
    }

    /**
     * ScaleY event
     */
    data class ScaleYEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        val start: Double,
        override val startTime: Beat,
        val end: Double,
        override val endTime: Beat
    ) : ExtendedEvent() {

        /**
         * Get scale value at a specific beat
         * @param beat The beat to query
         * @return Pair of (covers: Boolean, scale: Double)
         */
        fun getValueAtBeat(beat: Double, bpmList: BPMList? = null): Pair<Boolean, Double> {
            val progress = calculateProgress(beat) ?: return Pair(false, 0.0)
            val value = start + (end - start) * progress
            return Pair(true, value)
        }
    }

    /**
     * Text event
     */
    data class TextEvent(
        override val bezier: Int = 0,
        override val bezierPoints: List<Double> = listOf(0.0, 0.0, 0.0, 0.0),
        override val easingLeft: Double = 0.0,
        override val easingRight: Double = 1.0,
        override val easingType: Int = 1,
        override val linkgroup: Int = 0,
        val start: String,
        override val startTime: Beat,
        val end: String,
        override val endTime: Beat,
        val font: String
    ) : ExtendedEvent() {

        /**
         * Get text at a specific beat
         * Handles %P% placeholder for dynamic number animation
         * @param beat The beat to query
         * @return Pair of (covers: Boolean, text: String)
         */
        fun getValueAtBeat(beat: Double, bpmList: BPMList? = null): Pair<Boolean, String> {
            val progress = calculateProgress(beat) ?: return Pair(false, start)

            // Check if text contains %P% placeholder
            if (start.contains("%P%") && end.contains("%P%")) {
                // Extract numbers from start and end strings
                val startNumber = extractNumber(start)
                val endNumber = extractNumber(end)

                if (startNumber != null && endNumber != null) {
                    // Interpolate the number
                    val interpolatedNumber = startNumber + (endNumber - startNumber) * progress

                    // Format the number (you can adjust formatting as needed)
                    val formattedNumber = if (interpolatedNumber % 1.0 == 0.0) {
                        interpolatedNumber.toInt().toString()
                    } else {
                        String.format("%.2f", interpolatedNumber)
                    }

                    // Replace %P% with the interpolated number
                    val text = start.replace("%P%", formattedNumber)
                    return Pair(true, text)
                }
            }

            // For text without %P%, just return the appropriate text based on progress
            val text = if (progress < 1.0) start else end
            return Pair(true, text)
        }

        /**
         * Extract number from a string containing %P%
         */
        private fun extractNumber(text: String): Double? {
            // Look for a number pattern in the text
            val regex = Regex("""[-+]?\d*\.?\d+""")
            val match = regex.find(text.replace("%P%", ""))
            return match?.value?.toDoubleOrNull()
        }
    }
}

/**
 * Extension function to get the latest RGB color from a list of ColorEvents at a specific beat
 * If no event covers the beat, returns the end color of the last event before this beat
 */
@JvmName("getColorValueAtBeat")
fun List<ExtendedEvent.ColorEvent>.getValueAtBeat(beat: Double, bpmList: BPMList? = null): RGB? {
    if (this.isEmpty()) return null

    val coveringEvents = this.filter { it.covers(beat) }

    if (coveringEvents.isNotEmpty()) {
        val (covers, color) = coveringEvents.last().getValueAtBeat(beat, bpmList)
        return if (covers) color else null
    }

    // No event covers this beat, find the last event before this beat
    val previousEvents = this.filter { it.endTime.value <= beat }

    if (previousEvents.isNotEmpty()) {
        return previousEvents.maxByOrNull { it.endTime.value }?.end
    }

    return null
}

/**
 * Extension function to get the latest scale value from a list of ScaleXEvents at a specific beat
 * If no event covers the beat, returns the end value of the last event before this beat
 */
@JvmName("getScaleXValueAtBeat")
fun List<ExtendedEvent.ScaleXEvent>.getValueAtBeat(beat: Double, bpmList: BPMList? = null): Double? {
    if (this.isEmpty()) return null

    val coveringEvents = this.filter { it.covers(beat) }

    if (coveringEvents.isNotEmpty()) {
        val (covers, value) = coveringEvents.last().getValueAtBeat(beat, bpmList)
        return if (covers) value else null
    }

    // No event covers this beat, find the last event before this beat
    val previousEvents = this.filter { it.endTime.value <= beat }

    if (previousEvents.isNotEmpty()) {
        return previousEvents.maxByOrNull { it.endTime.value }?.end
    }

    return null
}

/**
 * Extension function to get the latest scale value from a list of ScaleYEvents at a specific beat
 * If no event covers the beat, returns the end value of the last event before this beat
 */
@JvmName("getScaleYValueAtBeat")
fun List<ExtendedEvent.ScaleYEvent>.getValueAtBeat(beat: Double, bpmList: BPMList? = null): Double? {
    if (this.isEmpty()) return null

    val coveringEvents = this.filter { it.covers(beat) }

    if (coveringEvents.isNotEmpty()) {
        val (covers, value) = coveringEvents.last().getValueAtBeat(beat, bpmList)
        return if (covers) value else null
    }

    // No event covers this beat, find the last event before this beat
    val previousEvents = this.filter { it.endTime.value <= beat }

    if (previousEvents.isNotEmpty()) {
        return previousEvents.maxByOrNull { it.endTime.value }?.end
    }

    return null
}

/**
 * Extension function to get the latest text from a list of TextEvents at a specific beat
 * If no event covers the beat, returns the end text and font of the last event before this beat
 */
@JvmName("getTextValueAtBeat")
fun List<ExtendedEvent.TextEvent>.getValueAtBeat(beat: Double, bpmList: BPMList? = null): Pair<String, String>? {
    if (this.isEmpty()) return null

    val coveringEvents = this.filter { it.covers(beat) }

    if (coveringEvents.isNotEmpty()) {
        val event = coveringEvents.last()
        val (covers, text) = event.getValueAtBeat(beat, bpmList)
        return if (covers) Pair(text, event.font) else null
    }

    // No event covers this beat, find the last event before this beat
    val previousEvents = this.filter { it.endTime.value <= beat }

    if (previousEvents.isNotEmpty()) {
        val event = previousEvents.maxByOrNull { it.endTime.value }!!
        return Pair(event.end, event.font)
    }

    return null
}
