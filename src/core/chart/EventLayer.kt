package core.chart

import core.chart.events.NormalEvent
import core.chart.events.getValueAtBeat

/**
 * Event layer containing all basic property events for a judge line
 * Provides a unified interface to evaluate judge line properties at any beat
 */
data class EventLayer(
    val moveXEvents: List<NormalEvent.MoveXEvent> = emptyList(),
    val moveYEvents: List<NormalEvent.MoveYEvent> = emptyList(),
    val alphaEvents: List<NormalEvent.AlphaEvent> = emptyList(),
    val rotateEvents: List<NormalEvent.RotateEvent> = emptyList(),
    val noteSpeedEvents: List<NormalEvent.NoteSpeedEvent> = emptyList()
) {
    /**
     * Properties evaluated at a specific beat
     */
    data class EvaluatedProperties(
        val moveX: Double?,
        val moveY: Double?,
        val alpha: Double?,
        val rotation: Double?,
        val noteSpeed: Double?
    ) {
        /**
         * Get properties with default values
         */
        fun withDefaults(
            defaultX: Double = 0.5,
            defaultY: Double = 0.5,
            defaultAlpha: Double = 1.0,
            defaultRotation: Double = 0.0,
            defaultSpeed: Double = 1.0
        ): ResolvedProperties {
            return ResolvedProperties(
                moveX = moveX ?: defaultX,
                moveY = moveY ?: defaultY,
                alpha = alpha ?: defaultAlpha,
                rotation = rotation ?: defaultRotation,
                noteSpeed = noteSpeed ?: defaultSpeed
            )
        }
    }

    /**
     * Properties with all values resolved (no nulls)
     */
    data class ResolvedProperties(
        val moveX: Double,
        val moveY: Double,
        val alpha: Double,
        val rotation: Double,
        val noteSpeed: Double
    )

    /**
     * Evaluate all properties at a specific beat
     * @param beat The beat to evaluate at
     * @return Evaluated properties (may contain nulls if no events cover the beat)
     */
    fun evaluateAt(beat: Double): EvaluatedProperties {
        return EvaluatedProperties(
            moveX = moveXEvents.getValueAtBeat(beat),
            moveY = moveYEvents.getValueAtBeat(beat),
            alpha = alphaEvents.getValueAtBeat(beat),
            rotation = rotateEvents.getValueAtBeat(beat),
            noteSpeed = noteSpeedEvents.getValueAtBeat(beat)
        )
    }

    /**
     * Evaluate all properties at a specific beat with default values
     * @param beat The beat to evaluate at
     * @param defaultX Default X position (0.0-1.0)
     * @param defaultY Default Y position (0.0-1.0)
     * @param defaultAlpha Default alpha (0.0-1.0)
     * @param defaultRotation Default rotation in degrees
     * @param defaultSpeed Default note speed
     * @return Resolved properties with all values filled
     */
    fun evaluateAtWithDefaults(
        beat: Double,
        defaultX: Double = 0.5,
        defaultY: Double = 0.5,
        defaultAlpha: Double = 1.0,
        defaultRotation: Double = 0.0,
        defaultSpeed: Double = 1.0
    ): ResolvedProperties {
        return evaluateAt(beat).withDefaults(
            defaultX, defaultY, defaultAlpha, defaultRotation, defaultSpeed
        )
    }

    /**
     * Check if this layer has any events
     */
    fun isEmpty(): Boolean {
        return moveXEvents.isEmpty() &&
               moveYEvents.isEmpty() &&
               alphaEvents.isEmpty() &&
               rotateEvents.isEmpty() &&
               noteSpeedEvents.isEmpty()
    }

    /**
     * Get the earliest beat where any event starts
     */
    fun getEarliestBeat(): Double? {
        val beats = mutableListOf<Double>()
        if (moveXEvents.isNotEmpty()) beats.add(moveXEvents.minOf { it.startTime.value })
        if (moveYEvents.isNotEmpty()) beats.add(moveYEvents.minOf { it.startTime.value })
        if (alphaEvents.isNotEmpty()) beats.add(alphaEvents.minOf { it.startTime.value })
        if (rotateEvents.isNotEmpty()) beats.add(rotateEvents.minOf { it.startTime.value })
        if (noteSpeedEvents.isNotEmpty()) beats.add(noteSpeedEvents.minOf { it.startTime.value })
        return beats.minOrNull()
    }

    /**
     * Get the latest beat where any event ends
     */
    fun getLatestBeat(): Double? {
        val beats = mutableListOf<Double>()
        if (moveXEvents.isNotEmpty()) beats.add(moveXEvents.maxOf { it.endTime.value })
        if (moveYEvents.isNotEmpty()) beats.add(moveYEvents.maxOf { it.endTime.value })
        if (alphaEvents.isNotEmpty()) beats.add(alphaEvents.maxOf { it.endTime.value })
        if (rotateEvents.isNotEmpty()) beats.add(rotateEvents.maxOf { it.endTime.value })
        if (noteSpeedEvents.isNotEmpty()) beats.add(noteSpeedEvents.maxOf { it.endTime.value })
        return beats.maxOrNull()
    }
}
