package com.zelloD.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_items")
data class DownloadItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val url: String,
    val title: String,
    val format: String, // MP4, MP3, WEBM, M4A
    val quality: String, // 1080p, 720p, 480p, Audio
    val sizeInBytes: Long = 0L,
    val totalSizeText: String = "Unknown size",
    val progress: Float = 0f, // 0.0 to 1.0
    val speedText: String = "",
    val etaText: String = "",
    val status: Status = Status.PENDING,
    val timestamp: Long = System.currentTimeMillis(),
    val isPlaylist: Boolean = false,
    val hasSubtitles: Boolean = false,
    val filePath: String? = null,
    val thumbnailUrl: String? = null
) {
    enum class Status {
        PENDING,
        EXTRACTING,
        DOWNLOADING,
        CONVERTING,
        COMPLETED,
        FAILED,
        PAUSED
    }
}
