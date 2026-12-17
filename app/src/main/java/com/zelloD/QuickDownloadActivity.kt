package com.zelloD

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.zelloD.data.AppDatabase
import com.zelloD.data.DownloadEngine
import com.zelloD.data.DownloadItem
import com.zelloD.data.DownloadRepository
import com.zelloD.data.EngineBootstrap
import com.zelloD.ui.components.DZeloLogo
import com.zelloD.ui.theme.ZeloDownTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Share target: "Share → D-Zelo" from YouTube, TikTok, etc. opens a small sheet over the
 * other app. The user picks format / quality / playlist / subtitles (saved defaults are
 * preselected), taps Download, and watches the progress right there. The main app never
 * opens; the download keeps running in the background (foreground service) if the sheet
 * is closed.
 */
class QuickDownloadActivity : ComponentActivity() {

    private sealed interface SheetState {
        object Choosing : SheetState
        object Starting : SheetState
        data class Tracking(val since: Long) : SheetState
        data class Error(val message: String) : SheetState
    }

    private var state by mutableStateOf<SheetState>(SheetState.Choosing)
    private var sharedUrl by mutableStateOf("")
    private var mediaTitle by mutableStateOf<String?>(null)

    // Options (restored from the defaults saved in Settings)
    private var format by mutableStateOf("MP4")
    private var quality by mutableStateOf("1080p")
    private var playlist by mutableStateOf(false)
    private var subtitles by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val url = if (intent?.action == Intent.ACTION_SEND) {
            extractSharedUrl(intent.getStringExtra(Intent.EXTRA_TEXT))
        } else null

        if (url == null) {
            Toast.makeText(this, "No link found in what was shared", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        sharedUrl = url

        val prefs = getSharedPreferences("zelodown_prefs", Context.MODE_PRIVATE)
        val repository = DownloadRepository(AppDatabase.getDatabase(applicationContext).downloadDao())

        format = savedInstanceState?.getString("format") ?: prefs.getString("default_format", "MP4") ?: "MP4"
        quality = savedInstanceState?.getString("quality") ?: prefs.getString("default_quality", "1080p") ?: "1080p"
        playlist = savedInstanceState?.getBoolean("playlist") ?: prefs.getBoolean("default_playlist", false)
        subtitles = savedInstanceState?.getBoolean("subtitles") ?: prefs.getBoolean("default_subtitles", false)
        savedInstanceState?.getLong("since", 0L)?.takeIf { it > 0 }?.let { state = SheetState.Tracking(it) }

        // Warm up the engine (and fetch the title) while the user picks the options
        lifecycleScope.launch {
            if (EngineBootstrap.ensureReady(applicationContext) == null) {
                try {
                    val details = DownloadEngine.fetchVideoDetails(applicationContext, url)
                    if (details.title.isNotBlank() && details.title != "Media Item") mediaTitle = details.title
                } catch (_: Exception) { /* title is optional */ }
            }
        }

        fun startDownload() {
            if (state != SheetState.Choosing) return
            state = SheetState.Starting
            lifecycleScope.launch {
                val error = EngineBootstrap.ensureReady(applicationContext)
                if (error != null) {
                    state = SheetState.Error("Download engine failed to start: $error")
                    return@launch
                }
                val since = System.currentTimeMillis() - 1000
                val isVideo = format == "MP4" || format == "WEBM"
                DownloadEngine.startDownload(
                    context = applicationContext,
                    url = url,
                    format = format,
                    quality = if (isVideo) quality else "Best Quality",
                    isPlaylist = playlist,
                    hasSubtitles = subtitles && isVideo,
                    repository = repository,
                    // Must outlive this sheet: the download keeps going after it closes
                    scope = EngineBootstrap.appScope,
                    langCode = prefs.getString("language", "en") ?: "en",
                    title = if (playlist) null else mediaTitle
                )
                state = SheetState.Tracking(since)
                EngineBootstrap.updateInBackground(applicationContext)
            }
        }

        setContent {
            ZeloDownTheme {
                val current = state
                // Newest item for this link, created by the download started from this sheet
                val item by remember(current) {
                    if (current is SheetState.Tracking) {
                        repository.allDownloads.map { list ->
                            list.firstOrNull { it.url == url && it.timestamp >= current.since }
                                ?: list.firstOrNull { it.timestamp >= current.since }
                        }
                    } else flowOf(null)
                }.collectAsState(initial = null)

                val onOpenApp = {
                    startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    finish()
                }

                SheetFrame(onOutsideTap = { finish() }) {
                    AnimatedContent(
                        targetState = current is SheetState.Choosing,
                        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
                        label = "sheet_mode"
                    ) { choosing ->
                        if (choosing) {
                            OptionsContent(
                                url = sharedUrl,
                                title = mediaTitle,
                                format = format, onFormat = { format = it },
                                quality = quality, onQuality = { quality = it },
                                playlist = playlist, onPlaylist = { playlist = it },
                                subtitles = subtitles, onSubtitles = { subtitles = it },
                                onCancel = { finish() },
                                onDownload = { startDownload() }
                            )
                        } else {
                            ProgressContent(
                                url = sharedUrl,
                                fallbackTitle = mediaTitle,
                                item = item,
                                errorMessage = (current as? SheetState.Error)?.message,
                                onHide = { finish() },
                                onOpenApp = onOpenApp
                            )
                        }
                    }
                }

                // Close by itself a moment after the file is saved
                LaunchedEffect(item?.status) {
                    if (item?.status == DownloadItem.Status.COMPLETED) {
                        delay(1800)
                        finish()
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("format", format)
        outState.putString("quality", quality)
        outState.putBoolean("playlist", playlist)
        outState.putBoolean("subtitles", subtitles)
        (state as? SheetState.Tracking)?.let { outState.putLong("since", it.since) }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, android.R.anim.fade_out)
    }
}

// ── Frame: dimmed backdrop + card sliding up from the bottom ───────────────────────────────

@Composable
private fun SheetFrame(onOutsideTap: () -> Unit, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val slide by animateFloatAsState(if (visible) 0f else 1f, tween(380, easing = FastOutSlowInEasing), label = "slide")
    val noRipple = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f * (1f - slide)))
            .clickable(interactionSource = noRipple, indication = null, onClick = onOutsideTap),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(12.dp)
                .graphicsLayer {
                    translationY = size.height * slide * 1.2f
                    alpha = 1f - slide
                }
                .clickable(interactionSource = noRipple, indication = null) { /* keep taps inside */ },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Box(Modifier.padding(18.dp)) { content() }
        }
    }
}

@Composable
private fun SheetHeader(heading: String, sub: String, headingColor: Color = MaterialTheme.colorScheme.onSurface, trailing: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DZeloLogo(size = 34.dp, showText = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(heading, fontSize = 15.sp, fontWeight = FontWeight.Black, color = headingColor)
            Text(
                sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        trailing()
    }
}

// ── Step 1: choose what to download ─────────────────────────────────────────────────────────

@Composable
private fun OptionsContent(
    url: String,
    title: String?,
    format: String, onFormat: (String) -> Unit,
    quality: String, onQuality: (String) -> Unit,
    playlist: Boolean, onPlaylist: (Boolean) -> Unit,
    subtitles: Boolean, onSubtitles: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onDownload: () -> Unit
) {
    val isVideo = format == "MP4" || format == "WEBM"
    val isYouTube = remember(url) {
        val host = try { java.net.URI(url).host?.lowercase().orEmpty() } catch (_: Exception) { "" }
        host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com")
    }
    val qualityOptions = if (isYouTube) listOf("1080p", "720p", "480p") else listOf("Best", "Medium", "Low")
    // Keep the quality valid for this kind of link
    LaunchedEffect(isYouTube) {
        if (quality !in qualityOptions) onQuality(qualityOptions.first())
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SheetHeader(heading = "Quick Download", sub = title ?: url)

        OptionLabel("Format")
        ChipRow(listOf("MP4", "WEBM", "MP3", "M4A"), format, onFormat)

        if (isVideo) {
            OptionLabel(if (isYouTube) "Resolution" else "Quality")
            ChipRow(qualityOptions, quality, onQuality, accent = MaterialTheme.colorScheme.tertiary)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToggleChip(
                label = "Playlist mode",
                icon = Icons.AutoMirrored.Filled.List,
                checked = playlist,
                onToggle = { onPlaylist(!playlist) },
                modifier = Modifier.weight(1f)
            )
            ToggleChip(
                label = "Embed subtitles",
                icon = Icons.Default.Subtitles,
                checked = subtitles && isVideo,
                enabled = isVideo,
                onToggle = { onSubtitles(!subtitles) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Text("Cancel", fontWeight = FontWeight.Bold)
            }
            Button(onClick = onDownload, modifier = Modifier.weight(1.6f).height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Download", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(
        text.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 0.dp)
    )
}

@Composable
private fun ChipRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    Row(Modifier.fillMaxWidth().offset(y = (-6).dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ToggleChip(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val accent = MaterialTheme.colorScheme.secondary
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        checked -> accent
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (checked) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(if (checked) Icons.Default.Check else icon, null, tint = contentColor, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = contentColor, maxLines = 1)
    }
}

// ── Step 2: live progress ───────────────────────────────────────────────────────────────────

@Composable
private fun ProgressContent(
    url: String,
    fallbackTitle: String?,
    item: DownloadItem?,
    errorMessage: String?,
    onHide: () -> Unit,
    onOpenApp: () -> Unit
) {
    val status = item?.status
    val failed = errorMessage != null || status == DownloadItem.Status.FAILED
    val done = status == DownloadItem.Status.COMPLETED
    val realProgress = item?.progress ?: 0f
    val accent = MaterialTheme.colorScheme.primary

    // While yt-dlp is analyzing the link the bar already moves (eases toward ~35 %),
    // then real progress fills the rest, so it never jumps backwards.
    var simBase by remember { mutableFloatStateOf(0f) }
    val preparing = !failed && !done && realProgress <= 0.051f
    LaunchedEffect(preparing) {
        while (preparing) {
            simBase += (0.35f - simBase) * 0.03f
            delay(100)
        }
    }
    val target = if (done) 1f else simBase + realProgress.coerceIn(0f, 1f) * (1f - simBase)
    val shown by animateFloatAsState(target, tween(450, easing = FastOutSlowInEasing), label = "quick_progress")

    // Placeholder titles are shown as the link until the real title is known
    val title = item?.title?.takeIf {
        it.isNotBlank() && it != "Analyzing..." && !it.startsWith("Contacting live")
    } ?: fallbackTitle ?: url

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SheetHeader(
            heading = when {
                failed -> "Download failed"
                done -> "Saved to your device"
                else -> "Downloading…"
            },
            sub = title,
            headingColor = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        ) {
            when {
                done -> Icon(Icons.Default.CheckCircle, null, tint = accent, modifier = Modifier.size(28.dp))
                failed -> Icon(Icons.Default.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(28.dp))
                else -> Text("${(shown * 100).toInt()}%", fontSize = 18.sp, fontWeight = FontWeight.Black, color = accent)
            }
        }

        if (failed) {
            Text(
                text = errorMessage ?: item?.etaText?.ifBlank { null } ?: "Something went wrong.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            QuickProgressBar(progress = shown, color = accent)
            val speed = item?.speedText?.takeIf { it.firstOrNull()?.isDigit() == true }
            val sub = when {
                done -> "Find it in D-Zelo → History"
                status == DownloadItem.Status.CONVERTING -> "Merging video and audio…"
                !preparing && speed != null ->
                    listOfNotNull(speed, item?.etaText?.replace("ETA:", "ETA")?.ifBlank { null }).joinToString("  •  ")
                else -> "Keeps going in the background — you can close this"
            }
            Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onOpenApp, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Open D-Zelo", fontWeight = FontWeight.Bold)
            }
            Button(onClick = onHide, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text(if (done || failed) "Close" else "Hide", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuickProgressBar(progress: Float, color: Color) {
    val transition = rememberInfiniteTransition(label = "quick_shimmer")
    val shimmer by transition.animateFloat(
        initialValue = -0.3f, targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shimmer_x"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(color.copy(alpha = 0.75f), color, Color.White.copy(alpha = 0.7f), color),
                        startX = shimmer * 900f - 300f,
                        endX = shimmer * 900f + 300f
                    )
                )
        )
    }
}

/** Finds the first http(s) link in shared text (apps often share "Title https://… "). */
fun extractSharedUrl(text: String?): String? {
    if (text == null) return null
    // Any non-space run after http(s):// so links with '@', ':' or ',' (tiktok.com/@user/…) stay whole
    val match = Regex("https?://[^\\s<>\"']+").find(text) ?: return null
    return match.value.trimEnd('.', ',', ')', ']', '!', '?')
}
