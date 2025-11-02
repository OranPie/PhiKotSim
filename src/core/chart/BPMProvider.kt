package core.chart

/**
 * Interface for providing BPM conversion between beats and time
 * Different chart formats use different BPM calculation strategies
 */
interface BPMProvider {
    /**
     * Convert beats to seconds
     * @param beat Beat value
     * @return Time in seconds
     */
    fun beat2sec(beat: Double): Double

    /**
     * Convert seconds to beats
     * @param sec Time in seconds
     * @return Beat value
     */
    fun sec2beat(sec: Double): Double
}

/**
 * RPE-style BPM provider using global BPMList with bpmFactor
 * Format: Global BPMList + per-line bpmFactor
 */
class GlobalBPMProvider(
    private val bpmList: BPMList,
    private val bpmFactor: Double = 1.0
) : BPMProvider {

    override fun beat2sec(beat: Double): Double {
        return bpmList.beat2sec(beat, bpmFactor)
    }

    override fun sec2beat(sec: Double): Double {
        return bpmList.sec2beat(sec, bpmFactor)
    }
}

/**
 * PGR-style BPM provider using single constant BPM per line
 * Format: Each judge line has its own constant BPM
 */
class SingleBPMProvider(
    private val bpm: Double
) : BPMProvider {

    init {
        require(bpm > 0) { "BPM must be positive, got $bpm" }
    }

    override fun beat2sec(beat: Double): Double {
        // For constant BPM: time = beat * (60 / BPM)
        return beat * (60.0 / bpm)
    }

    override fun sec2beat(sec: Double): Double {
        // For constant BPM: beat = time / (60 / BPM) = time * BPM / 60
        return sec * bpm / 60.0
    }
}

/**
 * Hybrid BPM provider that can switch between global and single BPM modes
 * Useful for charts that may have mixed formats
 */
class HybridBPMProvider(
    private val globalBPMList: BPMList? = null,
    private val singleBPM: Double? = null,
    private val bpmFactor: Double = 1.0
) : BPMProvider {

    private val provider: BPMProvider = when {
        singleBPM != null -> SingleBPMProvider(singleBPM)
        globalBPMList != null -> GlobalBPMProvider(globalBPMList, bpmFactor)
        else -> throw IllegalArgumentException("Either globalBPMList or singleBPM must be provided")
    }

    override fun beat2sec(beat: Double): Double = provider.beat2sec(beat)
    override fun sec2beat(sec: Double): Double = provider.sec2beat(sec)

    companion object {
        /**
         * Create from global BPM list (RPE mode)
         */
        fun fromGlobalBPM(bpmList: BPMList, bpmFactor: Double = 1.0): HybridBPMProvider {
            return HybridBPMProvider(globalBPMList = bpmList, bpmFactor = bpmFactor)
        }

        /**
         * Create from single BPM (PGR mode)
         */
        fun fromSingleBPM(bpm: Double): HybridBPMProvider {
            return HybridBPMProvider(singleBPM = bpm)
        }
    }
}
