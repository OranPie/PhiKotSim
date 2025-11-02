package core.chart.events

import kotlin.math.*

/**
 * Easing functions for animations
 * Index corresponds to easingType (1-based indexing to match the specification)
 */
object Easing {

    private val easeFuncs: List<(Double) -> Double> = listOf(
        // 1 - linear
        { t -> t },

        // 2 - out sine
        { t -> sin((t * PI) / 2.0) },

        // 3 - in sine
        { t -> 1.0 - cos((t * PI) / 2.0) },

        // 4 - out quad
        { t -> 1.0 - (1.0 - t) * (1.0 - t) },

        // 5 - in quad
        { t -> t.pow(2) },

        // 6 - io sine
        { t -> -(cos(PI * t) - 1.0) / 2.0 },

        // 7 - io quad
        { t -> if (t < 0.5) 2.0 * t.pow(2) else 1.0 - (-2.0 * t + 2.0).pow(2) / 2.0 },

        // 8 - out cubic
        { t -> 1.0 - (1.0 - t).pow(3) },

        // 9 - in cubic
        { t -> t.pow(3) },

        // 10 - out quart
        { t -> 1.0 - (1.0 - t).pow(4) },

        // 11 - in quart
        { t -> t.pow(4) },

        // 12 - io cubic
        { t -> if (t < 0.5) 4.0 * t.pow(3) else 1.0 - (-2.0 * t + 2.0).pow(3) / 2.0 },

        // 13 - io quart
        { t -> if (t < 0.5) 8.0 * t.pow(4) else 1.0 - (-2.0 * t + 2.0).pow(4) / 2.0 },

        // 14 - out quint
        { t -> 1.0 - (1.0 - t).pow(5) },

        // 15 - in quint
        { t -> t.pow(5) },

        // 16 - out expo
        { t -> if (t == 1.0) 1.0 else 1.0 - 2.0.pow(-10.0 * t) },

        // 17 - in expo
        { t -> if (t == 0.0) 0.0 else 2.0.pow(10.0 * t - 10.0) },

        // 18 - out circ
        { t -> sqrt(1.0 - (t - 1.0).pow(2)) },

        // 19 - in circ
        { t -> 1.0 - sqrt(1.0 - t.pow(2)) },

        // 20 - out back
        { t -> 1.0 + 2.70158 * (t - 1.0).pow(3) + 1.70158 * (t - 1.0).pow(2) },

        // 21 - in back
        { t -> 2.70158 * t.pow(3) - 1.70158 * t.pow(2) },

        // 22 - io circ
        { t ->
            if (t < 0.5) {
                (1.0 - sqrt(1.0 - (2.0 * t).pow(2))) / 2.0
            } else {
                (sqrt(1.0 - (-2.0 * t + 2.0).pow(2)) + 1.0) / 2.0
            }
        },

        // 23 - io back
        { t ->
            val c2 = 2.5949095
            if (t < 0.5) {
                ((2.0 * t).pow(2) * ((c2 + 1.0) * 2.0 * t - c2)) / 2.0
            } else {
                ((2.0 * t - 2.0).pow(2) * ((c2 + 1.0) * (t * 2.0 - 2.0) + c2) + 2.0) / 2.0
            }
        },

        // 24 - out elastic
        { t ->
            when (t) {
                0.0 -> 0.0
                1.0 -> 1.0
                else -> 2.0.pow(-10.0 * t) * sin((t * 10.0 - 0.75) * (2.0 * PI / 3.0)) + 1.0
            }
        },

        // 25 - in elastic
        { t ->
            when (t) {
                0.0 -> 0.0
                1.0 -> 1.0
                else -> -2.0.pow(10.0 * t - 10.0) * sin((t * 10.0 - 10.75) * (2.0 * PI / 3.0))
            }
        },

        // 26 - out bounce
        { t ->
            val n1 = 7.5625
            val d1 = 2.75
            when {
                t < 1.0 / d1 -> n1 * t.pow(2)
                t < 2.0 / d1 -> n1 * (t - 1.5 / d1) * (t - 1.5 / d1) + 0.75
                t < 2.5 / d1 -> n1 * (t - 2.25 / d1) * (t - 2.25 / d1) + 0.9375
                else -> n1 * (t - 2.625 / d1) * (t - 2.625 / d1) + 0.984375
            }
        },

        // 27 - in bounce
        { t ->
            val n1 = 7.5625
            val d1 = 2.75
            val inv = 1.0 - t
            val bounceOut = when {
                inv < 1.0 / d1 -> n1 * inv.pow(2)
                inv < 2.0 / d1 -> n1 * (inv - 1.5 / d1) * (inv - 1.5 / d1) + 0.75
                inv < 2.5 / d1 -> n1 * (inv - 2.25 / d1) * (inv - 2.25 / d1) + 0.9375
                else -> n1 * (inv - 2.625 / d1) * (inv - 2.625 / d1) + 0.984375
            }
            1.0 - bounceOut
        },

        // 28 - io bounce
        { t ->
            val n1 = 7.5625
            val d1 = 2.75

            fun bounceOut(x: Double): Double = when {
                x < 1.0 / d1 -> n1 * x.pow(2)
                x < 2.0 / d1 -> n1 * (x - 1.5 / d1) * (x - 1.5 / d1) + 0.75
                x < 2.5 / d1 -> n1 * (x - 2.25 / d1) * (x - 2.25 / d1) + 0.9375
                else -> n1 * (x - 2.625 / d1) * (x - 2.625 / d1) + 0.984375
            }

            if (t < 0.5) {
                (1.0 - bounceOut(1.0 - 2.0 * t)) / 2.0
            } else {
                (1.0 + bounceOut(2.0 * t - 1.0)) / 2.0
            }
        },

        // 29 - io elastic
        { t ->
            when {
                t == 0.0 -> 0.0
                t == 1.0 -> 1.0
                t < 0.5 -> -(2.0.pow(20.0 * t - 10.0) * sin((20.0 * t - 11.125) * (2.0 * PI) / 4.5)) / 2.0
                else -> (2.0.pow(-20.0 * t + 10.0) * sin((20.0 * t - 11.125) * (2.0 * PI) / 4.5)) / 2.0 + 1.0
            }
        }
    )

    /**
     * Apply easing function to a value
     * @param t Input value (0.0 to 1.0)
     * @param easingType Easing type (1 to 29)
     * @return Eased value
     */
    fun ease(t: Double, easingType: Int): Double {
        require(easingType in 1..29) { "Easing type must be between 1 and 29, got $easingType" }
        val clampedT = t.coerceIn(0.0, 1.0)
        return easeFuncs[easingType - 1](clampedT)
    }

    /**
     * Apply easing with left and right boundaries
     * @param t Input value (0.0 to 1.0)
     * @param easingType Easing type (1 to 29)
     * @param easingLeft Left boundary (0.0 to 1.0)
     * @param easingRight Right boundary (0.0 to 1.0)
     * @return Eased value within boundaries
     */
    fun easeWithBounds(t: Double, easingType: Int, easingLeft: Double = 0.0, easingRight: Double = 1.0): Double {
        val clampedT = t.coerceIn(0.0, 1.0)
        // Map t to the range [easingLeft, easingRight]
        val mappedT = easingLeft + (easingRight - easingLeft) * clampedT
        return ease(mappedT, easingType)
    }
}
