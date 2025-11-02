package core.chart

/**
 * Chart metadata containing information about the chart
 */
data class ChartMeta(
    // Required fields
    val name: String,           // Chart name
    val composer: String,       // Composer/artist
    val charter: String,        // Charter name
    val song: String,           // Audio file path relative to chart root
    val level: String,          // Difficulty level (e.g., "EZ 5", "HD 12", "IN 15")

    // Optional fields with defaults
    val background: String = "", // Background image path relative to chart root
    val illustration: String = "", // Illustrator name
    val id: String = "",        // Chart ID (used in RPE to identify charts)
    val offsetMs: Double = 0.0  // Chart offset in milliseconds
) {
    /**
     * Legacy constructor for backward compatibility
     */
    @Deprecated("Use primary constructor with RPE field names")
    constructor(
        title: String,
        composer: String,
        illust: String,
        chart: String,
        audioFile: String,
        offsetMs: Long = 0,
        difficulty: String? = null
    ) : this(
        name = title,
        composer = composer,
        charter = chart,
        song = audioFile,
        level = difficulty ?: "",
        illustration = illust,
        offsetMs = offsetMs.toDouble()
    )
}