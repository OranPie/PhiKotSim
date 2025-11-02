package io

import core.chart.Chart
import io.internal.PgrChartParserImpl
import io.internal.RpeChartParserImpl
import java.io.File

/**
 * Chart parser interface for loading charts from various formats
 */
interface ChartParser {
    /**
     * Parse chart from JSON string
     *
     * @param jsonString The JSON content
     * @return Parsed Chart object
     * @throws IllegalArgumentException if JSON is invalid
     */
    fun parse(jsonString: String): Chart

    /**
     * Parse chart from file
     *
     * @param file The chart file
     * @return Parsed Chart object
     * @throws IllegalArgumentException if file is invalid
     */
    fun parse(file: File): Chart {
        return parse(file.readText())
    }

    /**
     * Get the format this parser supports
     */
    val supportedFormat: ChartFormat

    companion object {
        /**
         * Create a parser for the specified format
         *
         * @param format The chart format
         * @return Parser instance
         * @throws UnsupportedOperationException if format is not supported
         */
        fun create(format: ChartFormat): ChartParser {
            return when (format) {
                ChartFormat.RPE -> RpeChartParserImpl()
                ChartFormat.PGR -> PgrChartParserImpl()
                ChartFormat.PEC -> throw UnsupportedOperationException("PEC format not yet implemented")
                ChartFormat.UNKNOWN -> throw IllegalArgumentException("Cannot create parser for unknown format")
            }
        }

        /**
         * Parse chart with automatic format detection
         *
         * @param jsonString The JSON content
         * @return Parsed Chart object
         * @throws IllegalArgumentException if format is unknown or unsupported
         */
        fun parseAuto(jsonString: String): Chart {
            val format = ChartFormatDetector.detect(jsonString)
            if (format == ChartFormat.UNKNOWN) {
                throw IllegalArgumentException("Unknown chart format")
            }
            val parser = create(format)
            return parser.parse(jsonString)
        }

        /**
         * Parse chart from file with automatic format detection
         *
         * @param file The chart file
         * @return Parsed Chart object
         * @throws IllegalArgumentException if format is unknown or unsupported
         */
        fun parseAuto(file: File): Chart {
            val format = ChartFormatDetector.detect(file)
            if (format == ChartFormat.UNKNOWN) {
                throw IllegalArgumentException("Unknown chart format: ${file.name}")
            }
            val parser = create(format)
            return parser.parse(file)
        }
    }
}
