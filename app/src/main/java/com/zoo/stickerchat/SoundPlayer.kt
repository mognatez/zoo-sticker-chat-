package com.zoo.stickerchat

import android.media.MediaPlayer

object SoundPlayer {
    private var player: MediaPlayer? = null
    var onStopped: (() -> Unit)? = null

    fun play(url: String, onError: (Exception) -> Unit = {}) {
        stop()
        try {
            val mp = MediaPlayer()
            mp.setDataSource(url)
            mp.setOnCompletionListener {
                stop()
            }
            mp.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            mp.prepareAsync()
            mp.setOnPreparedListener { it.start() }
            player = mp
        } catch (e: Exception) {
            onError(e)
        }
    }

    fun stop() {
        player?.let {
            try {
                if (it.isPlaying) it.stop()
                it.release()
            } catch (e: Exception) {
            }
        }
        player = null
    }

    val isPlaying: Boolean get() = player?.isPlaying == true
}
