package com.maldonado.pablo.bubbleshooter

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

object MusicManager {

    private var mediaPlayer: MediaPlayer? = null
    private var currentSongResId: Int? = null
    private var pausedPositionMs: Int = 0

    fun play(
        context: Context,
        songResId: Int,
        loop: Boolean = true,
        volume: Float = 0.8f
    ) {
        // Si ya está sonando esa misma, no recrees
        if (currentSongResId == songResId && mediaPlayer?.isPlaying == true) return

        stop() // ✅ libera lo anterior siempre

        currentSongResId = songResId
        pausedPositionMs = 0

        val appCtx = context.applicationContext

        try {
            mediaPlayer = MediaPlayer.create(appCtx, songResId)?.apply {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()

                setAudioAttributes(attrs)
                isLooping = loop
                setVolume(volume, volume)
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            stop()
        }
    }

    // ✅ Lo que usas desde SettingsActivity
    fun updateMusicState(
        context: Context,
        enabled: Boolean,
        defaultSongResId: Int = R.raw.bg_music_forest
    ) {
        if (!enabled) {
            stop()
            return
        }

        // Si está habilitado y no suena nada, arranca música
        if (mediaPlayer == null || mediaPlayer?.isPlaying == false) {
            play(context, defaultSongResId)
        }
    }

    fun pause() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                pausedPositionMs = it.currentPosition
                it.pause()
            }
        }
    }

    fun resume() {
        mediaPlayer?.let {
            if (!it.isPlaying) {
                if (pausedPositionMs > 0) it.seekTo(pausedPositionMs)
                it.start()
            }
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            mediaPlayer = null
            currentSongResId = null
            pausedPositionMs = 0
        }
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true
}
