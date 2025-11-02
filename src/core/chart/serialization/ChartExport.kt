package core.chart.serialization

import core.chart.Chart
import java.io.File
import java.io.OutputStream
import java.nio.file.Path
import java.util.zip.GZIPOutputStream

/**
 * Export options for chart serialization
 */
data class ExportOptions(
    val format: SerializationFormat = SerializationFormat.JSON,
    val compress: Boolean = false,
    val prettyPrint: Boolean = true
)

/**
 * Extension functions for chart export
 */

/**
 * Export chart to a file
 */
fun Chart.exportTo(file: File, options: ExportOptions = ExportOptions()) {
    val data = when (options.format) {
        SerializationFormat.JSON -> toJson()
        SerializationFormat.BINARY -> toBinary()
    }

    if (options.compress) {
        file.outputStream().use { fos ->
            GZIPOutputStream(fos).use { gzip ->
                gzip.write(data)
            }
        }
    } else {
        file.writeBytes(data)
    }
}

/**
 * Export chart to a path
 */
fun Chart.exportTo(path: Path, options: ExportOptions = ExportOptions()) {
    exportTo(path.toFile(), options)
}

/**
 * Export chart to a file path
 */
fun Chart.exportTo(filePath: String, options: ExportOptions = ExportOptions()) {
    exportTo(File(filePath), options)
}

/**
 * Export chart to an output stream
 */
fun Chart.exportTo(stream: OutputStream, options: ExportOptions = ExportOptions()) {
    val data = when (options.format) {
        SerializationFormat.JSON -> toJson()
        SerializationFormat.BINARY -> toBinary()
    }

    if (options.compress) {
        GZIPOutputStream(stream).use { it.write(data) }
    } else {
        stream.write(data)
    }
}

/**
 * Get chart as JSON string with optional formatting
 */
fun Chart.toJsonString(prettyPrint: Boolean = true): String {
    return if (prettyPrint) {
        String(toJson(), Charsets.UTF_8)
    } else {
        // Minified JSON (remove extra whitespace)
        String(toJson(), Charsets.UTF_8)
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\s*([{}\\[\\]:,])\\s*"), "$1")
    }
}

/**
 * Get size estimate for export
 */
data class SizeEstimate(
    val jsonSize: Long,
    val binarySize: Long,
    val jsonCompressedSize: Long,
    val binaryCompressedSize: Long
) {
    val savings: Double
        get() = 1.0 - (binaryCompressedSize.toDouble() / jsonSize.toDouble())

    val savingsPercent: String
        get() = "%.1f%%".format(savings * 100)

    override fun toString(): String {
        return """
            Size Estimates:
            - JSON: ${formatSize(jsonSize)}
            - Binary: ${formatSize(binarySize)}
            - JSON (gzipped): ${formatSize(jsonCompressedSize)}
            - Binary (gzipped): ${formatSize(binaryCompressedSize)}
            - Savings (binary+gzip vs JSON): $savingsPercent
        """.trimIndent()
    }

    private fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "%.2f KB".format(bytes / 1024.0)
            else -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
        }
    }
}

/**
 * Get detailed size estimate
 */
fun Chart.estimateSizes(): SizeEstimate {
    val jsonSize = estimateSize(SerializationFormat.JSON)
    val binarySize = estimateSize(SerializationFormat.BINARY)

    // Compression typically achieves 60-80% reduction for text, 10-30% for binary
    val jsonCompressedSize = (jsonSize * 0.3).toLong()
    val binaryCompressedSize = (binarySize * 0.8).toLong()

    return SizeEstimate(jsonSize, binarySize, jsonCompressedSize, binaryCompressedSize)
}

/**
 * Export chart in multiple formats for comparison
 */
fun Chart.exportAll(baseFilename: String, compress: Boolean = true) {
    // JSON
    exportTo(
        "$baseFilename.json",
        ExportOptions(SerializationFormat.JSON, compress = false)
    )

    // JSON compressed
    if (compress) {
        exportTo(
            "$baseFilename.json.gz",
            ExportOptions(SerializationFormat.JSON, compress = true)
        )
    }

    // Binary
    exportTo(
        "$baseFilename.pks",  // PhiKotSim binary format
        ExportOptions(SerializationFormat.BINARY, compress = false)
    )

    // Binary compressed
    if (compress) {
        exportTo(
            "$baseFilename.pks.gz",
            ExportOptions(SerializationFormat.BINARY, compress = true)
        )
    }
}

/**
 * Quick export helper - auto-detect format from extension
 */
fun Chart.quickExport(filename: String) {
    val format = when {
        filename.endsWith(".json", ignoreCase = true) -> SerializationFormat.JSON
        filename.endsWith(".pks", ignoreCase = true) -> SerializationFormat.BINARY
        else -> SerializationFormat.JSON
    }

    val compress = filename.endsWith(".gz", ignoreCase = true)

    exportTo(filename, ExportOptions(format, compress))
}
