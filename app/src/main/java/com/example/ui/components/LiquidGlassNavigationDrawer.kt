package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ROUTE_LIBRARY
import com.example.ROUTE_TASKS
import com.example.ROUTE_TOOLS
import com.example.ROUTE_VIDEOS
import com.example.data.ChatSession
import com.example.data.ConversationExportFormat
import com.example.data.ConversationExporter
import com.example.ui.ChatMessage
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LiquidGlassNavigationDrawer(
    visible: Boolean,
    currentRoute: String,
    messages: List<ChatMessage>,
    sessions: List<ChatSession>,
    activeSessionId: String?,
    onDismiss: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenScheduledTasks: () -> Unit,
    onOpenToolsHub: () -> Unit,
    onOpenVideoGallery: () -> Unit,
    onSelectSession: (String) -> Unit,
    onTogglePinSession: (String) -> Unit,
    onRenameSession: (String, String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onNewChat: () -> Unit,
    onProgressChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val glass = LocalMonoGlassTokens.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var isMounted by remember { mutableStateOf(visible) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var drawerWidthPx by remember { mutableFloatStateOf(1080f) }

    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var exportFeedback by remember { mutableStateOf<String?>(null) }

    var actionSheetSession by remember { mutableStateOf<ChatSession?>(null) }
    var renameDialogSession by remember { mutableStateOf<ChatSession?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteConfirmSession by remember { mutableStateOf<ChatSession?>(null) }
    val drawerListState = rememberLazyListState()
    val drawerScrollTilt = rememberScrollTiltVelocity(drawerListState)

    // Publish live 120Hz open/drag progress to MainActivity without recomposing drawer content
    LaunchedEffect(Unit) {
        snapshotFlow {
            val p = progress.value.coerceIn(0f, 1f)
            val dragFrac = ((-dragOffsetX).coerceAtLeast(0f) / drawerWidthPx.coerceAtLeast(1f))
                .coerceIn(0f, 1f)
            (p * (1f - dragFrac * 0.90f)).coerceIn(0f, 1f)
        }.collect { liveP ->
            onProgressChanged(liveP)
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            isMounted = true
            dragOffsetX = 0f
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f),
            )
        } else if (isMounted) {
            actionSheetSession = null
            renameDialogSession = null
            deleteConfirmSession = null
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
            )
            dragOffsetX = 0f
            searchExpanded = false
            searchQuery = ""
            onProgressChanged(0f)
            isMounted = false
        }
    }

    if (!isMounted) return

    BackHandler(enabled = visible) {
        when {
            deleteConfirmSession != null -> deleteConfirmSession = null
            renameDialogSession != null -> renameDialogSession = null
            actionSheetSession != null -> actionSheetSession = null
            else -> onDismiss()
        }
    }

    val swipeCloseThreshold = with(density) { 96.dp.toPx() }
    val dragState = rememberDraggableState { delta ->
        val next = dragOffsetX + delta
        dragOffsetX = if (next <= 0f) next else next * 0.12f
    }

    val matchedSessionSnippets = remember(sessions, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            sessions.map { it to null }
        } else {
            sessions.mapNotNull { session ->
                val titleMatches = session.title.contains(q, ignoreCase = true)
                val previewMatches = session.preview.contains(q, ignoreCase = true)
                val matchingMessages = session.messages.filter {
                    it.text.contains(q, ignoreCase = true)
                }
                if (!titleMatches && !previewMatches && matchingMessages.isEmpty()) {
                    null
                } else {
                    val snippet = if (matchingMessages.isNotEmpty()) {
                        val firstHit = matchingMessages.first()
                        val idx = firstHit.text.indexOf(q, ignoreCase = true).coerceAtLeast(0)
                        val start = (idx - 22).coerceAtLeast(0)
                        val end = (idx + q.length + 42).coerceAtMost(firstHit.text.length)
                        val prefix = if (start > 0) "…" else ""
                        val suffix = if (end < firstHit.text.length) "…" else ""
                        val speaker = if (firstHit.isUser) "You" else "AI"
                        val body = firstHit.text.substring(start, end).replace('\n', ' ').trim()
                        val countTag = if (matchingMessages.size > 1) " (${matchingMessages.size} matches)" else ""
                        "$speaker: $prefix$body$suffix$countTag"
                    } else {
                        null
                    }
                    session to snippet
                }
            }
        }
    }
    val pinnedSessions = remember(matchedSessionSnippets) {
        matchedSessionSnippets.filter { it.first.isPinned }
    }
    val recentSessions = remember(matchedSessionSnippets) {
        matchedSessionSnippets.filterNot { it.first.isPinned }
    }
    val hasExportableMessages = remember(messages) {
        messages.any { it.text.isNotBlank() && !it.isStreaming }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged {
                if (it.width > 0) drawerWidthPx = it.width.toFloat()
            }
            .graphicsLayer {
                val p = progress.value.coerceIn(0f, 1f)
                val baseX = dragOffsetX.coerceAtMost(0f)
                val dragFrac = ((-baseX) / drawerWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                val travel = (drawerWidthPx + baseX).coerceAtLeast(180f)
                translationX = baseX - (1f - p) * travel
                val liftProgress = (p * (1f - dragFrac * 0.65f)).coerceIn(0f, 1f)
                val s = 0.94f + liftProgress * 0.06f
                scaleX = s
                scaleY = s
                rotationY = (1f - liftProgress) * -7f
                cameraDistance = 14f * this.density
                alpha = p
            }
            .draggable(
                state = dragState,
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity ->
                    if (-dragOffsetX > swipeCloseThreshold || velocity < -900f) {
                        onDismiss()
                    } else {
                        scope.launch {
                            val anim = Animatable(dragOffsetX)
                            anim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                            ) {
                                dragOffsetX = value
                            }
                        }
                    }
                },
            )
            .testTag("full_screen_drawer"),
    ) {
        // Full-screen frosted translucent Liquid Glass backdrop with scroll parallax
        AuroraLiquidBackdrop(
            scrollOffsetPx = { drawerListState.estimatedScrollOffsetPx() },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            glass.glassFillStart.copy(alpha = if (glass.isDark) 0.26f else 0.12f),
                            glass.glassFillEnd.copy(alpha = if (glass.isDark) 0.36f else 0.18f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
            ) {
                // Top Header: Thick 3D Glass Mono AI Capsule + Search + Close ("X")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        elevation = 10.dp,
                        isDock = true,
                        customShadowColor = glass.orbPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MonoLiquidLogo(
                                size = 36.dp,
                                cornerRadius = 11.dp,
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mono AI",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    LiquidGlassIconButton(
                        onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) searchQuery = ""
                        },
                        isHighlighted = searchExpanded,
                        modifier = Modifier.testTag("drawer_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search chats",
                            tint = if (searchExpanded) glass.orbPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }

                    LiquidGlassIconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("drawer_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close navigation menu",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }

                // Expandable Glass Search Input
                AnimatedVisibility(
                    visible = searchExpanded,
                    enter = fadeIn() + expandVertically(spring(dampingRatio = 0.82f, stiffness = 400f)),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        elevation = 8.dp,
                        isDock = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = "Search titles & message history…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = glass.orbPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear search",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_search_input"),
                        )
                    }
                }

                // Scrollable Navigation Rows + Export Card + Pinned/Recent Chat History
                val activePrimaryIndex = when (currentRoute) {
                    ROUTE_LIBRARY -> 0
                    ROUTE_TASKS -> 1
                    ROUTE_TOOLS -> 2
                    ROUTE_VIDEOS -> 3
                    else -> -1
                }

                LazyColumn(
                    state = drawerListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .liquidOverscrollBounce(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 4 Primary Navigation Rows inside a morphing sliding active indicator group
                    item(key = "primary_nav_group") {
                        val rowHeight = 68.dp
                        val rowSpacing = 10.dp
                        val rowStep = rowHeight + rowSpacing
                        val indicatorOffsetY by animateDpAsState(
                            targetValue = if (activePrimaryIndex >= 0) rowStep * activePrimaryIndex else 0.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "drawer_active_indicator_y",
                        )
                        val indicatorAlpha by animateFloatAsState(
                            targetValue = if (activePrimaryIndex >= 0) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                            label = "drawer_active_indicator_alpha",
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredGlassReveal(index = 0, revealKey = "primary_nav_group")
                                .scrollDepthEffect(drawerListState, "primary_nav_group", drawerScrollTilt),
                        ) {
                            if (indicatorAlpha > 0.02f) {
                                Box(
                                    modifier = Modifier
                                        .offset(y = indicatorOffsetY)
                                        .fillMaxWidth()
                                        .height(rowHeight)
                                        .graphicsLayer { alpha = indicatorAlpha }
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    glass.capsuleLensStart.copy(alpha = if (glass.isDark) 0.28f else 0.22f),
                                                    glass.capsuleLensMid.copy(alpha = if (glass.isDark) 0.26f else 0.18f),
                                                    glass.capsuleLensEnd.copy(alpha = if (glass.isDark) 0.24f else 0.16f),
                                                ),
                                            ),
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    glass.capsuleLensRim,
                                                    glass.glassBorderActive,
                                                ),
                                            ),
                                            shape = RoundedCornerShape(24.dp),
                                        ),
                                )
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(rowSpacing),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                DrawerNavRow(
                                    title = "Library",
                                    subtitle = "Documents, brand styles & media",
                                    icon = Icons.Filled.CollectionsBookmark,
                                    accent = glass.orbPrimary,
                                    isActive = currentRoute == ROUTE_LIBRARY,
                                    onClick = {
                                        onDismiss()
                                        onOpenLibrary()
                                    },
                                    modifier = Modifier
                                        .height(rowHeight)
                                        .testTag("drawer_nav_library"),
                                )
                                DrawerNavRow(
                                    title = "Scheduled Tasks",
                                    subtitle = "Daily briefings, reminders & routines",
                                    icon = Icons.Filled.Schedule,
                                    accent = glass.orbSecondary,
                                    isActive = currentRoute == ROUTE_TASKS,
                                    onClick = {
                                        onDismiss()
                                        onOpenScheduledTasks()
                                    },
                                    modifier = Modifier
                                        .height(rowHeight)
                                        .testTag("drawer_nav_tasks"),
                                )
                                DrawerNavRow(
                                    title = "Customize / Tools",
                                    subtitle = "Discover connectors & custom AI skills",
                                    icon = Icons.Filled.Extension,
                                    accent = glass.orbTertiary,
                                    isActive = currentRoute == ROUTE_TOOLS,
                                    onClick = {
                                        onDismiss()
                                        onOpenToolsHub()
                                    },
                                    modifier = Modifier
                                        .height(rowHeight)
                                        .testTag("drawer_nav_tools"),
                                )
                                DrawerNavRow(
                                    title = "Videos",
                                    subtitle = "Creative video & storyboard templates",
                                    icon = Icons.Filled.MovieCreation,
                                    accent = glass.orbCoral,
                                    isActive = currentRoute == ROUTE_VIDEOS,
                                    onClick = {
                                        onDismiss()
                                        onOpenVideoGallery()
                                    },
                                    modifier = Modifier
                                        .height(rowHeight)
                                        .testTag("drawer_nav_videos"),
                                )
                            }
                        }
                    }

                    // Export Conversation Card (Copy Markdown / Copy Text / Share)
                    item(key = "export_card") {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(MonoGlassRadii.CompactCard),
                            elevation = 8.dp,
                            customShadowColor = glass.orbSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .staggeredGlassReveal(index = 1, revealKey = "export_card")
                                .scrollDepthEffect(drawerListState, "export_card", drawerScrollTilt),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Export Conversation",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (exportFeedback != null) {
                                        Text(
                                            text = exportFeedback.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = glass.orbPrimary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (hasExportableMessages) {
                                        "Copy or share your current chat as Markdown or plain text."
                                    } else {
                                        "Start a conversation to copy or share it."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ExportPillButton(
                                        label = "Markdown",
                                        icon = if (exportFeedback == "Markdown copied") {
                                            Icons.Filled.Check
                                        } else {
                                            Icons.Filled.ContentCopy
                                        },
                                        enabled = hasExportableMessages,
                                        accent = glass.orbPrimary,
                                        onClick = {
                                            val md = ConversationExporter.formatConversation(
                                                messages,
                                                ConversationExportFormat.MARKDOWN,
                                            )
                                            if (md.isNotEmpty()) {
                                                copyToClipboard(context, "Mono AI Markdown", md)
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                exportFeedback = "Markdown copied"
                                                scope.launch {
                                                    delay(2000)
                                                    exportFeedback = null
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_markdown_button"),
                                    )
                                    ExportPillButton(
                                        label = "Plain Text",
                                        icon = if (exportFeedback == "Text copied") {
                                            Icons.Filled.Check
                                        } else {
                                            Icons.Filled.ContentCopy
                                        },
                                        enabled = hasExportableMessages,
                                        accent = glass.orbSecondary,
                                        onClick = {
                                            val txt = ConversationExporter.formatConversation(
                                                messages,
                                                ConversationExportFormat.PLAIN_TEXT,
                                            )
                                            if (txt.isNotEmpty()) {
                                                copyToClipboard(context, "Mono AI Chat", txt)
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                exportFeedback = "Text copied"
                                                scope.launch {
                                                    delay(2000)
                                                    exportFeedback = null
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_text_button"),
                                    )
                                    ExportPillButton(
                                        label = "Share",
                                        icon = Icons.Filled.IosShare,
                                        enabled = hasExportableMessages,
                                        accent = glass.orbTertiary,
                                        onClick = {
                                            val md = ConversationExporter.formatConversation(
                                                messages,
                                                ConversationExportFormat.MARKDOWN,
                                            )
                                            if (md.isNotEmpty()) {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "Mono AI Conversation")
                                                    putExtra(Intent.EXTRA_TEXT, md)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(sendIntent, "Share Mono AI Conversation"),
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_share_button"),
                                    )
                                }
                            }
                        }
                    }

                    // Quick Access Card: Mono Mobile Repair Official Release on APKPure
                    item(key = "drawer_repair_quick_access") {
                        MonoMobileRepairGlassCard(
                            compact = true,
                            testTagPrefix = "drawer_repair_card",
                            modifier = Modifier
                                .staggeredGlassReveal(index = 2, revealKey = "drawer_repair_quick_access")
                                .scrollDepthEffect(drawerListState, "drawer_repair_quick_access", drawerScrollTilt),
                        )
                    }

                    // Quick Access Card: Mono Launcher v1.0.0.1 GitHub Release
                    item(key = "drawer_launcher_quick_access") {
                        MonoLauncherGlassCard(
                            compact = true,
                            testTagPrefix = "drawer_launcher_card",
                            modifier = Modifier
                                .staggeredGlassReveal(index = 3, revealKey = "drawer_launcher_quick_access")
                                .scrollDepthEffect(drawerListState, "drawer_launcher_quick_access", drawerScrollTilt),
                        )
                    }

                    // Pinned Section
                    if (pinnedSessions.isNotEmpty()) {
                        item(key = "header_pinned") {
                            Text(
                                text = "Pinned",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = glass.orbPrimary,
                                modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                            )
                        }
                        items(
                            items = pinnedSessions,
                            key = { "pinned_${it.first.id}" },
                        ) { (session, matchSnippet) ->
                            val rowKey = "pinned_${session.id}"
                            DrawerChatHistoryRow(
                                session = session,
                                isActive = session.id == activeSessionId,
                                matchSnippet = matchSnippet,
                                onSelect = {
                                    onSelectSession(session.id)
                                    onDismiss()
                                },
                                onTogglePin = { onTogglePinSession(session.id) },
                                onOpenActions = { actionSheetSession = session },
                                modifier = Modifier
                                    .staggeredGlassReveal(index = 2, revealKey = rowKey)
                                    .scrollDepthEffect(drawerListState, rowKey, drawerScrollTilt),
                            )
                        }
                    }

                    // Recent Section
                    item(key = "header_recent") {
                        Text(
                            text = "Recent",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )
                    }

                    if (recentSessions.isEmpty()) {
                        item(key = "recent_empty") {
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                elevation = 4.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        "No chats match \"$searchQuery\"."
                                    } else {
                                        "Your recent conversations will appear here automatically."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    } else {
                        items(
                            items = recentSessions,
                            key = { "recent_${it.first.id}" },
                        ) { (session, matchSnippet) ->
                            val rowKey = "recent_${session.id}"
                            DrawerChatHistoryRow(
                                session = session,
                                isActive = session.id == activeSessionId,
                                matchSnippet = matchSnippet,
                                onSelect = {
                                    onSelectSession(session.id)
                                    onDismiss()
                                },
                                onTogglePin = { onTogglePinSession(session.id) },
                                onOpenActions = { actionSheetSession = session },
                                modifier = Modifier
                                    .staggeredGlassReveal(index = 3, revealKey = rowKey)
                                    .scrollDepthEffect(drawerListState, rowKey, drawerScrollTilt),
                            )
                        }
                    }
                }

                // Fixed Bottom Bar: Circular glass Settings button (left) + Glowing blue New Chat pill (right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LiquidGlassIconButton(
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        },
                        modifier = Modifier.testTag("drawer_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    LiquidGlassPressableSurface(
                        onClick = {
                            onNewChat()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(30.dp),
                        elevation = 14.dp,
                        vividSurface = true,
                        customFillBrush = Brush.linearGradient(
                            colors = listOf(
                                glass.capsuleLensStart,
                                glass.capsuleLensMid,
                                glass.capsuleLensEnd,
                            ),
                        ),
                        customBorderColor = glass.capsuleLensRim,
                        customShadowColor = glass.orbPrimary,
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("drawer_new_chat_pill"),
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 22.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddComment,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "New Chat",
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

        // 3D Liquid Glass Chat Action Bottom Sheet (Share, Pin/Unpin, Rename, Delete)
        DrawerChatActionSheet(
            session = actionSheetSession,
            onDismiss = { actionSheetSession = null },
            onShare = { target ->
                actionSheetSession = null
                val formatted = ConversationExporter.formatConversation(
                    target.messages,
                    ConversationExportFormat.MARKDOWN,
                ).ifBlank {
                    "${target.title}\n\n${target.preview}"
                }
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, target.title)
                    putExtra(Intent.EXTRA_TEXT, formatted)
                }
                context.startActivity(
                    Intent.createChooser(sendIntent, "Share Chat"),
                )
            },
            onTogglePin = { target ->
                actionSheetSession = null
                onTogglePinSession(target.id)
            },
            onRename = { target ->
                actionSheetSession = null
                renameInput = target.title
                renameDialogSession = target
            },
            onDelete = { target ->
                actionSheetSession = null
                deleteConfirmSession = target
            },
        )

        // 3D Liquid Glass Rename Chat Dialog
        renameDialogSession?.let { target ->
            DrawerRenameChatDialog(
                titleInput = renameInput,
                onTitleChange = { renameInput = it },
                onCancel = { renameDialogSession = null },
                onConfirm = {
                    val trimmed = renameInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onRenameSession(target.id, trimmed)
                    }
                    renameDialogSession = null
                },
            )
        }

        // 3D Liquid Glass Delete Confirmation Dialog
        deleteConfirmSession?.let { target ->
            DrawerDeleteConfirmDialog(
                sessionTitle = target.title,
                onCancel = { deleteConfirmSession = null },
                onConfirmDelete = {
                    onDeleteSession(target.id)
                    deleteConfirmSession = null
                },
            )
        }
    }
}

@Composable
private fun DrawerNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    LiquidGlassPressableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        elevation = if (isActive) 0.dp else 8.dp,
        isHighlighted = isActive,
        customFillBrush = if (isActive) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                ),
            )
        } else {
            null
        },
        customBorderColor = if (isActive) Color.Transparent else null,
        customShadowColor = accent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.52f), Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.minDimension * 0.78f,
                            ),
                            radius = size.minDimension * 0.78f,
                        )
                    }
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(accent, glass.orbSecondary),
                        ),
                        shape = CircleShape,
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isActive) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerChatHistoryRow(
    session: ChatSession,
    isActive: Boolean,
    matchSnippet: String? = null,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val glowConfig = LocalGlassGlowConfig.current
    val view = LocalView.current
    val rippleScope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var touchOffset by remember { mutableStateOf<Offset?>(null) }
    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }
    val rippleProgress = remember { Animatable(0f) }
    val holdBloom = remember { Animatable(0f) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
        label = "history_row_scale",
    )

    LiquidGlassSurface(
        shape = RoundedCornerShape(18.dp),
        elevation = if (isActive) 8.dp else 4.dp,
        isHighlighted = isActive,
        customShadowColor = if (isActive) glass.orbPrimary else glass.ambientShadow,
        touchLightOffset = { touchOffset },
        holdBloomProvider = { holdBloom.value },
        interactiveGlassSurface = false,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(session.id, glowConfig.enabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touchOffset = down.position
                    rippleOrigin = down.position
                    val holdJob = rippleScope.launch {
                        holdBloom.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                        )
                    }
                    if (glowConfig.enabled) {
                        rippleScope.launch {
                            rippleProgress.snapTo(0f)
                            rippleProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
                            )
                        }
                    }
                    while (true) {
                        val ev = awaitPointerEvent()
                        val pt = ev.changes.firstOrNull { it.id == down.id }
                        if (pt == null || !pt.pressed) break
                        touchOffset = pt.position
                    }
                    holdJob.cancel()
                    touchOffset = null
                    rippleScope.launch {
                        holdBloom.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                        )
                    }
                }
            }
            .drawWithContent {
                drawContent()
                val p = rippleProgress.value
                if (glowConfig.enabled && p > 0f && p < 1f) {
                    val alpha = ((1f - p) * 0.38f).coerceIn(0f, 1f)
                    val radius = (size.maxDimension * (0.14f + 0.86f * p)).coerceAtLeast(1f)
                    val center = if (rippleOrigin == Offset.Zero) {
                        Offset(size.width / 2f, size.height / 2f)
                    } else {
                        rippleOrigin
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to glass.specularHighlight.copy(alpha = alpha * 0.55f),
                                0.32f to glass.orbSecondary.copy(alpha = alpha * 0.80f),
                                0.65f to glass.orbPrimary.copy(alpha = alpha * 0.54f),
                                0.90f to glass.orbTertiary.copy(alpha = alpha * 0.32f),
                                1.0f to Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                glass.specularHighlight.copy(alpha = alpha * 0.86f),
                                glass.orbSecondary.copy(alpha = alpha * 0.72f),
                                glass.orbPrimary.copy(alpha = alpha * 0.62f),
                                glass.specularHighlight.copy(alpha = alpha * 0.86f),
                            ),
                            center = center,
                        ),
                        radius = radius * 0.90f,
                        center = center,
                        style = Stroke(width = (1.35f * (1f - p * 0.5f)).dp.toPx()),
                    )
                    drawRoundRect(
                        color = glass.specularHighlight.copy(alpha = alpha * 0.60f),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onSelect()
                },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onOpenActions()
                },
            )
            .testTag("history_session_${session.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = matchSnippet ?: session.preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (matchSnippet != null) glass.orbPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (matchSnippet != null) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("pin_session_${session.id}"),
            ) {
                Icon(
                    imageVector = if (session.isPinned) {
                        Icons.Filled.PushPin
                    } else {
                        Icons.Outlined.PushPin
                    },
                    contentDescription = if (session.isPinned) "Unpin chat" else "Pin chat",
                    tint = if (session.isPinned) glass.orbPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onOpenActions()
                },
                modifier = Modifier.testTag("more_session_${session.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Chat options for ${session.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun DrawerChatActionSheet(
    session: ChatSession?,
    onDismiss: () -> Unit,
    onShare: (ChatSession) -> Unit,
    onTogglePin: (ChatSession) -> Unit,
    onRename: (ChatSession) -> Unit,
    onDelete: (ChatSession) -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var mountedSession by remember { mutableStateOf(session) }
    val progress = remember { Animatable(0f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(720f) }

    LaunchedEffect(session) {
        if (session != null) {
            mountedSession = session
            dragOffsetPx = 0f
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 400f),
            )
        } else if (mountedSession != null) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.94f, stiffness = 480f),
            )
            dragOffsetPx = 0f
            mountedSession = null
        }
    }

    val activeSession = mountedSession ?: return
    val dismissThreshold = with(density) { 80.dp.toPx() }
    val dragState = rememberDraggableState { delta ->
        val next = dragOffsetPx + delta
        dragOffsetPx = if (next >= 0f) next else next * 0.14f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("chat_action_sheet"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = if (glass.isDark) 0.58f else 0.36f))
                .clickableNoRipple(onClick = onDismiss),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .onSizeChanged {
                    if (it.height > 0) sheetHeightPx = it.height.toFloat()
                }
                .graphicsLayer {
                    val p = progress.value.coerceIn(0f, 1f)
                    val travel = (sheetHeightPx + 100f)
                    translationY = (1f - p) * travel + dragOffsetPx.coerceAtLeast(0f)
                    val s = 0.95f + p * 0.05f
                    scaleX = s
                    scaleY = s
                    alpha = p.coerceIn(0f, 1f)
                }
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity ->
                        if (dragOffsetPx > dismissThreshold || velocity > 900f) {
                            onDismiss()
                        } else {
                            scope.launch {
                                val anim = Animatable(dragOffsetPx)
                                anim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                                ) {
                                    dragOffsetPx = value
                                }
                            }
                        }
                    },
                ),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(28.dp),
                elevation = 20.dp,
                isDock = true,
                customShadowColor = glass.orbPrimary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(5.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f),
                                shape = CircleShape,
                            ),
                    )
                    Text(
                        text = activeSession.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                    )

                    ActionSheetRow(
                        title = "Share Chat",
                        subtitle = "Send or export this conversation",
                        icon = Icons.Filled.IosShare,
                        accent = glass.orbSecondary,
                        isDestructive = false,
                        onClick = { onShare(activeSession) },
                        modifier = Modifier.testTag("action_sheet_share"),
                    )
                    ActionSheetRow(
                        title = if (activeSession.isPinned) "Unpin" else "Pin",
                        subtitle = if (activeSession.isPinned) "Remove from Pinned chats" else "Keep at top of Pinned chats",
                        icon = if (activeSession.isPinned) Icons.Outlined.PushPin else Icons.Filled.PushPin,
                        accent = glass.orbPrimary,
                        isDestructive = false,
                        onClick = { onTogglePin(activeSession) },
                        modifier = Modifier.testTag("action_sheet_pin"),
                    )
                    ActionSheetRow(
                        title = "Rename",
                        subtitle = "Give this chat a custom title",
                        icon = Icons.Filled.Edit,
                        accent = glass.orbTertiary,
                        isDestructive = false,
                        onClick = { onRename(activeSession) },
                        modifier = Modifier.testTag("action_sheet_rename"),
                    )
                    ActionSheetRow(
                        title = "Delete",
                        subtitle = "Remove permanently from local storage",
                        icon = Icons.Filled.Delete,
                        accent = MaterialTheme.colorScheme.error,
                        isDestructive = true,
                        onClick = { onDelete(activeSession) },
                        modifier = Modifier.testTag("action_sheet_delete"),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionSheetRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isDestructive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LiquidGlassPressableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        elevation = 4.dp,
        customShadowColor = accent,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(
                        color = accent.copy(alpha = if (isDestructive) 0.16f else 0.18f),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DrawerRenameChatDialog(
    titleInput: String,
    onTitleChange: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = if (glass.isDark) 0.58f else 0.36f))
            .clickableNoRipple(onClick = onCancel)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(28.dp),
            elevation = 20.dp,
            isDock = true,
            customShadowColor = glass.orbTertiary,
            modifier = Modifier
                .widthIn(max = 400.dp)
                .clickableNoRipple {}
                .testTag("rename_chat_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Rename Chat",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = onTitleChange,
                    singleLine = true,
                    label = { Text("Chat Title") },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = glass.orbPrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_chat_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassPressableSurface(
                        onClick = onCancel,
                        shape = RoundedCornerShape(18.dp),
                        elevation = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("rename_chat_cancel"),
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
                        onClick = onConfirm,
                        shape = RoundedCornerShape(18.dp),
                        elevation = 8.dp,
                        vividSurface = true,
                        customFillBrush = Brush.linearGradient(
                            colors = listOf(glass.orbPrimary, glass.orbTertiary),
                        ),
                        customBorderColor = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("rename_chat_save"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Save",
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

@Composable
private fun DrawerDeleteConfirmDialog(
    sessionTitle: String,
    onCancel: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    val errorColor = MaterialTheme.colorScheme.error
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = if (glass.isDark) 0.58f else 0.36f))
            .clickableNoRipple(onClick = onCancel)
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
                .clickableNoRipple {}
                .testTag("delete_chat_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Delete Chat?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = errorColor,
                )
                Text(
                    text = "“$sessionTitle” will be permanently deleted from local storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassPressableSurface(
                        onClick = onCancel,
                        shape = RoundedCornerShape(18.dp),
                        elevation = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("delete_chat_cancel"),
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
                        onClick = onConfirmDelete,
                        shape = RoundedCornerShape(18.dp),
                        elevation = 8.dp,
                        vividSurface = true,
                        customFillBrush = Brush.linearGradient(
                            colors = listOf(errorColor, errorColor.copy(alpha = 0.88f)),
                        ),
                        customBorderColor = Color.White.copy(alpha = 0.65f),
                        customShadowColor = errorColor,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("delete_chat_confirm"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Delete",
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

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.combinedClickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    )

@Composable
private fun ExportPillButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    LiquidGlassPressableSurface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = if (enabled) 6.dp else 1.dp,
        customBorderColor = if (enabled) {
            accent.copy(alpha = if (glass.isDark) 0.58f else 0.42f)
        } else {
            null
        },
        customShadowColor = accent,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, content: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, content))
}
