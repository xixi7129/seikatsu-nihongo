package com.thingscoming.nihongo

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.IOException

data class PlaybackState(
    val currentPath: String? = null,
    val isPlaying: Boolean = false,
    val failedPath: String? = null,
    val isLoading: Boolean = false,
)

internal class AssetPlayback(private val context: Context) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener { change ->
            if (change < 0) interrupt()
        }
        .build()

    private var player: MediaPlayer? = null
    private var focused = false

    var state by mutableStateOf(PlaybackState())
        private set

    fun toggle(path: String) {
        val current = player
        if (state.currentPath == path && current != null) {
            if (state.isLoading) return
            if (state.isPlaying) pause(current) else start(current, path)
            return
        }

        stop()
        val newPlayer = MediaPlayer()
        player = newPlayer
        state = PlaybackState(currentPath = path, isLoading = true)
        try {
            newPlayer.setAudioAttributes(attributes)
            context.assets.openFd(path).use { asset ->
                newPlayer.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
            }
            newPlayer.setOnPreparedListener { prepared ->
                if (player === prepared) start(prepared, path)
            }
            newPlayer.setOnCompletionListener { finished ->
                if (player === finished) {
                    release()
                    state = PlaybackState()
                }
            }
            newPlayer.setOnErrorListener { failed, _, _ ->
                if (player === failed) fail(path)
                true
            }
            newPlayer.prepareAsync()
        } catch (_: IOException) {
            fail(path)
        } catch (_: IllegalArgumentException) {
            fail(path)
        } catch (_: IllegalStateException) {
            fail(path)
        }
    }

    fun stop() {
        release()
        state = PlaybackState()
    }

    private fun start(current: MediaPlayer, path: String) {
        focused = manager?.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!focused) {
            fail(path)
            return
        }
        try {
            current.start()
            state = PlaybackState(currentPath = path, isPlaying = true)
        } catch (_: IllegalStateException) {
            fail(path)
        }
    }

    private fun interrupt() {
        val current = player ?: return
        if (state.isPlaying) pause(current)
    }

    private fun pause(current: MediaPlayer) {
        try {
            current.pause()
            state = state.copy(isPlaying = false)
            abandonFocus()
        } catch (_: IllegalStateException) {
            state.currentPath?.let(::fail)
        }
    }

    private fun fail(path: String) {
        release()
        state = PlaybackState(currentPath = path, failedPath = path)
    }

    private fun release() {
        val current = player
        player = null
        current?.release()
        abandonFocus()
    }

    private fun abandonFocus() {
        if (focused) manager?.abandonAudioFocusRequest(focus)
        focused = false
    }
}
