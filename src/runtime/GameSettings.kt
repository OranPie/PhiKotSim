package runtime

import java.io.File
import java.util.Properties

/**
 * Global game settings
 *
 * Collects all configurable properties from scenes and overlays:
 * - Audio settings
 * - Display settings
 * - Gameplay settings
 * - UI settings
 * - Localization
 */
data class GameSettings(
    // === Audio Settings ===
    var masterVolume: Double = 1.0,
    var musicVolume: Double = 1.0,
    var effectsVolume: Double = 1.0,

    // === Display Settings ===
    var resolutionWidth: Int = 1920,
    var resolutionHeight: Int = 1080,
    var fullscreen: Boolean = false,
    var vsync: Boolean = true,
    var fps: Int = 60,

    // === Gameplay Settings ===
    var noteSpeed: Double = 1.0,
    var globalOffset: Double = 0.0, // ms
    var multiPressHighlight: Boolean = true, // 多押是否高亮
    var showParticles: Boolean = true,
    var showHitEffects: Boolean = true,

    // === UI Settings (Overlay Properties) ===
    // Judgment text animation
    var judgmentFadeDuration: Double = 500.0, // ms
    var judgmentScaleStart: Double = 1.2,
    var judgmentScaleEnd: Double = 1.0,

    // Combo animation
    var comboPulseDuration: Double = 200.0, // ms
    var comboPulseScale: Double = 1.3,

    // Score display
    var showScore: Boolean = true,
    var showCombo: Boolean = true,
    var showAccuracy: Boolean = true,
    var showJudgmentCounts: Boolean = true,

    // Detailed/Verbose UI
    var showDetailedInfo: Boolean = false, // Show FPS, note count, timing debug info

    // === Timing Settings ===
    var timingWindowPerfect: Double = 80.0, // ms
    var timingWindowGood: Double = 160.0, // ms

    // === Render Settings ===
    var noteScale: Double = 1.0,
    var judgeLineAlpha: Double = 1.0,
    var backgroundDim: Double = 0.5, // 0.0 = black, 1.0 = full brightness

    // === Localization ===
    var language: String = "en_US", // en_US, zh_CN, ja_JP, etc.

    // === Resource Pack ===
    var currentResourcePack: String = "default.zip"
) {
    /**
     * Save settings to file
     */
    fun save(file: File = File("settings.properties")) {
        val props = Properties()

        // Audio
        props.setProperty("audio.master", masterVolume.toString())
        props.setProperty("audio.music", musicVolume.toString())
        props.setProperty("audio.effects", effectsVolume.toString())

        // Display
        props.setProperty("display.width", resolutionWidth.toString())
        props.setProperty("display.height", resolutionHeight.toString())
        props.setProperty("display.fullscreen", fullscreen.toString())
        props.setProperty("display.vsync", vsync.toString())
        props.setProperty("display.fps", fps.toString())

        // Gameplay
        props.setProperty("gameplay.noteSpeed", noteSpeed.toString())
        props.setProperty("gameplay.offset", globalOffset.toString())
        props.setProperty("gameplay.multiPressHighlight", multiPressHighlight.toString())
        props.setProperty("gameplay.particles", showParticles.toString())
        props.setProperty("gameplay.hitEffects", showHitEffects.toString())

        // UI
        props.setProperty("ui.judgmentFadeDuration", judgmentFadeDuration.toString())
        props.setProperty("ui.judgmentScaleStart", judgmentScaleStart.toString())
        props.setProperty("ui.judgmentScaleEnd", judgmentScaleEnd.toString())
        props.setProperty("ui.comboPulseDuration", comboPulseDuration.toString())
        props.setProperty("ui.comboPulseScale", comboPulseScale.toString())
        props.setProperty("ui.showScore", showScore.toString())
        props.setProperty("ui.showCombo", showCombo.toString())
        props.setProperty("ui.showAccuracy", showAccuracy.toString())
        props.setProperty("ui.showJudgmentCounts", showJudgmentCounts.toString())
        props.setProperty("ui.showDetailedInfo", showDetailedInfo.toString())

        // Timing
        props.setProperty("timing.perfectWindow", timingWindowPerfect.toString())
        props.setProperty("timing.goodWindow", timingWindowGood.toString())

        // Render
        props.setProperty("render.noteScale", noteScale.toString())
        props.setProperty("render.judgeLineAlpha", judgeLineAlpha.toString())
        props.setProperty("render.backgroundDim", backgroundDim.toString())

        // Localization
        props.setProperty("locale.language", language)

        // Resource pack
        props.setProperty("resourcepack.current", currentResourcePack)

        file.outputStream().use { props.store(it, "PhiKotSim Settings") }
        println("Settings saved to ${file.absolutePath}")
    }

    /**
     * Load settings from file
     */
    fun load(file: File = File("settings.properties")): Boolean {
        if (!file.exists()) return false

        return try {
            val props = Properties()
            file.inputStream().use { props.load(it) }

            // Audio
            props.getProperty("audio.master")?.toDoubleOrNull()?.let { masterVolume = it }
            props.getProperty("audio.music")?.toDoubleOrNull()?.let { musicVolume = it }
            props.getProperty("audio.effects")?.toDoubleOrNull()?.let { effectsVolume = it }

            // Display
            props.getProperty("display.width")?.toIntOrNull()?.let { resolutionWidth = it }
            props.getProperty("display.height")?.toIntOrNull()?.let { resolutionHeight = it }
            props.getProperty("display.fullscreen")?.toBooleanStrictOrNull()?.let { fullscreen = it }
            props.getProperty("display.vsync")?.toBooleanStrictOrNull()?.let { vsync = it }
            props.getProperty("display.fps")?.toIntOrNull()?.let { fps = it }

            // Gameplay
            props.getProperty("gameplay.noteSpeed")?.toDoubleOrNull()?.let { noteSpeed = it }
            props.getProperty("gameplay.offset")?.toDoubleOrNull()?.let { globalOffset = it }
            props.getProperty("gameplay.multiPressHighlight")?.toBooleanStrictOrNull()?.let { multiPressHighlight = it }
            props.getProperty("gameplay.particles")?.toBooleanStrictOrNull()?.let { showParticles = it }
            props.getProperty("gameplay.hitEffects")?.toBooleanStrictOrNull()?.let { showHitEffects = it }

            // UI
            props.getProperty("ui.judgmentFadeDuration")?.toDoubleOrNull()?.let { judgmentFadeDuration = it }
            props.getProperty("ui.judgmentScaleStart")?.toDoubleOrNull()?.let { judgmentScaleStart = it }
            props.getProperty("ui.judgmentScaleEnd")?.toDoubleOrNull()?.let { judgmentScaleEnd = it }
            props.getProperty("ui.comboPulseDuration")?.toDoubleOrNull()?.let { comboPulseDuration = it }
            props.getProperty("ui.comboPulseScale")?.toDoubleOrNull()?.let { comboPulseScale = it }
            props.getProperty("ui.showScore")?.toBooleanStrictOrNull()?.let { showScore = it }
            props.getProperty("ui.showCombo")?.toBooleanStrictOrNull()?.let { showCombo = it }
            props.getProperty("ui.showAccuracy")?.toBooleanStrictOrNull()?.let { showAccuracy = it }
            props.getProperty("ui.showJudgmentCounts")?.toBooleanStrictOrNull()?.let { showJudgmentCounts = it }
            props.getProperty("ui.showDetailedInfo")?.toBooleanStrictOrNull()?.let { showDetailedInfo = it }

            // Timing
            props.getProperty("timing.perfectWindow")?.toDoubleOrNull()?.let { timingWindowPerfect = it }
            props.getProperty("timing.goodWindow")?.toDoubleOrNull()?.let { timingWindowGood = it }

            // Render
            props.getProperty("render.noteScale")?.toDoubleOrNull()?.let { noteScale = it }
            props.getProperty("render.judgeLineAlpha")?.toDoubleOrNull()?.let { judgeLineAlpha = it }
            props.getProperty("render.backgroundDim")?.toDoubleOrNull()?.let { backgroundDim = it }

            // Localization
            props.getProperty("locale.language")?.let { language = it }

            // Resource pack
            props.getProperty("resourcepack.current")?.let { currentResourcePack = it }

            println("Settings loaded from ${file.absolutePath}")
            true
        } catch (e: Exception) {
            println("Failed to load settings: ${e.message}")
            false
        }
    }

    companion object {
        /**
         * Create default settings
         */
        fun createDefault(): GameSettings = GameSettings()

        /**
         * Load or create default settings
         */
        fun loadOrDefault(file: File = File("settings.properties")): GameSettings {
            val settings = createDefault()
            settings.load(file)
            return settings
        }
    }
}
