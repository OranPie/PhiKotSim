package core.chart

import core.chart.events.ExtendedEvent
import core.chart.events.RGB
import core.chart.events.getValueAtBeat

/**
 * Extended event layer containing extended property events for a judge line
 * Provides a unified interface to evaluate extended properties at any beat
 */
data class ExtendedLayer(
    val colorEvents: List<ExtendedEvent.ColorEvent> = emptyList(),
    val scaleXEvents: List<ExtendedEvent.ScaleXEvent> = emptyList(),
    val scaleYEvents: List<ExtendedEvent.ScaleYEvent> = emptyList(),
    val textEvents: List<ExtendedEvent.TextEvent> = emptyList()
) {
    /**
     * Extended properties evaluated at a specific beat
     */
    data class EvaluatedProperties(
        val color: RGB?,
        val scaleX: Double?,
        val scaleY: Double?,
        val text: String?,
        val font: String?
    ) {
        /**
         * Get properties with default values
         */
        fun withDefaults(
            defaultColor: RGB = RGB(255, 255, 255),
            defaultScaleX: Double = 1.0,
            defaultScaleY: Double = 1.0,
            defaultText: String = "",
            defaultFont: String = ""
        ): ResolvedProperties {
            return ResolvedProperties(
                color = color ?: defaultColor,
                scaleX = scaleX ?: defaultScaleX,
                scaleY = scaleY ?: defaultScaleY,
                text = text ?: defaultText,
                font = font ?: defaultFont
            )
        }
    }

    /**
     * Extended properties with all values resolved (no nulls)
     */
    data class ResolvedProperties(
        val color: RGB,
        val scaleX: Double,
        val scaleY: Double,
        val text: String,
        val font: String
    )

    /**
     * Evaluate all extended properties at a specific beat
     * @param beat The beat to evaluate at
     * @return Evaluated properties (may contain nulls if no events cover the beat)
     */
    fun evaluateAt(beat: Double): EvaluatedProperties {
        val textResult = textEvents.getValueAtBeat(beat)
        return EvaluatedProperties(
            color = colorEvents.getValueAtBeat(beat),
            scaleX = scaleXEvents.getValueAtBeat(beat),
            scaleY = scaleYEvents.getValueAtBeat(beat),
            text = textResult?.first,
            font = textResult?.second
        )
    }

    /**
     * Evaluate all extended properties at a specific beat with default values
     * @param beat The beat to evaluate at
     * @param defaultColor Default RGB color
     * @param defaultScaleX Default X scale
     * @param defaultScaleY Default Y scale
     * @param defaultText Default text
     * @param defaultFont Default font
     * @return Resolved properties with all values filled
     */
    fun evaluateAtWithDefaults(
        beat: Double,
        defaultColor: RGB = RGB(255, 255, 255),
        defaultScaleX: Double = 1.0,
        defaultScaleY: Double = 1.0,
        defaultText: String = "",
        defaultFont: String = ""
    ): ResolvedProperties {
        return evaluateAt(beat).withDefaults(
            defaultColor, defaultScaleX, defaultScaleY, defaultText, defaultFont
        )
    }

    /**
     * Check if this layer has any events
     */
    fun isEmpty(): Boolean {
        return colorEvents.isEmpty() &&
               scaleXEvents.isEmpty() &&
               scaleYEvents.isEmpty() &&
               textEvents.isEmpty()
    }

    /**
     * Get the earliest beat where any event starts
     */
    fun getEarliestBeat(): Double? {
        val beats = mutableListOf<Double>()
        if (colorEvents.isNotEmpty()) beats.add(colorEvents.minOf { it.startTime.value })
        if (scaleXEvents.isNotEmpty()) beats.add(scaleXEvents.minOf { it.startTime.value })
        if (scaleYEvents.isNotEmpty()) beats.add(scaleYEvents.minOf { it.startTime.value })
        if (textEvents.isNotEmpty()) beats.add(textEvents.minOf { it.startTime.value })
        return beats.minOrNull()
    }

    /**
     * Get the latest beat where any event ends
     */
    fun getLatestBeat(): Double? {
        val beats = mutableListOf<Double>()
        if (colorEvents.isNotEmpty()) beats.add(colorEvents.maxOf { it.endTime.value })
        if (scaleXEvents.isNotEmpty()) beats.add(scaleXEvents.maxOf { it.endTime.value })
        if (scaleYEvents.isNotEmpty()) beats.add(scaleYEvents.maxOf { it.endTime.value })
        if (textEvents.isNotEmpty()) beats.add(textEvents.maxOf { it.endTime.value })
        return beats.maxOrNull()
    }
}
