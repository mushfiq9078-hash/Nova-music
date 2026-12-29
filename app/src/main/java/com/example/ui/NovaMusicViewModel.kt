package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.NovaMusicDatabase
import com.example.data.PlaybackMemoryStore
import com.example.data.SelectedAudioMetadata
import com.example.data.TrackEntity
import com.example.data.TrackRepository
import com.example.player.AudioPlayerManager
import com.example.player.PlaybackSnapshot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WizardStep(val index: Int) {
    SELECT_AUDIO(1),
    SONG_NAME(2),
    COVER_ART(3),
}

enum class WizardError {
    NONE,
    AUDIO_REQUIRED,
    NAME_REQUIRED,
}

data class AddMusicWizardState(
    val isOpen: Boolean = false,
    val step: WizardStep = WizardStep.SELECT_AUDIO,
    val selectedAudio: SelectedAudioMetadata? = null,
    val songTitle: String = "",
    val coverImageUri: Uri? = null,
    val error: WizardError = WizardError.NONE,
    val isInspectingAudio: Boolean = false,
    val isSaving: Boolean = false,
)

class NovaMusicViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NovaMusicDatabase.getInstance(application)
    private val repository = TrackRepository(application, database.trackDao())
    private val memoryStore = PlaybackMemoryStore(application)
    private var hasRestoredInitialMemory = false

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val audioPlayer = AudioPlayerManager(
        context = application,
        onTrackCompleted = { handleTrackCompleted() },
        onPlaybackError = {
            _events.tryEmit(application.getString(R.string.error_playback_failed))
        },
    )

    val playlist: StateFlow<List<TrackEntity>> = repository.playlist.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val playback: StateFlow<PlaybackSnapshot> = audioPlayer.state

    val currentTrack: StateFlow<TrackEntity?> = combine(playlist, playback) { tracks, snap ->
        val activeId = snap.activeTrackId
        tracks.firstOrNull { it.id == activeId } ?: tracks.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    private val _wizardState = MutableStateFlow(AddMusicWizardState())
    val wizardState: StateFlow<AddMusicWizardState> = _wizardState.asStateFlow()

    init {
        // Restore saved Loop preference immediately
        val savedMemory = memoryStore.load()
        audioPlayer.setInitialLooping(savedMemory.isLooping)

        // Observe Room directly so the first emission is the real persisted SQLite rows
        viewModelScope.launch {
            repository.playlist.collect { tracks ->
                val activeId = playback.value.activeTrackId
                if (tracks.isEmpty()) {
                    if (activeId != null) {
                        audioPlayer.stopAndClear()
                    }
                    hasRestoredInitialMemory = true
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

    /**
     * Immediately writes the active track ID, current position, and loop toggle to disk.
     * Called on pause, seek, track switch, loop toggle, ON_STOP, and onCleared.
     */
    fun savePlaybackMemory() {
        val snap = playback.value
        memoryStore.saveLooping(snap.isLooping)
        if (snap.activeTrackId != null) {
            memoryStore.saveTrackAndPosition(snap.activeTrackId, snap.currentPositionMs)
        }
    }

    // --- Playback Controls ---

    fun togglePlayPause() {
        val tracks = playlist.value
        if (tracks.isEmpty()) {
            _events.tryEmit(getApplication<Application>().getString(R.string.hint_add_from_menu))
            return
        }
        val active = currentTrack.value ?: tracks.first()
        if (playback.value.activeTrackId != active.id || (!playback.value.isPrepared && !playback.value.isPreparing)) {
            audioPlayer.loadTrack(active, autoPlay = true)
            memoryStore.saveTrackAndPosition(active.id, 0L)
        } else {
            audioPlayer.togglePlayPause()
            savePlaybackMemory()
        }
    }

    fun restartTrack() {
        val active = currentTrack.value ?: run {
            _events.tryEmit(getApplication<Application>().getString(R.string.hint_add_from_menu))
            return
        }
        if (playback.value.activeTrackId != active.id || !playback.value.isPrepared) {
            audioPlayer.loadTrack(active, autoPlay = true)
        } else {
            audioPlayer.restart()
        }
        memoryStore.saveTrackAndPosition(active.id, 0L)
    }

    fun toggleLoop() {
        audioPlayer.toggleLoop()
        memoryStore.saveLooping(playback.value.isLooping)
    }

    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
        savePlaybackMemory()
    }

    fun playTrack(track: TrackEntity) {
        audioPlayer.loadTrack(track, autoPlay = true)
        memoryStore.saveTrackAndPosition(track.id, 0L)
    }

    private fun handleTrackCompleted() {
        val tracks = playlist.value
        if (tracks.isEmpty()) return
        if (tracks.size > 1) {
            val currentIdx = tracks.indexOfFirst { it.id == playback.value.activeTrackId }.coerceAtLeast(0)
            val nextTrack = tracks[(currentIdx + 1) % tracks.size]
            audioPlayer.loadTrack(nextTrack, autoPlay = true)
            memoryStore.saveTrackAndPosition(nextTrack.id, 0L)
        } else {
            audioPlayer.seekTo(0L)
            memoryStore.saveTrackAndPosition(tracks.first().id, 0L)
        }
    }

    // --- Playlist Management ---

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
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
                } else {
                    audioPlayer.stopAndClear()
                    memoryStore.clearPlayback()
                }
            }
        }
    }

    // --- Add Music Wizard Flow ---

    fun openAddMusicWizard() {
        _wizardState.value = AddMusicWizardState(isOpen = true, step = WizardStep.SELECT_AUDIO)
    }

    fun closeAddMusicWizard() {
        if (_wizardState.value.isSaving) return
        _wizardState.value = AddMusicWizardState(isOpen = false)
    }

    fun onAudioFileSelected(uri: Uri) {
        _wizardState.update { it.copy(isInspectingAudio = true, error = WizardError.NONE) }
        viewModelScope.launch {
            val metadata = repository.inspectAudio(uri)
            _wizardState.update { current ->
                val updatedTitle = if (current.selectedAudio?.uri != uri) {
                    metadata.suggestedTitle
                } else {
                    current.songTitle.ifBlank { metadata.suggestedTitle }
                }
                current.copy(
                    selectedAudio = metadata,
                    songTitle = updatedTitle,
                    isInspectingAudio = false,
                    error = WizardError.NONE,
                )
            }
        }
    }

    fun onSongTitleChanged(newTitle: String) {
        _wizardState.update {
            it.copy(
                songTitle = newTitle,
                error = if (newTitle.isNotBlank() && it.error == WizardError.NAME_REQUIRED) {
                    WizardError.NONE
                } else {
                    it.error
                },
            )
        }
    }

    fun onCoverImageSelected(uri: Uri) {
        _wizardState.update { it.copy(coverImageUri = uri, error = WizardError.NONE) }
    }

    fun removeCoverImage() {
        _wizardState.update { it.copy(coverImageUri = null) }
    }

    fun onWizardBack() {
        val current = _wizardState.value
        if (current.isSaving) return
        when (current.step) {
            WizardStep.SELECT_AUDIO -> closeAddMusicWizard()
            WizardStep.SONG_NAME -> _wizardState.update {
                it.copy(step = WizardStep.SELECT_AUDIO, error = WizardError.NONE)
            }
            WizardStep.COVER_ART -> _wizardState.update {
                it.copy(step = WizardStep.SONG_NAME, error = WizardError.NONE)
            }
        }
    }

    fun onWizardNext() {
        val current = _wizardState.value
        if (current.isSaving || current.isInspectingAudio) return
        when (current.step) {
            WizardStep.SELECT_AUDIO -> {
                if (current.selectedAudio == null) {
                    _wizardState.update { it.copy(error = WizardError.AUDIO_REQUIRED) }
                } else {
                    _wizardState.update {
                        it.copy(step = WizardStep.SONG_NAME, error = WizardError.NONE)
                    }
                }
            }
            WizardStep.SONG_NAME -> {
                if (current.songTitle.isBlank()) {
                    _wizardState.update { it.copy(error = WizardError.NAME_REQUIRED) }
                } else {
                    _wizardState.update {
                        it.copy(step = WizardStep.COVER_ART, error = WizardError.NONE)
                    }
                }
            }
            WizardStep.COVER_ART -> {
                saveTrackFromWizard(includeCover = true)
            }
        }
    }

    fun onWizardSkip() {
        val current = _wizardState.value
        if (current.isSaving) return
        if (current.step == WizardStep.COVER_ART) {
            saveTrackFromWizard(includeCover = false)
        }
    }

    private fun saveTrackFromWizard(includeCover: Boolean) {
        val current = _wizardState.value
        val audio = current.selectedAudio ?: run {
            _wizardState.update { it.copy(step = WizardStep.SELECT_AUDIO, error = WizardError.AUDIO_REQUIRED) }
            return
        }
        val title = current.songTitle.trim()
        if (title.isEmpty()) {
            _wizardState.update { it.copy(step = WizardStep.SONG_NAME, error = WizardError.NAME_REQUIRED) }
            return
        }

        _wizardState.update { it.copy(isSaving = true, error = WizardError.NONE) }
        viewModelScope.launch {
            try {
                val savedTrack = repository.addTrack(
                    audioMetadata = audio,
                    title = title,
                    coverImageUri = if (includeCover) current.coverImageUri else null,
                )
                memoryStore.saveTrackAndPosition(savedTrack.id, 0L)
                _wizardState.value = AddMusicWizardState(isOpen = false)
                // Automatically play the newly added song on the main player
                audioPlayer.loadTrack(savedTrack, autoPlay = true)
            } catch (_: Exception) {
                _wizardState.update { it.copy(isSaving = false) }
                _events.tryEmit(getApplication<Application>().getString(R.string.error_file_copy_failed))
            }
        }
    }

    override fun onCleared() {
        savePlaybackMemory()
        super.onCleared()
        audioPlayer.release()
    }
}
