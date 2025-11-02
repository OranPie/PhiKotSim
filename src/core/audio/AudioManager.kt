package core.audio

import core.chart.NoteType
import core.resource.ResourcePack
import core.resource.SoundEffect
import core.timing.AudioClock

/**
 * Audio manager for music and sound effect playback
 *
 * Responsibilities:
 * - Load and play background music
 * - Play hit sounds based on note type
 * - Manage volume levels (master, music, effects)
 * - Integrate with AudioClock for timing synchronization
 * - Support for audio mixing (multiple sounds simultaneously)
 *
 * @param audioPlayer Backend audio player implementation
 */
class AudioManager(
    private val audioPlayer: AudioPlayer
) {
    /**
     * Volume levels
     */
    var masterVolume: Double = 1.0
        set(value) {
            field = value.coerceIn(0.0, 1.0)
            updateMasterVolume()
        }

    var musicVolume: Double = 1.0
        set(value) {
            field = value.coerceIn(0.0, 1.0)
            updateMusicVolume()
        }

    var effectsVolume: Double = 1.0
        set(value) {
            field = value.coerceIn(0.0, 1.0)
        }

    /**
     * Currently loaded music
     */
    private var musicHandle: AudioHandle? = null

    /**
     * Loaded sound effects from resource pack
     */
    private val soundEffects = mutableMapOf<SoundEffect, AudioHandle>()

    /**
     * Whether audio is muted
     */
    var isMuted: Boolean = false
        set(value) {
            field = value
            updateMasterVolume()
        }

    /**
     * Load sound effects from resource pack
     * @param resourcePack Resource pack containing sound effects
     */
    fun loadSoundEffects(resourcePack: ResourcePack) {
        // Unload existing sound effects
        soundEffects.values.forEach { audioPlayer.unloadAudio(it) }
        soundEffects.clear()

        // Load new sound effects
        SoundEffect.entries.forEach { sfxType ->
            val audioData = resourcePack.getSoundEffect(sfxType)
            if (audioData != null && audioData.isNotEmpty()) {
                try {
                    val handle = audioPlayer.loadAudio(audioData, sfxType.name)
                    soundEffects[sfxType] = handle
                } catch (e: Exception) {
                    println("Warning: Failed to load sound effect ${sfxType.name}: ${e.message}")
                }
            }
        }
    }

    /**
     * Load background music from file
     * @param filePath Path to music file
     */
    fun loadMusic(filePath: String) {
        // Unload existing music
        musicHandle?.let { audioPlayer.unloadAudio(it) }

        // Load new music
        try {
            musicHandle = audioPlayer.loadAudioFromFile(filePath, "MUSIC")
        } catch (e: Exception) {
            println("Warning: Failed to load music from $filePath: ${e.message}")
            musicHandle = null
        }
    }

    /**
     * Load background music from byte array
     * @param audioData Music audio data
     */
    fun loadMusic(audioData: ByteArray) {
        // Unload existing music
        musicHandle?.let { audioPlayer.unloadAudio(it) }

        // Load new music
        try {
            musicHandle = audioPlayer.loadAudio(audioData, "MUSIC")
        } catch (e: Exception) {
            println("Warning: Failed to load music from byte array: ${e.message}")
            musicHandle = null
        }
    }

    /**
     * Play background music
     * @param loop Whether to loop the music
     */
    fun playMusic(loop: Boolean = false) {
        musicHandle?.let { handle ->
            val volume = calculateMusicVolume()
            audioPlayer.play(handle, volume, loop)
        }
    }

    /**
     * Stop background music
     */
    fun stopMusic() {
        musicHandle?.let { audioPlayer.stop(it) }
    }

    /**
     * Pause background music
     */
    fun pauseMusic() {
        musicHandle?.let { audioPlayer.pause(it) }
    }

    /**
     * Resume background music
     */
    fun resumeMusic() {
        musicHandle?.let { audioPlayer.resume(it) }
    }

    /**
     * Seek music to specific position
     * @param positionMs Position in milliseconds
     */
    fun seekMusic(positionMs: Double) {
        musicHandle?.let { audioPlayer.seek(it, positionMs) }
    }

    /**
     * Get current music position
     * @return Position in milliseconds, or 0.0 if no music loaded
     */
    fun getMusicPosition(): Double {
        return musicHandle?.let { audioPlayer.getPosition(it) } ?: 0.0
    }

    /**
     * Check if music is currently playing
     * @return true if music is playing
     */
    fun isMusicPlaying(): Boolean {
        return musicHandle?.let { audioPlayer.isPlaying(it) } ?: false
    }

    /**
     * Get music duration
     * @return Duration in milliseconds, or 0.0 if no music loaded
     */
    fun getMusicDuration(): Double {
        return musicHandle?.let { audioPlayer.getDuration(it) } ?: 0.0
    }

    /**
     * Play hit sound based on note type
     * @param noteType Type of note hit
     */
    fun playHitSound(noteType: NoteType) {
        val sfxType = when (noteType) {
            NoteType.TAP -> SoundEffect.TAP
            NoteType.DRAG -> SoundEffect.DRAG
            NoteType.FLICK -> SoundEffect.FLICK
            NoteType.HOLD -> SoundEffect.TAP  // Hold uses tap sound for press
        }

        playHitSound(sfxType)
    }

    /**
     * Play specific hit sound
     * @param soundEffect Type of sound effect
     */
    fun playHitSound(soundEffect: SoundEffect) {
        val handle = soundEffects[soundEffect] ?: return
        val volume = calculateEffectVolume()
        audioPlayer.play(handle, volume, loop = false)
    }

    /**
     * Play ending sound (for hold note release or chart completion)
     */
    fun playEndingSound() {
        playHitSound(SoundEffect.ENDING)
    }

    /**
     * Calculate effective music volume
     */
    private fun calculateMusicVolume(): Double {
        return if (isMuted) 0.0 else masterVolume * musicVolume
    }

    /**
     * Calculate effective effects volume
     */
    private fun calculateEffectVolume(): Double {
        return if (isMuted) 0.0 else masterVolume * effectsVolume
    }

    /**
     * Update master volume in audio player
     */
    private fun updateMasterVolume() {
        val effectiveVolume = if (isMuted) 0.0 else masterVolume
        audioPlayer.setMasterVolume(effectiveVolume)
    }

    /**
     * Update music volume
     */
    private fun updateMusicVolume() {
        musicHandle?.let { handle ->
            val volume = calculateMusicVolume()
            audioPlayer.setVolume(handle, volume)
        }
    }

    /**
     * Dispose all audio resources
     */
    fun dispose() {
        musicHandle?.let { audioPlayer.unloadAudio(it) }
        soundEffects.values.forEach { audioPlayer.unloadAudio(it) }
        soundEffects.clear()
        musicHandle = null
        audioPlayer.dispose()
    }
}

/**
 * Audio clock implementation that syncs with music playback
 * Uses AudioManager to get current music position
 */
class MusicAudioClock(
    private val audioManager: AudioManager
) : AudioClock {
    override fun getCurrentTimeMs(): Double {
        return audioManager.getMusicPosition()
    }

    override fun isPlaying(): Boolean {
        return audioManager.isMusicPlaying()
    }

    override fun getPlaybackSpeed(): Double {
        // TODO: Add playback speed support to AudioPlayer
        return 1.0
    }
}

/**
 * Builder for AudioManager
 */
class AudioManagerBuilder {
    private var audioPlayer: AudioPlayer = DummyAudioPlayer()

    /**
     * Set audio player backend
     */
    fun withAudioPlayer(player: AudioPlayer) = apply {
        this.audioPlayer = player
    }

    /**
     * Build AudioManager
     */
    fun build(): AudioManager {
        return AudioManager(audioPlayer)
    }
}
