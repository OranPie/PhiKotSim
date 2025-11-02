package core.resource

import render.api.RenderContext
import render.api.Texture

/**
 * Resource context that bridges ResourcePack and RenderContext
 *
 * Loads textures from resource pack into the rendering backend
 * Manages texture lifecycle and provides convenient access
 *
 * Usage:
 * ```kotlin
 * val pack = ResourcePackLoader().load("pack.zip")
 * val renderContext = renderer.getContext()
 * val resourceContext = ResourceContext(pack, renderContext)
 *
 * // Load all textures
 * resourceContext.loadAllTextures()
 *
 * // Get loaded textures
 * val tapTexture = resourceContext.getNoteTexture(NoteTexture.TAP)
 * val hitFxAtlas = resourceContext.getHitEffectAtlas()
 * ```
 */
class ResourceContext(
    val pack: ResourcePack,
    private val renderContext: RenderContext
) {
    private val loadedTextures = mutableMapOf<NoteTexture, Texture>()
    private var hitEffectAtlasTexture: Texture? = null

    /**
     * Load all textures from the resource pack into the renderer
     *
     * @return Number of textures loaded
     */
    fun loadAllTextures(): Int {
        var count = 0

        // Load all note textures
        NoteTexture.values().forEach { type ->
            pack.getTexture(type)?.let { bytes ->
                val texture = renderContext.loadTexture(bytes, type.name)
                loadedTextures[type] = texture
                count++
            }
        }

        // Load hit effect atlas
        pack.hitFxAtlas?.let { bytes ->
            hitEffectAtlasTexture = renderContext.loadTexture(bytes, "HIT_FX_ATLAS")
            count++
        }

        return count
    }

    /**
     * Load a specific note texture
     *
     * @param type Texture type to load
     * @return Loaded texture, or null if not available
     */
    fun loadNoteTexture(type: NoteTexture): Texture? {
        // Check if already loaded
        loadedTextures[type]?.let { return it }

        // Load from pack
        val bytes = pack.getTexture(type) ?: return null
        val texture = renderContext.loadTexture(bytes, type.name)
        loadedTextures[type] = texture
        return texture
    }

    /**
     * Load hit effect atlas texture
     *
     * @return Loaded atlas texture, or null if not available
     */
    fun loadHitEffectAtlas(): Texture? {
        // Check if already loaded
        hitEffectAtlasTexture?.let { return it }

        // Load from pack
        val bytes = pack.hitFxAtlas ?: return null
        val texture = renderContext.loadTexture(bytes, "HIT_FX_ATLAS")
        hitEffectAtlasTexture = texture
        return texture
    }

    /**
     * Get a loaded note texture
     *
     * @param type Texture type
     * @param highlighted Whether to use highlighted variant
     * @return Texture if loaded, null otherwise
     */
    fun getNoteTexture(type: NoteTexture, highlighted: Boolean = false): Texture? {
        // Map to highlighted variant if needed
        val actualType = if (highlighted) {
            when (type) {
                NoteTexture.TAP -> NoteTexture.TAP_HL
                NoteTexture.DRAG -> NoteTexture.DRAG_HL
                NoteTexture.FLICK -> NoteTexture.FLICK_HL
                NoteTexture.HOLD_BODY -> NoteTexture.HOLD_BODY_HL
                NoteTexture.HOLD_HEAD -> NoteTexture.HOLD_HEAD_HL
                NoteTexture.HOLD_TAIL -> NoteTexture.HOLD_TAIL_HL
                else -> type
            }
        } else {
            type
        }

        return loadedTextures[actualType]
    }

    /**
     * Get tap note texture
     */
    fun getTapTexture(highlighted: Boolean = false): Texture? =
        getNoteTexture(NoteTexture.TAP, highlighted)

    /**
     * Get drag note texture
     */
    fun getDragTexture(highlighted: Boolean = false): Texture? =
        getNoteTexture(NoteTexture.DRAG, highlighted)

    /**
     * Get flick note texture
     */
    fun getFlickTexture(highlighted: Boolean = false): Texture? =
        getNoteTexture(NoteTexture.FLICK, highlighted)

    /**
     * Get hold body texture
     */
    fun getHoldBodyTexture(highlighted: Boolean = false): Texture? =
        getNoteTexture(NoteTexture.HOLD_BODY, highlighted)

    /**
     * Get hold head texture
     */
    fun getHoldHeadTexture(highlighted: Boolean = false): Texture? =
        getNoteTexture(NoteTexture.HOLD_HEAD, highlighted)

    /**
     * Get hold tail texture
     */
    fun getHoldTailTexture(highlighted: Boolean = false): Texture? =
        getNoteTexture(NoteTexture.HOLD_TAIL, highlighted)

    /**
     * Get hit effect atlas texture
     */
    fun getHitEffectAtlas(): Texture? = hitEffectAtlasTexture

    /**
     * Get texture by note type from chart
     *
     * @param noteType Note type enum (TAP, HOLD, FLICK, DRAG)
     * @param highlighted Whether note is highlighted
     * @return Appropriate texture
     */
    fun getTextureForNoteType(noteType: core.chart.NoteType, highlighted: Boolean = false): Texture? {
        return when (noteType) {
            core.chart.NoteType.TAP -> getTapTexture(highlighted)
            core.chart.NoteType.HOLD -> getHoldBodyTexture(highlighted)
            core.chart.NoteType.FLICK -> getFlickTexture(highlighted)
            core.chart.NoteType.DRAG -> getDragTexture(highlighted)
        }
    }

    /**
     * Check if texture is loaded
     */
    fun isTextureLoaded(type: NoteTexture): Boolean {
        return loadedTextures.containsKey(type)
    }

    /**
     * Unload a specific texture
     */
    fun unloadTexture(type: NoteTexture) {
        loadedTextures.remove(type)?.dispose()
    }

    /**
     * Unload all textures
     */
    fun unloadAll() {
        loadedTextures.values.forEach { it.dispose() }
        loadedTextures.clear()

        hitEffectAtlasTexture?.dispose()
        hitEffectAtlasTexture = null
    }

    /**
     * Reload all textures (useful after renderer reset)
     */
    fun reloadAll(): Int {
        unloadAll()
        return loadAllTextures()
    }

    /**
     * Get resource pack metadata
     */
    fun getMeta(): ResourcePackMeta = pack.meta

    /**
     * Get hit effect configuration
     */
    fun getHitEffectConfig() = pack.hitEffectConfig

    /**
     * Get all loaded texture types
     */
    fun getLoadedTextureTypes(): Set<NoteTexture> = loadedTextures.keys

    /**
     * Get statistics about loaded resources
     */
    fun getStats(): ResourceStats {
        return ResourceStats(
            texturesLoaded = loadedTextures.size,
            totalTextures = NoteTexture.values().size,
            hasHitEffectAtlas = hitEffectAtlasTexture != null,
            packName = pack.meta.name,
            packVersion = pack.meta.version
        )
    }
}

/**
 * Resource loading statistics
 */
data class ResourceStats(
    val texturesLoaded: Int,
    val totalTextures: Int,
    val hasHitEffectAtlas: Boolean,
    val packName: String,
    val packVersion: String
) {
    val loadPercentage: Int
        get() = if (totalTextures > 0) (texturesLoaded * 100 / totalTextures) else 0

    fun toDebugString(): String {
        return """
            Resource Stats:
              Pack: $packName v$packVersion
              Textures: $texturesLoaded / $totalTextures ($loadPercentage%)
              Hit FX Atlas: ${if (hasHitEffectAtlas) "Loaded" else "Missing"}
        """.trimIndent()
    }
}
