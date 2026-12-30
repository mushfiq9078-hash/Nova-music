package com.example.player

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.NovaMusicDatabase
import com.example.data.PlaybackMemoryStore
import com.example.data.TrackEntity
import com.example.data.TrackRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Single process-scoped playback engine shared by both [com.example.ui.NovaMusicViewModel]
 * and [MusicPlaybackService] so the dashboard and notification shade stay 100% synced
 * on one MediaPlayer instance with zero duplicate audio.
 */
class NovaPlaybackEngine private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database = NovaMusicDatabase.getInstance(appContext)
    val repository = TrackRepository(appContext, database.trackDao())
    private val memoryStore = PlaybackMemoryStore(appContext)
    private var hasRestoredInitialMemory = false

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val audioPlayer = AudioPlayerManager(
        context = appContext,
        onTrackCompleted = { handleTrackCompleted() },
        onPlaybackError = {
            _events.tryEmit(appContext.getString(R.string.error_playback_failed))
        },
    )

    val playlist: StateFlow<List<TrackEntity>> = repository.playlist.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList(),
    )

    val playback: StateFlow<PlaybackSnapshot> = audioPlayer.state

    val currentTrack: StateFlow<TrackEntity?> = combine(playlist, playback) { tracks, snap ->
        val activeId = snap.activeTrackId
        tracks.firstOrNull { it.id == activeId } ?: tracks.firstOrNull()
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    init {
        val savedMemory = memoryStore.load()
        audioPlayer.setInitialLooping(savedMemory.isLooping)

        scope.launch {
            repository.playlist.collect { tracks ->
                val activeId = playback.value.activeTrackId
                if (tracks.isEmpty()) {
                    if (activeId != null) {
                        audioPlayer.stopAndClear()
                    }
                    hasRestoredInitialMemory = true
                    stopPlaybackServiceIfRunning()
                } else if (!hasRestoredInitialMemory) {
                    hasRestoredInitialMemory = true
                    val rememberedTrack = savedMemory.lastTrackId
                        ?.let { id -> tracks.firstOrNull { it.id == id } }
                        ?: tracks.first()
                    val restorePos = if (rememberedTrack.id == savedMemory.lastTrackId) {
                        savedMemory.lastPositionMs
                    } else {
                        0L
                    }
                    audioPlayer.loadTrack(
                        track = rememberedTrack,
                        autoPlay = false,
                        startPositionMs = restorePos,
                    )
                } else if (activeId == null || tracks.none { it.id == activeId }) {
                    val fallbackTrack = tracks.first()
                    audioPlayer.loadTrack(fallbackTrack, autoPlay = false)
                    memoryStore.saveTrackAndPosition(fallbackTrack.id, 0L)
                }
            }
        }
    }

    fun savePlaybackMemory() {
        val snap = playback.value
        memoryStore.saveLooping(snap.isLooping)
        if (snap.activeTrackId != null) {
            memoryStore.saveTrackAndPosition(snap.activeTrackId, snap.currentPositionMs)
        }
    }

    fun emitEvent(message: String) {
        _events.tryEmit(message)
    }

    fun togglePlayPause() {
        val tracks = playlist.value
        if (tracks.isEmpty()) {
            _events.tryEmit(appContext.getString(R.string.hint_add_from_menu))
            return
        }
        val active = currentTrack.value ?: tracks.first()
        val snap = playback.value
        if (snap.activeTrackId != active.id || (!snap.isPrepared && !snap.isPreparing)) {
            audioPlayer.loadTrack(active, autoPlay = true)
            memoryStore.saveTrackAndPosition(active.id, 0L)
            ensurePlaybackService(startAsForeground = true)
        } else {
            val willPlay = !snap.isPlaying
            audioPlayer.togglePlayPause()
            savePlaybackMemory()
            ensurePlaybackService(startAsForeground = willPlay)
        }
    }

    fun pauseIfPlaying() {
        if (playback.value.isPlaying || playback.value.isPreparing) {
            audioPlayer.pauseIfPlaying()
            savePlaybackMemory()
            syncNotification()
        }
    }

    fun restartTrack() {
        val active = currentTrack.value ?: run {
            _events.tryEmit(appContext.getString(R.string.hint_add_from_menu))
            return
        }
        val snap = playback.value
        if (snap.activeTrackId != active.id || !snap.isPrepared) {
            audioPlayer.loadTrack(active, autoPlay = true)
        } else {
            audioPlayer.restart()
        }
        memoryStore.saveTrackAndPosition(active.id, 0L)
        ensurePlaybackService(startAsForeground = true)
    }

    fun toggleLoop() {
        audioPlayer.toggleLoop()
        memoryStore.saveLooping(playback.value.isLooping)
        syncNotification()
    }

    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
        savePlaybackMemory()
        syncNotification()
    }

    fun playTrack(track: TrackEntity) {
        audioPlayer.loadTrack(track, autoPlay = true)
        memoryStore.saveTrackAndPosition(track.id, 0L)
        ensurePlaybackService(startAsForeground = true)
    }

    fun playNext() {
        val tracks = playlist.value
        if (tracks.isEmpty()) return
        val currentIdx = tracks.indexOfFirst { it.id == playback.value.activeTrackId }.coerceAtLeast(0)
        val nextTrack = tracks[(currentIdx + 1) % tracks.size]
        audioPlayer.loadTrack(nextTrack, autoPlay = true)
        memoryStore.saveTrackAndPosition(nextTrack.id, 0L)
        ensurePlaybackService(startAsForeground = true)
    }

    fun playPrevious() {
        val tracks = playlist.value
        if (tracks.isEmpty()) return
        val snap = playback.value
        // If past 3 seconds, restart current song first; otherwise jump to previous track
        if (snap.currentPositionMs > 3_000L && tracks.size == 1) {
            restartTrack()
            return
        }
        val currentIdx = tracks.indexOfFirst { it.id == snap.activeTrackId }.coerceAtLeast(0)
        val prevIdx = if (currentIdx - 1 < 0) tracks.lastIndex else currentIdx - 1
        val prevTrack = tracks[prevIdx]
        audioPlayer.loadTrack(prevTrack, autoPlay = true)
        memoryStore.saveTrackAndPosition(prevTrack.id, 0L)
        ensurePlaybackService(startAsForeground = true)
    }

    fun onTrackAdded(savedTrack: TrackEntity) {
        memoryStore.saveTrackAndPosition(savedTrack.id, 0L)
        audioPlayer.loadTrack(savedTrack, autoPlay = true)
        ensurePlaybackService(startAsForeground = true)
    }

    fun deleteTrack(track: TrackEntity) {
        scope.launch {
            val wasActive = playback.value.activeTrackId == track.id
            val wasPlaying = playback.value.isPlaying
            val currentList = playlist.value
            val nextCandidate = if (wasActive && currentList.size > 1) {
                val idx = currentList.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                currentList[(idx + 1) % currentList.size]
            } else {
                null
            }

            repository.deleteTrack(track)

            if (wasActive) {
                if (nextCandidate != null) {
                    audioPlayer.loadTrack(nextCandidate, autoPlay = wasPlaying)
                    memoryStore.saveTrackAndPosition(nextCandidate.id, 0L)
                    if (wasPlaying) {
                        ensurePlaybackService(startAsForeground = true)
                    } else {
                        syncNotification()
                    }
                } else {
                    audioPlayer.stopAndClear()
                    memoryStore.clearPlayback()
                    stopPlaybackServiceIfRunning()
                }
            }
        }
    }

    private fun handleTrackCompleted() {
        val tracks = playlist.value
        if (tracks.isEmpty()) return
        if (tracks.size > 1) {
            val currentIdx = tracks.indexOfFirst { it.id == playback.value.activeTrackId }.coerceAtLeast(0)
            val nextTrack = tracks[(currentIdx + 1) % tracks.size]
            audioPlayer.loadTrack(nextTrack, autoPlay = true)
            memoryStore.saveTrackAndPosition(nextTrack.id, 0L)
            ensurePlaybackService(startAsForeground = true)
        } else {
            audioPlayer.seekTo(0L)
            memoryStore.saveTrackAndPosition(tracks.first().id, 0L)
            syncNotification()
        }
    }

    fun ensurePlaybackService(startAsForeground: Boolean) {
        if (currentTrack.value == null) return
        val intent = Intent(appContext, MusicPlaybackService::class.java).apply {
            action = MusicPlaybackService.ACTION_SYNC
        }
        try {
            if (startAsForeground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(appContext, intent)
            } else {
                appContext.startService(intent)
            }
        } catch (_: Exception) {
            // Android 12+ may restrict starting a foreground service from certain background states.
            // Audio continues playing cleanly inside the active session without crashing.
        }
    }

    fun syncNotification() {
        if (currentTrack.value == null) return
        if (!MusicPlaybackService.isRunning && !playback.value.isPlaying) return
        ensurePlaybackService(startAsForeground = playback.value.isPlaying)
    }

    private fun stopPlaybackServiceIfRunning() {
        if (!MusicPlaybackService.isRunning) return
        try {
            appContext.stopService(Intent(appContext, MusicPlaybackService::class.java))
        } catch (_: Exception) {
            // Ignore if already stopped
        }
    }

    companion object {
        @Volatile
        private var instance: NovaPlaybackEngine? = null

        fun get(context: Context): NovaPlaybackEngine {
            return instance ?: synchronized(this) {
                instance ?: NovaPlaybackEngine(context.applicationContext).also { instance = it }
            }
        }
    }
}
