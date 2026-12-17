package com.zelloD.ui.screens

import android.content.ClipboardManager
import kotlinx.coroutines.delay
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelloD.data.DownloadItem
import com.zelloD.ui.DownloadViewModel
import com.zelloD.ui.FetchState
import com.zelloD.ui.VideoDetails
import com.zelloD.ui.Localization
import com.zelloD.ui.components.LiquidProgressIndicator
import com.zelloD.ui.components.DZeloLogo
import com.zelloD.ui.theme.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DownloaderScreen(
    viewModel: DownloadViewModel,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = viewModel.getApplication<android.app.Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val activeDownloads by viewModel.downloads.collectAsState()
    
    val recentlyCompleted = viewModel.recentlyCompletedIds
    val downloadingItems = remember(activeDownloads, recentlyCompleted.size) {
        activeDownloads.filter { item ->
            val isDownloading = item.status != DownloadItem.Status.COMPLETED && item.status != DownloadItem.Status.FAILED
            val isRecentlyCompleted = recentlyCompleted.contains(item.id)
            isDownloading || isRecentlyCompleted
        }
    }
    val langCode by viewModel.languagePreference.collectAsState()

    if (isTablet) {
        // --- TABLET TWO-COLUMN LAYOUT ---
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Left Column: Paste URL & Options (Max Width 450.dp)
            Card(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(24.dp),
                border = CardDefaults.outlinedCardBorder()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { DownloaderHeader(langCode) }
                    item { UrlInputSection(viewModel, clipboardManager, langCode) }
                    item { DownloadFlowController(viewModel, clipboardManager, context, langCode) }
                }
            }

            // Right Column: Progress Screen & Active Queue
            Card(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f)
                ),
                shape = RoundedCornerShape(24.dp),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Active Tasks (${downloadingItems.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    if (downloadingItems.isEmpty()) {
                        EmptyActiveQueueState()
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(downloadingItems, key = { it.id }) { item ->
                                ActiveDownloadCard(item, viewModel)
                            }
                        }
                    }
                }
            }
        }
    } else {
        // --- MOBILE VERTICAL STACKED LAYOUT ---
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(8.dp)) }
            item { DownloaderHeader(langCode) }
            item { UrlInputSection(viewModel, clipboardManager, langCode) }
            item { DownloadFlowController(viewModel, clipboardManager, context, langCode) }

            if (downloadingItems.isNotEmpty()) {
                item {
                    Text(
                        text = "Active Downloads (${downloadingItems.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                items(downloadingItems, key = { it.id }) { item ->
                    ActiveDownloadCard(item, viewModel)
                }
            }
            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
fun DownloaderHeader(langCode: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        DZeloLogo(
            modifier = Modifier.padding(bottom = 2.dp),
            size = 45.dp,
            showText = true,
            fontSize = 32f
        )
        Text(
            text = Localization.getString(langCode, "app_subtitle"),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun UrlInputSection(viewModel: DownloadViewModel, clipboardManager: ClipboardManager, langCode: String) {
    val context = LocalContext.current
    
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = if (langCode == "ku") "Zencîreya Çavkaniyê" else if (langCode == "ar") "رابط المصدر" else "Source Link",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        OutlinedTextField(
            value = viewModel.urlInput,
            onValueChange = { 
                viewModel.urlInput = it 
                // Reset fetch state if text is cleared completely
                if (it.isEmpty()) {
                    viewModel.activeFetchState = FetchState.Idle
                }
            },
            placeholder = { Text(Localization.getString(langCode, "placeholder_url")) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("url_input_field"),
            shape = RoundedCornerShape(16.dp),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = "Link Icon",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (viewModel.urlInput.isNotEmpty()) {
                    IconButton(onClick = { 
                        viewModel.urlInput = "" 
                        viewModel.activeFetchState = FetchState.Idle
                    }) {
                        Icon(Icons.Default.Clear, "Clear Input")
                    }
                } else {
                    IconButton(
                        onClick = {
                            val clipData = clipboardManager.primaryClip
                            if (clipData != null && clipData.itemCount > 0) {
                                val text = clipData.getItemAt(0).text?.toString() ?: ""
                                if (text.isNotEmpty() && text.startsWith("http")) {
                                    viewModel.urlInput = text
                                    Toast.makeText(context, "Url Pasted!", Toast.LENGTH_SHORT).show()
                                } else if (text.isNotEmpty()) {
                                    viewModel.urlInput = text
                                } else {
                                    Toast.makeText(context, "Clipboard empty", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                Toast.makeText(context, "Clipboard empty", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("paste_icon_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = "Paste Clipboard",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            ),
            singleLine = true
        )
    }
}

@Composable
fun DownloadFlowController(
    viewModel: DownloadViewModel,
    clipboardManager: ClipboardManager,
    context: Context,
    langCode: String
) {
    val activeState = viewModel.activeFetchState
    val lifecycleOwner = LocalLifecycleOwner.current
    var detectedClipboardUrl by remember { mutableStateOf<String?>(null) }

    // Clipboard Auto-Detection on Resume
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                try {
                    val clipData = clipboardManager.primaryClip
                    if (clipData != null && clipData.itemCount > 0) {
                        val text = clipData.getItemAt(0).text?.toString() ?: ""
                        if (text.isNotEmpty() && (text.startsWith("http://") || text.startsWith("https://"))) {
                            val isMediaUrl = text.contains("youtube.com") || text.contains("youtu.be") ||
                                             text.contains("instagram.com") || text.contains("tiktok.com") ||
                                             text.contains("facebook.com") || text.contains("fb.watch") ||
                                             text.contains("twitter.com") || text.contains("x.com")
                            if (isMediaUrl && text != viewModel.urlInput) {
                                detectedClipboardUrl = text
                            }
                        }
                    }
                } catch (ignored: Exception) {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clipboard detected banner
        AnimatedVisibility(
            visible = detectedClipboardUrl != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            detectedClipboardUrl?.let { url ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.urlInput = url
                            detectedClipboardUrl = null
                            viewModel.fetchDetails(url)
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = "Quick paste",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (langCode == "ku") "Lînka li Clipboardê hat dîtin" else if (langCode == "ar") "تم اكتشاف رابط في الحافظة" else "Link detected in Clipboard",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = url,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        IconButton(
                            onClick = { detectedClipboardUrl = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (viewModel.urlInput.isNotBlank()) {
            when (activeState) {
                is FetchState.Idle, is FetchState.Error -> {
                    // Show error text if error occurs
                    if (activeState is FetchState.Error) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Error, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Button to start analysis
                    Button(
                        onClick = { viewModel.fetchDetails(viewModel.urlInput) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Analyze")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (langCode == "ku") "Lînkê Kontrol Bike" else if (langCode == "ar") "تحقق من الرابط" else "Verify / Analyze Link",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    // Fallback Direct Download button
                    OutlinedButton(
                        onClick = {
                            viewModel.startDownloadDirect()
                            Toast.makeText(context, if (langCode == "ku") "Daxistin destpê kir!" else if (langCode == "ar") "بدأ التنزيل!" else "Download started!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Direct Download")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (langCode == "ku") "Daxistina Direct (Bê Kontrol)" else if (langCode == "ar") "تنزيل مباشر دون تحقق" else "Direct Download (Skip Verification)",
                            fontSize = 12.sp
                        )
                    }
                }
                is FetchState.Fetching -> {
                    // No longer shown (fetchDetails is now instant), kept for safety
                }
                is FetchState.Success -> {
                    val details = activeState.details
                    val isAnalyzing = details.title == "Analyzing..."

                    // Derive YouTube thumbnail URL from the video ID if not provided
                    val thumbUrl = details.thumbnailUrl ?: run {
                        val u = details.url
                        when {
                            u.contains("youtu.be") -> {
                                try {
                                    val id = java.net.URL(u).path.trimStart('/')
                                    if (id.isNotEmpty()) "https://img.youtube.com/vi/$id/hqdefault.jpg" else null
                                } catch (e: Exception) { null }
                            }
                            u.contains("youtube.com") -> {
                                try {
                                    java.net.URL(u).query?.split("&")
                                        ?.firstOrNull { it.startsWith("v=") }
                                        ?.removePrefix("v=")
                                        ?.let { id -> "https://img.youtube.com/vi/$id/hqdefault.jpg" }
                                } catch (e: Exception) { null }
                            }
                            else -> null
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Column {
                            // ── Thumbnail area ─────────────────────────────────────────
                            if (thumbUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                                ) {
                                    coil.compose.AsyncImage(
                                        model = coil.request.ImageRequest.Builder(LocalContext.current)
                                            .data(thumbUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Video thumbnail",
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Bottom gradient fade into card surface
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                        MaterialTheme.colorScheme.surface
                                                    ),
                                                    startY = 60f
                                                )
                                            )
                                    )
                                    // Playlist badge (top-right)
                                    if (viewModel.isPlaylistEnabled) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f))
                                                .padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.List,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (langCode == "ar") "قائمة تشغيل" else if (langCode == "ku") "Lîste" else "Playlist",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    // Analyzing overlay spinner (bottom-left)
                                    if (isAnalyzing) {
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(10.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.Black.copy(alpha = 0.55f))
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(10.dp),
                                                strokeWidth = 1.5.dp,
                                                color = Color.White
                                            )
                                            Text(
                                                text = if (langCode == "ar") "جارٍ التحليل" else if (langCode == "ku") "Analîzkirin" else "Analyzing",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            } else {
                                // No thumbnail — gradient header strip instead
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f)
                                                )
                                            )
                                        )
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isAnalyzing) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.5.dp)
                                            } else {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = if (isAnalyzing) {
                                                    if (langCode == "ar") "جارٍ التحليل..." else if (langCode == "ku") "Analîzkirin..." else "Analyzing link..."
                                                } else {
                                                    if (langCode == "ku") "Agahî hatin derxistin" else if (langCode == "ar") "تم استخراج المعلومات" else "Media info extracted"
                                                },
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = if (langCode == "ku") "Amade ye ji bo daxistinê" else if (langCode == "ar") "جاهز للتنزيل" else "Ready to download",
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                        }
                                        // Playlist badge inline in header
                                        if (viewModel.isPlaylistEnabled) {
                                            Spacer(modifier = Modifier.weight(1f))
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.List, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(11.dp))
                                                Text(
                                                    text = if (langCode == "ar") "قائمة" else if (langCode == "ku") "Lîste" else "Playlist",
                                                    fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // ── Title + metadata ───────────────────────────────────────
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Title
                                Text(
                                    text = if (isAnalyzing) details.url.take(45).let { if (details.url.length > 45) "$it..." else it } else details.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 19.sp,
                                    color = if (isAnalyzing) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f) else MaterialTheme.colorScheme.onSurface
                                )

                                // Author row (hidden while analyzing)
                                if (!isAnalyzing && details.author.isNotEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = details.author,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Stats pills (hidden while analyzing)
                                if (!isAnalyzing) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (details.durationText.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Timer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(11.dp))
                                                Text(details.durationText, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        if (details.viewsText.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Visibility, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(11.dp))
                                                Text(details.viewsText, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DownloadOptionsForm(viewModel, details, context, langCode)
                }
            }
        }
    }
}

@Composable
fun DownloadOptionsForm(
    viewModel: DownloadViewModel,
    details: VideoDetails,
    context: Context,
    langCode: String
) {
    val isPlaylist = viewModel.isPlaylistEnabled
    val borderStroke = if (isPlaylist) {
        androidx.compose.foundation.BorderStroke(
            width = 2.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.secondary,
                    MaterialTheme.colorScheme.tertiary
                )
            )
        )
    } else {
        CardDefaults.outlinedCardBorder()
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = borderStroke
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isPlaylist) Icons.AutoMirrored.Filled.List else Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (langCode == "ku") "Vebijarkên Daxistinê" else if (langCode == "ar") "خيارات التنزيل" else "Download Options",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Choose Format
                val formats = listOf("MP4", "WEBM", "MP3", "M4A")
                val isAudio = viewModel.selectedFormat == "MP3" || viewModel.selectedFormat == "M4A"
                
                Column {
                    Text(
                        text = if (langCode == "ku") "Format Hilbijêre" else if (langCode == "ar") "اختر الصيغة" else "Select Format",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        formats.forEach { f ->
                            val isSelected = viewModel.selectedFormat == f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary 
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                    )
                                    .clickable { viewModel.selectedFormat = f },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = f,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary 
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                
                // Select Quality (Video Resolutions - hidden for Audio formats as they download best quality automatically)
                if (!isAudio) {
                    Column {
                        Text(
                            text = if (langCode == "ku") "Çareseriyê Hilbijêre" else if (langCode == "ar") "اختر دقة الفيديو" else "Select Video Resolution",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val options = listOf("Best Quality", "2160p (4K)", "1440p (2K)", "1080p", "720p", "480p")

                        LaunchedEffect(Unit) {
                            if (viewModel.selectedQuality !in options) {
                                viewModel.selectedQuality = "Best Quality"
                            }
                        }

                        val firstRow = options.take(3)
                        val secondRow = options.drop(3)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                firstRow.forEach { opt ->
                                    val isSelected = viewModel.selectedQuality == opt
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                            )
                                            .clickable { viewModel.selectedQuality = opt },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = opt,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onTertiary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                secondRow.forEach { opt ->
                                    val isSelected = viewModel.selectedQuality == opt
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                            )
                                            .clickable { viewModel.selectedQuality = opt },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = opt,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onTertiary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            // Extra Toggles (Playlist / Subtitles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Playlist Toggle Chip
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (viewModel.isPlaylistEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f) 
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f)
                        )
                        .clickable { viewModel.isPlaylistEnabled = !viewModel.isPlaylistEnabled }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (viewModel.isPlaylistEnabled) Icons.Default.Check else Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            tint = if (viewModel.isPlaylistEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (langCode == "ku") "Moda Playlist" else if (langCode == "ar") "وضع قائمة التشغيل" else "Playlist Mode",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (viewModel.isPlaylistEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Subtitle Toggle Chip
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (viewModel.hasSubtitlesEnabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f) 
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f)
                        )
                        .clickable { viewModel.hasSubtitlesEnabled = !viewModel.hasSubtitlesEnabled }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (viewModel.hasSubtitlesEnabled) Icons.Default.Check else Icons.Default.Subtitles,
                            contentDescription = null,
                            tint = if (viewModel.hasSubtitlesEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (langCode == "ku") "Binivîs Embarkirin" else if (langCode == "ar") "تضمين الترجمة" else "Embed Subs",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (viewModel.hasSubtitlesEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            if (viewModel.isPlaylistEnabled) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = "Playlist active",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (langCode == "ar") "وضع قائمة التشغيل نشط" else if (langCode == "ku") "Moda Lîsteyê çalak e" else "Playlist Mode Active",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = if (langCode == "ar") "سيتم تنزيل جميع عناصر قائمة التشغيل بشكل منفصل." 
                                       else if (langCode == "ku") "Hemû hêmanên lîsteyê dê cuda bêne daxistin." 
                                       else "All videos in the playlist will be extracted and queued separately.",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(2.dp))
            
            // Confirm Download button
            Button(
                onClick = {
                    viewModel.triggerDownload(details)
                    Toast.makeText(context, if (langCode == "ku") "Daxistin destpê kir!" else if (langCode == "ar") "بدأ التنزيل!" else "Download started!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("download_submit_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Download, contentDescription = "Download")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (langCode == "ku") "Niha Daxîne" else if (langCode == "ar") "تنزيل الآن" else "Download Now",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
fun ActiveDownloadCard(item: DownloadItem, viewModel: DownloadViewModel) {
    val langCode by viewModel.languagePreference.collectAsState()
    val isActive = item.status == DownloadItem.Status.DOWNLOADING ||
        item.status == DownloadItem.Status.CONVERTING ||
        item.status == DownloadItem.Status.EXTRACTING ||
        item.status == DownloadItem.Status.PENDING

    val isCompleted = item.status == DownloadItem.Status.COMPLETED

    // While yt-dlp is still analyzing (no real bytes yet: EXTRACTING, or DOWNLOADING still at
    // its 5 % start mark), a simulated progress creeps up so the card already looks like it is
    // downloading. It eases toward ~35 % and slows down, then freezes once real progress arrives;
    // real progress is then mapped onto the rest of the bar, so it never jumps backwards.
    val isPreparing = (item.status == DownloadItem.Status.EXTRACTING ||
        item.status == DownloadItem.Status.DOWNLOADING) && item.progress <= 0.051f
    LaunchedEffect(item.id, isPreparing) {
        if (!isPreparing) return@LaunchedEffect
        while (true) {
            val current = viewModel.simulatedProgress[item.id] ?: 0f
            viewModel.simulatedProgress[item.id] = current + (0.35f - current) * 0.03f
            kotlinx.coroutines.delay(100)
        }
    }
    val simBase = viewModel.simulatedProgress[item.id] ?: 0f
    val displayProgress = when {
        isCompleted -> 1f
        item.status == DownloadItem.Status.FAILED -> item.progress
        else -> simBase + item.progress.coerceIn(0f, 1f) * (1f - simBase)
    }

    // Glow pulse on active downloads
    val infiniteTransition = rememberInfiniteTransition(label = "card_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.06f, targetValue = 0.18f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_alpha"
    )

    // Completion animations
    val scale by animateFloatAsState(
        targetValue = if (isCompleted) 1.03f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "completion_scale"
    )

    val cardBgColor by animateColorAsState(
        targetValue = if (isCompleted) StatusSuccess.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(600),
        label = "card_bg"
    )

    val cardBorderColor by animateColorAsState(
        targetValue = if (isCompleted) StatusSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
        animationSpec = tween(600),
        label = "card_border"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorderColor)
    ) {
        Column {
            // Top glow strip when active
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha * 2f),
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = glowAlpha),
                                    MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha * 2f)
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Left: liquid indicator + success overlay
                Box(
                    contentAlignment = Alignment.Center
                ) {
                    LiquidProgressIndicator(
                        progress = displayProgress,
                        statusText = if (isPreparing) "Download" else when (item.status) {
                            DownloadItem.Status.PENDING -> "Hold..."
                            DownloadItem.Status.EXTRACTING -> "Extract..."
                            DownloadItem.Status.DOWNLOADING -> "Download"
                            DownloadItem.Status.CONVERTING -> "Merging..."
                            else -> "Processing"
                        },
                        speedText = if (isPreparing) "" else item.speedText,
                        modifier = Modifier
                            .width(82.dp)
                            .height(110.dp),
                        primaryColor = MaterialTheme.colorScheme.primary,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        langCode = langCode
                    )

                    // Success Checkmark overlay scaling up with spring effect
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isCompleted,
                        enter = scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                        exit = scaleOut() + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(StatusSuccess)
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Completed",
                                tint = Color.White,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Right: info block
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Status badge + controls row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Status badge
                        val statusLabel = if (isPreparing) {
                            if (langCode == "ku") "Daxistin" else if (langCode == "ar") "جاري التنزيل" else "Downloading"
                        } else when (item.status) {
                            DownloadItem.Status.PENDING     -> if (langCode == "ku") "Li bendê ye" else if (langCode == "ar") "قيد الانتظار" else "Pending"
                            DownloadItem.Status.EXTRACTING  -> if (langCode == "ku") "Derxistin..." else if (langCode == "ar") "جاري الاستخراج..." else "Extracting..."
                            DownloadItem.Status.DOWNLOADING -> if (langCode == "ku") "Daxistin" else if (langCode == "ar") "جاري التنزيل" else "Downloading"
                            DownloadItem.Status.CONVERTING  -> if (langCode == "ku") "Hevgihandin..." else if (langCode == "ar") "جاري الدمج..." else "Merging..."
                            DownloadItem.Status.COMPLETED   -> if (langCode == "ku") "Teqez bû" else if (langCode == "ar") "مكتمل" else "Completed"
                            DownloadItem.Status.FAILED      -> if (langCode == "ku") "Têk çû" else if (langCode == "ar") "فشل التنزيل" else "Failed"
                            else -> if (langCode == "ku") "Bişon" else if (langCode == "ar") "معالجة" else "Processing"
                        }
                        val badgeColor = when (item.status) {
                            DownloadItem.Status.FAILED    -> MaterialTheme.colorScheme.error
                            DownloadItem.Status.COMPLETED -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(badgeColor.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Pulsing dot for active states
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor.copy(alpha = 0.8f + glowAlpha))
                                )
                            }
                            Text(
                                text = statusLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                        }

                        // Controls scaled up for better tap targets
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isActive) {
                                IconButton(
                                    onClick = { viewModel.pauseDownload(item.id) },
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    ),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Default.Pause, "Pause", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            } else if (item.status == DownloadItem.Status.PAUSED) {
                                IconButton(
                                    onClick = { viewModel.resumeDownload(item.id) },
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                    ),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, "Resume", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = { viewModel.cancelDownload(item.id) },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                                ),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Default.Close, "Cancel", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Title
                    Text(
                        text = item.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 17.sp
                    )

                    // Error message
                    if (item.status == DownloadItem.Status.FAILED && item.etaText.isNotEmpty()) {
                        Text(
                            text = item.etaText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        // Meta pills row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Format chip
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(item.format, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }

                            // ETA pill
                            if (item.status == DownloadItem.Status.DOWNLOADING && item.etaText.isNotEmpty()) {
                                val rawEta = item.etaText.replace("ETA:", "").trim()
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Schedule, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(9.dp))
                                    Text(
                                        text = rawEta,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }

                            // Merging label
                            if (item.status == DownloadItem.Status.CONVERTING) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.MergeType, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(9.dp))
                                    Text(
                                        text = if (langCode == "ar") "دمج" else if (langCode == "ku") "Tevhev" else "Merging",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }

                            // Size
                            if (item.totalSizeText.isNotEmpty() && item.totalSizeText != "—") {
                                Text(
                                    text = item.totalSizeText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyActiveQueueState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.FileDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f),
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No active download jobs",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}
