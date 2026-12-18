package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ROUTE_LIBRARY
import com.example.data.BrandStyle
import com.example.data.LibraryDocument
import com.example.data.LibraryMediaItem
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LibraryShimmerSkeleton
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassWorkspaceBottomNav
import com.example.ui.components.scrollDepthEffect
import com.example.ui.theme.LocalMonoGlassTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen(
    documents: List<LibraryDocument>,
    brandStyles: List<BrandStyle>,
    mediaItems: List<LibraryMediaItem>,
    isLoading: Boolean,
    onRefreshShimmer: () -> Unit,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onAddDocument: (String, String) -> Unit,
    onOpenDocumentInChat: (LibraryDocument) -> Unit,
    onAddBrandStyle: (String, String) -> Unit,
    onToggleBrandStyle: (String) -> Unit,
    onAddMediaBitmap: (Bitmap) -> Unit,
    onOpenMediaInChat: (LibraryMediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showAddNote by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    var showAddStyle by remember { mutableStateOf(false) }
    var styleName by remember { mutableStateOf("") }
    var styleDirective by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onRefreshShimmer()
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                decodeScaledLibraryBitmap(context, uri)?.let { bmp ->
                    onAddMediaBitmap(bmp)
                }
            }
        }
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiquidGlassIconButton(
                            onClick = onOpenMenu,
                            modifier = Modifier.testTag("library_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open menu",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        LiquidGlassSurface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(26.dp),
                            elevation = 8.dp,
                            customShadowColor = glass.orbPrimary,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "Library",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }

                        LiquidGlassIconButton(
                            onClick = onRefreshShimmer,
                            modifier = Modifier.testTag("library_refresh_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh library",
                                tint = glass.orbPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }

                        LiquidGlassIconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("library_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to chat",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            },
            bottomBar = {
                LiquidGlassWorkspaceBottomNav(
                    currentRoute = ROUTE_LIBRARY,
                    onNavigateRoute = onNavigateRoute,
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Crossfade(
                    targetState = isLoading,
                    animationSpec = tween(durationMillis = 320),
                    label = "library_shimmer_crossfade",
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                ) { loading ->
                    if (loading) {
                        LibraryShimmerSkeleton(
                            modifier = Modifier.testTag("library_shimmer_skeleton"),
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // 1. Documents Section
                            item(key = "sec_docs_header") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Documents",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    LiquidGlassPressableSurface(
                                        onClick = { showAddNote = !showAddNote },
                                        shape = RoundedCornerShape(18.dp),
                                        elevation = 6.dp,
                                        customShadowColor = glass.orbPrimary,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("library_add_note_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                tint = glass.orbPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Save Note",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "sec_docs_creator") {
                                AnimatedVisibility(
                                    visible = showAddNote,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically(),
                                ) {
                                    LiquidGlassSurface(
                                        shape = RoundedCornerShape(22.dp),
                                        elevation = 8.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            OutlinedTextField(
                                                value = noteTitle,
                                                onValueChange = { noteTitle = it },
                                                label = { Text("Note Title") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedTextField(
                                                value = noteBody,
                                                onValueChange = { noteBody = it },
                                                label = { Text("Content or Saved Snippet") },
                                                minLines = 2,
                                                maxLines = 4,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            LiquidGlassPressableSurface(
                                                onClick = {
                                                    if (noteBody.isNotBlank()) {
                                                        onAddDocument(noteTitle, noteBody)
                                                        noteTitle = ""
                                                        noteBody = ""
                                                        showAddNote = false
                                                    }
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                                elevation = 8.dp,
                                                customFillBrush = Brush.linearGradient(
                                                    colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 12.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = "Save to Documents",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color.White,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (documents.isEmpty()) {
                                item(key = "docs_empty") {
                                    LiquidGlassSurface(
                                        shape = RoundedCornerShape(22.dp),
                                        elevation = 6.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = glass.orbPrimary,
                                                modifier = Modifier.size(24.dp),
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = "Attach files in Chat or tap Save Note above to store docs with timestamps here.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = documents,
                                    key = { "doc_${it.id}" },
                                ) { doc ->
                                    LiquidGlassPressableSurface(
                                        onClick = { onOpenDocumentInChat(doc) },
                                        shape = RoundedCornerShape(22.dp),
                                        elevation = 8.dp,
                                        customShadowColor = glass.orbPrimary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .scrollDepthEffect(listState = listState, itemKey = "doc_${doc.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .background(
                                                        brush = Brush.linearGradient(
                                                            colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                                        ),
                                                        shape = CircleShape,
                                                    ),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Description,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = doc.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = doc.snippet,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = doc.timestampLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = glass.orbPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Brand Styles Section
                            item(key = "sec_brand_styles") {
                                Text(
                                    text = "Brand Styles",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }

                            item(key = "brand_style_card") {
                                LiquidGlassSurface(
                                    shape = RoundedCornerShape(24.dp),
                                    elevation = 10.dp,
                                    customShadowColor = glass.orbTertiary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .scrollDepthEffect(listState = listState, itemKey = "brand_style_card"),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Palette,
                                                contentDescription = null,
                                                tint = glass.orbTertiary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Reusable AI Style Prompts",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            LiquidGlassPressableSurface(
                                                onClick = { showAddStyle = !showAddStyle },
                                                shape = RoundedCornerShape(14.dp),
                                                elevation = 4.dp,
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Add,
                                                        contentDescription = null,
                                                        tint = glass.orbTertiary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Add",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                        }

                                        AnimatedVisibility(visible = showAddStyle) {
                                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                                OutlinedTextField(
                                                    value = styleName,
                                                    onValueChange = { styleName = it },
                                                    label = { Text("Style Name (e.g., Startup Pitch)") },
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                OutlinedTextField(
                                                    value = styleDirective,
                                                    onValueChange = { styleDirective = it },
                                                    label = { Text("Style Prompt Directive") },
                                                    minLines = 2,
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                LiquidGlassPressableSurface(
                                                    onClick = {
                                                        if (styleName.isNotBlank() && styleDirective.isNotBlank()) {
                                                            onAddBrandStyle(styleName, styleDirective)
                                                            styleName = ""
                                                            styleDirective = ""
                                                            showAddStyle = false
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(14.dp),
                                                    elevation = 6.dp,
                                                    customFillBrush = Brush.linearGradient(
                                                        colors = listOf(glass.orbTertiary, glass.orbCoral),
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Text(
                                                            text = "Save Style",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = Color.White,
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            brandStyles.forEach { style ->
                                                LiquidGlassPressableSurface(
                                                    onClick = { onToggleBrandStyle(style.id) },
                                                    shape = RoundedCornerShape(16.dp),
                                                    elevation = if (style.isActive) 8.dp else 2.dp,
                                                    isHighlighted = style.isActive,
                                                    customShadowColor = glass.orbTertiary,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 56.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = if (style.isActive) {
                                                                Icons.Filled.Check
                                                            } else {
                                                                Icons.Filled.AutoAwesome
                                                            },
                                                            contentDescription = null,
                                                            tint = if (style.isActive) {
                                                                glass.orbTertiary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            },
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = style.name,
                                                                style = MaterialTheme.typography.titleSmall.copy(
                                                                    fontWeight = FontWeight.SemiBold,
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                            )
                                                            Text(
                                                                text = style.promptDirective,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Media 3-Column Grid Section
                            item(key = "sec_media_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Media",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    LiquidGlassPressableSurface(
                                        onClick = {
                                            mediaPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        elevation = 6.dp,
                                        customShadowColor = glass.orbSecondary,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PhotoLibrary,
                                                contentDescription = null,
                                                tint = glass.orbSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Add Photo",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }

                            if (mediaItems.isEmpty()) {
                                item(key = "media_empty_grid") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        LiquidGlassPressableSurface(
                                            onClick = {
                                                mediaPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                )
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            elevation = 6.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f),
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = "Add image to Media",
                                                    tint = glass.orbPrimary,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "Add Media",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        repeat(2) {
                                            LiquidGlassSurface(
                                                shape = RoundedCornerShape(20.dp),
                                                elevation = 4.dp,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f),
                                            ) {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PhotoLibrary,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                        modifier = Modifier.size(24.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                val rows = mediaItems.chunked(3)
                                items(
                                    items = rows,
                                    key = { row -> row.joinToString("_") { it.id } },
                                ) { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowItems.forEach { media ->
                                            LiquidGlassPressableSurface(
                                                onClick = { onOpenMediaInChat(media) },
                                                shape = RoundedCornerShape(20.dp),
                                                elevation = 8.dp,
                                                customBorderColor = glass.specularHighlight,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f),
                                            ) {
                                                Image(
                                                    bitmap = media.bitmap.asImageBitmap(),
                                                    contentDescription = media.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(20.dp))
                                                        .border(
                                                            1.dp,
                                                            Color.White.copy(alpha = 0.55f),
                                                            RoundedCornerShape(20.dp),
                                                        ),
                                                )
                                            }
                                        }
                                        repeat(3 - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun decodeScaledLibraryBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 1024) {
                    val scale = 1024f / maxSide
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }.getOrNull()
}
