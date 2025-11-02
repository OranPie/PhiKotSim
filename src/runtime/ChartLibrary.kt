package runtime

import core.chart.Chart
import io.ChartParser
import io.ChartFormat
import io.ChartFormatDetector
import java.io.File
import java.util.UUID

/**
 * Chart entry in library
 */
data class ChartEntry(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val composer: String,
    val charter: String,
    val difficulty: String = "Unknown",
    val level: String = "?",
    val chartFile: File,
    val musicFile: File? = null,
    val backgroundFile: File? = null,
    val chart: Chart? = null // Lazy-loaded
) {
    /**
     * Load chart data
     */
    fun loadChart(): Chart? {
        if (chart != null) return chart

        return try {
            ChartParser.parseAuto(chartFile)
        } catch (e: Exception) {
            println("Error loading chart ${chartFile.name}: ${e.message}")
            null
        }
    }
}

/**
 * Chart library manager
 *
 * Manages imported charts, backgrounds, and music files
 */
class ChartLibrary {
    private val charts = mutableListOf<ChartEntry>()
    private val chartDirectory = File("charts")
    private val musicDirectory = File("music")
    private val backgroundDirectory = File("backgrounds")

    init {
        // Create directories if they don't exist
        chartDirectory.mkdirs()
        musicDirectory.mkdirs()
        backgroundDirectory.mkdirs()

        // Load existing charts
        loadChartsFromDirectory()
    }

    /**
     * Load all charts from charts directory
     */
    fun loadChartsFromDirectory() {
        charts.clear()

        chartDirectory.listFiles { file ->
            file.isFile && (file.extension == "json")
        }?.forEach { file ->
            try {
                val chart = ChartParser.parseAuto(file)

                // Try to find matching music and background
                val baseName = file.nameWithoutExtension.removeSuffix(".rpe")
                val musicFile = findMusicFile(baseName)
                val bgFile = findBackgroundFile(baseName)

                val entry = ChartEntry(
                    name = chart.meta.name,
                    composer = chart.meta.composer,
                    charter = chart.meta.charter,
                    difficulty = chart.meta.level,
                    level = chart.meta.level,
                    chartFile = file,
                    musicFile = musicFile,
                    backgroundFile = bgFile,
                    chart = chart
                )

                charts.add(entry)
            } catch (e: Exception) {
                println("Failed to load chart ${file.name}: ${e.message}")
            }
        }

        println("Loaded ${charts.size} charts from library")
    }

    /**
     * Import chart from file
     */
    fun importChart(file: File): Boolean {
        return try {
            val destFile = File(chartDirectory, file.name)
            file.copyTo(destFile, overwrite = true)
            loadChartsFromDirectory() // Reload library
            true
        } catch (e: Exception) {
            println("Failed to import chart: ${e.message}")
            false
        }
    }

    /**
     * Import music file
     */
    fun importMusic(file: File): Boolean {
        return try {
            val destFile = File(musicDirectory, file.name)
            file.copyTo(destFile, overwrite = true)
            true
        } catch (e: Exception) {
            println("Failed to import music: ${e.message}")
            false
        }
    }

    /**
     * Import background file
     */
    fun importBackground(file: File): Boolean {
        return try {
            val destFile = File(backgroundDirectory, file.name)
            file.copyTo(destFile, overwrite = true)
            true
        } catch (e: Exception) {
            println("Failed to import background: ${e.message}")
            false
        }
    }

    /**
     * Import a complete song pack (folder containing chart + music + background)
     *
     * Expected folder structure:
     * - One chart file (*.json)
     * - One music file (*.mp3, *.ogg, *.wav)
     * - One background image (*.png, *.jpg, *.jpeg)
     *
     * @param folder Directory containing the song pack files
     * @return true if import successful
     */
    fun importSongPack(folder: File): Boolean {
        if (!folder.isDirectory) {
            println("Error: Selected path is not a directory")
            return false
        }

        return try {
            // Find chart file
            val chartFile = folder.listFiles { file ->
                file.isFile && file.extension == "json"
            }?.firstOrNull()

            if (chartFile == null) {
                println("Error: No chart file found in ${folder.name}")
                return false
            }

            // Find music file
            val musicFile = folder.listFiles { file ->
                file.isFile && file.extension in listOf("mp3", "ogg", "wav")
            }?.firstOrNull()

            // Find background file
            val bgFile = folder.listFiles { file ->
                file.isFile && file.extension in listOf("png", "jpg", "jpeg")
            }?.firstOrNull()

            // Import chart
            val chartDest = File(chartDirectory, chartFile.name)
            chartFile.copyTo(chartDest, overwrite = true)
            println("Imported chart: ${chartFile.name}")

            // Import music if present
            if (musicFile != null) {
                val musicDest = File(musicDirectory, musicFile.name)
                musicFile.copyTo(musicDest, overwrite = true)
                println("Imported music: ${musicFile.name}")
            } else {
                println("Warning: No music file found")
            }

            // Import background if present
            if (bgFile != null) {
                val bgDest = File(backgroundDirectory, bgFile.name)
                bgFile.copyTo(bgDest, overwrite = true)
                println("Imported background: ${bgFile.name}")
            } else {
                println("Warning: No background file found")
            }

            // Reload library
            loadChartsFromDirectory()
            println("Song pack imported successfully: ${folder.name}")
            true
        } catch (e: Exception) {
            println("Failed to import song pack: ${e.message}")
            e.printStackTrace()
            false
        }
    }

    /**
     * Get all charts
     */
    fun getAllCharts(): List<ChartEntry> = charts.toList()

    /**
     * Get chart by ID
     */
    fun getChartById(id: UUID): ChartEntry? = charts.find { it.id == id }

    /**
     * Get chart by index
     */
    fun getChartByIndex(index: Int): ChartEntry? {
        return if (index in charts.indices) charts[index] else null
    }

    /**
     * Get chart count
     */
    fun getChartCount(): Int = charts.size

    /**
     * Find music file for chart
     */
    private fun findMusicFile(baseName: String): File? {
        val extensions = listOf("mp3", "ogg", "wav")
        for (ext in extensions) {
            val file = File(musicDirectory, "$baseName.$ext")
            if (file.exists()) return file
        }
        return null
    }

    /**
     * Find background file for chart
     */
    private fun findBackgroundFile(baseName: String): File? {
        val extensions = listOf("png", "jpg", "jpeg")
        for (ext in extensions) {
            val file = File(backgroundDirectory, "$baseName.$ext")
            if (file.exists()) return file
        }
        return null
    }

    /**
     * Delete chart
     */
    fun deleteChart(id: UUID): Boolean {
        val entry = getChartById(id) ?: return false
        entry.chartFile.delete()
        charts.remove(entry)
        return true
    }

    /**
     * Clear all charts
     */
    fun clearAll() {
        charts.clear()
    }
}
