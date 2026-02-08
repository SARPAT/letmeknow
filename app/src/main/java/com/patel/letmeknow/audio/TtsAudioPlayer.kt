package com.patel.letmeknow.audio

import android.content.Context
import android.media.MediaPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class TtsAudioPlayer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var mediaPlayer: MediaPlayer? = null
    private val playbackMutex = Mutex()
    private val cacheDir: File by lazy {
        File(context.cacheDir, "tts_audio").also { it.mkdirs() }
    }

    fun getCachedAudio(reminderId: Long): ByteArray? {
        val file = File(cacheDir, "reminder_$reminderId.wav")
        return if (file.exists()) file.readBytes() else null
    }

    fun cacheAudio(reminderId: Long, audioData: ByteArray) {
        val file = File(cacheDir, "reminder_$reminderId.wav")
        file.writeBytes(audioData)
    }

    suspend fun playAudio(audioData: ByteArray) = playbackMutex.withLock {
        release()
        val tempFile = File.createTempFile("tts_", ".wav", cacheDir)
        tempFile.writeBytes(audioData)

        suspendCancellableCoroutine { continuation ->
            mediaPlayer = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                setOnCompletionListener {
                    release()
                    tempFile.delete()
                    if (continuation.isActive) continuation.resume(Unit)
                }
                setOnErrorListener { _, _, _ ->
                    release()
                    tempFile.delete()
                    if (continuation.isActive) continuation.resume(Unit)
                    true
                }
                prepare()
                start()
            }

            continuation.invokeOnCancellation {
                release()
                tempFile.delete()
            }
        }
    }

    private fun release() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        try {
            if (player.isPlaying) player.stop()
        } catch (_: IllegalStateException) { }
        try {
            player.reset()
            player.release()
        } catch (_: IllegalStateException) { }
    }

    fun clearCache(reminderId: Long) {
        File(cacheDir, "reminder_$reminderId.wav").delete()
    }
}
