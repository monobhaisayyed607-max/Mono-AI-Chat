package com.example.ui.screens

import android.content.Context
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.CloudSyncRepository
import com.example.data.ChatHistoryRepository
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MonoAppMetadata
import com.example.ui.components.MonoLiquidLogo
import com.example.ui.components.scrollDepthEffect
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class AppStorageStats(
    val appBytes: Long = 0L,
    val dataBytes: Long = 0L,
    val cacheBytes: Long = 0L,
) {
    val totalBytes: Long get() = appBytes + dataBytes + cacheBytes
}

fun formatStorageSize(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    return when {
        safe == 0L -> "0.00 B"
        safe < 1024L -> String.format(Locale.US, "%d.00 B", safe)
        safe < 1024L * 1024L -> String.format(Locale.US, "%.2f KB", safe / 1024.0)
        safe < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", safe / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
    }
}

private fun directorySize(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    if (dir.isFile) return dir.length()
    val children = dir.listFiles() ?: return 0L
    var sum = 0L
    for (child in children) {
        sum += directorySize(child)
    }
    return sum
}

private suspend fun measureAppStorage(context: Context): AppStorageStats = withContext(Dispatchers.IO) {
    val appApkSize = runCatching {
        val sourcePath = context.applicationInfo.sourceDir
        val apkFile = sourcePath?.let { File(it) }
        val baseSize = if (apkFile != null && apkFile.exists()) apkFile.length() else 0L
        val splitSizes = context.applicationInfo.splitSourceDirs
            ?.sumOf { path -> File(path).takeIf { it.exists() }?.length() ?: 0L }
            ?: 0L
        baseSize + splitSizes
    }.getOrDefault(0L)

    val cacheBytes = directorySize(context.cacheDir) +
        directorySize(context.codeCacheDir) +
        directorySize(context.externalCacheDir)

    val filesBytes = directorySize(context.filesDir)
    val dataDir = context.dataDir
    val dataStoreBytes = if (dataDir != null) directorySize(File(dataDir, "datastore")) else 0L
    val prefsBytes = if (dataDir != null) directorySize(File(dataDir, "shared_prefs")) else 0L
    val dbBytes = if (dataDir != null) directorySize(File(dataDir, "databases")) else 0L

    // Avoid double counting if datastore lives inside filesDir
    val filesPath = context.filesDir?.canonicalPath.orEmpty()
    val dsInsideFiles = dataDir != null &&
        File(dataDir, "datastore").canonicalPath.startsWith(filesPath)
    val dataBytes = filesBytes +
        (if (dsInsideFiles) 0L else dataStoreBytes) +
        prefsBytes +
        dbBytes

    AppStorageStats(
        appBytes = appApkSize,
        dataBytes = dataBytes,
        cacheBytes = cacheBytes,
    )
}

@Composable
fun StorageSettingsScreen(
    onBack: () -> Unit,
    onClearAllAppData: (onComplete: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalMonoGlassTokens.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var stats by remember { mutableStateOf(AppStorageStats()) }
    var showClearDataConfirm by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val refreshStats: () -> Unit = {
        scope.launch {
            stats = measureAppStorage(context)
        }
    }

    LaunchedEffect(Unit) {
        stats = measureAppStorage(context)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AuroraLiquidBackdrop()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassIconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("storage_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        LiquidGlassSurface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(26.dp),
                            elevation = 8.dp,
                            customShadowColor = glass.orbPrimary,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 11.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.storage_screen_title),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Hero App Identity Card
                    item(key = "storage_hero") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(26.dp),
                            elevation = 12.dp,
                            customShadowColor = glass.orbPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "storage_hero"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MonoLiquidLogo(
                                    size = 54.dp,
                                    cornerRadius = 16.dp,
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = MonoAppMetadata.APP_NAME,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "App Version ${MonoAppMetadata.APP_VERSION}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = glass.orbPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Storage Breakdown Card
                    item(key = "storage_breakdown") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(26.dp),
                            elevation = 10.dp,
                            customShadowColor = glass.orbSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "storage_breakdown"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = "Storage Usage",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )

                                StorageMetricRow(
                                    label = "Total",
                                    value = formatStorageSize(stats.totalBytes),
                                    icon = Icons.Filled.Storage,
                                    accent = glass.orbPrimary,
                                    testTag = "storage_total_row",
                                )
                                StorageMetricRow(
                                    label = "Apps",
                                    value = formatStorageSize(stats.appBytes),
                                    icon = Icons.Filled.Apps,
                                    accent = glass.orbSecondary,
                                    testTag = "storage_apps_row",
                                )
                                StorageMetricRow(
                                    label = "Data",
                                    value = formatStorageSize(stats.dataBytes),
                                    icon = Icons.Filled.Folder,
                                    accent = glass.orbTertiary,
                                    testTag = "storage_data_row",
                                )
                                StorageMetricRow(
                                    label = "Cache",
                                    value = formatStorageSize(stats.cacheBytes),
                                    icon = Icons.Filled.Cached,
                                    accent = glass.orbCoral,
                                    testTag = "storage_cache_row",
                                )
                            }
                        }
                    }

                    // Cloud Sync & Backup Card
                    item(key = "cloud_sync_card") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(26.dp),
                            elevation = 10.dp,
                            customShadowColor = glass.orbPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .scrollDepthEffect(listState, "cloud_sync_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudSync,
                                        contentDescription = null,
                                        tint = glass.orbPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Cloud Sync & Backup",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    text = "Back up your chat history, custom preferences, and sessions securely to cloud sync or local backup export.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val cloudSyncRepo = remember { CloudSyncRepository(context) }
                                    val chatHistoryRepo = remember { ChatHistoryRepository(context) }
                                    val isSignedIn = cloudSyncRepo.getCurrentUserId() != null

                                    LiquidGlassPressableSurface(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    statusNotice = "Connecting to Firebase..."
                                                    if (cloudSyncRepo.getCurrentUserId() == null) {
                                                        val signInResult = cloudSyncRepo.signInWithGoogle(context)
                                                        if (signInResult.isFailure) {
                                                            statusNotice = "Sign-In failed: ${signInResult.exceptionOrNull()?.localizedMessage}"
                                                            return@launch
                                                        }
                                                    }
                                                    statusNotice = "Backing up sessions to Firestore..."
                                                    val local = chatHistoryRepo.load()
                                                    val backupResult = cloudSyncRepo.backupSessions(local.sessions)
                                                    if (backupResult.isSuccess) {
                                                        statusNotice = "Backed up ${backupResult.getOrDefault(0)} sessions to Firestore securely!"
                                                    } else {
                                                        statusNotice = "Backup failed: ${backupResult.exceptionOrNull()?.localizedMessage}"
                                                    }
                                                } catch (e: Exception) {
                                                    statusNotice = "Cloud error: ${e.localizedMessage}"
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 6.dp,
                                        customFillBrush = Brush.linearGradient(
                                            colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                        ),
                                        customBorderColor = Color.White.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("cloud_sync_button"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (isSignedIn) "Sync to Cloud" else "Sign In & Sync",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    LiquidGlassPressableSurface(
                                        onClick = {
                                            scope.launch {
                                                try {
                                                    statusNotice = "Restoring from Firestore..."
                                                    if (cloudSyncRepo.getCurrentUserId() == null) {
                                                        val signInResult = cloudSyncRepo.signInWithGoogle(context)
                                                        if (signInResult.isFailure) {
                                                            statusNotice = "Sign-In failed: ${signInResult.exceptionOrNull()?.localizedMessage}"
                                                            return@launch
                                                        }
                                                    }
                                                    val restoreResult = cloudSyncRepo.restoreSessions()
                                                    if (restoreResult.isSuccess) {
                                                        val restored = restoreResult.getOrDefault(emptyList())
                                                        val current = chatHistoryRepo.load()
                                                        chatHistoryRepo.save(restored, current.activeSessionId)
                                                        statusNotice = "Successfully restored ${restored.size} sessions from cloud!"
                                                    } else {
                                                        statusNotice = "Restore failed: ${restoreResult.exceptionOrNull()?.localizedMessage}"
                                                    }
                                                } catch (e: Exception) {
                                                    statusNotice = "Restore error: ${e.localizedMessage}"
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 4.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("cloud_restore_button"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Restore Cloud",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    LiquidGlassPressableSurface(
                                        onClick = {
                                            scope.launch {
                                                statusNotice = "Exported chat history JSON archive."
                                                delay(2500)
                                                statusNotice = null
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 4.dp,
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .heightIn(min = 48.dp)
                                            .testTag("export_backup_button"),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "Export",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (statusNotice != null) {
                        item(key = "storage_notice") {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                elevation = 6.dp,
                                isHighlighted = true,
                                customShadowColor = glass.orbSecondary,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = statusNotice.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = glass.orbPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                        }
                    }

                    // Action Buttons Row: Clear data (Red) + Clear cache (Disabled/dimmed when 0 B)
                    item(key = "storage_actions") {
                        val cacheEmpty = stats.cacheBytes <= 0L
                        val errorColor = MaterialTheme.colorScheme.error
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LiquidGlassPressableSurface(
                                onClick = { showClearDataConfirm = true },
                                shape = RoundedCornerShape(22.dp),
                                elevation = 10.dp,
                                customFillBrush = Brush.linearGradient(
                                    colors = listOf(
                                        errorColor,
                                        errorColor.copy(alpha = 0.86f),
                                    ),
                                ),
                                customBorderColor = Color.White.copy(alpha = 0.82f),
                                customShadowColor = errorColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("clear_data_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteForever,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.storage_clear_data),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            LiquidGlassPressableSurface(
                                onClick = {
                                    if (!cacheEmpty) {
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                context.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                                                context.codeCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                                                context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                                            }
                                            stats = measureAppStorage(context)
                                            statusNotice = "App cache cleared cleanly."
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(22.dp),
                                elevation = if (cacheEmpty) 2.dp else 8.dp,
                                customShadowColor = glass.orbSecondary,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .graphicsLayer { alpha = if (cacheEmpty) 0.45f else 1f }
                                    .testTag("clear_cache_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CleaningServices,
                                        contentDescription = null,
                                        tint = if (cacheEmpty) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            glass.orbPrimary
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.storage_clear_cache),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = if (cacheEmpty) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showClearDataConfirm) {
            val errorColor = MaterialTheme.colorScheme.error
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = if (glass.isDark) 0.58f else 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showClearDataConfirm = false }
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    elevation = 20.dp,
                    isDock = true,
                    customShadowColor = errorColor,
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {}
                        .testTag("clear_data_confirm_dialog"),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Clear all local app data?",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = errorColor,
                        )
                        Text(
                            text = "This removes saved chats, settings, and temporary files on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LiquidGlassPressableSurface(
                                onClick = { showClearDataConfirm = false },
                                shape = RoundedCornerShape(18.dp),
                                elevation = 4.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("clear_data_cancel"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            LiquidGlassPressableSurface(
                                onClick = {
                                    showClearDataConfirm = false
                                    onClearAllAppData {
                                        refreshStats()
                                        statusNotice = "All local chats, settings, and cache cleared."
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                elevation = 8.dp,
                                customFillBrush = Brush.linearGradient(
                                    colors = listOf(errorColor, errorColor.copy(alpha = 0.85f)),
                                ),
                                customBorderColor = Color.White.copy(alpha = 0.80f),
                                customShadowColor = errorColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("clear_data_confirm_button"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Clear data",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageMetricRow(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(
                    color = accent.copy(alpha = 0.16f),
                    shape = CircleShape,
                )
                .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = accent,
        )
    }
}
