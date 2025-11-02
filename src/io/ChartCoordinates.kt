package io

/**
 * Coordinate system utilities for converting between different chart formats
 */
object CoordinateSystem {

    /**
     * RPE coordinate system
     * - Origin: Screen center
     * - X range: -675 to 675
     * - Y range: -450 to 450
     */
    object RPE {
        const val X_MIN = -675.0
        const val X_MAX = 675.0
        const val Y_MIN = -450.0
        const val Y_MAX = 450.0

        const val X_RANGE = X_MAX - X_MIN  // 1350
        const val Y_RANGE = Y_MAX - Y_MIN  // 900

        /**
         * Normalize an RPE note X coordinate to 0.0-1.0.
         */
        fun noteXToNormalized(x: Double): Double {
            return toNormalized(x, 0.0).first
        }

        /**
         * Normalize an RPE note Y offset to 0.0-1.0.
         */
        fun noteYOffsetToNormalized(yOffset: Double): Double {
            return toNormalized(0.0, yOffset).second
        }

        /**
         * Convert RPE coordinates to normalized (0.0-1.0)
         */
        fun toNormalized(x: Double, y: Double): Pair<Double, Double> {
            val normX = (x - X_MIN) / X_RANGE
            val normY = (y - Y_MIN) / Y_RANGE
            return Pair(normX, normY)
        }

        /**
         * Convert normalized coordinates to RPE
         */
        fun fromNormalized(normX: Double, normY: Double): Pair<Double, Double> {
            val x = normX * X_RANGE + X_MIN
            val y = normY * Y_RANGE + Y_MIN
            return Pair(x, y)
        }
    }

    /**
     * PGR coordinate system (format version 1)
     * - Origin: Bottom-left corner
     * - Top-right: (880, 520)
     * - Position encoded as: 1000*x + y in a single value
     */
    object PGRv1 {
        const val WIDTH = 880.0
        const val HEIGHT = 520.0

        /**
         * Decode PGR v1 position (1000*x + y format)
         */
        fun decodePosition(encoded: Double): Pair<Double, Double> {
            val x = (encoded / 1000.0).toInt().toDouble()
            val y = encoded - (x * 1000.0)
            return Pair(x, y)
        }

        /**
         * Encode position to PGR v1 format
         */
        fun encodePosition(x: Double, y: Double): Double {
            return x * 1000.0 + y
        }

        /**
         * Convert PGR v1 coordinates to normalized (0.0-1.0)
         */
        fun toNormalized(x: Double, y: Double): Pair<Double, Double> {
            return Pair(x / WIDTH, y / HEIGHT)
        }

        /**
         * Convert PGR v1 encoded position to normalized
         */
        fun encodedToNormalized(encoded: Double): Pair<Double, Double> {
            val (x, y) = decodePosition(encoded)
            return toNormalized(x, y)
        }

        /**
         * Convert normalized coordinates to PGR v1
         */
        fun fromNormalized(normX: Double, normY: Double): Pair<Double, Double> {
            return Pair(normX * WIDTH, normY * HEIGHT)
        }
    }

    /**
     * PGR coordinate system (format version 3)
     * - Origin: Bottom-left corner
     * - Top-right: (1.0, 1.0) - already normalized!
     * - Separate x and y values
     */
    object PGRv3 {
        /**
         * PGR v3 is already normalized, just validate range
         */
        fun toNormalized(x: Double, y: Double): Pair<Double, Double> {
            return Pair(
                x.coerceIn(0.0, 1.0),
                y.coerceIn(0.0, 1.0)
            )
        }

        /**
         * Direct mapping - already normalized
         */
        fun fromNormalized(normX: Double, normY: Double): Pair<Double, Double> {
            return Pair(normX, normY)
        }
    }

    /**
     * Convert alpha from 0-255 range to 0.0-1.0 range
     */
    fun alphaToNormalized(alpha: Int): Double {
        return alpha.coerceIn(0, 255) / 255.0
    }

    /**
     * Convert normalized alpha to 0-255 range
     */
    fun alphaFromNormalized(normAlpha: Double): Int {
        return (normAlpha.coerceIn(0.0, 1.0) * 255.0).toInt()
    }

    /**
     * Universal coordinate converter
     */
    fun convert(
        x: Double,
        y: Double,
        from: CoordSystem,
        to: CoordSystem
    ): Pair<Double, Double> {
        // Convert to normalized first
        val (normX, normY) = when (from) {
            CoordSystem.RPE -> RPE.toNormalized(x, y)
            CoordSystem.PGR_V1 -> PGRv1.toNormalized(x, y)
            CoordSystem.PGR_V3 -> PGRv3.toNormalized(x, y)
            CoordSystem.NORMALIZED -> Pair(x, y)
        }

        // Convert from normalized to target
        return when (to) {
            CoordSystem.RPE -> RPE.fromNormalized(normX, normY)
            CoordSystem.PGR_V1 -> PGRv1.fromNormalized(normX, normY)
            CoordSystem.PGR_V3 -> PGRv3.fromNormalized(normX, normY)
            CoordSystem.NORMALIZED -> Pair(normX, normY)
        }
    }

    /**
     * Coordinate system types
     */
    enum class CoordSystem {
        RPE,         // RPE format: center origin, -675~675, -450~450
        PGR_V1,      // PGR v1: bottom-left origin, 0~880, 0~520
        PGR_V3,      // PGR v3: bottom-left origin, 0~1, 0~1 (normalized)
        NORMALIZED   // Internal: 0~1, 0~1
    }
}
