package com.zelloD.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.zelloD.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

data class VideoDetails(
    val url: String,
    val title: String,
    val author: String = "Unknown Creator",
    val durationText: String = "",
    val viewsText: String = "",
    val isPlaylist: Boolean = false,
    val thumbnailUrl: String? = null
)

sealed interface FetchState {
    object Idle : FetchState
    object Fetching : FetchState
    data class Success(val details: VideoDetails) : FetchState
    data class Error(val message: String) : FetchState
}

class DownloadViewModel(
    application: Application,
    private val repository: DownloadRepository
) : AndroidViewModel(application) {

    // Inputs
    var urlInput by mutableStateOf("")
    var selectedFormat by mutableStateOf("MP4") // MP4, MP3, WEBM, M4A
    var selectedQuality by mutableStateOf("1080p") // 1080p, 720p, 480p, Audio
    var isPlaylistEnabled by mutableStateOf(false)
    var hasSubtitlesEnabled by mutableStateOf(false)

    // Keep track of recently completed download IDs (for 2 seconds)
    val recentlyCompletedIds = mutableStateListOf<Int>()

    // Simulated head-start progress per download id, shown while yt-dlp is still analyzing
    // the link (before real bytes flow). Kept here so it survives tab switches.
    val simulatedProgress = androidx.compose.runtime.mutableStateMapOf<Int, Float>()
    private var lastDownloadsState: List<DownloadItem> = emptyList()

    // Popup share URL state
    var sharedUrlForPopup by mutableStateOf<String?>(null)

    // simulation fetch state
    var activeFetchState by mutableStateOf<FetchState>(FetchState.Idle)

    fun handleSharedUrl(url: String) {
        urlInput = url
        sharedUrlForPopup = url
        fetchDetails(url)
    }

    fun dismissSharePopup() {
        sharedUrlForPopup = null
        activeFetchState = FetchState.Idle
    }

    // Shared preferences for settings persistence
    private val sharedPrefs = application.getSharedPreferences("zelodown_prefs", Context.MODE_PRIVATE)


    // Reactive Language preferences
    private val _languagePreference = MutableStateFlow(
        sharedPrefs.getString("language", "en") ?: "en"
    )
    val languagePreference: StateFlow<String> = _languagePreference.asStateFlow()

    // Default download options (restored from settings)
    init {
        selectedFormat = sharedPrefs.getString("default_format", "MP4") ?: "MP4"
        selectedQuality = sharedPrefs.getString("default_quality", "1080p") ?: "1080p"
        isPlaylistEnabled = sharedPrefs.getBoolean("default_playlist", false)
        hasSubtitlesEnabled = sharedPrefs.getBoolean("default_subtitles", false)

        viewModelScope.launch {
            repository.allDownloads.collect { newList ->
                if (lastDownloadsState.isNotEmpty()) {
                    newList.forEach { newItem ->
                        val oldItem = lastDownloadsState.find { it.id == newItem.id }
                        if (oldItem != null && 
                            oldItem.status != DownloadItem.Status.COMPLETED && 
                            newItem.status == DownloadItem.Status.COMPLETED
                        ) {
                            if (newItem.id !in recentlyCompletedIds) {
                                recentlyCompletedIds.add(newItem.id)
                                launch {
                                    delay(2000)
                                    recentlyCompletedIds.remove(newItem.id)
                                }
                            }
                        }
                    }
                }
                lastDownloadsState = newList
            }
        }
    }

    // State of downloads flow from Room
    val downloads: StateFlow<List<DownloadItem>> = repository.allDownloads
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val isDownloading: StateFlow<Boolean> = DownloadEngine.isDownloading

    // Actions
    fun fetchDetails(url: String) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isEmpty()) {
            activeFetchState = FetchState.Error("URL field cannot be empty")
            return
        }

        // Show Download Options immediately — no waiting for the user
        activeFetchState = FetchState.Success(
            VideoDetails(
                url = trimmedUrl,
                title = "Analyzing...",
                author = "",
                isPlaylist = isPlaylistEnabled
            )
        )

        // Fetch real info in background and update the card when ready
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val details = DownloadEngine.fetchVideoDetails(getApplication(), trimmedUrl)
                // Only update if the card still shows this same URL (user may have
                // entered another link or reset meanwhile)
                val current = activeFetchState
                if (current is FetchState.Success && current.details.url == trimmedUrl) {
                    activeFetchState = FetchState.Success(
                        details.copy(isPlaylist = isPlaylistEnabled)
                    )
                }
            } catch (e: Exception) {
                // Don't hide options on error — user can still download
                android.util.Log.w("DownloadViewModel", "Background fetch failed: ${e.message}")
            }
        }
    }

    fun triggerDownload(details: VideoDetails) {
        DownloadEngine.startDownload(
            context = getApplication(),
            url = details.url,
            format = selectedFormat,
            quality = if (selectedFormat == "MP4" || selectedFormat == "WEBM") selectedQuality else "Best Quality",
            isPlaylist = isPlaylistEnabled,
            hasSubtitles = hasSubtitlesEnabled,
            repository = repository,
            scope = viewModelScope,
            langCode = languagePreference.value,
            title = details.title
        )

        // Clear input and reset fetch state after launching download task
        urlInput = ""
        activeFetchState = FetchState.Idle
    }

    fun startDownloadDirect() {
        val url = urlInput.trim()
        if (url.isEmpty()) return

        DownloadEngine.startDownload(
            context = getApplication(),
            url = url,
            format = selectedFormat,
            quality = if (selectedFormat == "MP4" || selectedFormat == "WEBM") selectedQuality else "Best Quality",
            isPlaylist = isPlaylistEnabled,
            hasSubtitles = hasSubtitlesEnabled,
            repository = repository,
            scope = viewModelScope,
            langCode = languagePreference.value
        )

        // Clear input and reset fetch state after launching download task
        urlInput = ""
        sharedUrlForPopup = null
        activeFetchState = FetchState.Idle
    }

    fun cancelDownload(id: Int) {
        DownloadEngine.cancelDownload(id, repository, viewModelScope)
    }

    fun pauseDownload(id: Int) {
        DownloadEngine.pauseDownload(id, repository, viewModelScope)
    }

    fun resumeDownload(id: Int) {
        DownloadEngine.resumeDownload(id, repository, viewModelScope, getApplication(), languagePreference.value)
    }

    fun deleteDownload(item: DownloadItem, deleteFile: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            if (deleteFile) {
                item.filePath?.let { path ->
                    try {
                        val file = java.io.File(path)
                        if (file.exists()) {
                            file.delete()
                        }
                        // Clean up from MediaStore index so it doesn't leave ghost entries in other apps/gallery
                        try {
                            val contentResolver = getApplication<Application>().contentResolver
                            val filesUri = android.provider.MediaStore.Files.getContentUri("external")
                            val selection = android.provider.MediaStore.MediaColumns.DATA + "=?"
                            val selectionArgs = arrayOf(path)
                            contentResolver.delete(filesUri, selection, selectionArgs)
                        } catch (e: Exception) {
                            android.util.Log.w("DownloadViewModel", "MediaStore deletion warning: ${e.message}")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("DownloadViewModel", "Failed to delete file: ${e.message}")
                    }
                }
            }
            repository.deleteById(item.id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    // Settings adjustments

    fun updateLanguage(langCode: String) {
        sharedPrefs.edit().putString("language", langCode).apply()
        _languagePreference.value = langCode
    }

    private val _updateChannelPreference = MutableStateFlow(
        sharedPrefs.getString("update_channel", "STABLE") ?: "STABLE"
    )
    val updateChannelPreference: StateFlow<String> = _updateChannelPreference.asStateFlow()

    fun updateUpdateChannel(channelName: String) {
        sharedPrefs.edit().putString("update_channel", channelName).apply()
        _updateChannelPreference.value = channelName
    }

    fun saveDefaultConfig(format: String, quality: String, playlist: Boolean, subtitles: Boolean) {
        sharedPrefs.edit()
            .putString("default_format", format)
            .putString("default_quality", quality)
            .putBoolean("default_playlist", playlist)
            .putBoolean("default_subtitles", subtitles)
            .apply()
        
        selectedFormat = format
        selectedQuality = quality
        isPlaylistEnabled = playlist
        hasSubtitlesEnabled = subtitles
    }

    // ViewModel Factory
    class Factory(
        private val application: Application,
        private val repository: DownloadRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DownloadViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return DownloadViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
