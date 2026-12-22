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

    override fun onCleared() {
        updateMusic(false, 0)
        tv.close()
        stop()
    }

    var foreground = false
    val tv = TvLink(context) { fallback ->
        syncMusic()
        if (foreground && fallback != null) {
            play(fallback, "anuncio pendiente de TV", fallback == "results/winner.ogg")
        }
    }
    private var music: MediaPlayer? = null
    private var volume = 0
    private var celebrating = false

    fun updateMusic(started: Boolean, percent: Int) {
        volume = if (started) percent else 0
        if (!started) {
            music?.release()
            music = null
            return
        }
        syncMusic()
    }

    private fun syncMusic() {
        if (volume == 0 || celebrating || tv.connected) {
            music?.takeIf { it.isPlaying }?.pause()
            return
        }
        val player = music ?: MediaPlayer.create(getApplication<Application>(), R.raw.christmas)?.apply {
            music = this
            isLooping = true
            setOnErrorListener { failed, _, _ ->
                if (music === failed) music = null
                failed.release()
                true
            }
        } ?: return
        val level = volume / 100f
        player.setVolume(level, level)
        if (!player.isPlaying) player.start()
    }

    private val assets = context.assets
    private var active: MediaPlayer? = null

    fun announce(number: Int, voice: Voice) {
        if (tv.connected) return tv.send("ball")
        play("calls/${voice.assetDirectory}/${number.toString().padStart(2, '0')}.ogg", "bola $number (${voice.name})")
    }

    fun sample(voice: Voice) {
        if (tv.connected) tv.send("sample") else announce(5, voice)
    }

    fun review(clip: String?) {
        if (tv.connected) return tv.send(clip ?: "sync")
        if (clip == null) stop() else play("results/$clip.ogg", "resultado $clip", clip == "winner")
    }

    private fun play(path: String, description: String, winner: Boolean = false) {
        stop()
        if (winner) {
            celebrating = true
            syncMusic()
        }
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
        if (celebrating) {
            celebrating = false
            syncMusic()
        }
    }
}
