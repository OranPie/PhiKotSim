package core.resource

import java.io.File
import java.util.zip.ZipFile
import org.yaml.snakeyaml.Yaml

/**
 * Loads resource packs from ZIP files
 */
class ResourcePackLoader {

    /**
     * Load resource pack from ZIP file
     */
    fun load(zipPath: String): ResourcePack {
        return load(File(zipPath))
    }

    /**
     * Load resource pack from ZIP file
     */
    fun load(zipFile: File): ResourcePack {
        require(zipFile.exists()) { "Resource pack not found: ${zipFile.absolutePath}" }
        require(zipFile.isFile) { "Resource pack must be a file: ${zipFile.absolutePath}" }

        ZipFile(zipFile).use { zip ->
            // Load metadata
            val meta = loadMetadata(zip)

            // Load textures
            val textures = mutableMapOf<NoteTexture, ByteArray>()
            loadNoteTextures(zip, textures)
            loadHoldTextures(zip, textures, meta)

            // Load hit effect atlas
            val hitFxAtlas = loadHitFxAtlas(zip)

            // Load sound effects
            val soundEffects = mutableMapOf<SoundEffect, ByteArray>()
            loadSoundEffects(zip, soundEffects)

            return ResourcePack(
                meta = meta,
                textures = textures,
                hitFxAtlas = hitFxAtlas,
                soundEffects = soundEffects
            )
        }
    }

    /**
     * Load metadata from info.yml
     */
    private fun loadMetadata(zip: ZipFile): ResourcePackMeta {
        // Try info.yml first, then info.yaml
        val entry = zip.getEntry(ResourcePack.INFO_FILE)
            ?: zip.getEntry(ResourcePack.INFO_FILE_ALT)
            ?: return ResourcePackMeta()  // Use defaults if not found

        val yaml = Yaml()
        val data = zip.getInputStream(entry).use { input ->
            yaml.load<Map<String, Any>>(input)
        } ?: return ResourcePackMeta()

        return parseMetadata(data)
    }

    /**
     * Parse metadata map to ResourcePackMeta
     */
    private fun parseMetadata(data: Map<String, Any>): ResourcePackMeta {
        return ResourcePackMeta(
            name = data["name"] as? String ?: "Default",
            version = data["version"] as? String ?: "1.0",
            author = data["author"] as? String ?: "Unknown",
            description = data["description"] as? String ?: "",
            noteScale = parseDoubleList(data["noteScale"])?.let { Pair(it[0], it[1]) }
                ?: Pair(0.25, 0.25),
            hitFx = parseIntList(data["hitFx"])?.let { Pair(it[0], it[1]) }
                ?: Pair(6, 10),
            hitFxDuration = parseDouble(data["hitFxDuration"]) ?: 0.42,
            hitFxScale = parseDouble(data["hitFxScale"]) ?: 1.0,
            hitFxRotate = data["hitFxRotate"] as? Boolean ?: false,
            hitFxTinted = data["hitFxTinted"] as? Boolean ?: true,
            hideParticles = data["hideParticles"] as? Boolean ?: false,
            colorPerfect = parseColorHex(data["colorPerfect"]) ?: 0xFFECECA0L,
            colorGood = parseColorHex(data["colorGood"]) ?: 0xB4E1FFEBL,
            holdAtlas = parseIntList(data["holdAtlas"])?.let { Pair(it[0], it[1]) }
                ?: Pair(50, 50),
            holdAtlasMH = parseIntList(data["holdAtlasMH"])?.let { Pair(it[0], it[1]) }
                ?: Pair(50, 110),
            holdKeepHead = data["holdKeepHead"] as? Boolean ?: false,
            holdRepeat = data["holdRepeat"] as? Boolean ?: false,
            holdCompact = data["holdCompact"] as? Boolean ?: true
        )
    }

    /**
     * Parse double list from YAML data
     */
    private fun parseDoubleList(value: Any?): List<Double>? {
        return when (value) {
            is List<*> -> value.mapNotNull { it as? Number }.map { it.toDouble() }
            else -> null
        }
    }

    /**
     * Parse int list from YAML data
     */
    private fun parseIntList(value: Any?): List<Int>? {
        return when (value) {
            is List<*> -> value.mapNotNull { it as? Number }.map { it.toInt() }
            else -> null
        }
    }

    /**
     * Parse double from YAML data
     */
    private fun parseDouble(value: Any?): Double? {
        return when (value) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull()
            else -> null
        }
    }

    /**
     * Parse color from hex string (0xAARRGGBB)
     */
    private fun parseColorHex(value: Any?): Long? {
        return when (value) {
            is Number -> value.toLong()
            is String -> {
                val cleaned = value.trim().lowercase().removePrefix("0x")
                cleaned.toLongOrNull(16)
            }
            else -> null
        }
    }

    /**
     * Load note textures (tap, drag, flick)
     */
    private fun loadNoteTextures(
        zip: ZipFile,
        textures: MutableMap<NoteTexture, ByteArray>
    ) {
        val textureMap = mapOf(
            ResourcePack.TEX_TAP to NoteTexture.TAP,
            ResourcePack.TEX_TAP_HL to NoteTexture.TAP_HL,
            ResourcePack.TEX_DRAG to NoteTexture.DRAG,
            ResourcePack.TEX_DRAG_HL to NoteTexture.DRAG_HL,
            ResourcePack.TEX_FLICK to NoteTexture.FLICK,
            ResourcePack.TEX_FLICK_HL to NoteTexture.FLICK_HL
        )

        for ((filename, type) in textureMap) {
            val entry = zip.getEntry(filename) ?: continue
            val bytes = zip.getInputStream(entry).readBytes()
            textures[type] = bytes
        }
    }

    /**
     * Load and slice hold textures
     */
    private fun loadHoldTextures(
        zip: ZipFile,
        textures: MutableMap<NoteTexture, ByteArray>,
        meta: ResourcePackMeta
    ) {
        // Load normal hold texture
        zip.getEntry(ResourcePack.TEX_HOLD)?.let { entry ->
            val bytes = zip.getInputStream(entry).readBytes()
            val atlas = HoldAtlas.fromMeta(meta, isHighlight = false)
            val sliced = sliceHoldAtlas(bytes, atlas)
            textures[NoteTexture.HOLD_TAIL] = sliced.tail
            textures[NoteTexture.HOLD_BODY] = sliced.body
            textures[NoteTexture.HOLD_HEAD] = sliced.head
        }

        // Load highlighted hold texture
        zip.getEntry(ResourcePack.TEX_HOLD_HL)?.let { entry ->
            val bytes = zip.getInputStream(entry).readBytes()
            val atlas = HoldAtlas.fromMeta(meta, isHighlight = true)
            val sliced = sliceHoldAtlas(bytes, atlas)
            textures[NoteTexture.HOLD_TAIL_HL] = sliced.tail
            textures[NoteTexture.HOLD_BODY_HL] = sliced.body
            textures[NoteTexture.HOLD_HEAD_HL] = sliced.head
        }
    }

    /**
     * Slice hold atlas into three parts: tail, body, head
     * Layout (top to bottom): tail | body | head
     */
    private fun sliceHoldAtlas(imageBytes: ByteArray, atlas: HoldAtlas): SlicedHold {
        // For now, return the original image for all three parts
        // Actual image slicing should be done by the rendering backend
        // This is because we're working with raw bytes, not decoded images

        // Store atlas information in a way that the renderer can use
        return SlicedHold(
            tail = imageBytes,  // Renderer will slice based on atlas config
            body = imageBytes,
            head = imageBytes,
            atlas = atlas
        )
    }

    /**
     * Load hit effect atlas
     */
    private fun loadHitFxAtlas(zip: ZipFile): ByteArray? {
        val entry = zip.getEntry(ResourcePack.TEX_HITFX) ?: return null
        return zip.getInputStream(entry).readBytes()
    }

    /**
     * Load sound effects
     */
    private fun loadSoundEffects(
        zip: ZipFile,
        soundEffects: MutableMap<SoundEffect, ByteArray>
    ) {
        val sfxMap = mapOf(
            ResourcePack.SFX_TAP to SoundEffect.TAP,
            ResourcePack.SFX_DRAG to SoundEffect.DRAG,
            ResourcePack.SFX_FLICK to SoundEffect.FLICK,
            ResourcePack.SFX_ENDING to SoundEffect.ENDING
        )

        for ((filename, type) in sfxMap) {
            val entry = zip.getEntry(filename) ?: continue
            val bytes = zip.getInputStream(entry).readBytes()
            soundEffects[type] = bytes
        }
    }

    /**
     * Result of hold texture slicing
     */
    private data class SlicedHold(
        val tail: ByteArray,
        val body: ByteArray,
        val head: ByteArray,
        val atlas: HoldAtlas
    )
}
