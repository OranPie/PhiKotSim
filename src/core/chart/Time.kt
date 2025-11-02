package core.chart

/**
 * Represents a beat as a triple (v1, v2, v3) where the value = v1 + v2/v3
 */
data class Beat(
    val v1: Int = 0,
    val v2: Int = 0,
    val v3: Int = 1
) {
    val value: Double
        get() = v1.toDouble() + v2.toDouble() / v3.toDouble()

    companion object {
        fun fromDouble(beat: Double): Beat {
            val wholePart = beat.toInt()
            val fractionalPart = beat - wholePart

            // For simplicity, we'll use a denominator of 1920 (common in rhythm games)
            val denominator = 1920
            val numerator = (fractionalPart * denominator).toInt()

            return Beat(wholePart, numerator, denominator)
        }
    }
}

/**
 * Represents time in the chart, can be either in milliseconds or beats
 */
sealed class Time {
    /**
     * Convert to milliseconds using a BPM provider
     */
    abstract fun toMs(bpmProvider: BPMProvider): Double

    /**
     * Convert to beat value using a BPM provider
     */
    abstract fun toBeat(bpmProvider: BPMProvider): Double

    /**
     * Legacy method - convert to milliseconds using BPMList
     * @deprecated Use toMs(BPMProvider) instead
     */
    @Deprecated("Use toMs(BPMProvider) for better format support")
    fun toMs(bpmList: BPMList, bpmFactor: Double = 1.0): Double {
        return toMs(GlobalBPMProvider(bpmList, bpmFactor))
    }

    /**
     * Legacy method - convert to beat using BPMList
     * @deprecated Use toBeat(BPMProvider) instead
     */
    @Deprecated("Use toBeat(BPMProvider) for better format support")
    fun toBeat(bpmList: BPMList, bpmFactor: Double = 1.0): Double {
        return toBeat(GlobalBPMProvider(bpmList, bpmFactor))
    }

    /**
     * Time in milliseconds
     */
    data class Ms(val timeMs: Double) : Time() {
        override fun toMs(bpmProvider: BPMProvider): Double = timeMs
        override fun toBeat(bpmProvider: BPMProvider): Double =
            bpmProvider.sec2beat(timeMs / 1000.0)
    }

    /**
     * Time in beats
     */
    data class BeatTime(val beat: Beat) : Time() {
        override fun toMs(bpmProvider: BPMProvider): Double =
            bpmProvider.beat2sec(beat.value) * 1000.0
        override fun toBeat(bpmProvider: BPMProvider): Double = beat.value

        constructor(beatValue: Double) : this(Beat.fromDouble(beatValue))
    }
}
