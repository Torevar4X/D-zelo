package com.zelloD.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * One place that prepares yt-dlp + FFmpeg for the whole process, so both the main screen
 * and the quick share-to-download sheet can start the engine (the share sheet may be the
 * first thing that runs after a cold start, with MainActivity never opened).
 */
object EngineBootstrap {
    private val mutex = Mutex()
    @Volatile private var ready = false
    @Volatile private var updateStarted = false

    /** Process-wide scope for work that must outlive any one screen (downloads from the share sheet). */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Initialises the engine once. Returns null on success, or the error message. */
    suspend fun ensureReady(context: Context): String? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (ready) return@withLock null
            val appContext = context.applicationContext
            try {
                initEngines(appContext)
            } catch (e: Exception) {
                Log.e("ZeloDown", "Failed to initialize wrappers, attempting recovery...", e)
                try {
                    val ytDlDir = File(appContext.noBackupFilesDir, "youtubedl-android")
                    if (ytDlDir.exists()) ytDlDir.deleteRecursively()
                    initEngines(appContext)
                } catch (recovery: Exception) {
                    Log.e("ZeloDown", "Failed to recover and initialize wrappers", recovery)
                    return@withLock recovery.message ?: "Unknown recovery failure"
                }
            }
            ready = true
            null
        }
    }

    private fun initEngines(context: Context) {
        com.yausername.youtubedl_android.YoutubeDL.getInstance().init(context)
        com.yausername.ffmpeg.FFmpeg.getInstance().init(context)
    }

    /** Updates yt-dlp to the nightly build once per process, in the background. */
    fun updateInBackground(context: Context) {
        if (!ready || updateStarted) return
        updateStarted = true
        val appContext = context.applicationContext
        appScope.launch(Dispatchers.IO) {
            try {
                DownloadEngine.updateEngine(appContext, "NIGHTLY")
            } catch (e: Exception) {
                Log.e("ZeloDown", "Auto-update of yt-dlp failed: ${e.message}")
            }
        }
    }
}
