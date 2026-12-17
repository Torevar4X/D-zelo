package com.zelloD.ui.screens

import android.content.Intent
import android.widget.Toast
import android.content.Context
import java.io.File
import androidx.core.content.FileProvider
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import android.util.Log
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelloD.data.DownloadItem
import com.zelloD.ui.DownloadViewModel
import com.zelloD.ui.theme.StatusConverting
import com.zelloD.ui.theme.StatusError
import com.zelloD.ui.theme.StatusSuccess
import java.text.SimpleDateFormat
import java.util.*

import com.zelloD.ui.Localization

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    viewModel: DownloadViewModel,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val historyList by viewModel.downloads.collectAsState()
    val langCode by viewModel.languagePreference.collectAsState()
    
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") } // All, Videos, Audio
    var showClearDialog by remember { mutableStateOf(false) }
    
    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Int>()) }
    var showMultiDeleteDialog by remember { mutableStateOf(false) }

    // Filter items according to search query & category selection
    val filteredHistory = remember(historyList, searchQuery, selectedFilter) {
        historyList.filter { item ->
            // Search match
            val matchesSearch = item.title.contains(searchQuery, ignoreCase = true) || item.url.contains(searchQuery, ignoreCase = true)
            // Tab filter match
            val matchesFilter = when (selectedFilter) {
                "Videos" -> item.format == "MP4" || item.format == "WEBM"
                "Audio" -> item.format == "MP3" || item.format == "M4A"
                else -> true
            }
            matchesSearch && matchesFilter
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Primary Header (Shows Selection actions in Multi-Select Mode, otherwise default archive details)
        if (isMultiSelectMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = {
                        isMultiSelectMode = false
                        selectedIds = emptySet()
                    }) {
                        Icon(Icons.Default.Close, "Cancel selection", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(
                        text = "${selectedIds.size} selected",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Share Selected files
                    IconButton(onClick = {
                        val itemsToShare = historyList.filter { it.id in selectedIds }
                        val uris = ArrayList<android.net.Uri>()
                        itemsToShare.forEach { item ->
                            item.filePath?.let { path ->
                                val file = File(path)
                                if (file.exists()) {
                                    try {
                                        val uri = androidx.core.content.FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        uris.add(uri)
                                    } catch (e: Exception) {
                                        Log.w("HistoryScreen", "Failed to get file URI: ${e.message}")
                                    }
                                }
                            }
                        }
                        if (uris.isNotEmpty()) {
                            val shareIntent = Intent().apply {
                                action = Intent.ACTION_SEND_MULTIPLE
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                type = "*/*"
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Selected Files"))
                        } else {
                            Toast.makeText(context, "No downloaded media files found to share", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(Icons.Default.Share, "Share selected", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }

                    // Delete Selected logs & files
                    IconButton(onClick = {
                        showMultiDeleteDialog = true
                    }) {
                        Icon(Icons.Default.Delete, "Delete selected", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Localization.getString(langCode, "archive_title"),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = Localization.getString(langCode, "archive_subtitle"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (historyList.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .testTag("clear_history_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear All Database Archive",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Search Input Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search logs by title, URL segment...") },
            leadingIcon = { Icon(Icons.Default.Search, "Search icon", tint = MaterialTheme.colorScheme.primary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, "Clear search text")
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
            ),
            singleLine = true
        )

        // Filter categories row selectors
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val categories = listOf("All", "Videos", "Audio")
            categories.forEach { cat ->
                val isSelected = selectedFilter == cat
                ElevatedFilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = cat },
                    label = { Text(cat, fontWeight = FontWeight.Bold) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    modifier = Modifier.height(34.dp),
                    colors = FilterChipDefaults.elevatedFilterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        // History Content
        if (filteredHistory.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (searchQuery.isEmpty()) Icons.Outlined.FolderCopy else Icons.Outlined.SearchOff,
                        contentDescription = "Empty state icon",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (searchQuery.isEmpty()) "Database archive is empty" else "No matching logs found",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Text(
                        text = if (searchQuery.isEmpty()) "Extracted media files appear here automatically." else "Try adjusting search query inputs.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredHistory, key = { it.id }) { item ->
                    val isSelected = item.id in selectedIds
                    HistoryItemCard(
                        item = item,
                        viewModel = viewModel,
                        isTablet = isTablet,
                        isSelected = isSelected,
                        isMultiSelectMode = isMultiSelectMode,
                        onToggleSelect = {
                            if (isSelected) {
                                selectedIds = selectedIds - item.id
                                if (selectedIds.isEmpty()) {
                                    isMultiSelectMode = false
                                }
                            } else {
                                selectedIds = selectedIds + item.id
                                isMultiSelectMode = true
                            }
                        },
                        onStartMultiSelect = {
                            selectedIds = setOf(item.id)
                            isMultiSelectMode = true
                        }
                    )
                }
            }
        }
    }

    // Confirmation Clear Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(Localization.getString(langCode, "clear_history"), fontWeight = FontWeight.Black) },
            text = { Text(Localization.getString(langCode, "clear_confirm")) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllHistory()
                        showClearDialog = false
                        Toast.makeText(context, if (langCode == "ku") "Arşîv hate paqijkirin" else if (langCode == "ar") "تم حذف السجل" else "Archive deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(Localization.getString(langCode, "clear"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(Localization.getString(langCode, "cancel"))
                }
            }
        )
    }

    if (showMultiDeleteDialog) {
        var deleteFilesCheckbox by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showMultiDeleteDialog = false },
            title = { Text("Delete Selected Items", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Are you sure you want to delete ${selectedIds.size} selected entries from history?")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteFilesCheckbox = !deleteFilesCheckbox }
                            .padding(vertical = 8.dp)
                    ) {
                        Checkbox(checked = deleteFilesCheckbox, onCheckedChange = { deleteFilesCheckbox = it })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Also delete downloaded files from storage", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val itemsToDelete = historyList.filter { it.id in selectedIds }
                        itemsToDelete.forEach { item ->
                            viewModel.deleteDownload(item, deleteFile = deleteFilesCheckbox)
                        }
                        selectedIds = emptySet()
                        isMultiSelectMode = false
                        showMultiDeleteDialog = false
                        Toast.makeText(context, "Selected entries deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMultiDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryItemCard(
    item: DownloadItem,
    viewModel: DownloadViewModel,
    isTablet: Boolean,
    isSelected: Boolean,
    isMultiSelectMode: Boolean,
    onToggleSelect: () -> Unit,
    onStartMultiSelect: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    val isAudio = item.format == "MP3" || item.format == "M4A"
    
    val dateText = remember(item.timestamp) {
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
        sdf.format(Date(item.timestamp))
    }

    var fileExists by remember(item.filePath) { mutableStateOf(false) }
    var displaySizeText by remember(item.filePath, item.totalSizeText) {
        mutableStateOf(item.totalSizeText.takeIf { it.isNotEmpty() && it != "Unknown size" } ?: "—")
    }

    LaunchedEffect(item.filePath) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val path = item.filePath
            if (!path.isNullOrEmpty()) {
                val file = File(path)
                val exists = file.exists()
                val bytes = if (exists) file.length() else 0L
                val sizeText = when {
                    bytes > 1024 * 1024 -> String.format(java.util.Locale.ENGLISH, "%.1f MB", bytes.toDouble() / (1024 * 1024))
                    bytes > 1024 -> String.format(java.util.Locale.ENGLISH, "%.0f KB", bytes.toDouble() / 1024)
                    bytes > 0 -> "$bytes B"
                    else -> item.totalSizeText.takeIf { it.isNotEmpty() && it != "Unknown size" } ?: "—"
                }
                fileExists = exists
                displaySizeText = sizeText
            } else {
                fileExists = false
                displaySizeText = item.totalSizeText.takeIf { it.isNotEmpty() && it != "Unknown size" } ?: "—"
            }
        }
    }

    val displayFolderPath = remember(item.filePath, item.format) {
        if (item.filePath.isNullOrEmpty()) {
            if (isAudio) "Downloads/Zello/Audios" else "Downloads/Zello/Videos"
        } else {
            try {
                val file = File(item.filePath)
                val parent = file.parentFile
                if (parent != null) {
                    val absPath = parent.absolutePath
                    if (absPath.contains("Download/Zello")) {
                        absPath.substring(absPath.indexOf("Download/"))
                    } else {
                        absPath
                    }
                } else {
                    if (isAudio) "Downloads/Zello/Audios" else "Downloads/Zello/Videos"
                }
            } catch (e: Exception) {
                if (isAudio) "Downloads/Zello/Audios" else "Downloads/Zello/Videos"
            }
        }
    }

    val cardClickModifier = if (isMultiSelectMode) {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onToggleSelect() }
    } else if (item.status == DownloadItem.Status.COMPLETED && fileExists) {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onLongClick = { onStartMultiSelect() },
                onClick = {
                    item.filePath?.let { path ->
                        openDownloadedFile(context, path)
                    }
                }
            )
    } else {
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onLongClick = { onStartMultiSelect() },
                onClick = {}
            )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(cardClickModifier)
            .testTag("history_item_${item.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                             else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                 else CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Upper Section: Media Preview and Title/Meta Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMultiSelectMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() },
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                // Media Type Icon Indicator
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isAudio) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)
                        )
                        .clickable {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(item.url))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Cannot open URL", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isAudio) Icons.Default.MusicNote else Icons.Default.Videocam,
                            contentDescription = null,
                            tint = if (isAudio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = item.format,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = if (isAudio) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Text Details (Title, Date, Folder Path)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = dateText,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Folder Path
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = "Folder",
                            tint = if (fileExists) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = displayFolderPath,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (fileExists) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(6.dp))

            // Lower Section: Badges (Status, Quality, Size) and Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bottom-Left Info (Status badge + specs)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when (item.status) {
                                    DownloadItem.Status.COMPLETED -> if (fileExists) StatusSuccess.copy(alpha = 0.15f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    DownloadItem.Status.FAILED -> StatusError.copy(alpha = 0.15f)
                                    DownloadItem.Status.CONVERTING -> StatusConverting.copy(alpha = 0.15f)
                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                }
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (item.status == DownloadItem.Status.COMPLETED && !fileExists) "CLEANED" else item.status.name,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = when (item.status) {
                                DownloadItem.Status.COMPLETED -> if (fileExists) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                DownloadItem.Status.FAILED -> StatusError
                                DownloadItem.Status.CONVERTING -> StatusConverting
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    Text(
                        text = "•  ${item.quality}  •  $displaySizeText",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Bottom-Right Controls (Copy Link, Share, Delete)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Copy Source Link Button
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            val clip = android.content.ClipData.newPlainText("Source Link", item.url)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Source link copied!", Toast.LENGTH_SHORT).show()
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                        ),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy source link",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    // Share Button
                    IconButton(
                        onClick = {
                            if (item.status == DownloadItem.Status.COMPLETED && fileExists) {
                                shareDownloadedFile(context, item)
                            } else {
                                val shareIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TITLE, item.title)
                                    putExtra(Intent.EXTRA_TEXT, "Listen or view: ${item.title}\nSource Link: ${item.url}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Link"))
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share media content",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // Delete Button
                    IconButton(
                        onClick = {
                            if (fileExists) {
                                showDeleteDialog = true
                            } else {
                                viewModel.deleteDownload(item, deleteFile = false)
                                Toast.makeText(context, "Log deleted", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete item log and file",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // If failed, show error message
            if (item.status == DownloadItem.Status.FAILED && item.etaText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.etaText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (showDeleteDialog) {
        val langCode by viewModel.languagePreference.collectAsState()
        var deleteFileCheckbox by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(
                    text = if (langCode == "ku") "Rakirina Tomarê" else if (langCode == "ar") "حذف السجل" else "Delete Entry",
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (langCode == "ku") "Hûn dixwazin vê tomarê ji dîrokê derxînin?" else if (langCode == "ar") "هل تريد حذف هذا العنصر من سجل التنزيل؟" else "Are you sure you want to remove this item from history?"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteFileCheckbox = !deleteFileCheckbox }
                            .padding(vertical = 8.dp)
                    ) {
                        Checkbox(
                            checked = deleteFileCheckbox,
                            onCheckedChange = { deleteFileCheckbox = it }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (langCode == "ku") "Pelê dakêşandî ji cîhazê jê bibe" else if (langCode == "ar") "حذف الملف المنزّل أيضاً من الجهاز" else "Also delete downloaded file from storage",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDownload(item, deleteFile = deleteFileCheckbox)
                        showDeleteDialog = false
                        val msg = if (deleteFileCheckbox) {
                            if (langCode == "ku") "Pel û tomar hatin jêbirin" else if (langCode == "ar") "تم حذف الملف والسجل" else "File and log deleted"
                        } else {
                            if (langCode == "ku") "Tenê tomar hate jêbirin" else if (langCode == "ar") "تم حذف السجل فقط" else "Log deleted"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(text = if (langCode == "ku") "Jê bibe" else if (langCode == "ar") "حذف" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = if (langCode == "ku") "Betal bike" else if (langCode == "ar") "إلغاء" else "Cancel")
                }
            }
        )
    }
}

private fun getMimeTypeFromExtension(filePath: String): String {
    return when (filePath.substringAfterLast('.', "").lowercase()) {
        "mp4"  -> "video/mp4"
        "webm" -> "video/webm"
        "mkv"  -> "video/x-matroska"
        "avi"  -> "video/x-msvideo"
        "mov"  -> "video/quicktime"
        "mp3"  -> "audio/mpeg"
        "m4a"  -> "audio/mp4"
        "aac"  -> "audio/aac"
        "ogg"  -> "audio/ogg"
        "flac" -> "audio/flac"
        "wav"  -> "audio/wav"
        else   -> "*/*"
    }
}

private fun openDownloadedFile(context: Context, filePath: String) {
    try {
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(context, "File does not exist on disk", Toast.LENGTH_SHORT).show()
            return
        }
        
        val uri = FileProvider.getUriForFile(
            context,
            "com.zelloD.fileprovider",
            file
        )

        // Derive MIME type from file extension to avoid contentResolver returning null
        // on small/dummy files, which causes "format not supported" errors in media players.
        val mimeType = getMimeTypeFromExtension(filePath)
        
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot open file: ${e.localizedMessage ?: e.message}", Toast.LENGTH_LONG).show()
    }
}

private fun shareDownloadedFile(context: Context, item: DownloadItem) {
    try {
        val filePath = item.filePath ?: return
        val file = File(filePath)
        if (!file.exists()) {
            Toast.makeText(context, "File does not exist on disk", Toast.LENGTH_SHORT).show()
            return
        }
        
        val uri = FileProvider.getUriForFile(
            context,
            "com.zelloD.fileprovider",
            file
        )

        // Use extension-based MIME type for reliable sharing (contentResolver may return null)
        val mime = getMimeTypeFromExtension(filePath)
        
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_STREAM, uri)
            type = mime
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share via:"))
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot share file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}
