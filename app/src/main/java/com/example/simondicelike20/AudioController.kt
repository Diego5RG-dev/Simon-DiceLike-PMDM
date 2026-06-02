package com.example.simondicelike20

import android.content.Context
import android.media.MediaPlayer
import android.util.Log

class AudioController(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var currentResId: Int? = null

    fun playMusicaNormal() {
        cambiarMusica(R.raw.musica_normal)
    }

    fun playMusicaInfierno() {
        cambiarMusica(R.raw.musica_infierno)
    }

    private fun cambiarMusica(resId: Int) {
        if (currentResId == resId && mediaPlayer?.isPlaying == true) return

        synchronized(this) {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
                mediaPlayer = null

                // 4. Creamos el nuevo
                mediaPlayer = MediaPlayer.create(context, resId)
                mediaPlayer?.apply {
                    isLooping = true
                    start()
                }
                currentResId = resId
            } catch (e: Exception) {
                Log.e("AudioController", "Error al cambiar música: ${e.message}")
            }
        }
    }

    fun stopMusicaFondo() {
        synchronized(this) {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            currentResId = null
        }
    }
}