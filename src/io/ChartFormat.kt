package io

/**
 * Supported chart format types
 */
enum class ChartFormat(val displayName: String, val fileExtensions: List<String>) {
    /**
     * RPE format (Re: PhiEdit)
     * - Global BPM list with per-line factor
     * - Beat triple notation [v1, v2, v3]
     * - Event layers
     * - Extended events
     * - Parent-child line relationships
     */
    RPE("Re: PhiEdit", listOf("rpe.json", "json")),

    /**
     * PGR format (Phigros Official)
     * - Per-line constant BPM
     * - Time in milliseconds
     * - Format v1 (encoded coordinates) and v3 (normalized)
     */
    PGR("Phigros Official", listOf("pgr.json", "json")),

    /**
     * PEC format (Phiedit Classic)
     * - Legacy format
     */
    PEC("Phiedit Classic", listOf("pec", "json")),

    /**
     * Unknown or unsupported format
     */
    UNKNOWN("Unknown", emptyList());

    companion object {
        /**
         * Get format from file extension
         */
        fun fromExtension(extension: String): ChartFormat? {
            val ext = extension.lowercase()
            return values().find { format ->
                format.fileExtensions.any { it.lowercase() == ext }
            }
        }

        /**
         * Get format from file name
         */
        fun fromFileName(fileName: String): ChartFormat? {
            val name = fileName.lowercase()
            return when {
                name.contains("rpe") -> RPE
                name.contains("pgr") -> PGR
                name.contains("pec") -> PEC
                else -> {
                    // Try by extension
                    val extension = fileName.substringAfterLast('.', "")
                    fromExtension(extension)
                }
            }
        }
    }
}
