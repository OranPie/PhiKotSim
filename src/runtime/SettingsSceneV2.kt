package runtime

import core.resource.ResourceManager
import render.lwjgl.LWJGLGameRenderer
import render.lwjgl.LWJGLRenderer
import render.api.TextAlignment
import ui.InputEvent
import ui.L10n
import ui.tr
import ui.TranslationKeys
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

/**
 * Enhanced Settings Scene with full GameSettings support
 *
 * Categories:
 * - Audio (Master, Music, Effects volumes)
 * - Display (Resolution, Fullscreen, V-Sync, FPS)
 * - Gameplay (Note Speed, Offset, Multi-Press HL, Particles, Hit Effects)
 * - UI (Judgment/Combo animations, Display toggles)
 * - Timing (Perfect/Good windows)
 * - Render (Note Scale, Judge Line Alpha, Background Dim)
 * - Localization (Language selection)
 * - Resource Pack (Load pack, Preview)
 */
class SettingsSceneV2(
    private val settings: GameSettings,
    private val resourceManager: ResourceManager,
    private val renderer: LWJGLRenderer,
    private val onBack: () -> Unit,
    private val onPreviewPack: () -> Unit
) : Scene {

    private var selectedCategory = 0
    private var selectedSetting = 0

    // Cached screen dimensions for input handling
    private var cachedScreenWidth = 1920
    private var cachedScreenHeight = 1080

    private fun getCategories() = listOf(
        tr(TranslationKeys.CATEGORY_AUDIO, "Audio"),
        tr(TranslationKeys.CATEGORY_DISPLAY, "Display"),
        tr(TranslationKeys.CATEGORY_GAMEPLAY, "Gameplay"),
        tr(TranslationKeys.CATEGORY_UI, "UI"),
        tr(TranslationKeys.CATEGORY_TIMING, "Timing"),
        tr(TranslationKeys.CATEGORY_RENDER, "Render"),
        tr(TranslationKeys.CATEGORY_LANGUAGE, "Language"),
        tr(TranslationKeys.CATEGORY_RESOURCEPACK, "Resource Pack")
    )

    override fun onEnter() {
        // Load settings
        settings.load()
    }

    override fun onExit() {
        // Save settings
        settings.save()
    }

    override fun update(deltaMs: Double) {
    }

    override fun render(renderer: LWJGLRenderer, gameRenderer: LWJGLGameRenderer) {
        val (screenWidth, screenHeight) = renderer.getWindowSize()

        // Cache screen dimensions for input handling
        cachedScreenWidth = screenWidth
        cachedScreenHeight = screenHeight

        gameRenderer.begin()

        // Background
        gameRenderer.renderRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), 0xFF1a1a1a.toInt())

        // Title
        gameRenderer.renderText(
            text = tr(TranslationKeys.SETTINGS_TITLE, "Settings"),
            x = screenWidth / 2f,
            y = screenHeight - 80f,
            size = 48f,
            color = 0xFFFFFFFF.toInt(),
            alignment = TextAlignment.CENTER
        )

        // Category tabs (left side)
        renderCategories(gameRenderer, screenWidth, screenHeight)

        // Settings panel (right side)
        renderSettingsPanel(gameRenderer, screenWidth, screenHeight)

        // Back button
        renderButton(gameRenderer, tr(TranslationKeys.BACK, "BACK"), 50f, 50f, 150f, 60f, 0xFFFF5722.toInt())

        gameRenderer.end()
    }

    private fun renderCategories(gameRenderer: LWJGLGameRenderer, screenWidth: Int, screenHeight: Int) {
        val categoryX = 50f
        var categoryY = screenHeight - 200f
        val categoryWidth = 250f
        val categoryHeight = 50f
        val spacing = 10f

        val categories = getCategories()
        categories.forEachIndexed { index, category ->
            val isSelected = index == selectedCategory
            val bgColor = if (isSelected) 0xFF3F51B5.toInt() else 0xFF2d2d2d.toInt()
            val textColor = if (isSelected) 0xFFFFFFFF.toInt() else 0xFFAAAAAA.toInt()

            gameRenderer.renderRect(categoryX, categoryY, categoryWidth, categoryHeight, bgColor)
            gameRenderer.renderRectOutline(categoryX, categoryY, categoryWidth, categoryHeight, 2f, 0xFF555555.toInt())

            gameRenderer.renderText(
                text = category,
                x = categoryX + categoryWidth / 2,
                y = categoryY + categoryHeight / 2,
                size = 20f,
                color = textColor,
                alignment = TextAlignment.CENTER
            )

            categoryY -= categoryHeight + spacing
        }
    }

    private fun renderSettingsPanel(gameRenderer: LWJGLGameRenderer, screenWidth: Int, screenHeight: Int) {
        val panelX = 350f
        val panelY = 100f
        val panelWidth = (screenWidth - 400).toFloat()
        val panelHeight = (screenHeight - 200).toFloat()

        // Panel background
        gameRenderer.renderRect(panelX, panelY, panelWidth, panelHeight, 0xFF2d2d2d.toInt())
        gameRenderer.renderRectOutline(panelX, panelY, panelWidth, panelHeight, 2f, 0xFF555555.toInt())

        // Render settings based on category
        var currentY = panelY + panelHeight - 80f

        when (selectedCategory) {
            0 -> renderAudioSettings(gameRenderer, panelX, currentY, panelWidth)
            1 -> renderDisplaySettings(gameRenderer, panelX, currentY, panelWidth)
            2 -> renderGameplaySettings(gameRenderer, panelX, currentY, panelWidth)
            3 -> renderUISettings(gameRenderer, panelX, currentY, panelWidth)
            4 -> renderTimingSettings(gameRenderer, panelX, currentY, panelWidth)
            5 -> renderRenderSettings(gameRenderer, panelX, currentY, panelWidth)
            6 -> renderLanguageSettings(gameRenderer, panelX, currentY, panelWidth)
            7 -> renderResourcePackSettings(gameRenderer, panelX, currentY, panelWidth)
        }

        // Instructions
        gameRenderer.renderText(
            text = tr(TranslationKeys.UI_INSTRUCTIONS, "Arrow Keys: Navigate  |  Left/Right: Adjust  |  Enter: Activate"),
            x = panelX + panelWidth / 2,
            y = 80f,
            size = 18f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.CENTER
        )
    }

    private fun renderAudioSettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val spacing = 100f

        renderSlider(gameRenderer, tr(TranslationKeys.MASTER_VOLUME, "Master Volume"), settings.masterVolume, x, y, width, selectedSetting == 0)
        y -= spacing

        renderSlider(gameRenderer, tr(TranslationKeys.MUSIC_VOLUME, "Music Volume"), settings.musicVolume, x, y, width, selectedSetting == 1)
        y -= spacing

        renderSlider(gameRenderer, tr(TranslationKeys.EFFECTS_VOLUME, "Effects Volume"), settings.effectsVolume, x, y, width, selectedSetting == 2)
    }

    private fun renderDisplaySettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val spacing = 80f

        // Resolution
        renderTextSetting(gameRenderer, tr(TranslationKeys.RESOLUTION, "Resolution"), "${settings.resolutionWidth}x${settings.resolutionHeight}", x, y, width, selectedSetting == 0)
        y -= spacing

        // Fullscreen
        renderToggle(gameRenderer, tr(TranslationKeys.FULLSCREEN, "Fullscreen"), settings.fullscreen, x, y, width, selectedSetting == 1)
        y -= spacing

        // V-Sync
        renderToggle(gameRenderer, tr(TranslationKeys.VSYNC, "V-Sync"), settings.vsync, x, y, width, selectedSetting == 2)
        y -= spacing

        // FPS
        renderTextSetting(gameRenderer, tr(TranslationKeys.TARGET_FPS, "Target FPS"), "${settings.fps}", x, y, width, selectedSetting == 3)
    }

    private fun renderGameplaySettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val spacing = 100f

        renderSlider(gameRenderer, tr(TranslationKeys.NOTE_SPEED, "Note Speed"), settings.noteSpeed, x, y, width, selectedSetting == 0)
        y -= spacing

        renderSlider(gameRenderer, tr(TranslationKeys.OFFSET, "Global Offset"), settings.globalOffset / 100.0, x, y, width, selectedSetting == 1)
        y -= spacing

        renderToggle(gameRenderer, tr(TranslationKeys.MULTI_PRESS_HL, "Multi-Press Highlight"), settings.multiPressHighlight, x, y, width, selectedSetting == 2)
        y -= spacing

        renderToggle(gameRenderer, tr(TranslationKeys.SHOW_PARTICLES, "Show Particles"), settings.showParticles, x, y, width, selectedSetting == 3)
        y -= spacing

        renderToggle(gameRenderer, tr(TranslationKeys.SHOW_HIT_EFFECTS, "Show Hit Effects"), settings.showHitEffects, x, y, width, selectedSetting == 4)
    }

    private fun renderUISettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val spacing = 80f

        renderToggle(gameRenderer, tr(TranslationKeys.SHOW_SCORE, "Show Score"), settings.showScore, x, y, width, selectedSetting == 0)
        y -= spacing

        renderToggle(gameRenderer, tr(TranslationKeys.SHOW_COMBO, "Show Combo"), settings.showCombo, x, y, width, selectedSetting == 1)
        y -= spacing

        renderToggle(gameRenderer, tr(TranslationKeys.SHOW_ACCURACY, "Show Accuracy"), settings.showAccuracy, x, y, width, selectedSetting == 2)
        y -= spacing

        renderToggle(gameRenderer, tr(TranslationKeys.SHOW_JUDGMENT_COUNTS, "Show Judgment Counts"), settings.showJudgmentCounts, x, y, width, selectedSetting == 3)
        y -= spacing

        renderToggle(gameRenderer, tr(TranslationKeys.SHOW_DETAILED_INFO, "Show Detailed Info"), settings.showDetailedInfo, x, y, width, selectedSetting == 4)
    }

    private fun renderTimingSettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val spacing = 100f

        renderSlider(gameRenderer, tr(TranslationKeys.PERFECT_WINDOW, "Perfect Window (ms)"), settings.timingWindowPerfect / 200.0, x, y, width, selectedSetting == 0)
        y -= spacing

        renderSlider(gameRenderer, tr(TranslationKeys.GOOD_WINDOW, "Good Window (ms)"), settings.timingWindowGood / 400.0, x, y, width, selectedSetting == 1)
    }

    private fun renderRenderSettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val spacing = 100f

        renderSlider(gameRenderer, tr(TranslationKeys.NOTE_SCALE, "Note Scale"), settings.noteScale, x, y, width, selectedSetting == 0)
        y -= spacing

        renderSlider(gameRenderer, tr(TranslationKeys.JUDGE_LINE_ALPHA, "Judge Line Alpha"), settings.judgeLineAlpha, x, y, width, selectedSetting == 1)
        y -= spacing

        renderSlider(gameRenderer, tr(TranslationKeys.BACKGROUND_DIM, "Background Dim"), settings.backgroundDim, x, y, width, selectedSetting == 2)
    }

    private fun renderLanguageSettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val availableLocales = L10n.getAvailableLocales()
        val currentIndex = availableLocales.indexOf(settings.language).coerceAtLeast(0)
        val currentLocale = if (currentIndex >= 0) availableLocales[currentIndex] else "en_US"

        // Current language setting
        renderTextSetting(gameRenderer, tr(TranslationKeys.LANGUAGE, "Language"), currentLocale, x, y, width, selectedSetting == 0)
        y -= 80f

        // Locale name mapping for better display
        val localeNames = mapOf(
            "en_US" to "English (US)",
            "zh_CN" to "简体中文",
            "zh_TW" to "繁體中文",
            "ja_JP" to "日本語",
            "ko_KR" to "한국어",
            "fr_FR" to "Français",
            "de_DE" to "Deutsch",
            "es_ES" to "Español",
            "ru_RU" to "Русский"
        )

        // Show available locales with friendly names
        gameRenderer.renderText(
            text = tr(TranslationKeys.UI_AVAILABLE_LANGUAGES, "Available Languages:"),
            x = x + width / 2,
            y = y,
            size = 20f,
            color = 0xFFAAAAAA.toInt(),
            alignment = TextAlignment.CENTER
        )
        y -= 40f

        availableLocales.forEachIndexed { index, locale ->
            val localeName = localeNames[locale] ?: locale
            val isSelected = index == currentIndex
            val color = if (isSelected) 0xFF4CAF50.toInt() else 0xFF888888.toInt()

            gameRenderer.renderText(
                text = if (isSelected) "► $localeName" else "  $localeName",
                x = x + width / 2,
                y = y,
                size = 18f,
                color = color,
                alignment = TextAlignment.CENTER
            )
            y -= 35f
        }

        // Instructions
        y -= 20f
        gameRenderer.renderText(
            text = tr(TranslationKeys.UI_USE_ARROWS_TO_CHANGE, "Use Left/Right arrows to change language"),
            x = x + width / 2,
            y = y,
            size = 16f,
            color = 0xFF666666.toInt(),
            alignment = TextAlignment.CENTER
        )
    }

    private fun renderResourcePackSettings(gameRenderer: LWJGLGameRenderer, x: Float, startY: Float, width: Float) {
        var y = startY
        val meta = resourceManager.getMeta()
        val packName = meta?.name ?: "None"

        renderTextSetting(gameRenderer, tr(TranslationKeys.RESOURCE_PACK, "Resource Pack"), packName, x, y, width, false)
        y -= 80f

        // Load Pack button
        renderButton(gameRenderer, tr(TranslationKeys.LOAD_PACK, "Load Pack"), x + 50f, y, 200f, 50f, if (selectedSetting == 0) 0xFF4CAF50.toInt() else 0xFF2196F3.toInt())

        // Preview button
        renderButton(gameRenderer, tr(TranslationKeys.PREVIEW_PACK, "Preview Pack"), x + width - 250f, y, 200f, 50f, if (selectedSetting == 1) 0xFF4CAF50.toInt() else 0xFF9C27B0.toInt())
    }

    private fun renderSlider(gameRenderer: LWJGLGameRenderer, label: String, value: Double, x: Float, y: Float, width: Float, isSelected: Boolean) {
        val labelColor = if (isSelected) 0xFFFFD700.toInt() else 0xFFFFFFFF.toInt()

        gameRenderer.renderText(text = label, x = x + 50f, y = y + 20f, size = 20f, color = labelColor, alignment = TextAlignment.LEFT)
        gameRenderer.renderText(text = String.format("%.0f%%", value * 100), x = x + width - 50f, y = y + 20f, size = 20f, color = labelColor, alignment = TextAlignment.RIGHT)

        // Slider
        gameRenderer.renderRect(x = x + 50f, y = y - 15f, width = width - 100f, height = 10f, color = 0xFF555555.toInt())
        gameRenderer.renderRect(x = x + 50f, y = y - 15f, width = ((width - 100f) * value).toFloat(), height = 10f, color = if (isSelected) 0xFF4CAF50.toInt() else 0xFF2196F3.toInt())

        val handleX = x + 50f + ((width - 100f) * value).toFloat()
        gameRenderer.renderRect(x = handleX - 5f, y = y - 20f, width = 10f, height = 20f, color = 0xFFFFFFFF.toInt())
    }

    private fun renderToggle(gameRenderer: LWJGLGameRenderer, label: String, value: Boolean, x: Float, y: Float, width: Float, isSelected: Boolean) {
        val labelColor = if (isSelected) 0xFFFFD700.toInt() else 0xFFFFFFFF.toInt()

        gameRenderer.renderText(text = label, x = x + 50f, y = y, size = 20f, color = labelColor, alignment = TextAlignment.LEFT)

        val toggleText = if (value) tr(TranslationKeys.YES, "Yes") else tr(TranslationKeys.NO, "No")
        val toggleColor = if (value) 0xFF4CAF50.toInt() else 0xFFFF5722.toInt()

        gameRenderer.renderText(text = toggleText, x = x + width - 50f, y = y, size = 20f, color = toggleColor, alignment = TextAlignment.RIGHT)
    }

    private fun renderTextSetting(gameRenderer: LWJGLGameRenderer, label: String, value: String, x: Float, y: Float, width: Float, isSelected: Boolean) {
        val labelColor = if (isSelected) 0xFFFFD700.toInt() else 0xFFFFFFFF.toInt()

        gameRenderer.renderText(text = label, x = x + 50f, y = y, size = 20f, color = labelColor, alignment = TextAlignment.LEFT)
        gameRenderer.renderText(text = value, x = x + width - 50f, y = y, size = 20f, color = 0xFFAAAAAA.toInt(), alignment = TextAlignment.RIGHT)
    }

    private fun renderButton(gameRenderer: LWJGLGameRenderer, text: String, x: Float, y: Float, width: Float, height: Float, color: Int) {
        gameRenderer.renderRect(x, y, width, height, color)
        gameRenderer.renderRectOutline(x, y, width, height, 2f, 0xFFFFFFFF.toInt())
        gameRenderer.renderText(text = text, x = x + width / 2, y = y + height / 2, size = 20f, color = 0xFFFFFFFF.toInt(), alignment = TextAlignment.CENTER)
    }

    override fun onInput(event: InputEvent): Boolean {
        when (event) {
            is InputEvent.KeyPress -> {
                when (event.keyCode) {
                    265 -> { // Up - navigate settings
                        val maxSettings = getMaxSettingsForCategory()
                        selectedSetting = (selectedSetting - 1 + maxSettings) % maxSettings
                        return true
                    }
                    264 -> { // Down
                        val maxSettings = getMaxSettingsForCategory()
                        selectedSetting = (selectedSetting + 1) % maxSettings
                        return true
                    }
                    263 -> { // Left
                        adjustSetting(-0.05)
                        return true
                    }
                    262 -> { // Right
                        adjustSetting(0.05)
                        return true
                    }
                    257 -> { // Enter
                        activateSetting()
                        return true
                    }
                    256 -> { // ESC
                        onBack()
                        return true
                    }
                    // Tab to switch categories
                    258 -> {
                        selectedCategory = (selectedCategory + 1) % getCategories().size
                        selectedSetting = 0
                        return true
                    }
                }
            }
            is InputEvent.MousePress -> {
                // Back button
                if (isPointInRect(event.x.toFloat(), event.y.toFloat(), 50f, 50f, 150f, 60f)) {
                    onBack()
                    return true
                }

                // Resource Pack buttons (check before category clicks so they always work)
                if (checkResourcePackButtons(event.x.toFloat(), event.y.toFloat())) {
                    return true
                }

                // Category clicks
                if (checkCategoryClick(event.x.toFloat(), event.y.toFloat())) {
                    return true
                }
            }
            else -> {}
        }
        return false
    }

    private fun getMaxSettingsForCategory(): Int {
        return when (selectedCategory) {
            0 -> 3  // Audio
            1 -> 4  // Display
            2 -> 5  // Gameplay
            3 -> 5  // UI (added Show Detailed Info)
            4 -> 2  // Timing
            5 -> 3  // Render
            6 -> 1  // Language
            7 -> 2  // Resource Pack
            else -> 1
        }
    }

    private fun adjustSetting(delta: Double) {
        when (selectedCategory) {
            0 -> adjustAudioSetting(delta)
            1 -> adjustDisplaySetting(delta)
            2 -> adjustGameplaySetting(delta)
            3 -> adjustUISetting(delta)
            4 -> adjustTimingSetting(delta)
            5 -> adjustRenderSetting(delta)
            6 -> adjustLanguageSetting(if (delta > 0) 1 else -1)
        }
    }

    private fun adjustAudioSetting(delta: Double) {
        when (selectedSetting) {
            0 -> settings.masterVolume = (settings.masterVolume + delta).coerceIn(0.0, 1.0)
            1 -> settings.musicVolume = (settings.musicVolume + delta).coerceIn(0.0, 1.0)
            2 -> settings.effectsVolume = (settings.effectsVolume + delta).coerceIn(0.0, 1.0)
        }
    }

    private fun adjustDisplaySetting(delta: Double) {
        when (selectedSetting) {
            0 -> {
                // Resolution - cycle through common resolutions
                val resolutions = listOf(
                    1920 to 1080,
                    1600 to 900,
                    1366 to 768,
                    1280 to 720
                )
                val currentIndex = resolutions.indexOfFirst { it.first == settings.resolutionWidth && it.second == settings.resolutionHeight }
                val newIndex = if (delta > 0) {
                    (currentIndex + 1) % resolutions.size
                } else {
                    (currentIndex - 1 + resolutions.size) % resolutions.size
                }
                settings.resolutionWidth = resolutions[newIndex].first
                settings.resolutionHeight = resolutions[newIndex].second
                // Apply resolution change immediately
                renderer.setWindowSize(settings.resolutionWidth, settings.resolutionHeight)
            }
            1 -> {
                settings.fullscreen = !settings.fullscreen
                // Apply fullscreen change immediately
                renderer.setFullscreen(settings.fullscreen)
            }
            2 -> {
                settings.vsync = !settings.vsync
                // Apply vsync change immediately
                renderer.setVSync(settings.vsync)
            }
            3 -> {
                // FPS - cycle through common values
                val fpsValues = listOf(30, 60, 120, 144, 240)
                val currentIndex = fpsValues.indexOf(settings.fps).coerceAtLeast(0)
                val newIndex = if (delta > 0) {
                    (currentIndex + 1) % fpsValues.size
                } else {
                    (currentIndex - 1 + fpsValues.size) % fpsValues.size
                }
                settings.fps = fpsValues[newIndex]
                // Note: FPS is handled by the main loop, not directly applied here
            }
        }
    }

    private fun adjustGameplaySetting(delta: Double) {
        when (selectedSetting) {
            0 -> settings.noteSpeed = (settings.noteSpeed + delta).coerceIn(0.5, 2.0)
            1 -> settings.globalOffset = (settings.globalOffset + delta * 10).coerceIn(-100.0, 100.0)
            2 -> settings.multiPressHighlight = !settings.multiPressHighlight
            3 -> settings.showParticles = !settings.showParticles
            4 -> settings.showHitEffects = !settings.showHitEffects
        }
    }

    private fun adjustUISetting(delta: Double) {
        when (selectedSetting) {
            0 -> settings.showScore = !settings.showScore
            1 -> settings.showCombo = !settings.showCombo
            2 -> settings.showAccuracy = !settings.showAccuracy
            3 -> settings.showJudgmentCounts = !settings.showJudgmentCounts
            4 -> settings.showDetailedInfo = !settings.showDetailedInfo
        }
    }

    private fun adjustTimingSetting(delta: Double) {
        when (selectedSetting) {
            0 -> settings.timingWindowPerfect = (settings.timingWindowPerfect + delta * 20).coerceIn(40.0, 160.0)
            1 -> settings.timingWindowGood = (settings.timingWindowGood + delta * 40).coerceIn(80.0, 320.0)
        }
    }

    private fun adjustRenderSetting(delta: Double) {
        when (selectedSetting) {
            0 -> settings.noteScale = (settings.noteScale + delta).coerceIn(0.5, 2.0)
            1 -> settings.judgeLineAlpha = (settings.judgeLineAlpha + delta).coerceIn(0.0, 1.0)
            2 -> settings.backgroundDim = (settings.backgroundDim + delta).coerceIn(0.0, 1.0)
        }
    }

    private fun adjustLanguageSetting(direction: Int) {
        val locales = L10n.getAvailableLocales()
        val currentIndex = locales.indexOf(settings.language).coerceAtLeast(0)
        val newIndex = (currentIndex + direction + locales.size) % locales.size
        settings.language = locales[newIndex]
        L10n.setLocale(settings.language)
    }

    private fun activateSetting() {
        if (selectedCategory == 7) { // Resource Pack
            when (selectedSetting) {
                0 -> loadResourcePack()
                1 -> onPreviewPack()
            }
        }
    }

    private fun loadResourcePack() {
        // Run file chooser in background thread to avoid freezing the render loop
        Thread {
            try {
                val chooser = JFileChooser()
                chooser.dialogTitle = "Load Resource Pack"
                chooser.fileFilter = FileNameExtensionFilter("Resource Pack Files (*.zip)", "zip")
                chooser.currentDirectory = File("packs")

                val result = chooser.showOpenDialog(null)

                if (result == JFileChooser.APPROVE_OPTION) {
                    val file = chooser.selectedFile
                    val success = resourceManager.loadPack(file)

                    if (success) {
                        settings.currentResourcePack = file.name
                        println("Loaded resource pack: ${file.name}")
                    } else {
                        println("Failed to load resource pack")
                    }
                }
            } catch (e: Exception) {
                println("Error loading resource pack: ${e.message}")
                e.printStackTrace()
            }
        }.start()
    }

    private fun checkCategoryClick(mouseX: Float, mouseY: Float): Boolean {
        val categoryX = 50f
        var categoryY = cachedScreenHeight - 200f
        val categoryWidth = 250f
        val categoryHeight = 50f
        val spacing = 10f

        getCategories().forEachIndexed { index, _ ->
            if (isPointInRect(mouseX, mouseY, categoryX, categoryY, categoryWidth, categoryHeight)) {
                selectedCategory = index
                selectedSetting = 0
                return true
            }
            categoryY -= categoryHeight + spacing
        }

        return false
    }

    private fun checkResourcePackButtons(mouseX: Float, mouseY: Float): Boolean {
        // Only check if Resource Pack category is selected
        if (selectedCategory != 7) {
            return false
        }

        val panelX = 350f
        val panelWidth = (cachedScreenWidth - 400).toFloat()
        val buttonY = cachedScreenHeight - 200f - 80f

        // Load Pack button
        if (isPointInRect(mouseX, mouseY, panelX + 50f, buttonY, 200f, 50f)) {
            loadResourcePack()
            return true
        }

        // Preview button
        if (isPointInRect(mouseX, mouseY, panelX + panelWidth - 250f, buttonY, 200f, 50f)) {
            onPreviewPack()
            return true
        }

        return false
    }

    private fun isPointInRect(x: Float, y: Float, rectX: Float, rectY: Float, width: Float, height: Float): Boolean {
        return x >= rectX && x <= rectX + width && y >= rectY && y <= rectY + height
    }
}
