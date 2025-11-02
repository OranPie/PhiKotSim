package core.resource

import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.DumperOptions

/**
 * Builder for creating resource packs programmatically
 *
 * Simplifies resource pack creation by providing a fluent API
 *
 * Usage:
 * ```kotlin
 * ResourcePackBuilder("MyPack")
 *     .version("1.0.0")
 *     .author("Author Name")
 *     .description("My awesome resource pack")
 *     .addTexture(NoteTexture.TAP, File("click.png"))
 *     .addTexture(NoteTexture.DRAG, File("drag.png"))
 *     .addHitFxAtlas(File("hit_fx.png"), gridX = 6, gridY = 10)
 *     .addSound(SoundEffect.TAP, File("click.ogg"))
 *     .hitFxDuration(0.42)
 *     .colorPerfect(0xFFECECA0L)
 *     .colorGood(0xB4E1FFEBL)
 *     .build(File("MyPack.zip"))
 * ```
 */
class ResourcePackBuilder(
    private var name: String = "Unnamed Pack"
) {
    private var version: String = "1.0"
    private var author: String = "Unknown"
    private var description: String = ""

    private var noteScale: Pair<Double, Double> = Pair(0.25, 0.25)

    private var hitFx: Pair<Int, Int> = Pair(6, 10)
    private var hitFxDuration: Double = 0.42
    private var hitFxScale: Double = 1.0
    private var hitFxRotate: Boolean = false
    private var hitFxTinted: Boolean = true
    private var hideParticles: Boolean = false

    private var colorPerfect: Long = 0xFFECECA0L
    private var colorGood: Long = 0xB4E1FFEBL

    private var holdAtlas: Pair<Int, Int> = Pair(50, 50)
    private var holdAtlasMH: Pair<Int, Int> = Pair(50, 110)
    private var holdKeepHead: Boolean = false
    private var holdRepeat: Boolean = false
    private var holdCompact: Boolean = true

    private val textures = mutableMapOf<NoteTexture, File>()
    private var hitFxAtlasFile: File? = null
    private val sounds = mutableMapOf<SoundEffect, File>()

    // ===== Metadata Setters =====

    fun name(value: String) = apply { this.name = value }
    fun version(value: String) = apply { this.version = value }
    fun author(value: String) = apply { this.author = value }
    fun description(value: String) = apply { this.description = value }

    // ===== Note Configuration =====

    fun noteScale(x: Double, y: Double) = apply { this.noteScale = Pair(x, y) }
    fun noteScale(scale: Double) = apply { this.noteScale = Pair(scale, scale) }

    // ===== Hit Effect Configuration =====

    fun hitFx(gridX: Int, gridY: Int) = apply { this.hitFx = Pair(gridX, gridY) }
    fun hitFxDuration(seconds: Double) = apply { this.hitFxDuration = seconds }
    fun hitFxScale(scale: Double) = apply { this.hitFxScale = scale }
    fun hitFxRotate(rotate: Boolean) = apply { this.hitFxRotate = rotate }
    fun hitFxTinted(tinted: Boolean) = apply { this.hitFxTinted = tinted }
    fun hideParticles(hide: Boolean) = apply { this.hideParticles = hide }

    // ===== Colors =====

    fun colorPerfect(color: Long) = apply { this.colorPerfect = color }
    fun colorGood(color: Long) = apply { this.colorGood = color }

    // ===== Hold Note Configuration =====

    fun holdAtlas(tailH: Int, headH: Int) = apply { this.holdAtlas = Pair(tailH, headH) }
    fun holdAtlasMH(tailH: Int, headH: Int) = apply { this.holdAtlasMH = Pair(tailH, headH) }
    fun holdKeepHead(keep: Boolean) = apply { this.holdKeepHead = keep }
    fun holdRepeat(repeat: Boolean) = apply { this.holdRepeat = repeat }
    fun holdCompact(compact: Boolean) = apply { this.holdCompact = compact }

    // ===== Asset Adders =====

    /**
     * Add note texture
     */
    fun addTexture(type: NoteTexture, file: File): ResourcePackBuilder {
        require(file.exists()) { "Texture file not found: ${file.absolutePath}" }
        textures[type] = file
        return this
    }

    /**
     * Add note texture from path
     */
    fun addTexture(type: NoteTexture, path: String): ResourcePackBuilder {
        return addTexture(type, File(path))
    }

    /**
     * Add hit effect atlas
     */
    fun addHitFxAtlas(file: File, gridX: Int, gridY: Int): ResourcePackBuilder {
        require(file.exists()) { "Hit FX atlas not found: ${file.absolutePath}" }
        hitFxAtlasFile = file
        hitFx(gridX, gridY)
        return this
    }

    /**
     * Add hit effect atlas from path
     */
    fun addHitFxAtlas(path: String, gridX: Int, gridY: Int): ResourcePackBuilder {
        return addHitFxAtlas(File(path), gridX, gridY)
    }

    /**
     * Add sound effect
     */
    fun addSound(type: SoundEffect, file: File): ResourcePackBuilder {
        require(file.exists()) { "Sound file not found: ${file.absolutePath}" }
        sounds[type] = file
        return this
    }

    /**
     * Add sound effect from path
     */
    fun addSound(type: SoundEffect, path: String): ResourcePackBuilder {
        return addSound(type, File(path))
    }

    /**
     * Build resource pack ZIP file
     *
     * @param outputFile Output ZIP file
     * @return The output file
     */
    fun build(outputFile: File): File {
        ZipOutputStream(FileOutputStream(outputFile)).use { zip ->
            // Write info.yml
            writeInfoYml(zip)

            // Write textures
            writeTextures(zip)

            // Write hit effect atlas
            writeHitFxAtlas(zip)

            // Write sounds
            writeSounds(zip)
        }

        return outputFile
    }

    /**
     * Build to path
     */
    fun build(path: String): File {
        return build(File(path))
    }

    /**
     * Write info.yml to ZIP
     */
    private fun writeInfoYml(zip: ZipOutputStream) {
        val meta = mapOf(
            "name" to name,
            "version" to version,
            "author" to author,
            "description" to description,
            "noteScale" to listOf(noteScale.first, noteScale.second),
            "hitFx" to listOf(hitFx.first, hitFx.second),
            "hitFxDuration" to hitFxDuration,
            "hitFxScale" to hitFxScale,
            "hitFxRotate" to hitFxRotate,
            "hitFxTinted" to hitFxTinted,
            "hideParticles" to hideParticles,
            "colorPerfect" to "0x${colorPerfect.toString(16).uppercase()}",
            "colorGood" to "0x${colorGood.toString(16).uppercase()}",
            "holdAtlas" to listOf(holdAtlas.first, holdAtlas.second),
            "holdAtlasMH" to listOf(holdAtlasMH.first, holdAtlasMH.second),
            "holdKeepHead" to holdKeepHead,
            "holdRepeat" to holdRepeat,
            "holdCompact" to holdCompact
        )

        val options = DumperOptions().apply {
            defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
            isPrettyFlow = true
        }

        val yaml = Yaml(options)
        val yamlString = yaml.dump(meta)

        zip.putNextEntry(ZipEntry(ResourcePack.INFO_FILE))
        zip.write(yamlString.toByteArray())
        zip.closeEntry()
    }

    /**
     * Write textures to ZIP
     */
    private fun writeTextures(zip: ZipOutputStream) {
        val textureMap = mapOf(
            NoteTexture.TAP to ResourcePack.TEX_TAP,
            NoteTexture.TAP_HL to ResourcePack.TEX_TAP_HL,
            NoteTexture.DRAG to ResourcePack.TEX_DRAG,
            NoteTexture.DRAG_HL to ResourcePack.TEX_DRAG_HL,
            NoteTexture.FLICK to ResourcePack.TEX_FLICK,
            NoteTexture.FLICK_HL to ResourcePack.TEX_FLICK_HL,
            NoteTexture.HOLD_BODY to ResourcePack.TEX_HOLD,
            NoteTexture.HOLD_BODY_HL to ResourcePack.TEX_HOLD_HL
        )

        for ((type, zipName) in textureMap) {
            textures[type]?.let { file ->
                zip.putNextEntry(ZipEntry(zipName))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /**
     * Write hit effect atlas to ZIP
     */
    private fun writeHitFxAtlas(zip: ZipOutputStream) {
        hitFxAtlasFile?.let { file ->
            zip.putNextEntry(ZipEntry(ResourcePack.TEX_HITFX))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }

    /**
     * Write sounds to ZIP
     */
    private fun writeSounds(zip: ZipOutputStream) {
        val soundMap = mapOf(
            SoundEffect.TAP to ResourcePack.SFX_TAP,
            SoundEffect.DRAG to ResourcePack.SFX_DRAG,
            SoundEffect.FLICK to ResourcePack.SFX_FLICK,
            SoundEffect.ENDING to ResourcePack.SFX_ENDING
        )

        for ((type, zipName) in soundMap) {
            sounds[type]?.let { file ->
                zip.putNextEntry(ZipEntry(zipName))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    companion object {
        /**
         * Create builder from existing resource pack
         */
        fun fromPack(pack: ResourcePack): ResourcePackBuilder {
            val meta = pack.meta
            return ResourcePackBuilder(meta.name)
                .version(meta.version)
                .author(meta.author)
                .description(meta.description)
                .noteScale(meta.noteScale.first, meta.noteScale.second)
                .hitFx(meta.hitFx.first, meta.hitFx.second)
                .hitFxDuration(meta.hitFxDuration)
                .hitFxScale(meta.hitFxScale)
                .hitFxRotate(meta.hitFxRotate)
                .hitFxTinted(meta.hitFxTinted)
                .hideParticles(meta.hideParticles)
                .colorPerfect(meta.colorPerfect)
                .colorGood(meta.colorGood)
                .holdAtlas(meta.holdAtlas.first, meta.holdAtlas.second)
                .holdAtlasMH(meta.holdAtlasMH.first, meta.holdAtlasMH.second)
                .holdKeepHead(meta.holdKeepHead)
                .holdRepeat(meta.holdRepeat)
                .holdCompact(meta.holdCompact)
        }
    }
}
