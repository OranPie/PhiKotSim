package core.audio

/**
 * Audio player interface for backend-agnostic audio playback
 * Implementations can use JavaFX Media, javax.sound.sampled, LWJGL OpenAL, etc.
 */
interface AudioPlayer {
    /**
     * Load audio from byte array
     * @param audioData Audio file data (OGG, MP3, WAV, etc.)
     * @param name Identifier for this audio
     * @return Audio handle for playback control
     */
    fun loadAudio(audioData: ByteArray, name: String): AudioHandle

    /**
     * Load audio from file path
     * @param filePath Path to audio file
     * @param name Identifier for this audio
     * @return Audio handle for playback control
     */
    fun loadAudioFromFile(filePath: String, name: String): AudioHandle

    /**
     * Unload audio and free resources
     * @param handle Audio handle to unload
     */
    fun unloadAudio(handle: AudioHandle)

    /**
     * Play audio
     * @param handle Audio handle
     * @param volume Volume level (0.0 - 1.0)
     * @param loop Whether to loop the audio
     */
    fun play(handle: AudioHandle, volume: Double = 1.0, loop: Boolean = false)

    /**
     * Stop audio playback
     * @param handle Audio handle
     */
    fun stop(handle: AudioHandle)

    /**
     * Pause audio playback
     * @param handle Audio handle
     */
    fun pause(handle: AudioHandle)

    /**
     * Resume paused audio
     * @param handle Audio handle
     */
    fun resume(handle: AudioHandle)

    /**
     * Set playback position
     * @param handle Audio handle
     * @param positionMs Position in milliseconds
     */
    fun seek(handle: AudioHandle, positionMs: Double)

    /**
     * Get current playback position
     * @param handle Audio handle
     * @return Current position in milliseconds
     */
    fun getPosition(handle: AudioHandle): Double

    /**
     * Set volume for specific audio
     * @param handle Audio handle
     * @param volume Volume level (0.0 - 1.0)
     */
    fun setVolume(handle: AudioHandle, volume: Double)

    /**
     * Set master volume for all audio
     * @param volume Volume level (0.0 - 1.0)
     */
    fun setMasterVolume(volume: Double)

    /**
     * Check if audio is currently playing
     * @param handle Audio handle
     * @return true if playing, false otherwise
     */
    fun isPlaying(handle: AudioHandle): Boolean

    /**
     * Get audio duration
     * @param handle Audio handle
     * @return Duration in milliseconds
     */
    fun getDuration(handle: AudioHandle): Double

    /**
     * Dispose all resources
     */
    fun dispose()
}

/**
 * Handle for loaded audio
 * Opaque reference to loaded audio data
 */
data class AudioHandle(val id: String, val internalId: Any? = null)

/**
 * Dummy audio player for testing (no-op implementation)
 */
class DummyAudioPlayer : AudioPlayer {
    override fun loadAudio(audioData: ByteArray, name: String): AudioHandle {
        return AudioHandle(name)
    }

    override fun loadAudioFromFile(filePath: String, name: String): AudioHandle {
        return AudioHandle(name)
    }

    override fun unloadAudio(handle: AudioHandle) {}

    override fun play(handle: AudioHandle, volume: Double, loop: Boolean) {}

    override fun stop(handle: AudioHandle) {}

    override fun pause(handle: AudioHandle) {}

    override fun resume(handle: AudioHandle) {}

    override fun seek(handle: AudioHandle, positionMs: Double) {}

    override fun getPosition(handle: AudioHandle): Double = 0.0

    override fun setVolume(handle: AudioHandle, volume: Double) {}

    override fun setMasterVolume(volume: Double) {}

    override fun isPlaying(handle: AudioHandle): Boolean = false

    override fun getDuration(handle: AudioHandle): Double = 0.0

    override fun dispose() {}
}
