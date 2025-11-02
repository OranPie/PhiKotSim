package core.chart

/**
 * Represents a BPM change entry
 */
data class BPMEntry(
    val startTime: Double,  // Start time in beats
    val bpm: Double
)

/**
 * Manages BPM changes and conversions between beats and seconds
 */
class BPMList(val entries: List<BPMEntry>) {

    init {
        require(entries.isNotEmpty()) { "BPMList must have at least one entry" }
        // Ensure entries are sorted by start time
        require(entries.zipWithNext().all { it.first.startTime <= it.second.startTime }) {
            "BPM entries must be sorted by start time"
        }
    }

    /**
     * Convert seconds to beats
     * @param t Time in seconds
     * @param bpmFactor Multiplier for BPM values (default 1.0)
     * @return Beat value
     */
    fun sec2beat(t: Double, bpmFactor: Double = 1.0): Double {
        var beat = 0.0
        var remainingTime = t

        for (i in entries.indices) {
            val entry = entries[i]
            val bpmValue = entry.bpm / bpmFactor

            if (i != entries.size - 1) {
                // Not the last entry
                val nextEntry = entries[i + 1]
                val beatDuration = nextEntry.startTime - entry.startTime
                val timeDuration = beatDuration * (60.0 / bpmValue)

                if (remainingTime >= timeDuration) {
                    beat += beatDuration
                    remainingTime -= timeDuration
                } else {
                    beat += remainingTime / (60.0 / bpmValue)
                    break
                }
            } else {
                // Last entry - all remaining time uses this BPM
                beat += remainingTime / (60.0 / bpmValue)
            }
        }

        return beat
    }

    /**
     * Convert beats to seconds
     * @param t Time in beats
     * @param bpmFactor Multiplier for BPM values (default 1.0)
     * @return Time in seconds
     */
    fun beat2sec(t: Double, bpmFactor: Double = 1.0): Double {
        var sec = 0.0
        var remainingBeats = t

        for (i in entries.indices) {
            val entry = entries[i]
            val bpmValue = entry.bpm / bpmFactor

            if (i != entries.size - 1) {
                // Not the last entry
                val nextEntry = entries[i + 1]
                val beatDuration = nextEntry.startTime - entry.startTime

                if (remainingBeats >= beatDuration) {
                    sec += beatDuration * (60.0 / bpmValue)
                    remainingBeats -= beatDuration
                } else {
                    sec += remainingBeats * (60.0 / bpmValue)
                    break
                }
            } else {
                // Last entry - all remaining beats use this BPM
                sec += remainingBeats * (60.0 / bpmValue)
            }
        }

        return sec
    }

    companion object {
        /**
         * Create a BPMList with a single constant BPM
         */
        fun constant(bpm: Double): BPMList {
            return BPMList(listOf(BPMEntry(0.0, bpm)))
        }
    }
}
