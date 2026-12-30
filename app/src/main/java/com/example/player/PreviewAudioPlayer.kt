package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PreviewPlaybackState(
    val uri: Uri? = null,
    val isPreparing: Boolean = false,
    val isPlaying: Boolean = false,
)

/**
 * Lightweight audio preview player used strictly inside Step 1 of the Add Music Wizard
 * so the user can tap any local song on their device to listen before uploading it.
 */
class PreviewAudioPlayer(
    context: Context,
    private val onPreviewError: () -> Unit,
) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var isPrepared = false

    private val _state = MutableStateFlow(PreviewPlaybackState())
    val state: StateFlow<PreviewPlaybackState> = _state.asStateFlow()

    fun toggleOrPlay(uri: Uri) {
        val current = _state.value
        val player = mediaPlayer
        if (current.uri == uri && player != null) {
            if (current.isPreparing) return
            if (isPrepared) {
                try {
                    if (player.isPlaying) {
                        player.pause()
                        _state.update { it.copy(isPlaying = false) }
                    } else {
                        player.start()
                        _state.update { it.copy(isPlaying = true) }
                    }
                    return
                } catch (_: IllegalStateException) {
                    // Fall through to reload cleanly
                }
            }
        }

        stop()
        val nextPlayer = MediaPlayer()
        mediaPlayer = nextPlayer
        isPrepared = false
        _state.value = PreviewPlaybackState(uri = uri, isPreparing = true, isPlaying = false)

        try {
            nextPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            nextPlayer.setDataSource(appContext, uri)
            nextPlayer.setOnPreparedListener { mp ->
                if (mediaPlayer !== mp) return@setOnPreparedListener
                isPrepared = true
                try {
                    mp.start()
                    _state.value = PreviewPlaybackState(uri = uri, isPreparing = false, isPlaying = true)
                } catch (_: IllegalStateException) {
                    stop()
                    onPreviewError()
                }
            }
            nextPlayer.setOnCompletionListener {
                _state.update { it.copy(isPlaying = false) }
            }
            nextPlayer.setOnErrorListener { _, _, _ ->
                stop()
                onPreviewError()
                true
            }
            nextPlayer.prepareAsync()
        } catch (_: Exception) {
            stop()
            onPreviewError()
        }
    }

    fun stop() {
        isPrepared = false
        mediaPlayer?.let { mp ->
            try {
                mp.reset()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
        mediaPlayer = null
        _state.value = PreviewPlaybackState()
    }
}
