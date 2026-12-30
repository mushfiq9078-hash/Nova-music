package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import com.example.data.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackSnapshot(
    val activeTrackId: Long? = null,
    val isPrepared: Boolean = false,
    val isPreparing: Boolean = false,
    val isPlaying: Boolean = false,
    val isLooping: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
)

class AudioPlayerManager(
    context: Context,
    private val onTrackCompleted: () -> Unit,
    private val onPlaybackError: () -> Unit,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var pendingAutoPlay = false

    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> {
                hasAudioFocus = false
                pauseInternal()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                mediaPlayer?.setVolume(0.35f, 0.35f)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                mediaPlayer?.setVolume(1.0f, 1.0f)
            }
        }
    }

    fun setInitialLooping(looping: Boolean) {
        _state.update { it.copy(isLooping = looping) }
        try {
            mediaPlayer?.isLooping = looping
        } catch (_: IllegalStateException) {
            // Applied when next player prepares
        }
    }

    fun loadTrack(
        track: TrackEntity,
        autoPlay: Boolean,
        startPositionMs: Long = 0L,
    ) {
        releaseMediaPlayer()
        pendingAutoPlay = autoPlay
        val safeStartMs = startPositionMs.coerceAtLeast(0L)
        _state.update {
            it.copy(
                activeTrackId = track.id,
                isPrepared = false,
                isPreparing = true,
                isPlaying = false,
                currentPositionMs = safeStartMs,
                durationMs = track.durationMs,
            )
        }

        val player = MediaPlayer()
        mediaPlayer = player

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            player.isLooping = _state.value.isLooping

            val source = track.audioUri
            when {
                source.startsWith("/") -> {
                    player.setDataSource(source)
                }
                source.startsWith("file://") -> {
                    val filePath = Uri.parse(source).path ?: source.removePrefix("file://")
                    player.setDataSource(filePath)
                }
                else -> {
                    player.setDataSource(appContext, Uri.parse(source))
                }
            }

            player.setOnPreparedListener { mp ->
                val resolvedDuration = mp.duration.toLong().takeIf { it > 0L } ?: track.durationMs
                val restoredPos = if (safeStartMs > 0L && resolvedDuration > 0L && safeStartMs < resolvedDuration - 500L) {
                    try {
                        mp.seekTo(safeStartMs.toInt())
                        safeStartMs
                    } catch (_: IllegalStateException) {
                        0L
                    }
                } else {
                    0L
                }
                _state.update {
                    it.copy(
                        isPrepared = true,
                        isPreparing = false,
                        durationMs = resolvedDuration,
                        currentPositionMs = restoredPos,
                    )
                }
                if (pendingAutoPlay) {
                    startInternal()
                }
            }

            player.setOnCompletionListener {
                if (!_state.value.isLooping) {
                    stopProgressUpdates()
                    _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                    onTrackCompleted()
                }
            }

            player.setOnErrorListener { _, _, _ ->
                stopProgressUpdates()
                _state.update {
                    it.copy(
                        isPrepared = false,
                        isPreparing = false,
                        isPlaying = false,
                    )
                }
                onPlaybackError()
                true
            }

            player.prepareAsync()
        } catch (_: Exception) {
            releaseMediaPlayer()
            _state.update {
                it.copy(
                    isPrepared = false,
                    isPreparing = false,
                    isPlaying = false,
                )
            }
            onPlaybackError()
        }
    }

    fun togglePlayPause() {
        val snapshot = _state.value
        if (snapshot.isPreparing) {
            pendingAutoPlay = !pendingAutoPlay
            return
        }
        if (snapshot.isPlaying) {
            pauseInternal()
        } else {
            startInternal()
        }
    }

    fun pauseIfPlaying() {
        val snapshot = _state.value
        if (snapshot.isPreparing) {
            pendingAutoPlay = false
        }
        if (snapshot.isPlaying) {
            pauseInternal()
        }
    }

    fun restart() {
        val player = mediaPlayer ?: return
        val snapshot = _state.value
        if (!snapshot.isPrepared) {
            pendingAutoPlay = true
            return
        }
        try {
            player.seekTo(0)
            _state.update { it.copy(currentPositionMs = 0L) }
            startInternal()
        } catch (_: IllegalStateException) {
            onPlaybackError()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        try {
            player.seekTo(clamped.toInt())
            _state.update { it.copy(currentPositionMs = clamped) }
        } catch (_: IllegalStateException) {
            // Ignore seek failure
        }
    }

    fun toggleLoop() {
        val newLooping = !_state.value.isLooping
        try {
            mediaPlayer?.isLooping = newLooping
        } catch (_: IllegalStateException) {
            // Keep state so next prepared player receives it
        }
        _state.update { it.copy(isLooping = newLooping) }
    }

    fun stopAndClear() {
        releaseMediaPlayer()
        abandonAudioFocus()
        _state.update {
            it.copy(
                activeTrackId = null,
                isPrepared = false,
                isPreparing = false,
                isPlaying = false,
                currentPositionMs = 0L,
                durationMs = 0L,
            )
        }
    }

    fun release() {
        stopAndClear()
        scope.cancel()
    }

    private fun startInternal() {
        val player = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        if (!requestAudioFocus()) return

        try {
            player.setVolume(1.0f, 1.0f)
            player.start()
            _state.update { it.copy(isPlaying = true) }
            startProgressUpdates()
        } catch (_: IllegalStateException) {
            onPlaybackError()
        }
    }

    private fun pauseInternal() {
        val player = mediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
            }
            val pos = player.currentPosition.toLong().coerceAtLeast(0L)
            stopProgressUpdates()
            _state.update { it.copy(isPlaying = false, currentPositionMs = pos) }
        } catch (_: IllegalStateException) {
            stopProgressUpdates()
            _state.update { it.copy(isPlaying = false) }
        }
    }

    private fun startProgressUpdates() {
        stopProgressUpdates()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && _state.value.isPlaying) {
                    try {
                        val pos = player.currentPosition.toLong().coerceAtLeast(0L)
                        val dur = player.duration.toLong().takeIf { it > 0L } ?: _state.value.durationMs
                        _state.update { it.copy(currentPositionMs = pos.coerceAtMost(dur.coerceAtLeast(pos)), durationMs = dur) }
                    } catch (_: IllegalStateException) {
                        // Ignore transient state errors
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releaseMediaPlayer() {
        stopProgressUpdates()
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
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) return true
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
            audioFocusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN,
            )
        }
        hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasAudioFocus
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(focusChangeListener)
        }
        hasAudioFocus = false
    }
}
