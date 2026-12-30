package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.SelectedAudioMetadata
import com.example.data.TrackEntity
import com.example.player.NovaPlaybackEngine
import com.example.player.PlaybackSnapshot
import com.example.player.PreviewAudioPlayer
import com.example.player.PreviewPlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val deviceSongs: List<SelectedAudioMetadata> = emptyList(),
    val isLoadingDeviceSongs: Boolean = false,
)

class NovaMusicViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = NovaPlaybackEngine.get(application)
    private val repository = engine.repository

    val events: SharedFlow<String> = engine.events
    val playlist: StateFlow<List<TrackEntity>> = engine.playlist
    val playback: StateFlow<PlaybackSnapshot> = engine.playback
    val currentTrack: StateFlow<TrackEntity?> = engine.currentTrack

    private val _wizardState = MutableStateFlow(AddMusicWizardState())
    val wizardState: StateFlow<AddMusicWizardState> = _wizardState.asStateFlow()

    private val previewPlayer = PreviewAudioPlayer(
        context = application,
        onPreviewError = {
            engine.emitEvent(application.getString(R.string.error_playback_failed))
        },
    )
    val previewPlayback: StateFlow<PreviewPlaybackState> = previewPlayer.state

    /**
     * Immediately writes the active track ID, current position, and loop toggle to disk.
     */
    fun savePlaybackMemory() {
        engine.savePlaybackMemory()
    }

    fun syncNotification() {
        engine.syncNotification()
    }

    // --- Playback Controls (delegated to shared NovaPlaybackEngine) ---

    fun togglePlayPause() = engine.togglePlayPause()

    fun restartTrack() = engine.restartTrack()

    fun toggleLoop() = engine.toggleLoop()

    fun seekTo(positionMs: Long) = engine.seekTo(positionMs)

    fun playTrack(track: TrackEntity) = engine.playTrack(track)

    fun deleteTrack(track: TrackEntity) = engine.deleteTrack(track)

    // --- Add Music Wizard Flow ---

    fun openAddMusicWizard() {
        previewPlayer.stop()
        _wizardState.value = AddMusicWizardState(
            isOpen = true,
            step = WizardStep.SELECT_AUDIO,
            isLoadingDeviceSongs = true,
        )
        refreshDeviceSongs()
    }

    fun refreshDeviceSongs() {
        _wizardState.update { it.copy(isLoadingDeviceSongs = true) }
        viewModelScope.launch {
            val songs = repository.loadDeviceAudioFiles()
            _wizardState.update { current ->
                current.copy(
                    deviceSongs = songs,
                    isLoadingDeviceSongs = false,
                )
            }
        }
    }

    fun onDeviceSongTappedForPreview(song: SelectedAudioMetadata) {
        engine.pauseIfPlaying()
        previewPlayer.toggleOrPlay(song.uri)
        _wizardState.update { current ->
            current.copy(
                selectedAudio = song,
                songTitle = if (current.selectedAudio?.uri != song.uri) {
                    song.suggestedTitle
                } else {
                    current.songTitle.ifBlank { song.suggestedTitle }
                },
                error = WizardError.NONE,
            )
        }
    }

    fun onDeviceSongUploadClicked(song: SelectedAudioMetadata) {
        previewPlayer.stop()
        _wizardState.update { current ->
            current.copy(
                selectedAudio = song,
                songTitle = if (current.selectedAudio?.uri != song.uri) {
                    song.suggestedTitle
                } else {
                    current.songTitle.ifBlank { song.suggestedTitle }
                },
                step = WizardStep.SONG_NAME,
                error = WizardError.NONE,
            )
        }
    }

    fun closeAddMusicWizard() {
        if (_wizardState.value.isSaving) return
        previewPlayer.stop()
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
                    previewPlayer.stop()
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
                _wizardState.value = AddMusicWizardState(isOpen = false)
                // Play via shared engine so notification shade updates immediately too
                engine.onTrackAdded(savedTrack)
            } catch (_: Exception) {
                _wizardState.update { it.copy(isSaving = false) }
                engine.emitEvent(getApplication<Application>().getString(R.string.error_file_copy_failed))
            }
        }
    }

    override fun onCleared() {
        previewPlayer.stop()
        savePlaybackMemory()
        super.onCleared()
        // Do NOT release the shared NovaPlaybackEngine here so background playback keeps running.
    }
}
