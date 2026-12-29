package com.example.data

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

data class SelectedAudioMetadata(
    val uri: Uri,
    val displayName: String,
    val suggestedTitle: String,
    val extension: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val artist: String?,
)

object MediaFileHelper {

    suspend fun inspectAudioUri(context: Context, uri: Uri): SelectedAudioMetadata =
        withContext(Dispatchers.IO) {
            var displayName = "Audio Track"
            var sizeBytes = 0L

            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx)
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }
            } catch (_: Exception) {
                // Keep defaults if provider doesn't expose columns
            }

            var durationMs = 0L
            var embeddedTitle: String? = null
            var artist: String? = null

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                embeddedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            } catch (_: Exception) {
                // Gracefully proceed if metadata extraction fails
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                    // Ignore release failure
                }
            }

            val rawExtension = displayName.substringAfterLast('.', missingDelimiterValue = "")
                .takeIf { it.isNotBlank() && it.length <= 5 }
                ?.uppercase(Locale.US)
                ?: mimeToExtension(context.contentResolver.getType(uri))

            val fallbackTitle = displayName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .replace(Regex("\\s+"), " ")
                .ifBlank { "Untitled Track" }

            SelectedAudioMetadata(
                uri = uri,
                displayName = displayName,
                suggestedTitle = embeddedTitle ?: fallbackTitle,
                extension = rawExtension,
                sizeBytes = sizeBytes,
                durationMs = durationMs,
                artist = artist,
            )
        }

    /**
     * Always copies the selected audio file atomically into private internal app storage
     * (filesDir/audio) so it persists permanently until the user deletes the track or uninstalls
     * the app — completely immune to external URI revocation, cache clears, or original file moves.
     */
    suspend fun persistAudioAccess(
        context: Context,
        uri: Uri,
        extension: String,
    ): String = withContext(Dispatchers.IO) {
        val audioDir = File(context.filesDir, "audio").apply { mkdirs() }
        val safeExt = extension.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]"), "")
            .ifBlank { "audio" }
        val uniqueId = UUID.randomUUID().toString()
        val tempFile = File(audioDir, "track_${uniqueId}.tmp")
        val targetFile = File(audioDir, "track_${uniqueId}.$safeExt")

        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open selected audio stream")
            inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                    output.fd.sync()
                }
            }

            if (!tempFile.exists() || tempFile.length() <= 0L) {
                tempFile.delete()
                error("Copied audio file is empty")
            }

            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            // Also keep best-effort persistable URI flag if provider offers it
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: Exception) {
                // Not required since we now own the internal permanent copy
            }

            targetFile.absolutePath
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }

    /**
     * Atomically copies optional JPG/PNG cover artwork into filesDir/covers so it stays
     * permanently available across app restarts and device reboots.
     */
    suspend fun copyCoverImageToInternalStorage(
        context: Context,
        uri: Uri,
    ): String? = withContext(Dispatchers.IO) {
        val coverDir = File(context.filesDir, "covers").apply { mkdirs() }
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.US)
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
        val uniqueId = UUID.randomUUID().toString()
        val tempFile = File(coverDir, "cover_${uniqueId}.tmp")
        val targetFile = File(coverDir, "cover_${uniqueId}.$ext")

        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            inputStream.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                    output.fd.sync()
                }
            }

            if (tempFile.exists() && tempFile.length() > 0L) {
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                targetFile.absolutePath
            } else {
                tempFile.delete()
                null
            }
        } catch (_: Exception) {
            tempFile.delete()
            null
        }
    }

    fun deleteOwnedFile(context: Context, pathOrUri: String?) {
        if (pathOrUri.isNullOrBlank()) return
        try {
            val file = when {
                pathOrUri.startsWith("file://") -> File(Uri.parse(pathOrUri).path ?: return)
                pathOrUri.startsWith("/") -> File(pathOrUri)
                else -> return
            }
            val filesRoot = context.filesDir.canonicalPath
            if (file.exists() && file.canonicalPath.startsWith(filesRoot)) {
                file.delete()
            }
        } catch (_: Exception) {
            // Best-effort cleanup
        }
    }

    private fun mimeToExtension(mimeType: String?): String = when {
        mimeType == null -> "AUDIO"
        mimeType.contains("mpeg") || mimeType.contains("mp3") -> "MP3"
        mimeType.contains("wav") -> "WAV"
        mimeType.contains("mp4") || mimeType.contains("m4a") -> "M4A"
        mimeType.contains("flac") -> "FLAC"
        mimeType.contains("ogg") -> "OGG"
        mimeType.contains("aac") -> "AAC"
        else -> "AUDIO"
    }
}
