package ui

import java.util.Properties
import java.io.File

/**
 * Localization (L10n) system for multi-language support
 *
 * Supports loading translations from properties files
 * Format: locale/en_US.properties, locale/zh_CN.properties, etc.
 */
object L10n {
    private var currentLocale = "en_US"
    private val translations = mutableMapOf<String, String>()
    private val fallbackTranslations = mutableMapOf<String, String>()

    /**
     * Initialize L10n system
     */
    fun init(locale: String = "en_US") {
        currentLocale = locale

        // Load fallback (English)
        loadTranslations("en_US", fallbackTranslations)

        // Load current locale
        loadTranslations(locale, translations)

        println("L10n initialized: $locale (${translations.size} translations)")
    }

    /**
     * Load translations from file
     *
     * Uses UTF-8 encoding to support CJK characters
     */
    private fun loadTranslations(locale: String, target: MutableMap<String, String>) {
        val file = File("locale/$locale.properties")

        if (!file.exists()) {
            println("⚠ Locale file not found: ${file.absolutePath}")
            return
        }

        try {
            val props = Properties()
            // Use UTF-8 reader instead of InputStream to support CJK characters
            file.reader(Charsets.UTF_8).use { reader ->
                props.load(reader)
            }

            props.forEach { key, value ->
                target[key.toString()] = value.toString()
            }

            println("✓ Loaded ${target.size} translations for $locale")
        } catch (e: Exception) {
            println("✗ Failed to load locale $locale: ${e.message}")
            e.printStackTrace()
        }
    }

    /**
     * Get translated string
     *
     * @param key Translation key
     * @param fallback Fallback text if key not found
     * @return Translated string
     */
    fun get(key: String, fallback: String = key): String {
        return translations[key] ?: fallbackTranslations[key] ?: fallback
    }

    /**
     * Get translated string with formatting
     *
     * @param key Translation key
     * @param args Format arguments
     * @return Formatted translated string
     */
    fun format(key: String, vararg args: Any): String {
        val template = get(key)
        return try {
            String.format(template, *args)
        } catch (e: Exception) {
            template
        }
    }

    /**
     * Set current locale
     */
    fun setLocale(locale: String) {
        if (locale == currentLocale) return

        currentLocale = locale
        translations.clear()
        loadTranslations(locale, translations)

        println("L10n locale changed to: $locale")
    }

    /**
     * Get current locale
     */
    fun getLocale(): String = currentLocale

    /**
     * Check if key exists
     */
    fun has(key: String): Boolean {
        return translations.containsKey(key) || fallbackTranslations.containsKey(key)
    }

    /**
     * Get all available locales
     */
    fun getAvailableLocales(): List<String> {
        val localeDir = File("locale")
        if (!localeDir.exists()) return listOf("en_US")

        return localeDir.listFiles { file ->
            file.isFile && file.extension == "properties"
        }?.map { it.nameWithoutExtension } ?: listOf("en_US")
    }
}

/**
 * Shorthand function for getting translations
 */
fun tr(key: String, fallback: String = key): String = L10n.get(key, fallback)

/**
 * Shorthand function for formatted translations
 */
fun trf(key: String, vararg args: Any): String = L10n.format(key, *args)

/**
 * Common translation keys
 */
object TranslationKeys {
    // Menu
    const val MENU_TITLE = "menu.title"
    const val IMPORT_CHART = "menu.import.chart"
    const val IMPORT_MUSIC = "menu.import.music"
    const val IMPORT_BG = "menu.import.bg"
    const val IMPORT_SONGPACK = "menu.import.songpack"
    const val SETTINGS = "menu.settings"
    const val PLAY = "menu.play"
    const val BACK = "menu.back"

    // Chart Info
    const val CHART_INFO = "chart.info"
    const val CHART_NAME = "chart.name"
    const val COMPOSER = "chart.composer"
    const val CHARTER = "chart.charter"
    const val DIFFICULTY = "chart.difficulty"
    const val MUSIC = "chart.music"
    const val BACKGROUND = "chart.background"

    // Gameplay
    const val SCORE = "game.score"
    const val COMBO = "game.combo"
    const val PERFECT = "game.perfect"
    const val GOOD = "game.good"
    const val MISS = "game.miss"
    const val ACCURACY = "game.accuracy"
    const val MAX_COMBO = "game.maxCombo"
    const val PAUSE = "game.pause"
    const val RESUME = "game.resume"

    // Settings
    const val SETTINGS_TITLE = "settings.title"
    const val AUDIO = "settings.audio"
    const val DISPLAY = "settings.display"
    const val GAMEPLAY = "settings.gameplay"
    const val UI = "settings.ui"
    const val TIMING = "settings.timing"
    const val RENDER = "settings.render"
    const val LANGUAGE = "settings.language"
    const val RESOURCE_PACK = "settings.resourcePack"

    // Audio Settings
    const val MASTER_VOLUME = "settings.audio.master"
    const val MUSIC_VOLUME = "settings.audio.music"
    const val EFFECTS_VOLUME = "settings.audio.effects"

    // Display Settings
    const val RESOLUTION = "settings.display.resolution"
    const val FULLSCREEN = "settings.display.fullscreen"
    const val VSYNC = "settings.display.vsync"
    const val TARGET_FPS = "settings.display.fps"

    // Gameplay Settings
    const val NOTE_SPEED = "settings.gameplay.noteSpeed"
    const val OFFSET = "settings.gameplay.offset"
    const val MULTI_PRESS_HL = "settings.gameplay.multiPressHL"
    const val SHOW_PARTICLES = "settings.gameplay.particles"
    const val SHOW_HIT_EFFECTS = "settings.gameplay.hitEffects"

    // UI Settings
    const val SHOW_SCORE = "settings.ui.showScore"
    const val SHOW_COMBO = "settings.ui.showCombo"
    const val SHOW_ACCURACY = "settings.ui.showAccuracy"
    const val SHOW_JUDGMENT_COUNTS = "settings.ui.showJudgmentCounts"
    const val SHOW_DETAILED_INFO = "settings.ui.showDetailedInfo"

    // Timing Settings
    const val PERFECT_WINDOW = "settings.timing.perfectWindow"
    const val GOOD_WINDOW = "settings.timing.goodWindow"

    // Render Settings
    const val NOTE_SCALE = "settings.render.noteScale"
    const val JUDGE_LINE_ALPHA = "settings.render.judgeLineAlpha"
    const val BACKGROUND_DIM = "settings.render.backgroundDim"

    // Resource Pack
    const val LOAD_PACK = "settings.loadPack"
    const val PREVIEW_PACK = "preview.pack"

    // Preview
    const val PREVIEW_TITLE = "preview.title"
    const val PREVIEW_NOTES = "preview.notes"
    const val PREVIEW_HITFX = "preview.hitfx"
    const val PREVIEW_LINE = "preview.line"

    // Common
    const val YES = "common.yes"
    const val NO = "common.no"
    const val OK = "common.ok"
    const val CANCEL = "common.cancel"
    const val APPLY = "common.apply"
    const val RESET = "common.reset"

    // Category Labels
    const val CATEGORY_AUDIO = "category.audio"
    const val CATEGORY_DISPLAY = "category.display"
    const val CATEGORY_GAMEPLAY = "category.gameplay"
    const val CATEGORY_UI = "category.ui"
    const val CATEGORY_TIMING = "category.timing"
    const val CATEGORY_RENDER = "category.render"
    const val CATEGORY_LANGUAGE = "category.language"
    const val CATEGORY_RESOURCEPACK = "category.resourcepack"

    // UI Text
    const val UI_NO_CHARTS_FOUND = "ui.noChartsFound"
    const val UI_IMPORT_SONGPACK_PROMPT = "ui.importSongPackPrompt"
    const val UI_SONGPACK_INFO = "ui.songPackInfo"
    const val UI_INSTRUCTIONS = "ui.instructions"
    const val UI_AVAILABLE_LANGUAGES = "ui.availableLanguages"
    const val UI_USE_ARROWS_TO_CHANGE = "ui.useArrowsToChange"
}
