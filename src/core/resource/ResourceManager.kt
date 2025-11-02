package core.resource

import render.api.RenderContext
import core.audio.AudioPlayer
import core.audio.AudioHandle
import java.io.File

/**
 * Central manager for all game resources
 *
 * Manages:
 * - Resource pack loading and switching
 * - Texture loading into renderer
 * - Sound effect loading into audio player
 * - Resource lifecycle
 *
 * Usage:
 * ```kotlin
 * val manager = ResourceManager(renderContext, audioPlayer)
 *
 * // Load resource pack
 * manager.loadPack(File("default.zip"))
 *
 * // Get textures
 * val tapTexture = manager.getTapTexture()
 * val hitFxAtlas = manager.getHitEffectAtlas()
 *
 * // Get sound effects
 * val tapSound = manager.getTapSound()
 * manager.playSound(tapSound)
 * ```
 */
class ResourceManager(
    private val renderContext: RenderContext? = null,
    private val audioPlayer: AudioPlayer? = null
) {
    private val loader = ResourcePackLoader()

    private var currentPack: ResourcePack? = null
    private var resourceContext: core.resource.ResourceContext? = null
    private val loadedSounds = mutableMapOf<SoundEffect, AudioHandle>()

    /**
     * Load resource pack from file
     *
     * @param file ZIP file containing resource pack
     * @param loadTextures Whether to load textures into renderer (default: true)
     * @param loadSounds Whether to load sounds into audio player (default: true)
     * @return true if successful
     */
    fun loadPack(
        file: File,
        loadTextures: Boolean = true,
        loadSounds: Boolean = true
    ): Boolean {
        return try {
            // Unload current pack
            unloadCurrent()

            // Load new pack
            val pack = loader.load(file)
            currentPack = pack

            // Load textures if render context available
            if (loadTextures && renderContext != null) {
                resourceContext = core.resource.ResourceContext(pack, renderContext)
                resourceContext!!.loadAllTextures()
            }

            // Load sounds if audio player available
            if (loadSounds && audioPlayer != null) {
                loadAllSounds(pack)
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Load resource pack from path
     *
     * @param path Path to ZIP file
     * @param loadTextures Whether to load textures
     * @param loadSounds Whether to load sounds
     * @return true if successful
     */
    fun loadPack(
        path: String,
        loadTextures: Boolean = true,
        loadSounds: Boolean = true
    ): Boolean {
        return loadPack(File(path), loadTextures, loadSounds)
    }

    /**
     * Load all sound effects from pack
     */
    private fun loadAllSounds(pack: ResourcePack) {
        if (audioPlayer == null) return

        SoundEffect.values().forEach { type ->
            pack.getSoundEffect(type)?.let { bytes ->
                try {
                    val handle = audioPlayer.loadAudio(bytes, type.name)
                    loadedSounds[type] = handle
                } catch (e: Exception) {
                    println("Warning: Failed to load sound effect ${type.name}: ${e.message}")
                }
            }
        }
    }

    /**
     * Unload current resource pack
     */
    fun unloadCurrent() {
        // Unload textures
        resourceContext?.unloadAll()
        resourceContext = null

        // Unload sounds
        loadedSounds.clear()

        currentPack = null
    }

    /**
     * Reload current resource pack
     * Useful after renderer or audio player reset
     */
    fun reloadCurrent(): Boolean {
        val pack = currentPack ?: return false

        // Reload textures
        resourceContext?.reloadAll()

        // Reload sounds (if new audio player provided)
        if (audioPlayer != null && loadedSounds.isEmpty()) {
            loadAllSounds(pack)
        }

        return true
    }

    // ===== Texture Access =====

    /**
     * Get resource context
     */
    fun getResourceContext(): core.resource.ResourceContext? = resourceContext

    /**
     * Get tap note texture
     */
    fun getTapTexture(highlighted: Boolean = false) =
        resourceContext?.getTapTexture(highlighted)

    /**
     * Get drag note texture
     */
    fun getDragTexture(highlighted: Boolean = false) =
        resourceContext?.getDragTexture(highlighted)

    /**
     * Get flick note texture
     */
    fun getFlickTexture(highlighted: Boolean = false) =
        resourceContext?.getFlickTexture(highlighted)

    /**
     * Get hold body texture
     */
    fun getHoldBodyTexture(highlighted: Boolean = false) =
        resourceContext?.getHoldBodyTexture(highlighted)

    /**
     * Get hold head texture
     */
    fun getHoldHeadTexture(highlighted: Boolean = false) =
        resourceContext?.getHoldHeadTexture(highlighted)

    /**
     * Get hold tail texture
     */
    fun getHoldTailTexture(highlighted: Boolean = false) =
        resourceContext?.getHoldTailTexture(highlighted)

    /**
     * Get hit effect atlas texture
     */
    fun getHitEffectAtlas() = resourceContext?.getHitEffectAtlas()

    /**
     * Get texture for note type
     */
    fun getTextureForNoteType(noteType: core.chart.NoteType, highlighted: Boolean = false) =
        resourceContext?.getTextureForNoteType(noteType, highlighted)

    // ===== Sound Access =====

    /**
     * Get tap sound effect handle
     */
    fun getTapSound(): AudioHandle? = loadedSounds[SoundEffect.TAP]

    /**
     * Get drag sound effect handle
     */
    fun getDragSound(): AudioHandle? = loadedSounds[SoundEffect.DRAG]

    /**
     * Get flick sound effect handle
     */
    fun getFlickSound(): AudioHandle? = loadedSounds[SoundEffect.FLICK]

    /**
     * Get ending sound effect handle
     */
    fun getEndingSound(): AudioHandle? = loadedSounds[SoundEffect.ENDING]

    /**
     * Get sound for note type
     */
    fun getSoundForNoteType(noteType: core.chart.NoteType): AudioHandle? {
        return when (noteType) {
            core.chart.NoteType.TAP -> getTapSound()
            core.chart.NoteType.FLICK -> getFlickSound()
            core.chart.NoteType.DRAG -> getDragSound()
            core.chart.NoteType.HOLD -> null // Hold notes don't have unique sound
        }
    }

    /**
     * Play sound effect
     *
     * @param handle Sound handle
     * @param volume Volume (0.0 - 1.0)
     */
    fun playSound(handle: AudioHandle?, volume: Double = 1.0) {
        if (handle != null && audioPlayer != null) {
            audioPlayer.play(handle, volume, loop = false)
        }
    }

    /**
     * Play sound for note type
     *
     * @param noteType Note type enum
     * @param volume Volume (0.0 - 1.0)
     */
    fun playSoundForNoteType(noteType: core.chart.NoteType, volume: Double = 1.0) {
        val handle = getSoundForNoteType(noteType)
        playSound(handle, volume)
    }

    // ===== Pack Info =====

    /**
     * Get current resource pack
     */
    fun getCurrentPack(): ResourcePack? = currentPack

    /**
     * Get pack metadata
     */
    fun getMeta(): ResourcePackMeta? = currentPack?.meta

    /**
     * Get hit effect configuration
     */
    fun getHitEffectConfig() = currentPack?.hitEffectConfig

    /**
     * Check if pack is loaded
     */
    fun isPackLoaded(): Boolean = currentPack != null

    /**
     * Check if textures are loaded
     */
    fun areTexturesLoaded(): Boolean = resourceContext != null

    /**
     * Check if sounds are loaded
     */
    fun areSoundsLoaded(): Boolean = loadedSounds.isNotEmpty()

    /**
     * Get statistics
     */
    fun getStats(): ResourceManagerStats {
        return ResourceManagerStats(
            packLoaded = currentPack != null,
            packName = currentPack?.meta?.name ?: "None",
            packVersion = currentPack?.meta?.version ?: "N/A",
            texturesLoaded = resourceContext?.getStats()?.texturesLoaded ?: 0,
            soundsLoaded = loadedSounds.size,
            resourceStats = resourceContext?.getStats()
        )
    }

    /**
     * Dispose all resources
     */
    fun dispose() {
        unloadCurrent()
    }
}

/**
 * Resource manager statistics
 */
data class ResourceManagerStats(
    val packLoaded: Boolean,
    val packName: String,
    val packVersion: String,
    val texturesLoaded: Int,
    val soundsLoaded: Int,
    val resourceStats: ResourceStats?
) {
    fun toDebugString(): String {
        return """
            Resource Manager:
              Pack: ${if (packLoaded) "$packName v$packVersion" else "No pack loaded"}
              Textures: $texturesLoaded loaded
              Sounds: $soundsLoaded loaded
              ${resourceStats?.toDebugString() ?: ""}
        """.trimIndent()
    }
}
