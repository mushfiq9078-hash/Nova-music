package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val audioUri: String,
    val originalFileName: String,
    val fileExtension: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val coverImagePath: String? = null,
    val artist: String? = null,
    val addedAtMs: Long = System.currentTimeMillis(),
)
