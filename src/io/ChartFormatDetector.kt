package io

import org.json.JSONObject
import java.io.File

/**
 * Detects chart format from JSON content or file
 */
object ChartFormatDetector {

    /**
     * Detect format from JSON string
     */
    fun detect(jsonString: String): ChartFormat {
        return try {
            val json = JSONObject(jsonString)
            detectFromJson(json)
        } catch (e: Exception) {
            ChartFormat.UNKNOWN
        }
    }

    /**
     * Detect format from file
     */
    fun detect(file: File): ChartFormat {
        // Try filename first
        val formatFromName = ChartFormat.fromFileName(file.name)
        if (formatFromName != null && formatFromName != ChartFormat.UNKNOWN) {
            return formatFromName
        }

        // Parse JSON and detect from structure
        return try {
            val jsonString = file.readText()
            detect(jsonString)
        } catch (e: Exception) {
            ChartFormat.UNKNOWN
        }
    }

    /**
     * Detect format from JSON object structure
     */
    private fun detectFromJson(json: JSONObject): ChartFormat {
        return when {
            // RPE has META and BPMList
            json.has("META") && json.has("BPMList") -> ChartFormat.RPE

            // PGR has formatVersion and judgeLineList with bpm field
            json.has("formatVersion") && json.has("judgeLineList") -> {
                // Verify it's really PGR by checking judge line structure
                val judgeLines = json.optJSONArray("judgeLineList")
                if (judgeLines != null && judgeLines.length() > 0) {
                    val firstLine = judgeLines.optJSONObject(0)
                    if (firstLine?.has("bpm") == true) {
                        ChartFormat.PGR
                    } else {
                        ChartFormat.UNKNOWN
                    }
                } else {
                    ChartFormat.PGR
                }
            }

            // PEC detection (add specific fields when implementing)
            json.has("offset") && !json.has("META") && !json.has("formatVersion") -> {
                ChartFormat.PEC
            }

            else -> ChartFormat.UNKNOWN
        }
    }

    /**
     * Check if format is supported
     */
    fun isSupported(format: ChartFormat): Boolean {
        return format != ChartFormat.UNKNOWN
    }

    /**
     * Get list of supported formats
     */
    fun supportedFormats(): List<ChartFormat> {
        return listOf(ChartFormat.RPE, ChartFormat.PGR)
    }
}
