package core.resource

import core.resource.animation.HitEffectConfig
import core.resource.animation.RGBA

/**
 * Resource pack metadata from info.yml
 */
data class ResourcePackMeta(
    val name: String = "Default",
    val version: String = "1.0",
    val author: String = "Unknown",
    val description: String = "",

    // Note scaling
    val noteScale: Pair<Double, Double> = Pair(0.25, 0.25),

    // Hit effect configuration
    val hitFx: Pair<Int, Int> = Pair(6, 10),  // (gridX, gridY)
    val hitFxDuration: Double = 0.42,  // in seconds
    val hitFxScale: Double = 1.0,
    val hitFxRotate: Boolean = false,
    val hitFxTinted: Boolean = true,
    val hideParticles: Boolean = false,

    // Colors (0xAARRGGBB format)
    val colorPerfect: Long = 0xFFECECA0L,  // RGBA(255, 236, 160, 235)
    val colorGood: Long = 0xB4E1FFEBL,     // RGBA(180, 225, 255, 235)

    // Hold note configuration
    val holdAtlas: Pair<Int, Int> = Pair(50, 50),     // (tailH, headH)
    val holdAtlasMH: Pair<Int, Int> = Pair(50, 110),  // Multi-press variant
    val holdKeepHead: Boolean = false,
    val holdRepeat: Boolean = false,
    val holdCompact: Boolean = true  // TODO: Not implemented - reserved for future compact hold rendering mode
) {
    /**
     * Convert to HitEffectConfig
     */
    fun toHitEffectConfig(): HitEffectConfig {
        return HitEffectConfig(
            gridX = hitFx.first,
            gridY = hitFx.second,
            durationMs = (hitFxDuration * 1000.0).toInt(),
            scale = hitFxScale,
            rotate = hitFxRotate,
            tinted = hitFxTinted,
            hideParticles = hideParticles,
            colorPerfect = RGBA.from0xAARRGGBB(colorPerfect),
            colorGood = RGBA.from0xAARRGGBB(colorGood)
        )
    }
}

/**
 * Texture types for notes
 */
enum class NoteTexture {
    TAP,           // Normal tap note
    TAP_HL,        // Highlighted tap (multi-press)
    DRAG,          // Drag note
    DRAG_HL,       // Highlighted drag
    FLICK,         // Flick note
    FLICK_HL,      // Highlighted flick
    HOLD_BODY,     // Hold note body
    HOLD_HEAD,     // Hold note head
    HOLD_TAIL,     // Hold note tail
    HOLD_BODY_HL,  // Highlighted hold body
    HOLD_HEAD_HL,  // Highlighted hold head
    HOLD_TAIL_HL   // Highlighted hold tail
}

/**
 * Sound effect types
 */
enum class SoundEffect {
    TAP,
    DRAG,
    FLICK,
    ENDING
}

/**
 * Hold note atlas configuration
 */
data class HoldAtlas(
    val tailHeight: Int,
    val headHeight: Int,
    val midHeight: Int
) {
    companion object {
        fun fromMeta(meta: ResourcePackMeta, isHighlight: Boolean): HoldAtlas {
            val (tailH, headH) = if (isHighlight) meta.holdAtlasMH else meta.holdAtlas
            // Mid height will be calculated from actual image
            return HoldAtlas(tailH, headH, 0)
        }
    }
}

/**
 * Resource pack containing all textures, sounds, and configurations
 */
data class ResourcePack(
    val meta: ResourcePackMeta,
    val textures: Map<NoteTexture, ByteArray>,
    val hitFxAtlas: ByteArray?,
    val soundEffects: Map<SoundEffect, ByteArray>
) {
    /**
     * Get hit effect configuration
     */
    val hitEffectConfig: HitEffectConfig
        get() = meta.toHitEffectConfig()

    /**
     * Get texture bytes by type
     */
    fun getTexture(type: NoteTexture): ByteArray? {
        return textures[type]
    }

    /**
     * Get sound effect bytes by type
     */
    fun getSoundEffect(type: SoundEffect): ByteArray? {
        return soundEffects[type]
    }

    /**
     * Check if texture exists
     */
    fun hasTexture(type: NoteTexture): Boolean {
        return textures.containsKey(type)
    }

    /**
     * Check if sound effect exists
     */
    fun hasSoundEffect(type: SoundEffect): Boolean {
        return soundEffects.containsKey(type)
    }

    companion object {
        /**
         * File names in the resource pack ZIP
         */
        const val INFO_FILE = "info.yml"
        const val INFO_FILE_ALT = "info.yaml"

        const val TEX_TAP = "click.png"
        const val TEX_TAP_HL = "click_mh.png"
        const val TEX_DRAG = "drag.png"
        const val TEX_DRAG_HL = "drag_mh.png"
        const val TEX_FLICK = "flick.png"
        const val TEX_FLICK_HL = "flick_mh.png"
        const val TEX_HOLD = "hold.png"
        const val TEX_HOLD_HL = "hold_mh.png"
        const val TEX_HITFX = "hit_fx.png"

        const val SFX_TAP = "click.ogg"
        const val SFX_DRAG = "drag.ogg"
        const val SFX_FLICK = "flick.ogg"
        const val SFX_ENDING = "ending.ogg"
    }
}
