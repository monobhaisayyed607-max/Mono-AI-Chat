package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.AttachedDocument
import com.example.data.ChatMode
import com.example.data.QuickChipItem
import com.example.data.VoiceLanguage
import com.example.ui.AssistantStatus
import com.example.ui.ChatMessage
import com.example.ui.MonoUiState
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.CustomizeQuickChipsDialog
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassMarkdownText
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSegmentOption
import com.example.ui.components.LiquidGlassSegmentedCapsule
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MonoAttachmentSheet
import com.example.ui.components.MonoGlassRadii
import com.example.ui.components.MonoLauncherGlassCard
import com.example.ui.components.MonoLiquidLogo
import com.example.ui.components.MonoMobileRepairGlassCard
import com.example.ui.components.MonoOrbVisualizer
import com.example.ui.components.ReactiveAudioWaveformVisualizer
import com.example.ui.components.WaveformMode
import com.example.ui.components.estimatedScrollOffsetPx
import com.example.ui.components.iconForQuickChipKey
import com.example.ui.components.liquidOverscrollBounce
import com.example.ui.components.rememberScrollTiltVelocity
import com.example.ui.components.scrollDepthEffect
import com.example.ui.components.shouldShowMonoLauncherCard
import com.example.ui.components.shouldShowMonoMobileRepairCard
import com.example.ui.components.staggeredGlassReveal
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

private data class StarterPromptItem(
    val text: String,
    val icon: ImageVector,
    val tintIndex: Int,
)

private val STARTER_PROMPTS = listOf(
    StarterPromptItem(
        text = "Assalamualaikum! Tell me about yourself",
        icon = Icons.Filled.AutoAwesome,
        tintIndex = 0,
    ),
    StarterPromptItem(
        text = "Hinglish mein ek quick productivity tip do",
        icon = Icons.Filled.Bolt,
        tintIndex = 1,
    ),
    StarterPromptItem(
        text = "मुझे एक प्रेरणादायक कहानी सुनाओ",
        icon = Icons.AutoMirrored.Filled.MenuBook,
        tintIndex = 2,
    ),
    StarterPromptItem(
        text = "Help me draft a polite leave email",
        icon = Icons.Filled.MailOutline,
        tintIndex = 3,
    ),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    uiState: MonoUiState,
    onSendMessage: (String, Bitmap?, AttachedDocument?) -> Unit,
    onRegenerateMessage: (String) -> Unit = {},
    onEditUserMessage: (String, String) -> Unit = { _, _ -> },
    onSaveCustomQuickChips: (List<QuickChipItem>) -> Unit = {},
    onResetCustomQuickChips: () -> Unit = {},
    onSetPendingPhoto: (Bitmap?) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenProfile: () -> Unit,
    onStartVoiceInput: () -> Unit,
    onEnableHandsFreeVoice: () -> Unit,
    onStopVoiceInput: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleMute: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onSetChatMode: (ChatMode) -> Unit,
    onSelectVoiceLanguage: (VoiceLanguage) -> Unit = {},
    onSaveReplyToLibrary: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit,
    onPermissionDenied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val glass = LocalMonoGlassTokens.current
    val scope = rememberCoroutineScope()
    var inputText by rememberSaveable { mutableStateOf("") }
    val pendingPhoto = uiState.pendingPhoto
    var pendingDocument by remember { mutableStateOf<AttachedDocument?>(null) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showCustomizeChipsDialog by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var chatUnlockedForSession by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val emptyListState = rememberLazyListState()
    val listScrollTilt = rememberScrollTiltVelocity(listState)
    val emptyScrollTilt = rememberScrollTiltVelocity(emptyListState)

    LaunchedEffect(uiState.settings.chatLockEnabled) {
        if (uiState.settings.chatLockEnabled) {
            chatUnlockedForSession = false
        }
    }

    val deniedMessage = stringResource(R.string.permission_audio_denied)
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartVoiceInput()
        } else {
            onPermissionDenied(deniedMessage)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            onPermissionDenied("Allow notifications so reminders can alert you on time.")
        }
    }

    LaunchedEffect(uiState.bannerMessage) {
        val banner = uiState.bannerMessage.orEmpty()
        if (banner.startsWith("Reminder set:") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotifPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotifPerm) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val handsFreeVoicePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onEnableHandsFreeVoice()
        } else {
            onPermissionDenied(deniedMessage)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = loadScaledBitmap(context, uri)
                if (decoded != null) {
                    onSetPendingPhoto(decoded)
                } else {
                    onPermissionDenied("Unable to load the selected photo. Please try another image.")
                }
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                when (val result = loadPickedFile(context, uri)) {
                    is PickedFileResult.Image -> onSetPendingPhoto(result.bitmap)
                    is PickedFileResult.Document -> pendingDocument = result.document
                    is PickedFileResult.Unsupported -> onPermissionDenied(result.reason)
                }
            }
        }
    }

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    val launchFilePicker = {
        filePickerLauncher.launch(
            arrayOf("text/*", "application/pdf", "application/json", "image/*"),
        )
    }

    val handleMicClick = {
        if (uiState.assistantStatus == AssistantStatus.LISTENING) {
            onStopVoiceInput()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                onStartVoiceInput()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val handleEnableVoiceMode = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            onEnableHandsFreeVoice()
        } else {
            handsFreeVoicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val submitCurrentInput = {
        val trimmed = inputText.trim()
        val photo = pendingPhoto
        val doc = pendingDocument
        if (trimmed.isNotEmpty() || photo != null || doc != null) {
            inputText = ""
            onSetPendingPhoto(null)
            pendingDocument = null
            onSendMessage(trimmed, photo, doc)
        }
    }

    val lastMessageText = uiState.messages.lastOrNull()?.text
    LaunchedEffect(uiState.messages.size, lastMessageText) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val orbSize by animateDpAsState(
        targetValue = if (uiState.messages.isEmpty()) 144.dp else 94.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "orb_size",
    )

    Box(modifier = modifier.fillMaxSize()) {
        AuroraLiquidBackdrop(
            scrollOffsetPx = {
                if (uiState.messages.isEmpty()) {
                    emptyListState.estimatedScrollOffsetPx()
                } else {
                    listState.estimatedScrollOffsetPx()
                }
            },
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                val shortLanguage = when (uiState.settings.voiceLanguage) {
                    VoiceLanguage.HINGLISH -> "Hinglish"
                    VoiceLanguage.HINDI -> "Hindi"
                    VoiceLanguage.ENGLISH -> "English"
                }
                MonoFloatingTopBar(
                    isMuted = uiState.settings.isMuted,
                    shortLanguageLabel = shortLanguage,
                    isChatLocked = uiState.settings.chatLockEnabled,
                    onOpenMenu = onOpenMenu,
                    onOpenProfile = onOpenProfile,
                    onToggleMute = onToggleMute,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier.staggeredGlassReveal(index = 0, revealKey = "chat_launch_topbar"),
                )
            },
            bottomBar = {
                MonoFloatingLiquidDock(
                    text = inputText,
                    onTextChange = { inputText = it },
                    chatMode = uiState.workspace.chatMode,
                    onSetChatMode = onSetChatMode,
                    selectedLanguage = uiState.settings.voiceLanguage,
                    onSelectVoiceLanguage = onSelectVoiceLanguage,
                    pendingPhoto = pendingPhoto,
                    onRemovePhoto = { onSetPendingPhoto(null) },
                    pendingDocument = pendingDocument,
                    onRemoveDocument = { pendingDocument = null },
                    isListening = uiState.assistantStatus == AssistantStatus.LISTENING,
                    isSpeaking = uiState.assistantStatus == AssistantStatus.SPEAKING,
                    audioEnergy = uiState.audioEnergy,
                    onOpenAttachSheet = { showAttachSheet = true },
                    onSend = submitCurrentInput,
                    quickChips = uiState.settings.customQuickChips,
                    onQuickSuggestionClick = { prompt ->
                        onSendMessage(prompt, null, null)
                    },
                    onCustomizeQuickChips = { showCustomizeChipsDialog = true },
                    onMicClick = handleMicClick,
                    onStopSpeaking = onStopSpeaking,
                    modifier = Modifier.staggeredGlassReveal(index = 2, revealKey = "chat_launch_dock"),
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                ) {
                    MonoOrbVisualizer(
                        status = uiState.assistantStatus,
                        audioEnergy = uiState.audioEnergy,
                        partialTranscript = uiState.partialTranscript,
                        isMuted = uiState.settings.isMuted,
                        orbSize = orbSize,
                        onStopSpeaking = onStopSpeaking,
                        modifier = Modifier
                            .padding(top = 2.dp, bottom = 6.dp)
                            .staggeredGlassReveal(index = 1, revealKey = "chat_launch_orb"),
                    )

                    AnimatedVisibility(
                        visible = uiState.bannerMessage != null,
                        enter = fadeIn() + scaleIn(initialScale = 0.96f),
                        exit = fadeOut() + scaleOut(targetScale = 0.96f),
                    ) {
                        val msg = uiState.bannerMessage.orEmpty()
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(20.dp),
                            elevation = 8.dp,
                            customFillBrush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.80f),
                                ),
                            ),
                            customBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                            customShadowColor = MaterialTheme.colorScheme.error,
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = onDismissBanner,
                                    modifier = Modifier.testTag("dismiss_banner_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss notice",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.settings.chatLockEnabled && !chatUnlockedForSession && uiState.messages.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(28.dp),
                                elevation = 14.dp,
                                customShadowColor = glass.orbPrimary,
                                modifier = Modifier.widthIn(max = 380.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .background(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                                ),
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.chat_locked_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.chat_locked_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    LiquidGlassPressableSurface(
                                        onClick = { chatUnlockedForSession = true },
                                        shape = RoundedCornerShape(22.dp),
                                        elevation = 8.dp,
                                        vividSurface = true,
                                        customFillBrush = Brush.linearGradient(
                                            colors = listOf(glass.userBubbleStart, glass.userBubbleEnd),
                                        ),
                                        customBorderColor = Color.White.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("unlock_chat_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LockOpen,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.chat_unlock_action),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (uiState.messages.isEmpty()) {
                        val greetingBrush = Brush.linearGradient(
                            colors = listOf(
                                glass.orbPrimary,
                                glass.orbSecondary,
                                glass.orbTertiary,
                                glass.orbCoral,
                            ),
                        )

                        LazyColumn(
                            state = emptyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .liquidOverscrollBounce(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            item(key = "empty_hero") {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .staggeredGlassReveal(index = 2, revealKey = "empty_hero")
                                        .scrollDepthEffect(listState = emptyListState, itemKey = "empty_hero", tiltVelocity = emptyScrollTilt),
                                ) {
                                    Text(
                                        text = stringResource(R.string.empty_state_title),
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            brush = greetingBrush,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.empty_state_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    )
                                }
                            }

                            item(key = "starter_chips") {
                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .scrollDepthEffect(listState = emptyListState, itemKey = "starter_chips", tiltVelocity = emptyScrollTilt),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    STARTER_PROMPTS.forEachIndexed { index, promptItem ->
                                        val chipAccent = when (promptItem.tintIndex) {
                                            0 -> glass.orbPrimary
                                            1 -> glass.orbSecondary
                                            2 -> glass.orbTertiary
                                            else -> glass.orbCoral
                                        }
                                        LiquidGlassPressableSurface(
                                            onClick = { onSendMessage(promptItem.text, null, null) },
                                            shape = RoundedCornerShape(MonoGlassRadii.Button),
                                            elevation = 8.dp,
                                            customShadowColor = chipAccent,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .staggeredGlassReveal(
                                                    index = index + 3,
                                                    revealKey = "starter_chip_$index",
                                                )
                                                .testTag("starter_chip_$index"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .background(
                                                            color = chipAccent.copy(alpha = if (glass.isDark) 0.24f else 0.16f),
                                                            shape = CircleShape,
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = promptItem.icon,
                                                        contentDescription = null,
                                                        tint = chipAccent,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = promptItem.text,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val animatedBubbleIds = remember { mutableSetOf<String>() }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .liquidOverscrollBounce(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(
                                items = uiState.messages,
                                key = { _, it -> it.id },
                            ) { index, message ->
                                val shouldAnimateEntrance = remember(message.id) {
                                    animatedBubbleIds.add(message.id)
                                }
                                val previousUserPrompt = if (!message.isUser && index > 0) {
                                    uiState.messages.subList(0, index).lastOrNull { it.isUser }?.text
                                } else {
                                    null
                                }
                                ChatBubbleItem(
                                    message = message,
                                    previousUserPrompt = previousUserPrompt,
                                    animateEntrance = shouldAnimateEntrance,
                                    onSpeak = { onSpeakMessage(message.text) },
                                    onSaveToLibrary = { onSaveReplyToLibrary(message.text) },
                                    onRegenerate = { onRegenerateMessage(message.id) },
                                    onEditRequest = { editingMessage = message },
                                    modifier = Modifier
                                        .animateItem(
                                            fadeInSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
                                            placementSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
                                            fadeOutSpec = tween(durationMillis = 160),
                                        )
                                        .scrollDepthEffect(listState = listState, itemKey = message.id, tiltVelocity = listScrollTilt),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smooth 120Hz 3D Liquid Glass "+" Attachment & Feature Sheet
        MonoAttachmentSheet(
            visible = showAttachSheet,
            hasMessages = uiState.messages.isNotEmpty(),
            onDismiss = { showAttachSheet = false },
            onPickPhoto = launchPhotoPicker,
            onOpenCamera = onOpenCamera,
            onPickFiles = launchFilePicker,
            onNewChat = {
                onSetPendingPhoto(null)
                pendingDocument = null
                onClearChat()
            },
            onVoiceMode = handleEnableVoiceMode,
            onDeepResearch = {
                val prefix = "Deep Research: Give a thorough, well-structured analysis of "
                if (!inputText.startsWith(prefix)) {
                    inputText = if (inputText.isBlank()) prefix else "$prefix$inputText"
                }
            },
            onCanvasDraft = {
                val prefix = "Canvas Draft: Help me write and polish "
                if (!inputText.startsWith(prefix)) {
                    inputText = if (inputText.isBlank()) prefix else "$prefix$inputText"
                }
            },
            onOpenSettings = onOpenSettings,
        )

        editingMessage?.let { target ->
            EditMessageDialog(
                initialText = target.text,
                onDismiss = { editingMessage = null },
                onConfirmSend = { updatedText ->
                    editingMessage = null
                    onEditUserMessage(target.id, updatedText)
                },
            )
        }

        if (showCustomizeChipsDialog) {
            CustomizeQuickChipsDialog(
                chips = uiState.settings.customQuickChips,
                onDismiss = { showCustomizeChipsDialog = false },
                onSave = { updated ->
                    onSaveCustomQuickChips(updated)
                    showCustomizeChipsDialog = false
                },
                onResetDefaults = {
                    onResetCustomQuickChips()
                    showCustomizeChipsDialog = false
                },
            )
        }
    }
}

@Composable
private fun MonoFloatingTopBar(
    isMuted: Boolean,
    shortLanguageLabel: String,
    isChatLocked: Boolean,
    onOpenMenu: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            LiquidGlassIconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = stringResource(R.string.action_menu),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }

            LiquidGlassPressableSurface(
                onClick = onOpenProfile,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .semantics(mergeDescendants = true) {}
                    .testTag("header_profile_pill"),
                shape = RoundedCornerShape(26.dp),
                elevation = 8.dp,
                customShadowColor = glass.orbPrimary,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MonoLiquidLogo(
                        size = 34.dp,
                        cornerRadius = 11.dp,
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.chat_header_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    lineHeight = 18.sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isChatLocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = stringResource(R.string.profile_chat_lock),
                                    tint = glass.orbPrimary,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.chat_header_subtitle, shortLanguageLabel),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                lineHeight = 13.sp,
                                letterSpacing = (-0.15).sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            LiquidGlassIconButton(
                onClick = onToggleMute,
                isHighlighted = isMuted,
                modifier = Modifier.testTag("mute_toggle_button"),
            ) {
                Icon(
                    imageVector = if (isMuted) {
                        Icons.AutoMirrored.Filled.VolumeOff
                    } else {
                        Icons.AutoMirrored.Filled.VolumeUp
                    },
                    contentDescription = if (isMuted) {
                        stringResource(R.string.action_unmute_voice)
                    } else {
                        stringResource(R.string.action_mute_voice)
                    },
                    tint = if (isMuted) {
                        MaterialTheme.colorScheme.error
                    } else {
                        glass.orbPrimary
                    },
                    modifier = Modifier.size(21.dp),
                )
            }

            LiquidGlassIconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.action_open_settings),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    previousUserPrompt: String? = null,
    animateEntrance: Boolean,
    onSpeak: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onRegenerate: () -> Unit = {},
    onEditRequest: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current
    val scope = rememberCoroutineScope()
    var copiedRecently by remember(message.id) { mutableStateOf(false) }
    var savedToLibrary by remember(message.id) { mutableStateOf(false) }
    var showContextMenu by remember(message.id) { mutableStateOf(false) }
    val copiedToastText = stringResource(R.string.toast_message_copied)

    val shareMessageText: () -> Unit = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, if (message.isUser) "Mono AI Prompt" else "Mono AI Reply")
            putExtra(Intent.EXTRA_TEXT, message.text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share message"))
    }

    val copyMessageToClipboard: () -> Unit = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText(
                if (message.isUser) "Mono AI Message" else "Mono AI Reply",
                message.text,
            ),
        )
        Toast.makeText(context, copiedToastText, Toast.LENGTH_SHORT).show()
        copiedRecently = true
        scope.launch {
            delay(1800)
            copiedRecently = false
        }
    }

    val motionProgress = remember(message.id) {
        Animatable(if (animateEntrance) 0f else 1f)
    }
    val opacityProgress = remember(message.id) {
        Animatable(if (animateEntrance) 0f else 1f)
    }
    LaunchedEffect(message.id, animateEntrance) {
        if (animateEntrance && motionProgress.value < 1f) {
            launch {
                opacityProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 190),
                )
            }
            launch {
                motionProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 340f),
                )
            }
        }
    }

    val pivot = if (message.isUser) {
        TransformOrigin(pivotFractionX = 1f, pivotFractionY = 1f)
    } else {
        TransformOrigin(pivotFractionX = 0f, pivotFractionY = 1f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = motionProgress.value
                val remaining = 1f - p
                alpha = opacityProgress.value.coerceIn(0f, 1f)
                transformOrigin = pivot
                translationX = remaining * (if (message.isUser) 24.dp.toPx() else -22.dp.toPx())
                translationY = remaining * 26.dp.toPx()
                val s = 0.88f + p * 0.12f
                scaleX = s
                scaleY = s
                rotationX = remaining * 6f
                cameraDistance = 14f * density
            },
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start,
    ) {
        if (message.isUser) {
            Box {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(24.dp, 24.dp, 8.dp, 24.dp),
                    elevation = 12.dp,
                    vividSurface = true,
                    customFillBrush = Brush.linearGradient(
                        colors = listOf(
                            glass.userBubbleStart,
                            glass.userBubbleEnd,
                        ),
                    ),
                    customBorderColor = glass.specularHighlight.copy(alpha = 0.58f),
                    customShadowColor = glass.orbPrimary,
                    modifier = Modifier
                        .widthIn(max = 314.dp)
                        .clip(RoundedCornerShape(24.dp, 24.dp, 8.dp, 24.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                if (message.text.isNotBlank()) {
                                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    showContextMenu = true
                                }
                            },
                        )
                        .testTag("user_bubble_${message.id}"),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (message.attachedImage != null) {
                        Image(
                            bitmap = message.attachedImage.asImageBitmap(),
                            contentDescription = "Attached photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp),
                                ),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (!message.attachedDocumentName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = message.attachedDocumentName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                    )
                }
            }

                BubbleContextMenu(
                    expanded = showContextMenu,
                    onDismiss = { showContextMenu = false },
                    isUserBubble = true,
                    showAssistantActions = false,
                    onCopy = {
                        showContextMenu = false
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        copyMessageToClipboard()
                    },
                    onShare = {
                        showContextMenu = false
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        shareMessageText()
                    },
                    onEdit = {
                        showContextMenu = false
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onEditRequest()
                    },
                    onRegenerate = {},
                    onSpeak = {},
                    onSave = {},
                    testTag = "chat_bubble_menu_${message.id}",
                )
            }
        } else {
                    val customFill = if (message.isError) {
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f),
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                            ),
                        )
                    } else {
                        null
                    }
                    val customBorder = if (message.isError) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                    } else {
                        null
                    }

                    Box {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp, 24.dp, 24.dp, 8.dp),
                            elevation = 12.dp,
                            customFillBrush = customFill,
                            customBorderColor = customBorder,
                            customShadowColor = if (message.isError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                glass.orbSecondary
                            },
                            modifier = Modifier
                                .widthIn(max = 340.dp)
                                .clip(RoundedCornerShape(24.dp, 24.dp, 24.dp, 8.dp))
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        if (message.text.isNotBlank() && !message.isStreaming) {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            showContextMenu = true
                                        }
                                    },
                                )
                                .testTag("assistant_bubble_${message.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 13.dp, bottom = 6.dp),
                            ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(glass.orbPrimary, glass.orbSecondary, glass.orbCoral),
                                            ),
                                            shape = CircleShape,
                                        )
                                        .border(0.8.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (message.isError) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                            }

                            Spacer(modifier = Modifier.height(7.dp))

                            val textColor = if (message.isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }

                            if (message.text.isBlank() && message.isStreaming) {
                                Text(
                                    text = "Thinking…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = textColor,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                            } else {
                                LiquidGlassMarkdownText(
                                    markdown = message.text,
                                    baseTextColor = textColor,
                                    isStreaming = message.isStreaming,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                            }

                            if (!message.isStreaming && !message.isError && shouldShowMonoMobileRepairCard(message.text)) {
                                Spacer(modifier = Modifier.height(10.dp))
                                MonoMobileRepairGlassCard(
                                    compact = true,
                                    testTagPrefix = "chat_repair_card_${message.id}",
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .staggeredGlassReveal(index = 0, revealKey = "chat_repair_card_${message.id}"),
                                )
                            }

                            if (!message.isStreaming && !message.isError && shouldShowMonoLauncherCard(message.text, previousUserPrompt)) {
                                Spacer(modifier = Modifier.height(10.dp))
                                MonoLauncherGlassCard(
                                    compact = true,
                                    showFullSubtitle = true,
                                    testTagPrefix = "chat_launcher_card_${message.id}",
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .staggeredGlassReveal(index = 0, revealKey = "chat_launcher_card_${message.id}"),
                                )
                            }

                            if (!message.isStreaming && message.text.isNotBlank() && !message.isError) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (copiedRecently) {
                                Text(
                                    text = stringResource(R.string.action_copied),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    copyMessageToClipboard()
                                },
                                modifier = Modifier.testTag("copy_reply_button"),
                            ) {
                                Icon(
                                    imageVector = if (copiedRecently) {
                                        Icons.Filled.Check
                                    } else {
                                        Icons.Filled.ContentCopy
                                    },
                                    contentDescription = stringResource(R.string.action_copy_reply),
                                    tint = if (copiedRecently) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSaveToLibrary()
                                    savedToLibrary = true
                                },
                                modifier = Modifier.testTag("save_reply_library_button"),
                            ) {
                                Icon(
                                    imageVector = if (savedToLibrary) {
                                        Icons.Filled.Check
                                    } else {
                                        Icons.Filled.BookmarkAdd
                                    },
                                    contentDescription = "Save reply to Library",
                                    tint = if (savedToLibrary) {
                                        glass.orbPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onSpeak()
                                },
                                modifier = Modifier.testTag("speak_reply_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = stringResource(R.string.action_speak_reply),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onRegenerate()
                                },
                                modifier = Modifier.testTag("regenerate_reply_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.bubble_menu_regenerate),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else if (message.isError && !message.isStreaming) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    onRegenerate()
                                },
                                modifier = Modifier.testTag("retry_reply_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.bubble_menu_regenerate),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
                }

                        BubbleContextMenu(
                            expanded = showContextMenu,
                            onDismiss = { showContextMenu = false },
                            isUserBubble = false,
                            showAssistantActions = !message.isError && !message.isStreaming && message.text.isNotBlank(),
                            onCopy = {
                                showContextMenu = false
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                copyMessageToClipboard()
                            },
                            onShare = {
                                showContextMenu = false
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                shareMessageText()
                            },
                            onEdit = {},
                            onRegenerate = {
                                showContextMenu = false
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onRegenerate()
                            },
                            onSpeak = {
                                showContextMenu = false
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSpeak()
                            },
                            onSave = {
                                showContextMenu = false
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onSaveToLibrary()
                                savedToLibrary = true
                            },
                            testTag = "chat_bubble_menu_${message.id}",
                        )
                    }
        }
    }
}

@Composable
private fun BubbleContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    isUserBubble: Boolean,
    showAssistantActions: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit,
    onSpeak: () -> Unit,
    onSave: () -> Unit,
    testTag: String,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        shadowElevation = 14.dp,
        modifier = Modifier.testTag(testTag),
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.bubble_menu_copy),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            onClick = onCopy,
            modifier = Modifier.testTag("bubble_menu_copy"),
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.bubble_menu_share),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            onClick = onShare,
            modifier = Modifier.testTag("bubble_menu_share"),
        )
        if (isUserBubble) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.bubble_menu_edit),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = onEdit,
                modifier = Modifier.testTag("bubble_menu_edit"),
            )
        }
        if (showAssistantActions) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.bubble_menu_regenerate),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = onRegenerate,
                modifier = Modifier.testTag("bubble_menu_regenerate"),
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.bubble_menu_speak),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = onSpeak,
                modifier = Modifier.testTag("bubble_menu_speak"),
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.bubble_menu_save),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = onSave,
                modifier = Modifier.testTag("bubble_menu_save"),
            )
        }
    }
}

@Composable
private fun EditMessageDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onConfirmSend: (String) -> Unit,
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_message_title)) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_message_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) onConfirmSend(clean)
                },
                enabled = draft.isNotBlank(),
                modifier = Modifier.testTag("edit_message_send_button"),
            ) {
                Text(stringResource(R.string.edit_message_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.edit_message_cancel))
            }
        },
    )
}

@Composable
private fun MonoFloatingLiquidDock(
    text: String,
    onTextChange: (String) -> Unit,
    chatMode: ChatMode,
    onSetChatMode: (ChatMode) -> Unit,
    selectedLanguage: VoiceLanguage,
    onSelectVoiceLanguage: (VoiceLanguage) -> Unit,
    pendingPhoto: Bitmap?,
    onRemovePhoto: () -> Unit,
    pendingDocument: AttachedDocument?,
    onRemoveDocument: () -> Unit,
    isListening: Boolean,
    isSpeaking: Boolean,
    audioEnergy: Float,
    onOpenAttachSheet: () -> Unit,
    onSend: () -> Unit,
    quickChips: List<QuickChipItem>,
    onQuickSuggestionClick: (String) -> Unit,
    onCustomizeQuickChips: () -> Unit,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val view = LocalView.current
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "dock_wave_pulse")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    val actionPrimary by animateColorAsState(
        targetValue = if (isListening) glass.orbSecondary else glass.orbPrimary,
        animationSpec = tween(250),
        label = "action_primary",
    )
    val actionSecondary by animateColorAsState(
        targetValue = if (isListening) glass.orbCoral else glass.orbTertiary,
        animationSpec = tween(250),
        label = "action_secondary",
    )

    val hasSendableContent = text.isNotBlank() || pendingPhoto != null || pendingDocument != null

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = pendingPhoto != null || pendingDocument != null,
            enter = fadeIn(spring(dampingRatio = 0.72f, stiffness = 360f)) +
                scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)),
            exit = fadeOut(spring(dampingRatio = 0.72f, stiffness = 360f)) +
                scaleOut(targetScale = 0.92f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)),
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pendingPhoto?.let { photo ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        elevation = 8.dp,
                        customShadowColor = glass.orbPrimary,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                bitmap = photo.asImageBitmap(),
                                contentDescription = "Selected photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Photo",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                onClick = onRemovePhoto,
                                modifier = Modifier.testTag("remove_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_remove_photo),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                pendingDocument?.let { doc ->
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        elevation = 8.dp,
                        customShadowColor = glass.orbTertiary,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                tint = glass.orbTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = doc.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 140.dp),
                            )
                            IconButton(
                                onClick = onRemoveDocument,
                                modifier = Modifier.testTag("remove_file_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_remove_file),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Real-time animated audio waveform & liquid glass pulse banner
        AnimatedVisibility(
            visible = isListening || isSpeaking,
            enter = fadeIn(spring(dampingRatio = 0.72f, stiffness = 360f)) +
                scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)),
            exit = fadeOut(spring(dampingRatio = 0.72f, stiffness = 360f)) +
                scaleOut(targetScale = 0.94f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                elevation = 12.dp,
                isHighlighted = true,
                customBorderColor = actionPrimary.copy(alpha = 0.68f),
                customShadowColor = actionPrimary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = if (isListening) glass.orbSecondary else glass.orbCoral,
                                shape = CircleShape,
                            ),
                    )
                    val activeLangLabel = when (selectedLanguage) {
                        VoiceLanguage.HINDI -> stringResource(R.string.lang_short_hindi)
                        VoiceLanguage.HINGLISH -> stringResource(R.string.lang_short_hinglish)
                        VoiceLanguage.ENGLISH -> stringResource(R.string.lang_short_english)
                    }
                    Text(
                        text = if (isListening) {
                            "Listening in $activeLangLabel…"
                        } else {
                            "Speaking in $activeLangLabel…"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    // Live reactive real-time audio waveform visualizer
                    ReactiveAudioWaveformVisualizer(
                        energy = audioEnergy,
                        mode = if (isListening) WaveformMode.LISTENING else WaveformMode.SPEAKING,
                        barCount = 13,
                        showRibbons = true,
                        showAmbientGlow = true,
                        modifier = Modifier
                            .size(width = 112.dp, height = 34.dp)
                            .testTag("dock_reactive_waveform"),
                    )
                }
            }
        }

        // Expandable quick voice language selector above the Chat/Task row
        AnimatedVisibility(
            visible = showLanguagePicker,
            enter = fadeIn(spring(dampingRatio = 0.72f, stiffness = 360f)) +
                scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)),
            exit = fadeOut(spring(dampingRatio = 0.72f, stiffness = 360f)) +
                scaleOut(targetScale = 0.94f, animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)),
        ) {
            val hindiLabel = stringResource(R.string.lang_short_hindi)
            val hinglishLabel = stringResource(R.string.lang_short_hinglish)
            val englishLabel = stringResource(R.string.lang_short_english)
            val languageOptions = remember(hindiLabel, hinglishLabel, englishLabel) {
                listOf(
                    LiquidGlassSegmentOption(
                        value = VoiceLanguage.HINDI,
                        label = hindiLabel,
                        testTag = "dock_lang_hindi",
                    ),
                    LiquidGlassSegmentOption(
                        value = VoiceLanguage.HINGLISH,
                        label = hinglishLabel,
                        testTag = "dock_lang_hinglish",
                    ),
                    LiquidGlassSegmentOption(
                        value = VoiceLanguage.ENGLISH,
                        label = englishLabel,
                        testTag = "dock_lang_english",
                    ),
                )
            }

            LiquidGlassSegmentedCapsule(
                options = languageOptions,
                selectedValue = selectedLanguage,
                onSelect = { lang ->
                    onSelectVoiceLanguage(lang)
                    showLanguagePicker = false
                },
                capsuleHeight = 48.dp,
                cornerRadius = 24.dp,
                lensColors = listOf(glass.orbPrimary, glass.orbSecondary),
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("dock_language_selector_capsule"),
            )
        }

        // "Chat" / "Task" pill switcher + quick voice language chip above the floating input dock
        Row(
            modifier = Modifier
                .padding(bottom = 8.dp)
                .widthIn(max = 720.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChatTaskPillSwitcher(
                selectedMode = chatMode,
                onSelectMode = onSetChatMode,
            )

            QuickVoiceLanguageChip(
                selectedLanguage = selectedLanguage,
                expanded = showLanguagePicker,
                onClick = { showLanguagePicker = !showLanguagePicker },
            )
        }

        // Horizontally scrolling quick suggestion chips directly above the chat input bar
        AnimatedVisibility(
            visible = !isListening && !isSpeaking,
            enter = fadeIn(animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)) + scaleIn(
                initialScale = 0.95f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            ),
            exit = fadeOut(animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)) + scaleOut(
                targetScale = 0.95f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            ),
        ) {
            QuickSuggestionChipsRow(
                chips = quickChips,
                onChipClick = { prompt ->
                    showLanguagePicker = false
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onQuickSuggestionClick(prompt)
                },
                onCustomizeClick = {
                    showLanguagePicker = false
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onCustomizeQuickChips()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(bottom = 8.dp),
            )
        }

        // Chunky curved 3D Liquid Glass floating pill dock
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            shape = RoundedCornerShape(36.dp),
            elevation = 16.dp,
            isHighlighted = isListening,
            isDock = true,
            customShadowColor = if (isListening) glass.orbSecondary else glass.orbPrimary,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // "+" button opening smooth 3D Liquid Glass Attachment Sheet
                LiquidGlassIconButton(
                    onClick = onOpenAttachSheet,
                    modifier = Modifier.testTag("attach_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.action_attach),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }

                TextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = {
                        Text(
                            text = if (chatMode == ChatMode.TASK) {
                                "Describe a task for an actionable plan…"
                            } else {
                                stringResource(R.string.input_placeholder)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("message_input"),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )

                // Dedicated 3D Liquid Glass Mic button (48.dp touch target)
                LiquidGlassIconButton(
                    onClick = onMicClick,
                    isHighlighted = isListening,
                    customBorderColor = if (isListening) {
                        glass.orbSecondary.copy(alpha = 0.85f)
                    } else {
                        glass.glassBorder
                    },
                    modifier = Modifier.testTag("mic_button"),
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isListening) {
                            stringResource(R.string.action_stop_voice)
                        } else {
                            stringResource(R.string.action_start_voice)
                        },
                        tint = if (isListening) {
                            glass.orbSecondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(21.dp),
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                // Glowing multi-color gradient Voice-Wave / Send button
                val glowScale by animateFloatAsState(
                    targetValue = if (isListening || isSpeaking) pulseScale else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
                    label = "voice_wave_glow_scale",
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .drawBehind {
                            val glowAlpha = if (isListening || isSpeaking) {
                                0.50f + audioEnergy * 0.35f
                            } else {
                                0.30f
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        actionPrimary.copy(alpha = glowAlpha),
                                        actionSecondary.copy(alpha = glowAlpha * 0.65f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.minDimension * 0.58f,
                                ),
                                radius = size.minDimension * 0.58f,
                            )
                        },
                ) {
                    LiquidGlassPressableSurface(
                        onClick = {
                            when {
                                hasSendableContent -> onSend()
                                isSpeaking -> onStopSpeaking()
                                else -> onMicClick()
                            }
                        },
                        shape = CircleShape,
                        elevation = 10.dp,
                        vividSurface = true,
                        customFillBrush = Brush.linearGradient(
                            colors = listOf(
                                glass.orbPrimary,
                                glass.orbSecondary,
                                glass.orbTertiary,
                                glass.orbCoral,
                            ),
                        ),
                        customBorderColor = Color.White.copy(alpha = 0.65f),
                        customShadowColor = actionPrimary,
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = glowScale
                                scaleY = glowScale
                            }
                            .testTag(if (hasSendableContent) "send_button" else "voice_wave_button"),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                hasSendableContent -> {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = stringResource(R.string.action_send_message),
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                isSpeaking -> {
                                    Icon(
                                        imageVector = Icons.Filled.Stop,
                                        contentDescription = stringResource(R.string.action_stop_speaking),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                else -> {
                                    VoiceWaveGlyph(
                                        phase = wavePhase,
                                        isActive = isListening,
                                        energy = audioEnergy,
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
private fun QuickSuggestionChipsRow(
    chips: List<QuickChipItem>,
    onChipClick: (String) -> Unit,
    onCustomizeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current

    LazyRow(
        modifier = modifier.testTag("quick_suggestions_row"),
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = chips,
            key = { it.id },
        ) { chip ->
            val tintIndex = chips.indexOf(chip) % 4
            val chipAccent = when (tintIndex) {
                0 -> glass.orbPrimary
                1 -> glass.orbSecondary
                2 -> glass.orbTertiary
                else -> glass.orbCoral
            }

            LiquidGlassPressableSurface(
                onClick = { onChipClick(chip.prompt) },
                shape = CircleShape,
                elevation = 8.dp,
                customShadowColor = chipAccent,
                customBorderColor = chipAccent.copy(
                    alpha = if (glass.isDark) 0.56f else 0.42f,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("quick_chip_${chip.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = 10.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                color = chipAccent.copy(alpha = if (glass.isDark) 0.24f else 0.16f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = iconForQuickChipKey(chip.iconKey),
                            contentDescription = null,
                            tint = chipAccent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = chip.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        item(key = "customize_quick_chips") {
            LiquidGlassPressableSurface(
                onClick = onCustomizeClick,
                shape = CircleShape,
                elevation = 6.dp,
                customBorderColor = glass.orbSecondary.copy(alpha = 0.55f),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("quick_chips_customize_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = stringResource(R.string.customize_chips_title),
                        tint = glass.orbSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.customize_chips_action),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatTaskPillSwitcher(
    selectedMode: ChatMode,
    onSelectMode: (ChatMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val options = remember {
        listOf(
            LiquidGlassSegmentOption(
                value = ChatMode.CHAT,
                label = "Chat",
                icon = Icons.Filled.AutoAwesome,
                testTag = "mode_pill_chat",
            ),
            LiquidGlassSegmentOption(
                value = ChatMode.TASK,
                label = "Task",
                icon = Icons.Filled.Bolt,
                testTag = "mode_pill_task",
            ),
        )
    }

    LiquidGlassSegmentedCapsule(
        options = options,
        selectedValue = selectedMode,
        onSelect = onSelectMode,
        capsuleHeight = 48.dp,
        cornerRadius = 26.dp,
        lensColors = listOf(glass.capsuleLensStart, glass.capsuleLensMid),
        modifier = modifier.width(204.dp),
    )
}

@Composable
private fun QuickVoiceLanguageChip(
    selectedLanguage: VoiceLanguage,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val label = when (selectedLanguage) {
        VoiceLanguage.HINDI -> stringResource(R.string.lang_short_hindi)
        VoiceLanguage.HINGLISH -> stringResource(R.string.lang_short_hinglish)
        VoiceLanguage.ENGLISH -> stringResource(R.string.lang_short_english)
    }

    LiquidGlassPressableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        elevation = 10.dp,
        isHighlighted = expanded,
        customBorderColor = if (expanded) {
            glass.orbSecondary.copy(alpha = 0.85f)
        } else {
            glass.specularHighlight.copy(alpha = if (glass.isDark) 0.45f else 0.85f)
        },
        modifier = modifier
            .height(48.dp)
            .testTag("dock_language_chip"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Translate,
                contentDescription = stringResource(R.string.action_switch_voice_language),
                tint = if (expanded) glass.orbSecondary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun VoiceWaveGlyph(
    phase: Float,
    isActive: Boolean,
    energy: Float,
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val barCount = 4
        val barWidth = size.width * 0.14f
        val gap = (size.width - barCount * barWidth) / (barCount - 1)
        val baseHeights = floatArrayOf(0.42f, 0.80f, 0.58f, 0.36f)
        val boost = if (isActive) 0.25f + energy * 0.45f else 0.10f

        for (i in 0 until barCount) {
            val animFactor = 0.5f + 0.5f * sin(phase + i * 1.15f)
            val fraction = (baseHeights[i] + animFactor * boost).coerceIn(0.24f, 0.96f)
            val barHeight = size.height * fraction
            val left = i * (barWidth + gap)
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private sealed interface PickedFileResult {
    data class Image(val bitmap: Bitmap) : PickedFileResult
    data class Document(val document: AttachedDocument) : PickedFileResult
    data class Unsupported(val reason: String) : PickedFileResult
}

private suspend fun loadPickedFile(context: Context, uri: Uri): PickedFileResult = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri).orEmpty().lowercase()
    val displayName = queryDisplayName(context, uri) ?: "document"

    if (mimeType.startsWith("image/")) {
        val bitmap = loadScaledBitmap(context, uri)
        return@withContext if (bitmap != null) {
            PickedFileResult.Image(bitmap)
        } else {
            PickedFileResult.Unsupported("Unable to open the selected image file.")
        }
    }

    val isTextLike = mimeType.startsWith("text/") ||
        mimeType == "application/json" ||
        displayName.endsWith(".txt", ignoreCase = true) ||
        displayName.endsWith(".md", ignoreCase = true) ||
        displayName.endsWith(".csv", ignoreCase = true) ||
        displayName.endsWith(".json", ignoreCase = true) ||
        displayName.endsWith(".kt", ignoreCase = true) ||
        displayName.endsWith(".java", ignoreCase = true) ||
        displayName.endsWith(".py", ignoreCase = true) ||
        displayName.endsWith(".js", ignoreCase = true) ||
        displayName.endsWith(".xml", ignoreCase = true)

    val maxBytes = if (isTextLike) 64 * 1024 else 8 * 1024 * 1024
    val bytes = runCatching {
        resolver.openInputStream(uri)?.use { input ->
            val raw = input.readBytes()
            if (raw.size > maxBytes) {
                if (isTextLike) raw.copyOf(maxBytes) else null
            } else {
                raw
            }
        }
    }.getOrNull()
        ?: return@withContext PickedFileResult.Unsupported("Selected file is too large (max 8 MB) or unreadable.")

    return@withContext if (isTextLike) {
        PickedFileResult.Document(
            AttachedDocument(
                name = displayName,
                mimeType = mimeType.ifBlank { "text/plain" },
                textContent = bytes.decodeToString(),
            ),
        )
    } else if (mimeType == "application/pdf" || displayName.endsWith(".pdf", ignoreCase = true)) {
        PickedFileResult.Document(
            AttachedDocument(
                name = displayName,
                mimeType = "application/pdf",
                bytes = bytes,
            ),
        )
    } else {
        PickedFileResult.Unsupported("Unsupported file format. Please choose an image, PDF, or text/code file.")
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull() ?: uri.lastPathSegment
}

private suspend fun loadScaledBitmap(
    context: Context,
    uri: Uri,
    maxDim: Int = 1280,
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val rawBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > maxDim) {
                    val scale = maxDim.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val orientation = context.contentResolver.openInputStream(uri)?.use { exifStream ->
                ExifInterface(exifStream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            applyExifRotation(decoded, orientation)
        }

        val currentMax = maxOf(rawBitmap.width, rawBitmap.height)
        if (currentMax <= maxDim) {
            rawBitmap
        } else {
            val scale = maxDim.toFloat() / currentMax.toFloat()
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }
    }.getOrNull()
}

private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) return bitmap
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
