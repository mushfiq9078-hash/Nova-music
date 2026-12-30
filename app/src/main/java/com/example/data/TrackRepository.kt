package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TrackRepository(
    private val context: Context,
    private val trackDao: TrackDao,
) {
    val playlist: Flow<List<TrackEntity>> = trackDao.observeAllTracks()

    suspend fun inspectAudio(uri: Uri): SelectedAudioMetadata =
        MediaFileHelper.inspectAudioUri(context, uri)

    suspend fun loadDeviceAudioFiles(): List<SelectedAudioMetadata> =
        MediaFileHelper.loadDeviceAudioFiles(context)

    suspend fun addTrack(
        audioMetadata: SelectedAudioMetadata,
        title: String,
        coverImageUri: Uri?,
    ): TrackEntity = withContext(Dispatchers.IO) {
        val persistedAudioUri = MediaFileHelper.persistAudioAccess(
            context = context,
            uri = audioMetadata.uri,
            extension = audioMetadata.extension,
        )
        val persistedCoverPath = coverImageUri?.let {
            MediaFileHelper.copyCoverImageToInternalStorage(context, it)
        }
        val entity = TrackEntity(
            title = title.trim(),
            audioUri = persistedAudioUri,
            originalFileName = audioMetadata.displayName,
            fileExtension = audioMetadata.extension,
            fileSizeBytes = audioMetadata.sizeBytes,
            durationMs = audioMetadata.durationMs,
            coverImagePath = persistedCoverPath,
            artist = audioMetadata.artist,
            addedAtMs = System.currentTimeMillis(),
        )
        val id = trackDao.insertTrack(entity)
        entity.copy(id = id)
    }

    suspend fun deleteTrack(track: TrackEntity) = withContext(Dispatchers.IO) {
        trackDao.deleteTrackById(track.id)
        MediaFileHelper.deleteOwnedFile(context, track.coverImagePath)
        MediaFileHelper.deleteOwnedFile(context, track.audioUri)
    }

    suspend fun clearPlaylist(tracks: List<TrackEntity>) = withContext(Dispatchers.IO) {
        trackDao.clearAll()
        tracks.forEach { track ->
            MediaFileHelper.deleteOwnedFile(context, track.coverImagePath)
            MediaFileHelper.deleteOwnedFile(context, track.audioUri)
        }
    }
}
