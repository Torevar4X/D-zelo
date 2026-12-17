package com.zelloD.data

import android.content.Context
import android.os.Environment
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URL
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern

object DownloadEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    // Per-item download jobs (one child job per DB item), used for pause / cancel.
    private val activeJobs = ConcurrentHashMap<Int, Job>()

    // Items whose job is being stopped because the user pressed pause (not cancel).
    private val pauseRequested: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    // Items being retried with an alternate YouTube client after YouTube's "not a bot" check
    private val youtubeFallbackIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    // Number of top-level download tasks (a single download or a whole playlist) still running.
    private var activeTaskCount = 0

    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: android.os.PowerManager.WakeLock? = null

    private data class ProgressUpdate(
        val progress: Float,
        val speedText: String,
        val etaText: String,
        val status: DownloadItem.Status
    )

    @Synchronized
    private fun onTaskStarted(context: Context) {
        activeTaskCount++
        _isDownloading.value = true
        acquireWakeLock(context)
    }

    @Synchronized
    private fun onTaskFinished() {
        activeTaskCount = (activeTaskCount - 1).coerceAtLeast(0)
        if (activeTaskCount == 0) {
            _isDownloading.value = false
            releaseWakeLock()
        }
    }

    @Synchronized
    private fun acquireWakeLock(context: Context) {
        try {
            if (wakeLock == null) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                wakeLock = powerManager.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "ZeloDown:DownloadWakeLock").apply {
                    // Safety timeout so a stuck task can never hold the CPU awake forever.
                    acquire(3 * 60 * 60 * 1000L)
                }
                Log.d("DownloadEngine", "WakeLock acquired")
            }
        } catch (e: Exception) {
            Log.w("DownloadEngine", "Could not acquire WakeLock: ${e.message}")
        }
    }

    @Synchronized
    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
                Log.d("DownloadEngine", "WakeLock released")
            }
            wakeLock = null
        } catch (e: Exception) {
            Log.w("DownloadEngine", "Could not release WakeLock: ${e.message}")
        }
    }

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading

    // Extract title from HTML pages gracefully using both <title> and OpenGraph / metadata tags
    suspend fun fetchUrlTitle(urlStr: String): String = withContext(Dispatchers.IO) {
        try {
            if (!urlStr.startsWith("http://") && !urlStr.startsWith("https://")) {
                return@withContext "Custom URL Stream"
            }

            // 1. Try extracting with YoutubeDL first if initialized
            try {
                val request = com.yausername.youtubedl_android.YoutubeDLRequest(urlStr)
                val info = com.yausername.youtubedl_android.YoutubeDL.getInstance().getInfo(request)
                val infoTitle = info.title
                if (!infoTitle.isNullOrEmpty()) {
                    return@withContext infoTitle
                }
            } catch (e: Exception) {
                Log.w("DownloadEngine", "YoutubeDL getInfo failed, trying fallback: ${e.message}")
            }

            // 2. Try oEmbed for YouTube
            val isYouTube = isYouTubeUrl(urlStr)
            if (isYouTube) {
                try {
                    val encodedUrl = java.net.URLEncoder.encode(urlStr, "UTF-8")
                    val oEmbedUrl = "https://www.youtube.com/oembed?url=$encodedUrl&format=json"
                    val request = Request.Builder().url(oEmbedUrl).build()
                    client.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val body = response.body?.string()
                            if (!body.isNullOrEmpty()) {
                                val json = JSONObject(body)
                                val oTitle = json.optString("title")
                                if (oTitle.isNotEmpty()) {
                                    return@withContext oTitle
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w("DownloadEngine", "YouTube oEmbed fallback failed: ${e.message}")
                }
            }

            // 3. Try standard OkHttp scraper
            val request = Request.Builder()
                .url(urlStr)
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext parseDomainTitle(urlStr)
                val bodyString = response.body?.string() ?: return@withContext parseDomainTitle(urlStr)
                
                // Try OpenGraph title first
                var extractedTitle = extractMetaTag(bodyString, "og:title")
                
                // Try Twitter Title
                if (extractedTitle.isNullOrEmpty()) {
                    extractedTitle = extractMetaTag(bodyString, "twitter:title")
                }
                
                // Try general meta title
                if (extractedTitle.isNullOrEmpty()) {
                    extractedTitle = extractMetaTag(bodyString, "title")
                }
                
                // Try standard <title> tag
                if (extractedTitle.isNullOrEmpty()) {
                    val matcher = Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE).matcher(bodyString)
                    if (matcher.find()) {
                        extractedTitle = matcher.group(1)?.trim()
                    }
                }
                
                // Fallback to og:description / description if title is extremely generic (e.g., "Instagram" or "YouTube")
                if (extractedTitle.isNullOrEmpty() || 
                    extractedTitle.lowercase() in listOf("instagram", "youtube", "tiktok", "login • instagram", "sign in")) {
                    val ogDesc = extractMetaTag(bodyString, "og:description") ?: extractMetaTag(bodyString, "description")
                    if (!ogDesc.isNullOrEmpty()) {
                        extractedTitle = ogDesc
                    }
                }

                if (!extractedTitle.isNullOrEmpty()) {
                    // Decode html entities and clean title
                    var cleanTitle = decodeHtmlEntities(extractedTitle.trim())
                    
                    if (cleanTitle.endsWith(" - YouTube")) {
                        cleanTitle = cleanTitle.substring(0, cleanTitle.length - 10)
                    }
                    if (cleanTitle.isNotEmpty()) {
                        return@withContext cleanTitle
                    }
                }
                
                return@withContext parseDomainTitle(urlStr)
            }
        } catch (e: Exception) {
            Log.e("DownloadEngine", "Failed to get URL title: ${e.message}")
            return@withContext parseDomainTitle(urlStr)
        }
    }

    private fun extractMetaTag(html: String, value: String): String? {
        try {
            // Pattern 1: Match property/name="..." then content="..."
            val pattern1 = Pattern.compile(
                "<meta[^>]+(?:property|name)=\"\\Q$value\\E\"[^>]+content=\"([^\"]+)\"",
                Pattern.CASE_INSENSITIVE
            )
            var matcher = pattern1.matcher(html)
            if (matcher.find()) return matcher.group(1)

            // Pattern 2: Single-quote version of Pattern 1
            val pattern2 = Pattern.compile(
                "<meta[^>]+(?:property|name)='\\Q$value\\E'[^>]+content='([^']+)'",
                Pattern.CASE_INSENSITIVE
            )
            matcher = pattern2.matcher(html)
            if (matcher.find()) return matcher.group(1)

            // Pattern 3: Match content="..." then property/name="..."
            val pattern3 = Pattern.compile(
                "<meta[^>]+content=\"([^\"]+)\"[^>]+(?:property|name)=\"\\Q$value\\E\"",
                Pattern.CASE_INSENSITIVE
            )
            matcher = pattern3.matcher(html)
            if (matcher.find()) return matcher.group(1)

            // Pattern 4: Single-quote version of Pattern 3
            val pattern4 = Pattern.compile(
                "<meta[^>]+content='([^']+)'[^>]+(?:property|name)='\\Q$value\\E'",
                Pattern.CASE_INSENSITIVE
            )
            matcher = pattern4.matcher(html)
            if (matcher.find()) return matcher.group(1)
            
            // Pattern 5: Handle cases with unquoted/mixed spacing
            val pattern5 = Pattern.compile(
                "<meta[^>]+(?:property|name)=[\"']?\\Q$value\\E[\"']?[^>]+content=[\"']([^\"']+)[\"']",
                Pattern.CASE_INSENSITIVE
            )
            matcher = pattern5.matcher(html)
            if (matcher.find()) return matcher.group(1)
        } catch (ignored: Exception) {}
        return null
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#x27;", "'")
            .replace("&#x2F;", "/")
            .replace("&nbsp;", " ")
            .replace("&#40;", "(")
            .replace("&#41;", ")")
    }

    private fun parseDomainTitle(urlStr: String): String {
        return try {
            val url = URL(urlStr)
            val host = url.host.lowercase()
            val cleanedHost = host.replace("www.", "")
                .replace(".com", "")
                .replace(".net", "")
                .replace(".org", "")
                .replace(".co", "")
                .replace("en.", "")
            
            val capitalizedHost = cleanedHost.replaceFirstChar { 
                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() 
            }

            // Custom handling for YouTube
            if (isYouTubeUrl(urlStr)) {
                val videoId = if (hostIs(urlStr, "youtu.be")) {
                    url.path.substringAfter("/", "").takeIf { it.isNotEmpty() }
                } else {
                    val query = url.query ?: ""
                    query.split("&")
                        .firstOrNull { it.startsWith("v=") }
                        ?.substringAfter("v=")
                }
                if (!videoId.isNullOrEmpty()) {
                    return "YouTube Video ($videoId)"
                }
                return "YouTube Video"
            }

            // Custom handling for Instagram
            if (hostIs(urlStr, "instagram.com")) {
                val pathSegments = url.path.split("/").filter { it.isNotEmpty() }
                val type = pathSegments.firstOrNull()?.replaceFirstChar { it.uppercase() } ?: "Post"
                val id = pathSegments.getOrNull(1) ?: ""
                if (id.isNotEmpty()) {
                    return "Instagram $type ($id)"
                }
                return "Instagram Post"
            }

            // Custom handling for TikTok
            if (hostIs(urlStr, "tiktok.com")) {
                val pathSegments = url.path.split("/").filter { it.isNotEmpty() }
                val lastSeg = pathSegments.lastOrNull() ?: "Video"
                if (lastSeg.all { it.isDigit() }) {
                    return "TikTok Video ($lastSeg)"
                }
                val username = pathSegments.firstOrNull { it.startsWith("@") }
                if (username != null) {
                    return "TikTok Video by $username"
                }
                return "TikTok Video"
            }

            // General fallback
            val path = url.path
            val lastSegment = path.split("/").lastOrNull { it.isNotEmpty() }?.take(16) ?: "Media"
            "$capitalizedHost $lastSegment"
        } catch (e: Exception) {
            "D-Zelo Media item"
        }
    }

    private val speedPattern = Regex("""\bat\s+~?\s*([0-9.]+\s*[KMGT]?i?B/s)""", RegexOption.IGNORE_CASE)

    // Pulls "2.1MiB/s" out of a yt-dlp progress line; empty when the line has no speed yet
    private fun extractSpeed(line: String?): String =
        line?.let { speedPattern.find(it)?.groupValues?.get(1)?.replace(" ", "") } ?: ""

    // True when the URL's host is one of the domains or a subdomain of it.
    // (Substring checks mislabelled e.g. youtube-dl.bandcamp.com as YouTube.)
    private fun hostIs(urlStr: String, vararg domains: String): Boolean {
        val host = try { URL(urlStr).host.lowercase() } catch (e: Exception) { return false }
        return domains.any { host == it || host.endsWith(".$it") }
    }

    private fun isYouTubeUrl(urlStr: String) = hostIs(urlStr, "youtube.com", "youtu.be", "youtube-nocookie.com")

    fun isDirectFileUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.endsWith(".mp4") || lower.endsWith(".mp3") || lower.endsWith(".m4a") ||
               lower.endsWith(".webm") || lower.endsWith(".mkv") || lower.endsWith(".avi") ||
               lower.endsWith(".mov") || lower.endsWith(".png") || lower.endsWith(".jpg") ||
               lower.endsWith(".jpeg") || lower.endsWith(".gif")
    }

    // Build the yt-dlp format selector string based on user selections
    private fun buildFormatSelector(format: String, quality: String): String {
        val isBest = quality.contains("best", ignoreCase = true)
        val height = if (isBest) null else {
            when (quality.lowercase()) {
                "low" -> 480
                "medium" -> 720
                else -> quality.replace(Regex("[^0-9]"), "").toIntOrNull()
            }
        }

        return when (format.lowercase()) {
            "mp3" -> "bestaudio/best"
            "m4a" -> "bestaudio[ext=m4a]/bestaudio/best"
            "webm" -> {
                if (height != null) {
                    "bestvideo[ext=webm][height<=$height]+bestaudio[ext=webm]/bestvideo[ext=webm]+bestaudio/best/bestvideo+bestaudio/best"
                } else {
                    "bestvideo[ext=webm]+bestaudio[ext=webm]/bestvideo[ext=webm]+bestaudio/best"
                }
            }
            // mp4: the actual choice is made by mp4SortOrder() (H.264 + AAC first), so any
            // video+audio pair or single file is allowed here as a fallback.
            else -> "bv*+ba/b"
        }
    }

    // MP4 files must be H.264 video + AAC audio to play everywhere: WhatsApp, Instagram,
    // galleries and older phones reject AV1 / VP9 / Opus inside MP4 ("Error in parsing the
    // video format"), and Facebook / YouTube often serve those codecs as their "best" format.
    private fun mp4SortOrder(quality: String): String {
        val isBest = quality.contains("best", ignoreCase = true)
        val height = if (isBest) null else {
            when (quality.lowercase()) {
                "low" -> 480
                "medium" -> 720
                else -> quality.replace(Regex("[^0-9]"), "").toIntOrNull()
            }
        }
        return if (height != null) "vcodec:h264,res:$height,acodec:aac,ext:mp4:m4a"
        else "vcodec:h264,res,acodec:aac,ext:mp4:m4a"
    }

    fun startDownload(
        context: Context,
        url: String,
        format: String,
        quality: String,
        isPlaylist: Boolean,
        hasSubtitles: Boolean,
        repository: DownloadRepository,
        scope: CoroutineScope,
        langCode: String = "en",
        resumeItemId: Int? = null,
        title: String? = null
    ) {
        val appContext = context.applicationContext
        onTaskStarted(appContext)
        DownloadService.start(appContext)
        downloadScope.launch {
          try {
            val appLocale = when (langCode) {
                "ar" -> Locale.forLanguageTag("ar")
                "ku" -> Locale.forLanguageTag("ku")
                else -> Locale.ENGLISH
            }

            if (isPlaylist && resumeItemId == null) {
                // Enumerate playlist entries with yt-dlp flat extraction
                val playlistItems = mutableListOf<Pair<String, String>>() // url to title
                try {
                    val enumRequest = com.yausername.youtubedl_android.YoutubeDLRequest(url).apply {
                        addOption("--flat-playlist")
                        addOption("-J") // dump entire playlist as single JSON
                        addOption("--quiet")
                    }
                    val result = com.yausername.youtubedl_android.YoutubeDL.getInstance().execute(enumRequest, null)
                    val json = org.json.JSONObject(result.out)
                    val entries = json.optJSONArray("entries")
                    if (entries != null) {
                        for (i in 0 until entries.length()) {
                            val entry = entries.optJSONObject(i) ?: continue
                            // Prefer full page URLs. Only YouTube flat entries may carry a bare id;
                            // never build a YouTube link for another site's playlist.
                            val rawUrl = entry.optString("url", "")
                            val pageUrl = entry.optString("webpage_url", "")
                            val extractor = (entry.optString("ie_key", "") + entry.optString("extractor_key", "")).lowercase()
                            val id = entry.optString("id", "")
                            val entryUrl = when {
                                rawUrl.startsWith("http") -> rawUrl
                                pageUrl.startsWith("http") -> pageUrl
                                id.isNotEmpty() && extractor.contains("youtube") -> "https://www.youtube.com/watch?v=$id"
                                else -> ""
                            }
                            // Some sites (e.g. SoundCloud) list no titles here; "Analyzing..." makes
                            // runItem look the real title up before that entry downloads
                            val entryTitle = entry.optString("title", "").ifBlank { "Analyzing..." }
                            if (entryUrl.isNotEmpty()) playlistItems.add(entryUrl to entryTitle)
                        }
                    }
                } catch (e: Exception) {
                    Log.w("DownloadEngine", "Playlist enumeration failed, falling back: ${e.message}")
                }

                if (playlistItems.isEmpty()) {
                    // Fallback: single item download with original URL
                    val playlistTitle = title ?: fetchUrlTitle(url)
                    val pendingItem = DownloadItem(
                        url = url,
                        title = playlistTitle,
                        format = format.uppercase(appLocale),
                        quality = quality,
                        status = DownloadItem.Status.EXTRACTING,
                        isPlaylist = true,
                        hasSubtitles = hasSubtitles,
                        progress = 0f
                    )
                    val id = repository.insertOrUpdate(pendingItem).toInt()
                    downloadSingleItemFlow(context, id, repository, appLocale, format, quality, hasSubtitles)
                } else {
                    // Download each playlist entry as its own DB item sequentially
                    for ((entryUrl, entryTitle) in playlistItems) {
                        val item = DownloadItem(
                            url = entryUrl,
                            title = entryTitle,
                            format = format.uppercase(appLocale),
                            quality = quality,
                            status = DownloadItem.Status.PENDING,
                            isPlaylist = false,
                            hasSubtitles = hasSubtitles,
                            progress = 0f
                        )
                        val itemId = repository.insertOrUpdate(item).toInt()
                        try {
                            downloadSingleItemFlow(context, itemId, repository, appLocale, format, quality, hasSubtitles)
                        } catch (e: Exception) {
                            Log.e("DownloadEngine", "Playlist entry failed [$entryUrl]: ${e.message}")
                        }
                    }
                }
            } else if (resumeItemId != null) {
                downloadSingleItemFlow(context, resumeItemId, repository, appLocale, format, quality, hasSubtitles)
            } else {
                val initialItem = DownloadItem(
                    url = url,
                    title = title ?: "Contacting live yt-dlp extractor...",
                    format = format.uppercase(appLocale),
                    quality = quality,
                    status = if (title != null) DownloadItem.Status.DOWNLOADING else DownloadItem.Status.EXTRACTING,
                    isPlaylist = false,
                    hasSubtitles = hasSubtitles,
                    progress = if (title != null) 0.02f else 0f
                )
                val id = repository.insertOrUpdate(initialItem).toInt()
                downloadSingleItemFlow(context, id, repository, appLocale, format, quality, hasSubtitles)
            }
          } catch (e: Exception) {
            if (e !is CancellationException) Log.e("DownloadEngine", "Download task failed: ${e.message}", e)
          } finally {
            onTaskFinished()
          }
        }
    }

    // Runs one DB item in its own child job, so pausing/cancelling one playlist
    // entry stops only that entry and the playlist loop moves on to the next one.
    private suspend fun downloadSingleItemFlow(
        context: Context,
        id: Int,
        repository: DownloadRepository,
        appLocale: Locale,
        format: String,
        quality: String,
        hasSubtitles: Boolean
    ) = coroutineScope {
        val job = launch(start = CoroutineStart.LAZY) {
            runItem(context, id, repository, appLocale, format, quality, hasSubtitles)
        }
        activeJobs[id] = job
        try {
            job.start()
            job.join()
        } finally {
            activeJobs.remove(id, job)
            pauseRequested.remove(id)
            youtubeFallbackIds.remove(id)
        }
    }

    // Writes the final state of an item that was stopped by pause or cancel.
    private suspend fun markStopped(id: Int, repository: DownloadRepository) {
        val existing = repository.getDownloadById(id) ?: return
        if (pauseRequested.remove(id)) {
            repository.update(existing.copy(status = DownloadItem.Status.PAUSED, speedText = "", etaText = "Paused"))
            Log.d("DownloadEngine", "Download job paused: $id")
        } else {
            repository.update(existing.copy(status = DownloadItem.Status.FAILED, speedText = "", etaText = "Cancelled"))
            Log.d("DownloadEngine", "Download job cancelled: $id")
        }
    }

    private suspend fun runItem(
        context: Context,
        id: Int,
        repository: DownloadRepository,
        appLocale: Locale,
        format: String,
        quality: String,
        hasSubtitles: Boolean
    ) {
        try {
            var item = repository.getDownloadById(id) ?: return

            // Resolve title if still a placeholder (set by instant-fetch mode)
            if (item.title.contains("Contacting live yt-dlp extractor...") ||
                item.title.contains("Analyzing...") ||
                item.title.isEmpty()) {
                val parsedTitle = fetchUrlTitle(item.url)
                item = item.copy(
                    title = parsedTitle,
                    status = DownloadItem.Status.EXTRACTING,
                    progress = 0.03f,
                    speedText = "Contacting extractor..."
                )
                repository.update(item)
            }

            // Determine output folder and extension
            val isAudio = format.equals("mp3", ignoreCase = true) || format.equals("m4a", ignoreCase = true)
            val subfolderName = if (isAudio) "Audios" else "Videos"
            val fileExtension = when (format.lowercase()) {
                "mp3"  -> "mp3"
                "m4a"  -> "m4a"
                "webm" -> "webm"
                else   -> "mp4"
            }

            var targetDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Zello/$subfolderName"
            )
            // mkdirs() reports failure by returning false (it rarely throws), so check the result
            val publicDirUsable = try {
                (targetDir.isDirectory || targetDir.mkdirs()) && targetDir.canWrite()
            } catch (e: Exception) {
                false
            }
            if (!publicDirUsable) {
                Log.w("DownloadEngine", "Public Downloads folder not writable, using app-specific folder")
                targetDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
                    "Zello/$subfolderName"
                )
                try { targetDir.mkdirs() } catch (ignored: Exception) {}
            }

            // Keep letters/digits from any script (Arabic, Kurdish, ...) — not just ASCII
            val cleanedName = item.title
                .replace("[^\\p{L}\\p{M}\\p{N}\\s\\-_]".toRegex(), "")
                .replace("\\s+".toRegex(), "_")
                .take(60)
                .trimEnd('_')
                .ifEmpty { "media" }
            val outputTemplate = "${targetDir.absolutePath}/${cleanedName}_${id}.%(ext)s"

            // Mark as DOWNLOADING
            item = item.copy(
                status = DownloadItem.Status.DOWNLOADING,
                progress = 0.05f,
                speedText = "Starting download..."
            )
            repository.update(item)

            // Build the yt-dlp request
            val ytRequest = com.yausername.youtubedl_android.YoutubeDLRequest(item.url).apply {
                addOption("-o", outputTemplate)
                addOption("--no-playlist")
                addOption("--retries", "3")
                addOption("--fragment-retries", "3")
                addOption("--concurrent-fragments", "4")
                addOption("--no-warnings")

                // Format selector
                addOption("-f", buildFormatSelector(format, quality))
                if (!isAudio && fileExtension != "webm") {
                    addOption("-S", mp4SortOrder(quality))
                    // Put the index (moov atom) at the start so messengers can read the file right away
                    addOption("--postprocessor-args", "Merger+ffmpeg_o:-movflags +faststart")
                }

                // Audio extraction post-processors
                if (format.equals("mp3", ignoreCase = true)) {
                    addOption("--extract-audio")
                    addOption("--audio-format", "mp3")
                    addOption("--audio-quality", "0")
                } else if (format.equals("m4a", ignoreCase = true)) {
                    addOption("--extract-audio")
                    addOption("--audio-format", "m4a")
                    addOption("--audio-quality", "0")
                }

                // Point yt-dlp to the FFmpeg binary bundled by youtubedl-android.
                try {
                    val ffmpegBin = File(context.noBackupFilesDir, "youtubedl-android/ffmpeg")
                    if (ffmpegBin.exists()) {
                        addOption("--ffmpeg-location", ffmpegBin.absolutePath)
                    }
                } catch (e: Exception) {
                    Log.w("DownloadEngine", "Could not set ffmpeg location: ${e.message}")
                }

                // Second attempt after a YouTube bot check: the android_vr client is often let through
                if (id in youtubeFallbackIds) {
                    addOption("--extractor-args", "youtube:player_client=android_vr,default")
                }

                // Additional platform headers to bypass bot detection on public links
                val url = item.url.lowercase()
                if (url.contains("instagram.com")) {
                    addOption("--add-header", "Referer:https://www.instagram.com/")
                    addOption("--add-header", "Origin:https://www.instagram.com")
                }

                // Subtitles Configuration: Write, auto-generate fallback, and embed subtitles if requested
                if (hasSubtitles && !isAudio) {
                    addOption("--write-subs")
                    addOption("--write-auto-subs")
                    addOption("--embed-subs")
                    // Delete the loose .vtt files once they are embedded in the video
                    addOption("--compat-options", "no-keep-subs")
                    // "all" asks YouTube for ~150 auto-translated tracks, which gets rate-limited (HTTP 429)
                    // and can fail the whole download. Fetch the app language + English, originals included.
                    // Exact codes only ("en.*" also matched translated tracks like en-de and got rate-limited)
                    val appLang = appLocale.language.ifEmpty { "en" }
                    val langs = linkedSetOf(appLang, "$appLang-orig", "en", "en-orig").joinToString(",")
                    addOption("--sub-langs", langs)
                    addOption("--sleep-subtitles", "1")
                    // A failed subtitle track must not abort the video itself (yt-dlp does that by default)
                    addOption("--ignore-errors")
                }

                // Merge video+audio into the container the user picked (WEBM used to end up as .mp4)
                if (!isAudio) {
                    // "webm/mkv": use WEBM when the streams fit it (VP9/AV1 + Opus), else MKV instead of failing
                    addOption("--merge-output-format", if (fileExtension == "webm") "webm/mkv" else "mp4")
                }
            }

            // Execute with live progress. The yt-dlp callback only publishes the latest
            // value; a separate writer saves it to the DB at most every 400 ms instead of
            // blocking the download thread with a DB read+write on every tick.
            val progressFlow = MutableStateFlow<ProgressUpdate?>(null)
            coroutineScope {
                val writer = launch {
                    progressFlow.filterNotNull().collect { update ->
                        val current = repository.getDownloadById(id) ?: return@collect
                        repository.update(
                            current.copy(
                                progress = update.progress.coerceAtLeast(current.progress),
                                speedText = update.speedText,
                                etaText = update.etaText,
                                status = update.status
                            )
                        )
                        delay(400)
                    }
                }
                try {
                    com.yausername.youtubedl_android.YoutubeDL.getInstance().execute(
                        ytRequest,
                        processId = "download_$id"
                    ) { progressFloat, etaSec, outputLine ->
                        // The 3rd value is yt-dlp's raw output line ("[download]  59.4% of 10MiB at 2.1MiB/s ETA 00:04"),
                        // not a speed: only the speed part is shown in the UI.
                        val normalised = (progressFloat / 100f).coerceIn(0f, 1f)
                        val isMerging = progressFloat >= 100f
                        progressFlow.value = ProgressUpdate(
                            progress = 0.05f + normalised * 0.88f,
                            speedText = if (isMerging) "" else extractSpeed(outputLine),
                            etaText = if (isMerging) "Merging & embedding tags..." else if (etaSec > 0) "ETA: ${etaSec}s" else "",
                            status = if (isMerging) DownloadItem.Status.CONVERTING else DownloadItem.Status.DOWNLOADING
                        )
                    }
                } finally {
                    // Make sure no late progress write lands after the final status below
                    withContext(NonCancellable) { writer.cancelAndJoin() }
                }
            }

            // Locate the actual output file produced by yt-dlp
            var finalFilePath: String? = null
            val possibleExtensions = listOf(fileExtension, "mp4", "mkv", "webm", "m4a", "mp3")
            for (ext in possibleExtensions) {
                val candidate = File("${targetDir.absolutePath}/${cleanedName}_${id}.$ext")
                if (candidate.exists() && candidate.length() > 1024) {
                    finalFilePath = candidate.absolutePath
                    break
                }
            }
            // Fallback: scan directory for any finished file with our id suffix. Skip yt-dlp's
            // per-format pieces (name_ID.f137.mp4 / name_ID.f140.m4a), leftovers and subtitles:
            // those are not a playable result on their own.
            val ownFiles = targetDir.listFiles()
                ?.filter { it.name.startsWith("${cleanedName}_${id}.") && it.length() > 1024 }
                .orEmpty()
            val formatPiece = Regex("_${id}\\.f\\d+[^.]*\\.")
            if (finalFilePath == null) {
                ownFiles
                    .filterNot { formatPiece.containsMatchIn(it.name) }
                    .filterNot { it.extension.lowercase() in setOf("part", "ytdl", "vtt", "srt", "ass", "json", "temp") }
                    .maxByOrNull { it.lastModified() }
                    ?.let { finalFilePath = it.absolutePath }
            }
            if (finalFilePath == null && ownFiles.any { formatPiece.containsMatchIn(it.name) }) {
                // Video and audio were downloaded separately but never merged
                throw IllegalStateException(
                    "Could not merge video and audio: FFmpeg failed to run on this device " +
                    "(16 KB memory-page devices are not supported by the bundled FFmpeg yet)."
                )
            }

            val fileSizeBytes = finalFilePath?.let { File(it).length() } ?: 0L
            val totalSizeText = if (fileSizeBytes > 0)
                String.format(Locale.ENGLISH, "%.1f MB", fileSizeBytes.toDouble() / (1024 * 1024))
            else "—"

            // Notify MediaStore so the file appears in Files / Gallery immediately
            if (finalFilePath != null) {
                try {
                    android.media.MediaScannerConnection.scanFile(context, arrayOf(finalFilePath), null, null)
                } catch (e: Exception) {
                    Log.w("DownloadEngine", "MediaScanner error: ${e.message}")
                }
            }

            item = item.copy(
                progress = 1.0f,
                status = DownloadItem.Status.COMPLETED,
                speedText = "",
                etaText = "Completed",
                filePath = finalFilePath,
                sizeInBytes = fileSizeBytes,
                totalSizeText = totalSizeText
            )
            repository.update(item)

        } catch (e: Exception) {
            // Pause/cancel cancel this job and kill the yt-dlp process, which can surface
            // either as CancellationException or as a yt-dlp error — treat both as "stopped".
            if (e is CancellationException || !coroutineContext.isActive) {
                withContext(NonCancellable) { markStopped(id, repository) }
                return
            }
            val existing = repository.getDownloadById(id)
            if (existing != null) {
                val rawMessage = e.localizedMessage ?: e.message ?: "Download failed"
                
                // Catch login walls on Facebook/Instagram and try direct scraping fallback
                val urlLower = existing.url.lowercase()
                val isMetaLink = urlLower.contains("instagram.com") || 
                                 urlLower.contains("facebook.com") || 
                                 urlLower.contains("fb.watch")
                // YouTube's "Sign in to confirm you're not a bot" check is often per-client and
                // intermittent: retry once with an alternate player client before failing.
                val isYouTube = isYouTubeUrl(existing.url)
                if (isYouTube && rawMessage.contains("not a bot", ignoreCase = true) && youtubeFallbackIds.add(id)) {
                    Log.i("DownloadEngine", "YouTube bot check hit, retrying with alternate client")
                    repository.update(existing.copy(status = DownloadItem.Status.EXTRACTING, speedText = "", etaText = "Retrying..."))
                    runItem(context, id, repository, appLocale, format, quality, hasSubtitles)
                    return
                }

                if (isMetaLink && !urlLower.contains("direct_cdn=true")) {
                    Log.i("DownloadEngine", "Login wall detected for Meta link. Attempting direct HTML scraping fallback...")
                    val scrapedUrl = tryScrapeDirectVideoUrl(existing.url)
                    if (scrapedUrl != null) {
                        Log.i("DownloadEngine", "Direct CDN URL resolved: $scrapedUrl")
                        val separator = if (scrapedUrl.contains("?")) "&" else "?"
                        val updatedUrl = "$scrapedUrl${separator}direct_cdn=true"
                        val updatedItem = existing.copy(
                            url = updatedUrl,
                            status = DownloadItem.Status.PENDING,
                            speedText = "Retrying direct CDN link..."
                        )
                        repository.update(updatedItem)
                        // Retry in the same job with the direct CDN URL
                        runItem(context, id, repository, appLocale, format, quality, hasSubtitles)
                        return
                    }
                }

                // Detect login-wall / cookie errors and give a helpful message
                val friendlyMessage = when {
                    rawMessage.contains("DRM protected", ignoreCase = true) ->
                        "DRM protected: this item is encrypted by the site and cannot be downloaded."
                    rawMessage.contains("impersonat", ignoreCase = true) || rawMessage.contains("TLS fingerprint", ignoreCase = true) ->
                        "This site blocks downloader apps (it requires browser impersonation, which is not available on Android)."
                    rawMessage.contains("not a bot", ignoreCase = true) ->
                        "YouTube blocked this request from your network (bot check). Wait a few minutes or switch network (Wi-Fi/mobile data), then retry."
                    rawMessage.contains("empty media response", ignoreCase = true) ||
                    rawMessage.contains("cookies", ignoreCase = true) ||
                    rawMessage.contains("login", ignoreCase = true) ||
                    rawMessage.contains("sign in", ignoreCase = true) ||
                    rawMessage.contains("private", ignoreCase = true) ->
                        "Login required: This content needs you to be logged in. Open the link in Chrome first (so Chrome has your login cookies), then retry."
                    rawMessage.contains("not available", ignoreCase = true) ||
                    rawMessage.contains("unavailable", ignoreCase = true) ->
                        "Content unavailable: The video may be private, geo-blocked, or deleted."
                    rawMessage.contains("HTTP Error 429", ignoreCase = true) ->
                        "Rate limited: Too many requests. Please wait a few minutes and retry."
                    rawMessage.contains("HTTP Error 403", ignoreCase = true) ->
                        "Access denied (403): The platform blocked this request. Try again later."
                    else -> rawMessage
                }
                repository.update(
                    existing.copy(
                        status = DownloadItem.Status.FAILED,
                        speedText = "",
                        etaText = friendlyMessage
                    )
                )
            }
            Log.e("DownloadEngine", "Download failed: ${e.message}", e)
        }
    }

    fun cancelDownload(id: Int, repository: DownloadRepository, scope: CoroutineScope) {
        pauseRequested.remove(id)
        val job = activeJobs[id]
        // Cancel the job first so its error handler knows this was a user stop, then kill yt-dlp
        job?.cancel()
        try {
            com.yausername.youtubedl_android.YoutubeDL.getInstance().destroyProcessById("download_$id")
        } catch (e: Exception) {
            Log.w("DownloadEngine", "YoutubeDL destroy failed: ${e.message}")
        }
        if (job == null) {
            // Not running (e.g. a paused item): just mark it cancelled
            scope.launch(Dispatchers.IO) {
                val existing = repository.getDownloadById(id)
                if (existing != null) {
                    repository.update(existing.copy(status = DownloadItem.Status.FAILED, speedText = "", etaText = "Cancelled"))
                }
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun pauseDownload(id: Int, repository: DownloadRepository, scope: CoroutineScope) {
        val job = activeJobs[id] ?: return
        pauseRequested.add(id)
        // The job's stop handler writes PAUSED once the job has really stopped
        job.cancel()
        try {
            com.yausername.youtubedl_android.YoutubeDL.getInstance().destroyProcessById("download_$id")
        } catch (e: Exception) {
            Log.w("DownloadEngine", "YoutubeDL destroy failed on pause: ${e.message}")
        }
    }

    fun resumeDownload(id: Int, repository: DownloadRepository, scope: CoroutineScope, context: Context, langCode: String = "en") {
        scope.launch(Dispatchers.Default) {
            val existing = repository.getDownloadById(id) ?: return@launch
            startDownload(
                context = context,
                url = existing.url,
                format = existing.format,
                quality = existing.quality,
                isPlaylist = existing.isPlaylist,
                hasSubtitles = existing.hasSubtitles,
                repository = repository,
                scope = scope,
                langCode = langCode,
                resumeItemId = id
            )
        }
    }

    suspend fun fetchVideoDetails(context: Context, urlStr: String): com.zelloD.ui.VideoDetails = withContext(Dispatchers.IO) {
        var title = "Media Item"
        var author = "Unknown Creator"
        // Left empty when unknown; the UI hides empty fields instead of showing made-up numbers
        var durationText = ""
        var viewsText = ""

        // 1. Try YoutubeDL first (with 2.5s timeout)
        try {
            val info = withTimeoutOrNull(2500) {
                val request = com.yausername.youtubedl_android.YoutubeDLRequest(urlStr)
                com.yausername.youtubedl_android.YoutubeDL.getInstance().getInfo(request)
            }
            if (info != null) {
                val infoTitle = info.title
                if (!infoTitle.isNullOrEmpty()) title = infoTitle
                val infoUploader = info.uploader
                if (!infoUploader.isNullOrEmpty()) author = infoUploader
                val duration = info.duration
                if (duration > 0) {
                    val mins = duration / 60
                    val secs = duration % 60
                    durationText = String.format(Locale.ENGLISH, "%d:%02d", mins, secs)
                }
                val viewCountStr = info.viewCount
                val viewCount = viewCountStr?.toLongOrNull()
                if (viewCount != null && viewCount > 0) {
                    viewsText = if (viewCount >= 1_000_000) {
                        String.format(Locale.ENGLISH, "%.1fM views", viewCount.toDouble() / 1_000_000)
                    } else if (viewCount >= 1_000) {
                        String.format(Locale.ENGLISH, "%dK views", viewCount / 1_000)
                    } else {
                        "$viewCount views"
                    }
                }
                return@withContext com.zelloD.ui.VideoDetails(
                    url = urlStr, title = title, author = author,
                    durationText = durationText, viewsText = viewsText,
                    thumbnailUrl = info.thumbnail
                )
            }
        } catch (e: Exception) {
            Log.w("DownloadEngine", "fetchVideoDetails YoutubeDL failed: ${e.message}")
        }

        // 2. oEmbed Fallback (Super fast, ~100ms)
        val oEmbed = fetchOEmbedDetails(urlStr)
        if (!oEmbed.title.isNullOrEmpty()) title = oEmbed.title
        if (!oEmbed.author.isNullOrEmpty()) author = oEmbed.author

        // 3. HTML Metadata Fallback
        val htmlMeta = fetchHtmlMetadataDetails(urlStr)
        if (!htmlMeta.title.isNullOrEmpty()) title = htmlMeta.title
        if (!htmlMeta.author.isNullOrEmpty()) author = htmlMeta.author
        if (!htmlMeta.durationText.isNullOrEmpty()) durationText = htmlMeta.durationText
        if (!htmlMeta.viewsText.isNullOrEmpty()) viewsText = htmlMeta.viewsText

        // Complete rest with random matching values if still missing
        if (title == "Media Item") {
            title = parseDomainTitle(urlStr)
        }
        
        com.zelloD.ui.VideoDetails(
            url = urlStr,
            title = title,
            author = author,
            durationText = durationText,
            viewsText = viewsText,
            isPlaylist = false,
            thumbnailUrl = null
        )
    }

    fun updateEngine(context: Context, channelName: String = "NIGHTLY"): String {
        return try {
            val channel = when (channelName.uppercase()) {
                "NIGHTLY" -> com.yausername.youtubedl_android.YoutubeDL.UpdateChannel.NIGHTLY
                "MASTER" -> com.yausername.youtubedl_android.YoutubeDL.UpdateChannel.MASTER
                else -> com.yausername.youtubedl_android.YoutubeDL.UpdateChannel.STABLE
            }
            val status = com.yausername.youtubedl_android.YoutubeDL.getInstance().updateYoutubeDL(context, channel)
            if (status == com.yausername.youtubedl_android.YoutubeDL.UpdateStatus.DONE) {
                "Engine updated to $channelName successfully!"
            } else {
                "Engine is already up to date on $channelName."
            }
        } catch (e: Exception) {
            Log.e("DownloadEngine", "Failed to update engine: ${e.message}")
            "Update failed: ${e.localizedMessage ?: e.message}"
        }
    }

    private data class OEmbedInfo(
        val title: String?,
        val author: String?,
        val durationText: String? = null,
        val viewsText: String? = null
    )

    private suspend fun fetchOEmbedDetails(urlStr: String): OEmbedInfo = withContext(Dispatchers.IO) {
        val isYouTube = isYouTubeUrl(urlStr)
        if (isYouTube) {
            try {
                val encodedUrl = java.net.URLEncoder.encode(urlStr, "UTF-8")
                val oEmbedUrl = "https://www.youtube.com/oembed?url=$encodedUrl&format=json"
                val request = Request.Builder().url(oEmbedUrl).build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string()
                        if (!body.isNullOrEmpty()) {
                            val json = JSONObject(body)
                            val t = json.optString("title", "")
                            val a = json.optString("author_name", "")
                            return@withContext OEmbedInfo(if (t.isEmpty()) null else t, if (a.isEmpty()) null else a)
                        }
                    }
                }
            } catch (ignored: Exception) {}
        }
        return@withContext OEmbedInfo(null, null)
    }

    private suspend fun fetchHtmlMetadataDetails(urlStr: String): OEmbedInfo = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(urlStr)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val html = response.body?.string() ?: ""
                    var title: String? = null
                    var author: String? = null
                    var durationText: String? = null
                    var viewsText: String? = null

                    // 1. Try og:title and twitter:title
                    val titlePattern = Pattern.compile("<meta\\s+(?:property|name)=\"(?:og:title|twitter:title)\"\\s+content=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE)
                    val titleMatcher = titlePattern.matcher(html)
                    if (titleMatcher.find()) title = titleMatcher.group(1)

                    // 2. Try og:site_name or creator as author
                    val authorPattern = Pattern.compile("<meta\\s+(?:property|name)=\"(?:og:site_name|twitter:creator|author)\"\\s+content=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE)
                    val authorMatcher = authorPattern.matcher(html)
                    if (authorMatcher.find()) author = authorMatcher.group(1)

                    // 3. Fallback to <title> tag
                    if (title.isNullOrEmpty()) {
                        val tagPattern = Pattern.compile("<title>([^<]+)</title>", Pattern.CASE_INSENSITIVE)
                        val tagMatcher = tagPattern.matcher(html)
                        if (tagMatcher.find()) title = tagMatcher.group(1)?.trim()
                    }

                    // 4. Try og:video:duration, video:duration or duration
                    val durPattern = Pattern.compile("<meta\\s+(?:property|name|itemprop)=\"(?:video:duration|og:video:duration|duration)\"\\s+content=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE)
                    val durMatcher = durPattern.matcher(html)
                    if (durMatcher.find()) {
                        val rawDur = durMatcher.group(1) ?: ""
                        durationText = if (rawDur.startsWith("PT", ignoreCase = true)) parseIso8601Duration(rawDur) else parseSecondsDuration(rawDur)
                    }

                    // 5. Try view counts
                    val viewsPattern = Pattern.compile("<meta\\s+(?:property|name|itemprop)=\"(?:interactionCount|og:video:view_count|video:views)\"\\s+content=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE)
                    val viewsMatcher = viewsPattern.matcher(html)
                    if (viewsMatcher.find()) {
                        val rawViews = viewsMatcher.group(1) ?: ""
                        val numericViews = rawViews.replace("[^0-9]".toRegex(), "")
                        val viewsVal = numericViews.toLongOrNull()
                        if (viewsVal != null && viewsVal > 0) {
                            viewsText = if (viewsVal >= 1_000_000) {
                                String.format(Locale.ENGLISH, "%.1fM views", viewsVal.toDouble() / 1_000_000)
                            } else if (viewsVal >= 1_000) {
                                String.format(Locale.ENGLISH, "%dK views", viewsVal / 1_000)
                            } else {
                                "$viewsVal views"
                            }
                        }
                    }

                    return@withContext OEmbedInfo(title, author, durationText, viewsText)
                }
            }
        } catch (ignored: Exception) {}
        return@withContext OEmbedInfo(null, null)
    }

    private fun parseIso8601Duration(isoDuration: String): String? {
        try {
            val pattern = Pattern.compile("PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?", Pattern.CASE_INSENSITIVE)
            val matcher = pattern.matcher(isoDuration)
            if (matcher.matches()) {
                val hours = matcher.group(1)?.toInt() ?: 0
                val minutes = matcher.group(2)?.toInt() ?: 0
                val seconds = matcher.group(3)?.toInt() ?: 0
                return if (hours > 0) {
                    String.format(Locale.ENGLISH, "%d:%02d:%02d", hours, minutes, seconds)
                } else {
                    String.format(Locale.ENGLISH, "%d:%02d", minutes, seconds)
                }
            }
        } catch (ignored: Exception) {}
        return null
    }

    private fun parseSecondsDuration(secondsStr: String): String? {
        try {
            val seconds = secondsStr.toInt()
            if (seconds > 0) {
                val mins = seconds / 60
                val secs = seconds % 60
                return String.format(Locale.ENGLISH, "%d:%02d", mins, secs)
            }
        } catch (ignored: Exception) {}
        return null
    }

    private suspend fun tryScrapeDirectVideoUrl(urlStr: String): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(urlStr)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Mobile Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.5")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val html = response.body?.string() ?: ""
                    
                    val videoPatterns = listOf(
                        Pattern.compile("<meta\\s+(?:property|name)=\"(?:og:video|og:video:url|og:video:secure_url)\"\\s+content=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE),
                        Pattern.compile("\"video_url\":\"([^\"]+)\"", Pattern.CASE_INSENSITIVE),
                        Pattern.compile("<video[^>]*src=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE)
                    )
                    
                    for (pattern in videoPatterns) {
                        val matcher = pattern.matcher(html)
                        if (matcher.find()) {
                            var directUrl = matcher.group(1) ?: continue
                            directUrl = directUrl
                                .replace("\\u0026", "&")
                                .replace("&amp;", "&")
                            if (directUrl.startsWith("http")) {
                                return@withContext directUrl
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("DownloadEngine", "Scraping direct URL failed: ${e.message}")
        }
        return@withContext null
    }
}
