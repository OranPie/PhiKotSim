package core.audio

import java.io.ByteArrayInputStream
import javax.sound.sampled.*

/**
 * Simple audio player implementation using javax.sound
 *
 * Supports WAV, AIFF formats natively
 * For MP3/OGG support, additional libraries needed
 */
class JavaxAudioPlayer : AudioPlayer {

    private val loadedAudio = mutableMapOf<String, AudioData>()
    private val playingClips = mutableListOf<ClipHandle>()
    private var masterVolume = 1.0

    override fun loadAudio(audioData: ByteArray, name: String): AudioHandle {
        return try {
            // Create audio input stream
            val inputStream = ByteArrayInputStream(audioData)
            val audioInputStream = AudioSystem.getAudioInputStream(inputStream)

            // Store audio data
            val data = AudioData(audioData, audioInputStream.format)
            loadedAudio[name] = data

            AudioHandle(name)
        } catch (e: Exception) {
            println("Failed to load audio '$name': ${e.message}")
            throw e
        }
    }

    override fun loadAudioFromFile(filePath: String, name: String): AudioHandle {
        return try {
            val file = java.io.File(filePath)
            val audioData = file.readBytes()
            loadAudio(audioData, name)
        } catch (e: Exception) {
            println("Failed to load audio from file '$filePath': ${e.message}")
            throw e
        }
    }

    override fun unloadAudio(handle: AudioHandle) {
        // Stop any playing instances
        stop(handle)
        // Remove from loaded audio
        loadedAudio.remove(handle.id)
    }

    override fun play(handle: AudioHandle, volume: Double, loop: Boolean) {
        val audioData = loadedAudio[handle.id] ?: return

        try {
            // Create clip
            val clip = AudioSystem.getClip()
            val inputStream = ByteArrayInputStream(audioData.data)
            val audioInputStream = AudioSystem.getAudioInputStream(inputStream)

            clip.open(audioInputStream)

            // Set volume (combined with master volume)
            val effectiveVolume = (volume * masterVolume).coerceIn(0.0, 1.0)
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                val gainControl = clip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                val gain = (20.0 * kotlin.math.log10(effectiveVolume.coerceIn(0.0001, 1.0))).toFloat()
                    .coerceIn(gainControl.minimum, gainControl.maximum)
                gainControl.value = gain
            }

            // Loop settings
            if (loop) {
                clip.loop(Clip.LOOP_CONTINUOUSLY)
            }

            // Add line listener to clean up after playback
            clip.addLineListener { event ->
                if (event.type == LineEvent.Type.STOP && !loop) {
                    clip.close()
                    synchronized(playingClips) {
                        playingClips.removeIf { it.clip == clip }
                    }
                }
            }

            // Start playback
            clip.start()

            // Track playing clip
            synchronized(playingClips) {
                playingClips.add(ClipHandle(handle.id, clip))
            }
        } catch (e: Exception) {
            println("Failed to play audio '${handle.id}': ${e.message}")
        }
    }

    override fun stop(handle: AudioHandle) {
        synchronized(playingClips) {
            playingClips.filter { it.name == handle.id }.forEach { clipHandle ->
                clipHandle.clip.stop()
                clipHandle.clip.close()
            }
            playingClips.removeIf { it.name == handle.id }
        }
    }

    override fun pause(handle: AudioHandle) {
        synchronized(playingClips) {
            playingClips.filter { it.name == handle.id }.forEach { clipHandle ->
                clipHandle.clip.stop()
            }
        }
    }

    override fun resume(handle: AudioHandle) {
        synchronized(playingClips) {
            playingClips.filter { it.name == handle.id }.forEach { clipHandle ->
                clipHandle.clip.start()
            }
        }
    }

    override fun seek(handle: AudioHandle, positionMs: Double) {
        synchronized(playingClips) {
            playingClips.filter { it.name == handle.id }.forEach { clipHandle ->
                val format = clipHandle.clip.format
                val framePosition = (positionMs / 1000.0 * format.frameRate).toLong()
                clipHandle.clip.framePosition = framePosition.toInt().coerceIn(0, clipHandle.clip.frameLength.toInt())
            }
        }
    }

    override fun getPosition(handle: AudioHandle): Double {
        synchronized(playingClips) {
            val clipHandle = playingClips.firstOrNull { it.name == handle.id } ?: return 0.0
            val format = clipHandle.clip.format
            return (clipHandle.clip.framePosition.toDouble() / format.frameRate) * 1000.0
        }
    }

    override fun setVolume(handle: AudioHandle, volume: Double) {
        synchronized(playingClips) {
            playingClips.filter { it.name == handle.id }.forEach { clipHandle ->
                val effectiveVolume = (volume * masterVolume).coerceIn(0.0, 1.0)
                if (clipHandle.clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    val gainControl = clipHandle.clip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                    val gain = (20.0 * kotlin.math.log10(effectiveVolume.coerceIn(0.0001, 1.0))).toFloat()
                        .coerceIn(gainControl.minimum, gainControl.maximum)
                    gainControl.value = gain
                }
            }
        }
    }

    override fun setMasterVolume(volume: Double) {
        masterVolume = volume.coerceIn(0.0, 1.0)
        // Update all currently playing clips
        synchronized(playingClips) {
            playingClips.forEach { clipHandle ->
                if (clipHandle.clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    val gainControl = clipHandle.clip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                    val gain = (20.0 * kotlin.math.log10(masterVolume.coerceIn(0.0001, 1.0))).toFloat()
                        .coerceIn(gainControl.minimum, gainControl.maximum)
                    gainControl.value = gain
                }
            }
        }
    }

    override fun isPlaying(handle: AudioHandle): Boolean {
        synchronized(playingClips) {
            return playingClips.any { it.name == handle.id && it.clip.isRunning }
        }
    }

    override fun getDuration(handle: AudioHandle): Double {
        val audioData = loadedAudio[handle.id] ?: return 0.0
        // Calculate duration from format
        // Duration = frameLength / frameRate (in seconds), then convert to ms
        synchronized(playingClips) {
            val clipHandle = playingClips.firstOrNull { it.name == handle.id }
            if (clipHandle != null) {
                val format = clipHandle.clip.format
                return (clipHandle.clip.frameLength.toDouble() / format.frameRate) * 1000.0
            }
        }
        // If not playing, estimate from audio data
        // This is approximate and may not be accurate for all formats
        return 0.0
    }

    override fun dispose() {
        synchronized(playingClips) {
            playingClips.forEach { it.clip.close() }
            playingClips.clear()
        }
        loadedAudio.clear()
    }

    /**
     * Stop all currently playing audio
     */
    fun stopAll() {
        synchronized(playingClips) {
            playingClips.forEach {
                it.clip.stop()
                it.clip.close()
            }
            playingClips.clear()
        }
    }

    /**
     * Get number of currently playing clips
     */
    fun getPlayingCount(): Int {
        synchronized(playingClips) {
            return playingClips.count { it.clip.isRunning }
        }
    }

    private data class AudioData(
        val data: ByteArray,
        val format: AudioFormat
    )

    private data class ClipHandle(
        val name: String,
        val clip: Clip
    )
}
