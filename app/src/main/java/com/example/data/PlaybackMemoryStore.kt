package com.example.data

import android.content.Context

data class PlaybackMemory(
    val lastTrackId: Long? = null,
    val lastPositionMs: Long = 0L,
    val isLooping: Boolean = false,
)

/**
 * Lightweight durable SharedPreferences store remembering the last active song,
 * playback position, and loop toggle across full app exits and device reboots.
 */
class PlaybackMemoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    fun load(): PlaybackMemory {
        val rawTrackId = prefs.getLong(KEY_LAST_TRACK_ID, NO_TRACK_ID)
        val lastPos = prefs.getLong(KEY_LAST_POSITION_MS, 0L).coerceAtLeast(0L)
        val looping = prefs.getBoolean(KEY_IS_LOOPING, false)
        return PlaybackMemory(
            lastTrackId = rawTrackId.takeIf { it != NO_TRACK_ID },
            lastPositionMs = lastPos,
            isLooping = looping,
        )
    }

    fun saveTrackAndPosition(trackId: Long?, positionMs: Long) {
        prefs.edit()
            .putLong(KEY_LAST_TRACK_ID, trackId ?: NO_TRACK_ID)
            .putLong(KEY_LAST_POSITION_MS, positionMs.coerceAtLeast(0L))
            .apply()
    }

    fun saveLooping(isLooping: Boolean) {
        prefs.edit()
            .putBoolean(KEY_IS_LOOPING, isLooping)
            .apply()
    }

    fun clearPlayback() {
        prefs.edit()
            .putLong(KEY_LAST_TRACK_ID, NO_TRACK_ID)
            .putLong(KEY_LAST_POSITION_MS, 0L)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "nova_music_memory"
        const val KEY_LAST_TRACK_ID = "last_track_id"
        const val KEY_LAST_POSITION_MS = "last_position_ms"
        const val KEY_IS_LOOPING = "is_looping"
        const val NO_TRACK_ID = -1L
    }
}
