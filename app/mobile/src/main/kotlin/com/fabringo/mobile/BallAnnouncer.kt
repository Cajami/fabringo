package com.fabringo.mobile

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log

internal enum class Voice(val label: String, val assetDirectory: String) {
    Alex("Alex", "male"),
    Camila("Camila", "female"),
    Dalia("Dalia", "dalia"),
    Jorge("Jorge", "jorge");

    companion object {
        fun restore(name: String): Voice = when (name) {
            "Feminine" -> Camila
            "Masculine" -> Alex
            else -> entries.find { it.name == name } ?: Alex
        }
    }
}

internal class BallAnnouncer(context: Application) : AndroidViewModel(context) {
    var playing by mutableStateOf(false)
        private set

    override fun onCleared() = stop()

    private val assets = context.assets
    private var active: MediaPlayer? = null

    fun announce(number: Int, voice: Voice) {
        play("calls/${voice.assetDirectory}/${number.toString().padStart(2, '0')}.ogg", "bola $number (${voice.name})")
    }

    fun review(clip: String?) {
        if (clip == null) stop() else play("results/$clip.ogg", "resultado $clip")
    }

    private fun play(path: String, description: String) {
        stop()
        val player = MediaPlayer()
        active = player
        playing = true
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            assets.openFd(path).use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.setOnPreparedListener { prepared ->
                if (active === prepared) {
                    prepared.start()
                    Log.d("FabringoAudio", "Reproduciendo $description")
                }
            }
            player.setOnCompletionListener { completed ->
                if (active === completed) stop()
            }
            player.setOnErrorListener { failed, error, detail ->
                Log.w("FabringoAudio", "No se pudo reproducir $description ($error, $detail)")
                if (active === failed) stop()
                true
            }
            player.prepareAsync()
        } catch (error: Exception) {
            stop()
            Log.w("FabringoAudio", "No se pudo abrir $description", error)
        }
    }

    fun stop() {
        val player = active ?: return
        active = null
        player.release()
        playing = false
    }
}
