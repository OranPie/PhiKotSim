package core.chart.events

import kotlin.math.abs

/**
 * Bezier curve interpolation utility
 * Implements cubic Bezier curves for animation easing
 */
object Bezier {

    /**
     * Evaluate a cubic Bezier curve at parameter t
     * @param t Parameter value (0.0 to 1.0)
     * @param p0 Start point
     * @param p1 First control point
     * @param p2 Second control point
     * @param p3 End point
     * @return Interpolated value
     */
    fun cubicBezier(t: Double, p0: Double, p1: Double, p2: Double, p3: Double): Double {
        val u = 1.0 - t
        val tt = t * t
        val uu = u * u
        val uuu = uu * u
        val ttt = tt * t

        return uuu * p0 + 3.0 * uu * t * p1 + 3.0 * u * tt * p2 + ttt * p3
    }

    /**
     * Evaluate a cubic Bezier curve for easing (2D curve in unit square)
     * Used for animation timing functions
     *
     * @param t Progress value (0.0 to 1.0) - represents X axis
     * @param controlPoints Array of 4 values [x1, y1, x2, y2]
     *                      where (x1, y1) is the first control point
     *                      and (x2, y2) is the second control point
     *                      Start point is (0, 0), end point is (1, 1)
     * @return The Y value for the given X (t) value
     */
    fun cubicBezierEasing(t: Double, controlPoints: List<Double>): Double {
        require(controlPoints.size == 4) {
            "Bezier control points must have exactly 4 values [x1, y1, x2, y2]"
        }

        val clampedT = t.coerceIn(0.0, 1.0)

        val x1 = controlPoints[0].coerceIn(0.0, 1.0)
        val y1 = controlPoints[1]
        val x2 = controlPoints[2].coerceIn(0.0, 1.0)
        val y2 = controlPoints[3]

        // Special cases for linear curves
        if (x1 == 0.0 && y1 == 0.0 && x2 == 1.0 && y2 == 1.0) {
            return clampedT
        }

        // Find the t value that gives us the desired x coordinate
        val curveT = solveBezierX(clampedT, x1, x2)

        // Calculate the y value at that t
        return cubicBezier(curveT, 0.0, y1, y2, 1.0)
    }

    /**
     * Solve for t given an x value in a cubic Bezier curve
     * Uses Newton-Raphson method for finding the root
     *
     * @param x The x coordinate we want to find t for (0.0 to 1.0)
     * @param x1 X coordinate of first control point
     * @param x2 X coordinate of second control point
     * @return The t parameter that gives the desired x
     */
    private fun solveBezierX(x: Double, x1: Double, x2: Double, epsilon: Double = 1e-6): Double {
        // Use Newton-Raphson iteration to find t for the given x
        var t = x // Initial guess

        for (i in 0 until 8) {
            // Calculate x at current t
            val currentX = cubicBezier(t, 0.0, x1, x2, 1.0)
            val error = currentX - x

            if (abs(error) < epsilon) {
                return t
            }

            // Calculate derivative (dx/dt) for Newton-Raphson
            val derivative = bezierDerivative(t, 0.0, x1, x2, 1.0)

            if (abs(derivative) < epsilon) {
                // Derivative too small, fall back to bisection
                break
            }

            // Newton-Raphson step
            t -= error / derivative
            t = t.coerceIn(0.0, 1.0)
        }

        // If Newton-Raphson didn't converge well, use bisection as fallback
        return bisectionSolve(x, x1, x2, epsilon)
    }

    /**
     * Calculate the derivative of a cubic Bezier curve at parameter t
     */
    private fun bezierDerivative(t: Double, p0: Double, p1: Double, p2: Double, p3: Double): Double {
        val u = 1.0 - t
        val uu = u * u
        val tt = t * t

        return -3.0 * uu * p0 +
               3.0 * uu * p1 - 6.0 * u * t * p1 +
               6.0 * u * t * p2 - 3.0 * tt * p2 +
               3.0 * tt * p3
    }

    /**
     * Bisection method to solve for t given x
     * Fallback method when Newton-Raphson doesn't converge well
     */
    private fun bisectionSolve(
        x: Double,
        x1: Double,
        x2: Double,
        epsilon: Double = 1e-6
    ): Double {
        var lower = 0.0
        var upper = 1.0
        var t = x

        // Bisection search
        for (i in 0 until 20) {
            val currentX = cubicBezier(t, 0.0, x1, x2, 1.0)
            val error = currentX - x

            if (abs(error) < epsilon) {
                return t
            }

            if (error > 0) {
                upper = t
            } else {
                lower = t
            }

            t = (lower + upper) / 2.0
        }

        return t
    }

    /**
     * Apply Bezier easing with left and right boundaries
     * @param t Input value (0.0 to 1.0)
     * @param controlPoints Bezier control points [x1, y1, x2, y2]
     * @param easingLeft Left boundary (0.0 to 1.0)
     * @param easingRight Right boundary (0.0 to 1.0)
     * @return Eased value within boundaries
     */
    fun bezierEasingWithBounds(
        t: Double,
        controlPoints: List<Double>,
        easingLeft: Double = 0.0,
        easingRight: Double = 1.0
    ): Double {
        val clampedT = t.coerceIn(0.0, 1.0)
        // Map t to the range [easingLeft, easingRight]
        val mappedT = easingLeft + (easingRight - easingLeft) * clampedT
        return cubicBezierEasing(mappedT, controlPoints)
    }
}
