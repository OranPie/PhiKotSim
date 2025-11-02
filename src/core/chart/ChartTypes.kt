package core.chart

import core.chart.events.RGB

/**
 * Basic chart-related data types and structures
 * Centralized location for common data classes used across the chart system
 */

/**
 * Position in 2D normalized space (0.0 - 1.0)
 */
data class Position2D(
    val x: Double,
    val y: Double
) {
    init {
        // Optional: Add validation if needed
        // require(x in 0.0..1.0) { "X must be in range 0.0-1.0" }
        // require(y in 0.0..1.0) { "Y must be in range 0.0-1.0" }
    }

    companion object {
        /** Origin point (0, 0) */
        val ZERO = Position2D(0.0, 0.0)

        /** Center point (0.5, 0.5) */
        val CENTER = Position2D(0.5, 0.5)

        /** Top-left (0, 1) */
        val TOP_LEFT = Position2D(0.0, 1.0)

        /** Top-right (1, 1) */
        val TOP_RIGHT = Position2D(1.0, 1.0)

        /** Bottom-left (0, 0) */
        val BOTTOM_LEFT = Position2D(0.0, 0.0)

        /** Bottom-right (1, 0) */
        val BOTTOM_RIGHT = Position2D(1.0, 0.0)
    }
}

/**
 * Anchor point for textures and objects (0.0 - 1.0)
 * (0, 0) = bottom-left, (1, 1) = top-right
 */
data class Anchor(
    val x: Double = 0.5,
    val y: Double = 0.5
) {
    init {
        require(x in 0.0..1.0) { "Anchor X must be in range 0.0-1.0" }
        require(y in 0.0..1.0) { "Anchor Y must be in range 0.0-1.0" }
    }

    companion object {
        /** Center anchor (0.5, 0.5) - default */
        val CENTER = Anchor(0.5, 0.5)

        /** Top-left anchor (0, 1) */
        val TOP_LEFT = Anchor(0.0, 1.0)

        /** Top-center anchor (0.5, 1) */
        val TOP_CENTER = Anchor(0.5, 1.0)

        /** Top-right anchor (1, 1) */
        val TOP_RIGHT = Anchor(1.0, 1.0)

        /** Middle-left anchor (0, 0.5) */
        val MIDDLE_LEFT = Anchor(0.0, 0.5)

        /** Middle-right anchor (1, 0.5) */
        val MIDDLE_RIGHT = Anchor(1.0, 0.5)

        /** Bottom-left anchor (0, 0) */
        val BOTTOM_LEFT = Anchor(0.0, 0.0)

        /** Bottom-center anchor (0.5, 0) */
        val BOTTOM_CENTER = Anchor(0.5, 0.0)

        /** Bottom-right anchor (1, 0) */
        val BOTTOM_RIGHT = Anchor(1.0, 0.0)
    }
}

/**
 * Runtime rendering information for a note
 * Contains calculated visual properties at a specific moment in time
 */
data class NoteRenderInfo(
    val position: Position2D,
    val alpha: Int,
    val color: RGB,
    val size: Double,
    val isFake: Boolean,
    val hitsound: String?
) {
    init {
        require(alpha in 0..255) { "Alpha must be in range 0-255" }
        require(size >= 0.0) { "Size must be non-negative" }
    }
}

/**
 * Simplified judge line state for note calculations
 * Contains only the properties needed for note positioning
 */
data class JudgeLineState(
    val centerX: Double,      // Normalized position (0.0-1.0)
    val centerY: Double,      // Normalized position (0.0-1.0)
    val rotation: Double,     // Rotation angle in degrees
    val noteSpeed: Double     // Note speed multiplier from events
) {
    companion object {
        /** Default state at screen center, no rotation, normal speed */
        val DEFAULT = JudgeLineState(
            centerX = 0.5,
            centerY = 0.5,
            rotation = 0.0,
            noteSpeed = 1.0
        )
    }
}
