package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.tasks.TaskReminderScheduler
import com.example.ui.AssistantStatus
import com.example.ui.MonoViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.ui.components.LiquidGlassNavigationDrawer
import com.example.ui.components.ProvideGlassLightVector
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DeveloperProfileScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ScheduledTasksScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageSettingsScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.VideoTemplatesScreen
import com.example.ui.theme.MonoAiTheme

const val ROUTE_CHAT = "chat"
const val ROUTE_PROFILE = "developer_profile"
const val ROUTE_CAMERA = "camera"
const val ROUTE_LIBRARY = "library"
const val ROUTE_TASKS = "scheduled_tasks"
const val ROUTE_TOOLS = "tools_hub"
const val ROUTE_VIDEOS = "video_templates"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_STORAGE = "settings_storage"
const val ROUTE_ABOUT = "settings_about"

class MainActivity : ComponentActivity() {
    private val pendingIncomingPrompt = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            configureAppCheck(applicationContext, intent)
        } catch (t: Throwable) {
            android.util.Log.e("MainActivity", "AppCheck init skipped safely", t)
        }

        extractPromptFromIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            val incomingPrompt by pendingIncomingPrompt.collectAsStateWithLifecycle()
            MonoAiApp(
                incomingPrompt = incomingPrompt,
                onConsumeIncomingPrompt = { pendingIncomingPrompt.value = null },
                onThemeChanged = { isDark ->
                    val style = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = style,
                        navigationBarStyle = style,
                    )
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractPromptFromIntent(intent)
    }

    private fun extractPromptFromIntent(intent: Intent?) {
        if (intent == null) return
        val prompt = intent.getStringExtra(AssistantOverlayActivity.EXTRA_ASSISTANT_TRANSCRIPT)
            ?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra(TaskReminderScheduler.EXTRA_TASK_PROMPT)
                ?.takeIf { it.isNotBlank() }
        if (prompt != null) {
            pendingIncomingPrompt.value = prompt
            intent.removeExtra(AssistantOverlayActivity.EXTRA_ASSISTANT_TRANSCRIPT)
            intent.removeExtra(TaskReminderScheduler.EXTRA_TASK_PROMPT)
        }
    }
}

@Composable
fun MonoAiApp(
    onThemeChanged: (Boolean) -> Unit,
    incomingPrompt: String? = null,
    onConsumeIncomingPrompt: () -> Unit = {},
    monoViewModel: MonoViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_CHAT
    val uiState by monoViewModel.uiState.collectAsStateWithLifecycle()
    val isDarkTheme = uiState.settings.isDarkTheme
    var drawerVisible by rememberSaveable { mutableStateOf(false) }
    val drawerProgress = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isDarkTheme) {
        onThemeChanged(isDarkTheme)
    }

    LaunchedEffect(incomingPrompt) {
        val clean = incomingPrompt?.trim().orEmpty()
        if (clean.isNotEmpty()) {
            onConsumeIncomingPrompt()
            navController.popBackStack(ROUTE_CHAT, inclusive = false)
            monoViewModel.sendMessage(clean)
        }
    }

    val navigateBackToChat: () -> Unit = {
        navController.popBackStack(ROUTE_CHAT, inclusive = false)
    }

    val navigateToTopScreen: (String) -> Unit = { route ->
        if (route == ROUTE_CHAT) {
            navigateBackToChat()
        } else {
            navController.navigate(route) {
                launchSingleTop = true
                popUpTo(ROUTE_CHAT) { inclusive = false }
            }
        }
    }

    MonoAiTheme(darkTheme = isDarkTheme) {
        ProvideGlassLightVector(
            glowOnTouchEnabled = uiState.settings.glowOnTouchEnabled,
            glowIntensityMode = uiState.settings.glowIntensityMode,
        ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val contentLayerModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = drawerProgress.floatValue.coerceIn(0f, 1f)
                    val s = 1f - p * 0.085f
                    scaleX = s
                    scaleY = s
                    translationX = p * 26.dp.toPx()
                    rotationY = p * 2.4f
                    cameraDistance = 14f * density
                    shape = RoundedCornerShape((p * 28f).dp)
                    clip = p > 0.002f
                }

            Box(modifier = contentLayerModifier) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_CHAT,
                    enterTransition = {
                        fadeIn(animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)) +
                            scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)) +
                            scaleOut(
                                targetScale = 0.96f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                            )
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)) +
                            scaleIn(
                                initialScale = 0.95f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                            )
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f)) +
                            scaleOut(
                                targetScale = 0.94f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                            )
                    },
                ) {
                composable(ROUTE_CHAT) {
                    ChatScreen(
                        uiState = uiState,
                        onSendMessage = monoViewModel::sendMessage,
                        onRegenerateMessage = monoViewModel::regenerateAssistantMessage,
                        onEditUserMessage = monoViewModel::editAndResendUserMessage,
                        onSaveCustomQuickChips = monoViewModel::updateCustomQuickChips,
                        onResetCustomQuickChips = monoViewModel::resetQuickChipsToDefault,
                        onSetPendingPhoto = monoViewModel::setPendingPhoto,
                        onOpenCamera = {
                            navController.navigate(ROUTE_CAMERA) {
                                launchSingleTop = true
                            }
                        },
                        onOpenProfile = {
                            navController.navigate(ROUTE_PROFILE) {
                                launchSingleTop = true
                            }
                        },
                        onStartVoiceInput = monoViewModel::startVoiceInput,
                        onEnableHandsFreeVoice = monoViewModel::enableHandsFreeVoiceMode,
                        onStopVoiceInput = monoViewModel::stopVoiceInput,
                        onStopSpeaking = monoViewModel::stopSpeaking,
                        onToggleMute = monoViewModel::toggleMute,
                        onSpeakMessage = monoViewModel::speakMessage,
                        onClearChat = monoViewModel::clearChat,
                        onSetChatMode = monoViewModel::setChatMode,
                        onSelectVoiceLanguage = monoViewModel::updateVoiceLanguage,
                        onSaveReplyToLibrary = monoViewModel::saveReplyToLibrary,
                        onOpenMenu = { drawerVisible = true },
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                        onDismissBanner = monoViewModel::dismissBanner,
                        onPermissionDenied = monoViewModel::showBanner,
                    )
                }

                composable(
                    route = ROUTE_PROFILE,
                    enterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 360f),
                        ) + fadeIn(animationSpec = tween(220))
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = spring<IntOffset>(dampingRatio = 0.90f, stiffness = 380f),
                        ) + fadeOut(animationSpec = tween(180))
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = spring<IntOffset>(dampingRatio = 0.86f, stiffness = 360f),
                        ) + fadeIn(animationSpec = tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = spring<IntOffset>(dampingRatio = 0.90f, stiffness = 380f),
                        ) + fadeOut(animationSpec = tween(180))
                    },
                ) {
                    DeveloperProfileScreen(
                        settings = uiState.settings,
                        onBack = { navController.popBackStack() },
                        onToggleChatLock = monoViewModel::updateChatLock,
                        onToggleRestrictedChat = monoViewModel::updateRestrictedChat,
                        onToggleTranslateMessages = monoViewModel::updateTranslateMessages,
                        onToggleFavoriteChat = monoViewModel::updateFavoriteChat,
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                        onClearChat = monoViewModel::clearChat,
                    )
                }

                composable(ROUTE_CAMERA) {
                    CameraScreen(
                        latestLibraryThumbnail = uiState.workspace.libraryMedia.firstOrNull()?.bitmap,
                        onClose = { navController.popBackStack() },
                        onUsePhoto = { bitmap ->
                            monoViewModel.setPendingPhoto(bitmap)
                            navController.popBackStack()
                        },
                        onCameraError = { message ->
                            monoViewModel.showBanner(message)
                            navController.popBackStack()
                        },
                    )
                }

                composable(ROUTE_LIBRARY) {
                    LibraryScreen(
                        documents = uiState.workspace.libraryDocuments,
                        brandStyles = uiState.workspace.brandStyles,
                        mediaItems = uiState.workspace.libraryMedia,
                        isLoading = uiState.workspace.isLibraryLoading,
                        onRefreshShimmer = monoViewModel::triggerLibraryShimmer,
                        onOpenMenu = { drawerVisible = true },
                        onBack = navigateBackToChat,
                        onNavigateRoute = navigateToTopScreen,
                        onAddDocument = monoViewModel::addLibraryDocument,
                        onOpenDocumentInChat = { doc ->
                            navigateBackToChat()
                            monoViewModel.sendMessage(doc.fullPromptText)
                        },
                        onAddBrandStyle = monoViewModel::addBrandStyle,
                        onToggleBrandStyle = monoViewModel::toggleBrandStyleActive,
                        onAddMediaBitmap = { bmp -> monoViewModel.addMediaToLibrary(bmp) },
                        onOpenMediaInChat = { media ->
                            navigateBackToChat()
                            monoViewModel.sendMessage(
                                rawText = "Tell me about this saved photo (${media.label}).",
                                attachedImage = media.bitmap,
                            )
                        },
                    )
                }

                composable(ROUTE_TASKS) {
                    ScheduledTasksScreen(
                        tasks = uiState.workspace.scheduledTasks,
                        isListening = uiState.assistantStatus == AssistantStatus.LISTENING,
                        onOpenMenu = { drawerVisible = true },
                        onBack = navigateBackToChat,
                        onToggleTask = monoViewModel::toggleScheduledTask,
                        onCreateTask = { prompt, hour, minute ->
                            monoViewModel.createScheduledTask(prompt, hour, minute)
                        },
                        onUpdateTaskTime = monoViewModel::updateScheduledTaskTime,
                        onDeleteTask = monoViewModel::deleteScheduledTask,
                        onTestTaskNotification = monoViewModel::sendTestTaskNotification,
                        onRunTaskInChat = { task ->
                            navigateBackToChat()
                            monoViewModel.sendMessage(task.promptTemplate)
                        },
                        onStartVoiceDictation = monoViewModel::startVoiceDictation,
                        onStopVoiceInput = monoViewModel::stopVoiceInput,
                        onPermissionDenied = monoViewModel::showBanner,
                    )
                }

                composable(ROUTE_TOOLS) {
                    ToolsHubScreen(
                        tools = uiState.workspace.hubTools,
                        onOpenMenu = { drawerVisible = true },
                        onBack = navigateBackToChat,
                        onNavigateRoute = navigateToTopScreen,
                        onToggleTool = monoViewModel::toggleHubTool,
                    )
                }

                composable(ROUTE_VIDEOS) {
                    VideoTemplatesScreen(
                        templates = uiState.workspace.videoTemplates,
                        selectedTemplate = uiState.workspace.selectedVideoTemplate,
                        isListening = uiState.assistantStatus == AssistantStatus.LISTENING,
                        onOpenMenu = { drawerVisible = true },
                        onBack = navigateBackToChat,
                        onSelectTemplate = monoViewModel::selectVideoTemplate,
                        onSendVideoPrompt = { idea, template, refPhoto ->
                            val fullPrompt = if (template != null) {
                                "${template.promptPrefix}$idea"
                            } else {
                                idea
                            }
                            navigateBackToChat()
                            monoViewModel.sendMessage(
                                rawText = fullPrompt,
                                attachedImage = refPhoto,
                            )
                        },
                        onStartVoiceDictation = monoViewModel::startVoiceDictation,
                        onStopVoiceInput = monoViewModel::stopVoiceInput,
                        onPermissionDenied = monoViewModel::showBanner,
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        settings = uiState.settings,
                        googleUser = uiState.googleUser,
                        isAuthLoading = uiState.isAuthLoading,
                        onBack = { navController.popBackStack() },
                        onToggleDarkTheme = monoViewModel::updateDarkTheme,
                        onSelectLanguage = monoViewModel::updateVoiceLanguage,
                        onToggleAutoSpeak = monoViewModel::updateAutoSpeak,
                        onToggleMute = monoViewModel::toggleMute,
                        onSignInWithGoogle = monoViewModel::signInWithGoogle,
                        onSignOutGoogle = monoViewModel::signOutGoogle,
                        onOpenStorage = {
                            navController.navigate(ROUTE_STORAGE) {
                                launchSingleTop = true
                            }
                        },
                        onOpenAbout = {
                            navController.navigate(ROUTE_ABOUT) {
                                launchSingleTop = true
                            }
                        },
                        onToggleGlowOnTouch = monoViewModel::updateGlowOnTouch,
                        onSelectGlowIntensityMode = monoViewModel::updateGlowIntensityMode,
                        onSaveCustomQuickChips = monoViewModel::updateCustomQuickChips,
                        onResetCustomQuickChips = monoViewModel::resetQuickChipsToDefault,
                    )
                }

                composable(ROUTE_STORAGE) {
                    StorageSettingsScreen(
                        onBack = { navController.popBackStack() },
                        onClearAllAppData = monoViewModel::clearAllAppData,
                    )
                }

                composable(ROUTE_ABOUT) {
                    AboutAppScreen(
                        onBack = { navController.popBackStack() },
                    )
                }
                }
            }

            // Subtle depth scrim synced strictly with live drawer open/drag progress
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = drawerProgress.floatValue.coerceIn(0f, 1f) * 0.30f
                    }
                    .background(androidx.compose.ui.graphics.Color.Black),
            )

            // Full-Screen 3D Liquid Glass Navigation Drawer overlay
            LiquidGlassNavigationDrawer(
                visible = drawerVisible,
                currentRoute = currentRoute,
                messages = uiState.messages,
                sessions = uiState.workspace.sessions,
                activeSessionId = uiState.workspace.activeSessionId,
                onDismiss = { drawerVisible = false },
                onOpenLibrary = { navigateToTopScreen(ROUTE_LIBRARY) },
                onOpenScheduledTasks = { navigateToTopScreen(ROUTE_TASKS) },
                onOpenToolsHub = { navigateToTopScreen(ROUTE_TOOLS) },
                onOpenVideoGallery = { navigateToTopScreen(ROUTE_VIDEOS) },
                onSelectSession = { sessionId ->
                    monoViewModel.selectSession(sessionId)
                    navigateBackToChat()
                },
                onTogglePinSession = monoViewModel::togglePinSession,
                onRenameSession = monoViewModel::renameSession,
                onDeleteSession = monoViewModel::deleteSession,
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                onNewChat = {
                    monoViewModel.clearChat()
                    navigateBackToChat()
                },
                onProgressChanged = { p -> drawerProgress.floatValue = p },
            )
        }
        }
    }
}
