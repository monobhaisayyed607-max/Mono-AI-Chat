package com.example.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ROUTE_TOOLS
import com.example.data.HubToolItem
import com.example.data.ToolsHubTab
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassSegmentOption
import com.example.ui.components.LiquidGlassSegmentedCapsule
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassWorkspaceBottomNav
import com.example.ui.components.MonoMobileRepairGlassCard
import com.example.ui.components.scrollDepthEffect
import com.example.ui.theme.LocalMonoGlassTokens

@Composable
fun ToolsHubScreen(
    tools: List<HubToolItem>,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onToggleTool: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    var selectedTab by remember { mutableStateOf(ToolsHubTab.DISCOVER) }
    val listState = rememberLazyListState()

    val groupedTools = remember(tools, selectedTab) {
        tools.filter { it.tab == selectedTab }.groupBy { it.category }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AuroraLiquidBackdrop()

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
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
                            modifier = Modifier.testTag("tools_menu_button"),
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
                            customShadowColor = glass.orbTertiary,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "Customize & Tools",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }

                        LiquidGlassIconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("tools_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to chat",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Top horizontal morphing Liquid Glass capsule tab switcher: Discover | Connectors | Skills
                    val tabOptions = remember {
                        ToolsHubTab.entries.map { tab ->
                            LiquidGlassSegmentOption(
                                value = tab,
                                label = tab.label,
                                testTag = "tools_tab_${tab.name.lowercase()}",
                            )
                        }
                    }
                    LiquidGlassSegmentedCapsule(
                        options = tabOptions,
                        selectedValue = selectedTab,
                        onSelect = { selectedTab = it },
                        capsuleHeight = 48.dp,
                        cornerRadius = 26.dp,
                        lensColors = listOf(glass.capsuleLensStart, glass.capsuleLensEnd),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                    )
                }
            },
            bottomBar = {
                LiquidGlassWorkspaceBottomNav(
                    currentRoute = ROUTE_TOOLS,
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (selectedTab == ToolsHubTab.DISCOVER) {
                        item(key = "cat_featured_release") {
                            Text(
                                text = "Official Release by Mono Sayyed",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = glass.orbSecondary,
                                modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                            )
                        }
                        item(key = "tools_repair_card") {
                            MonoMobileRepairGlassCard(
                                compact = false,
                                testTagPrefix = "tools_repair_card",
                                modifier = Modifier.scrollDepthEffect(
                                    listState = listState,
                                    itemKey = "tools_repair_card",
                                ),
                            )
                        }
                    }

                    groupedTools.forEach { (category, categoryItems) ->
                        item(key = "cat_$category") {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = glass.orbPrimary,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                            )
                        }

                        items(
                            items = categoryItems,
                            key = { it.id },
                        ) { tool ->
                            val accent = when (tool.accentIndex) {
                                0 -> glass.orbPrimary
                                1 -> glass.orbSecondary
                                2 -> glass.orbTertiary
                                else -> glass.orbCoral
                            }
                            val icon = iconForTool(tool.id)

                            LiquidGlassSurface(
                                shape = RoundedCornerShape(24.dp),
                                elevation = 8.dp,
                                isHighlighted = tool.isEnabled,
                                customShadowColor = accent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .scrollDepthEffect(listState = listState, itemKey = tool.id),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .drawBehind {
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(accent.copy(alpha = 0.36f), Color.Transparent),
                                                        center = Offset(size.width / 2f, size.height / 2f),
                                                        radius = size.minDimension * 0.72f,
                                                    ),
                                                    radius = size.minDimension * 0.72f,
                                                )
                                            }
                                            .background(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(accent, accent.copy(alpha = 0.76f)),
                                                ),
                                                shape = RoundedCornerShape(14.dp),
                                            )
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = 0.70f),
                                                RoundedCornerShape(14.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tool.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = tool.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    LiquidGlassIconButton(
                                        onClick = { onToggleTool(tool.id) },
                                        isHighlighted = tool.isEnabled,
                                        customFillBrush = if (tool.isEnabled) {
                                            Brush.linearGradient(
                                                colors = listOf(accent, glass.orbSecondary),
                                            )
                                        } else {
                                            null
                                        },
                                        customBorderColor = if (tool.isEnabled) {
                                            Color.White.copy(alpha = 0.8f)
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.testTag("toggle_tool_${tool.id}"),
                                    ) {
                                        Icon(
                                            imageVector = if (tool.isEnabled) Icons.Filled.Check else Icons.Filled.Add,
                                            contentDescription = if (tool.isEnabled) {
                                                "Disable ${tool.title}"
                                            } else {
                                                "Enable ${tool.title}"
                                            },
                                            tint = if (tool.isEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(21.dp),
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
}

private fun iconForTool(id: String): ImageVector = when {
    "hinglish" in id -> Icons.Filled.Translate
    "analyst" in id -> Icons.Filled.TravelExplore
    "code" in id -> Icons.Filled.Code
    "voice" in id -> Icons.Filled.GraphicEq
    "calendar" in id -> Icons.Filled.Schedule
    "email" in id -> Icons.Filled.Bolt
    "storyteller" in id -> Icons.Filled.AutoAwesome
    "study" in id -> Icons.Filled.School
    else -> Icons.Filled.Extension
}
