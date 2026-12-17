package com.zelloD

import android.os.Bundle
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cyclone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.zelloD.data.AppDatabase
import com.zelloD.data.DownloadRepository
import com.zelloD.ui.DownloadViewModel
import com.zelloD.ui.screens.DownloaderScreen
import com.zelloD.ui.screens.HistoryScreen
import com.zelloD.ui.screens.SettingsScreen
import com.zelloD.ui.theme.ZeloDownTheme

import com.zelloD.ui.Localization
import com.zelloD.ui.components.DZeloLogo

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: DownloadViewModel
    private val isEngineInitialized = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val engineInitError = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Trigger initialization asynchronously to prevent UI blocking
        lifecycleScope.launch {
            val error = com.zelloD.data.EngineBootstrap.ensureReady(applicationContext)
            if (error == null) {
                isEngineInitialized.value = true
                // Auto-update yt-dlp only after init has finished
                com.zelloD.data.EngineBootstrap.updateInBackground(applicationContext)
            } else {
                engineInitError.value = error
            }
        }

        // Supports full-bleed content under gesture bars and status zones
        enableEdgeToEdge()

        if (android.os.Build.VERSION.SDK_INT <= android.os.Build.VERSION_CODES.P) {
            val permissions = arrayOf(
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            )
            val missingPermissions = permissions.filter {
                androidx.core.content.ContextCompat.checkSelfPermission(this, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
            }
            if (missingPermissions.isNotEmpty()) {
                androidx.core.app.ActivityCompat.requestPermissions(this, missingPermissions.toTypedArray(), 1001)
            }
        }
        // Request POST_NOTIFICATIONS permission on Android 13+ (API 33+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    this,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                androidx.core.app.ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    1002
                )
            }
        }

        // Initialize Room Database dependencies
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = DownloadRepository(database.downloadDao())

        // Retrieve ViewModel instance via ViewModelProvider
        viewModel = androidx.lifecycle.ViewModelProvider(
            this,
            DownloadViewModel.Factory(application, repository)
        )[DownloadViewModel::class.java]

        // Check and trigger developer support notification
        checkAndShowSupportNotification(applicationContext)

        handleIntent(intent)

        setContent {
            val isInit by isEngineInitialized.collectAsState()
            val initError by engineInitError.collectAsState()

            ZeloDownTheme {
                // Let the cinematic intro play through once before revealing the app
                var introFinished by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(2600)
                    introFinished = true
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                  Crossfade(
                    targetState = isInit && introFinished,
                    animationSpec = tween(700),
                    label = "splash_to_app"
                  ) { ready ->
                    if (ready) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ZeloDownMainLayout(viewModel = viewModel)
                            
                            // Show Quick Download Dialog overlay when shared link received
                            viewModel.sharedUrlForPopup?.let {
                                com.zelloD.ui.components.ShareDownloadDialog(
                                    viewModel = viewModel,
                                    onDismiss = { viewModel.dismissSharePopup() }
                                )
                            }
                        }
                    } else {
                        ZeloDownSplashScreen(errorMsg = initError)
                    }
                  }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: android.content.Intent?) {
        if (intent == null) return
        if (intent.action == android.content.Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(android.content.Intent.EXTRA_TEXT)
            val url = extractUrl(sharedText)
            if (url != null) {
                viewModel.handleSharedUrl(url)
            }
        }
    }

    private fun extractUrl(text: String?): String? = extractSharedUrl(text)

    private fun checkAndShowSupportNotification(context: Context) {
        val sharedPrefs = context.getSharedPreferences("com.zelloD_preferences", Context.MODE_PRIVATE)
        val lastNotifTime = sharedPrefs.getLong("last_support_notif_time", 0L)
        val currentTime = System.currentTimeMillis()
        
        // Notification interval: 3 days (3 * 24 * 60 * 60 * 1000 milliseconds)
        val threeDaysInMillis = 3L * 24 * 60 * 60 * 1000
        
        if (currentTime - lastNotifTime >= threeDaysInMillis) {
            // Show notification
            showSupportNotification(context)
            
            // Update last notified time
            sharedPrefs.edit().putLong("last_support_notif_time", currentTime).apply()
        }
    }

    private fun showSupportNotification(context: Context) {
        val channelId = "support_charity_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        
        // 1. Create notification channel for Android O and above
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Developer Support Notifications",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Shows occasional reminders to support the developer of ZeloDown."
            }
            notificationManager.createNotificationChannel(channel)
        }
        
        // 2. Build the intent to open MainActivity
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context, 0, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        
        // 3. Choose a random friendly support message to keep it interesting
        val supportMessages = listOf(
            "Help keep ZeloDown running by supporting the developer with crypto! 💙",
            "Love ZeloDown? Consider supporting our development with a crypto tip! 🚀",
            "Keep ZeloDown active! Support developer efforts using USDT TRC20 or TON. 💎"
        )
        val randomMessage = supportMessages.random()
        
        // 4. Build and display the notification
        val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.btn_star_big_on) // star icon
            .setContentTitle("Support ZeloDown Creator 💙")
            .setContentText(randomMessage)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            
        try {
            notificationManager.notify(4242, builder.build())
        } catch (e: SecurityException) {
            android.util.Log.e("MainActivity", "Notification permission not granted: ${e.message}")
        }
    }
}
 
@Composable
fun ZeloDownMainLayout(viewModel: DownloadViewModel) {
    val langCode by viewModel.languagePreference.collectAsState()
    var selectedTab by remember { mutableStateOf("Downloader") }
    
    // Evaluate display width class at runtime
    val configuration = LocalConfiguration.current
    val isTablet = configuration.screenWidthDp >= 600
 
    val navigationItems = listOf(
        NavigationTabItem(
            id = "Downloader",
            label = Localization.getString(langCode, "downloader_tab"),
            selectedIcon = Icons.Default.Download,
            unselectedIcon = Icons.Outlined.Download,
            testTag = "tab_downloader_btn"
        ),
        NavigationTabItem(
            id = "History",
            label = Localization.getString(langCode, "history_tab"),
            selectedIcon = Icons.Default.History,
            unselectedIcon = Icons.Outlined.History,
            testTag = "tab_history_btn"
        ),
        NavigationTabItem(
            id = "Settings",
            label = Localization.getString(langCode, "settings_tab"),
            selectedIcon = Icons.Default.Settings,
            unselectedIcon = Icons.Outlined.Settings,
            testTag = "tab_settings_btn"
        )
    )
 
    if (isTablet) {
        // --- ADAPTIVE TABLET MODE (NavigationRail + Content Row) ---
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            NavigationRail(
                modifier = Modifier
                    .fillMaxHeight()
                    .testTag("tablet_navigation_rail"),
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                header = {
                    DZeloLogo(
                        modifier = Modifier.padding(vertical = 16.dp),
                        size = 36.dp,
                        showText = true,
                        fontSize = 11f
                    )
                }
            ) {
                Spacer(modifier = Modifier.weight(1f))
                
                navigationItems.forEach { item ->
                    val isSelected = selectedTab == item.id
                    NavigationRailItem(
                        selected = isSelected,
                        onClick = { selectedTab = item.id },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        alwaysShowLabel = true,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .testTag(item.testTag)
                    )
                }
                
                Spacer(modifier = Modifier.weight(1f))
            }

            // Divider strip
            VerticalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            // Adaptive content pane
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val fromIndex = when (initialState) {
                            "Downloader" -> 0
                            "History" -> 1
                            else -> 2
                        }
                        val toIndex = when (targetState) {
                            "Downloader" -> 0
                            "History" -> 1
                            else -> 2
                        }
                        if (toIndex > fromIndex) {
                            (slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { it } + fadeIn(animationSpec = androidx.compose.animation.core.tween(250))) togetherWith
                            (slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { -it } + fadeOut(animationSpec = androidx.compose.animation.core.tween(250)))
                        } else {
                            (slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { -it } + fadeIn(animationSpec = androidx.compose.animation.core.tween(250))) togetherWith
                            (slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { it } + fadeOut(animationSpec = androidx.compose.animation.core.tween(250)))
                        }
                    },
                    label = "tab_transition_tablet",
                    modifier = Modifier.fillMaxSize()
                ) { targetTab ->
                    when (targetTab) {
                        "Downloader" -> DownloaderScreen(viewModel = viewModel, isTablet = true)
                        "History" -> HistoryScreen(viewModel = viewModel, isTablet = true)
                        "Settings" -> SettingsScreen(viewModel = viewModel, isTablet = true)
                    }
                }
            }
        }
    } else {
        // --- ADAPTIVE MOBILE MODE (Scaffold + bottom NavigationBar) ---
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                NavigationBar(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("mobile_navigation_bar"),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navigationItems.forEach { item ->
                        val isSelected = selectedTab == item.id
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { selectedTab = item.id },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label, fontWeight = FontWeight.Black, fontSize = 11.sp) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val fromIndex = when (initialState) {
                            "Downloader" -> 0
                            "History" -> 1
                            else -> 2
                        }
                        val toIndex = when (targetState) {
                            "Downloader" -> 0
                            "History" -> 1
                            else -> 2
                        }
                        if (toIndex > fromIndex) {
                            (slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { it } + fadeIn(animationSpec = androidx.compose.animation.core.tween(250))) togetherWith
                            (slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { -it } + fadeOut(animationSpec = androidx.compose.animation.core.tween(250)))
                        } else {
                            (slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { -it } + fadeIn(animationSpec = androidx.compose.animation.core.tween(250))) togetherWith
                            (slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(250)) { it } + fadeOut(animationSpec = androidx.compose.animation.core.tween(250)))
                        }
                    },
                    label = "tab_transition_mobile",
                    modifier = Modifier.fillMaxSize()
                ) { targetTab ->
                    when (targetTab) {
                        "Downloader" -> DownloaderScreen(viewModel = viewModel, isTablet = false)
                        "History" -> HistoryScreen(viewModel = viewModel, isTablet = false)
                        "Settings" -> SettingsScreen(viewModel = viewModel, isTablet = false)
                    }
                }
            }
        }
    }
}

// Data class modeling navigation options
private data class NavigationTabItem(
    val id: String,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String
)

@Composable
fun ZeloDownSplashScreen(errorMsg: String?) {
    com.zelloD.ui.components.CinematicSplash(errorMsg = errorMsg)
}
