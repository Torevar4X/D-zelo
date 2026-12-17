package com.zelloD.ui.screens

import android.widget.Toast
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zelloD.ui.DownloadViewModel
import com.zelloD.ui.theme.*
import com.zelloD.ui.Localization
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts



@Composable
fun SettingsScreen(
    viewModel: DownloadViewModel,
    isTablet: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val langCode by viewModel.languagePreference.collectAsState()

    // Temporary localized states for default preferences customization
    var defaultFormat by remember { mutableStateOf(viewModel.selectedFormat) }
    var defaultQuality by remember { mutableStateOf(viewModel.selectedQuality) }
    var defaultPlaylist by remember { mutableStateOf(viewModel.isPlaylistEnabled) }
    var defaultSubtitles by remember { mutableStateOf(viewModel.hasSubtitlesEnabled) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(modifier = Modifier.height(8.dp)) }

        // Settings title
        item {
            Column {
                Text(
                    text = if (langCode == "ku") "Navenda Kontrolê" else if (langCode == "ar") "مركز التحكم" else "Control Center",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (langCode == "ku") "Kesanekirina tevger û pîvanên estetîk ên bernameyê" else if (langCode == "ar") "تخصيص سلوك التطبيق والمظهر المرئي" else "Customize application behavior and aesthetic parameters",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }

        // Mascot App Banner
        item { AboutLogoCard() }

        // Engine Update Section (Moved to first option)
        item {
            var updating by remember { mutableStateOf(false) }
            var updateStatus by remember { mutableStateOf("") }
            val scope = rememberCoroutineScope()

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CloudDownload, "Update logo", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (langCode == "ku") "Nûkirina Motora Daxistinê" else if (langCode == "ar") "تحديث محرك التنزيل" else "Update Download Engine",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (langCode == "ku") "Eger daxistin bi ser neket, ji bo nûkirina pirtûkxaneya bingehîn a motora daxistinê bitikînin." else if (langCode == "ar") "إذا واجهت أخطاء في التنزيل، انقر لتحديث محرك التنزيل الأساسي إلى أحدث إصدار." else "If you encounter download/extraction errors, click to update the underlying download engine to the latest release.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )

                    if (updateStatus.isNotEmpty()) {
                        Text(
                            text = updateStatus,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Button(
                        onClick = {
                            if (!updating) {
                                updating = true
                                updateStatus = if (langCode == "ku") "Tê kontrolkirin..." else if (langCode == "ar") "جاري التحقق من التحديثات..." else "Checking for updates..."
                                scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    try {
                                        val status = com.zelloD.data.DownloadEngine.updateEngine(context, "NIGHTLY")
                                        scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                            updateStatus = status
                                            updating = false
                                        }
                                    } catch (e: Exception) {
                                        scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                            updateStatus = (if (langCode == "ku") "Çewtî: " else if (langCode == "ar") "خطأ: " else "Error: ") + (e.localizedMessage ?: "Unknown error")
                                            updating = false
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !updating,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (updating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (langCode == "ku") "Nû bike" else if (langCode == "ar") "تحديث الآن" else "Update Now",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }


        // Language Selector Card Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Translate, "Translate Icon", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Localization.getString(langCode, "language_selector"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                    val languages = listOf(
                        com.zelloD.ui.AppLanguage.EN,
                        com.zelloD.ui.AppLanguage.KU,
                        com.zelloD.ui.AppLanguage.AR
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        languages.forEach { lang ->
                            val isSelected = langCode == lang.code
                            
                            val (nativeName, subTitle, flagEmoji) = when (lang.code) {
                                "en" -> Triple("English", "International Standard System", "🇬🇧")
                                "ku" -> Triple("Kurdî (Kurmancî)", "Wergera herêmî ya Kurmancî", "☀️")
                                "ar" -> Triple("العربية", "الترجمة العربية المتكاملة", "🇸🇦")
                                else -> Triple(lang.displayName, "", "🌐")
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f)
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        viewModel.updateLanguage(lang.code)
                                        val localizedMsg = when (lang.code) {
                                            "ku" -> "Kurdî (Kurmancî) çalak e!"
                                            "ar" -> "اللغة العربية نشطة الآن"
                                            else -> "English is now active"
                                        }
                                        Toast.makeText(context, localizedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Emblem Icon circle
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = flagEmoji,
                                        fontSize = 18.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                // Language Display Details
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nativeName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = subTitle,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }

                                // Interactive Right selection circle index
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected Icon Indicator",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Default extraction presets
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DisplaySettings, "Display settings", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(Localization.getString(langCode, "quick_config"), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
 
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
 
                    // Format Picker Preset
                    Column {
                        Text(
                            text = if (langCode == "ku") "Formata pelê ya sereke (Format):" else if (langCode == "ar") "صيغة الوسائط الأساسية:" else "Standard media type format:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("MP4", "WEBM", "MP3", "M4A").forEach { f ->
                                val isSelected = defaultFormat == f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                        .clickable { defaultFormat = f }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(f, fontSize = 11.sp, fontWeight = FontWeight.Black, color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
 
                    // Resolution Quality Preset
                    Column {
                        Text(
                            text = if (langCode == "ku") "Kalîteya vîdyoyê ya sereke (Quality):" else if (langCode == "ar") "جودة الفيديو الأساسية:" else "Standard video quality level:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1080p", "720p", "480p").forEach { q ->
                                val isSelected = defaultQuality == q
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                                        .clickable { defaultQuality = q }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(q, fontSize = 11.sp, fontWeight = FontWeight.Black, color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
 
                    Button(
                        onClick = {
                            viewModel.saveDefaultConfig(defaultFormat, defaultQuality, defaultPlaylist, defaultSubtitles)
                            Toast.makeText(context, Localization.getString(langCode, "config_saved"), Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("save_presets_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text(Localization.getString(langCode, "save_defaults"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Support and Charity Section (Donations Card)
        item {
            var showDonateDialog by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDonateDialog = true },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = "Charity Support Icon",
                        tint = Color(0xFFE91E63),
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (langCode == "ku") "Piştgiriya Geşedan" else if (langCode == "ar") "تبرع للمطور" else "Charity Support Developer",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (langCode == "ku") "Ji bo piştgirîkirina projeyê bi krîpto alîkarî bikin" else if (langCode == "ar") "ساعد في دعم المشروع عن طريق العملات المشفرة" else "Help keep ZeloDown alive by supporting with crypto",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Go",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
            }

            if (showDonateDialog) {
                AlertDialog(
                    onDismissRequest = { showDonateDialog = false },
                    title = {
                        Text(
                            text = if (langCode == "ku") "Alîkariya Krîpto" else if (langCode == "ar") "تبرع بالعملات الرقمية" else "Charity Crypto Support",
                            fontWeight = FontWeight.Black
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = if (langCode == "ku") "Hûn dikarin bi şandina USDT bi van toran piştgiriya pêşvebirina ZeloDown bikin:" else if (langCode == "ar") "يمكنك دعم تطوير ZeloDown عن طريق إرسال USDT عبر الشبكات التالية:" else "You can support ZeloDown development by sending USDT on these networks:",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // TRC20 Wallet Info
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("USDT TRC20 Address:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "TNZYneJjriu7GWWJLLwHzSzEej1CnkNy4Z",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("USDT TRC20", "TNZYneJjriu7GWWJLLwHzSzEej1CnkNy4Z")
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(context, "TRC20 address copied!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            // TON Wallet Info
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("USDT TON Address:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "UQD71a8U3-rEBaQbxOgrDJyRCGMO5PoQ5cKLf-zWbUimIuh0",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                            val clip = android.content.ClipData.newPlainText("USDT TON", "UQD71a8U3-rEBaQbxOgrDJyRCGMO5PoQ5cKLf-zWbUimIuh0")
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(context, "TON address copied!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showDonateDialog = false }) {
                            Text(text = if (langCode == "ku") "Temam" else if (langCode == "ar") "موافق" else "Done")
                        }
                    }
                )
            }
        }

        // About licensing info
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
                border = CardDefaults.outlinedCardBorder()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Legal and Acknowledgments", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text("ZeloDown operates local sandbox extractions using standard secure HTTP protocol queries and is licensed under GNU GPL v3. No content is stored or cached on remote web servers. Built using Jetpack Compose, Material You design guidelines, and Room Reactive SQL entities.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), lineHeight = 16.sp)
                    Text("Version Suite: ZeloDown Android Core v2.5.0", fontSize = 10.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AboutLogoCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Cyclone,
                        contentDescription = "ZeloDown Logo",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "ZeloDown v2.5",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = "Programmed By TOREVAR and with love",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "High Fidelity Streaming extraction suite",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
