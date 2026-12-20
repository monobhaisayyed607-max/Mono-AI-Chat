package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ScheduledTaskItem
import com.example.data.formatScheduleLabel
import com.example.ui.components.AuroraLiquidBackdrop
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPressableSurface
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.LiquidGlassToggleSwitch
import com.example.ui.components.scrollDepthEffect
import com.example.ui.theme.LocalMonoGlassTokens

@Composable
fun ScheduledTasksScreen(
    tasks: List<ScheduledTaskItem>,
    isListening: Boolean,
    onOpenMenu: () -> Unit,
    onBack: () -> Unit,
    onToggleTask: (String) -> Unit,
    onCreateTask: (String, Int, Int) -> Unit,
    onUpdateTaskTime: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDeleteTask: (String) -> Unit = {},
    onTestTaskNotification: (ScheduledTaskItem) -> Boolean = { false },
    onRunTaskInChat: (ScheduledTaskItem) -> Unit,
    onStartVoiceDictation: ((String) -> Unit) -> Unit,
    onStopVoiceInput: () -> Unit,
    onPermissionDenied: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalMonoGlassTokens.current
    val context = LocalContext.current
    val view = LocalView.current
    var taskInput by rememberSaveable { mutableStateOf("") }
    var selectedHour by rememberSaveable { mutableIntStateOf(9) }
    var selectedMinute by rememberSaveable { mutableIntStateOf(0) }
    var pendingNotificationAction by rememberSaveable { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            onPermissionDenied("Allow notifications so reminders can alert you on time.")
        } else {
            val testId = pendingNotificationAction
            if (testId != null) {
                tasks.firstOrNull { it.id == testId }?.let { task ->
                    if (onTestTaskNotification(task)) {
                        Toast.makeText(context, "Test reminder notification sent", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        pendingNotificationAction = null
    }

    val ensureNotificationPermission: (onGranted: () -> Unit, taskIdForRetry: String?) -> Unit =
        { onGranted, taskIdForRetry ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasNotifPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasNotifPerm) {
                    onGranted()
                } else {
                    pendingNotificationAction = taskIdForRetry
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } else {
                onGranted()
            }
        }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartVoiceDictation { spoken ->
                taskInput = spoken
                onCreateTask(spoken, selectedHour, selectedMinute)
                ensureNotificationPermission({}, null)
            }
        } else {
            onPermissionDenied("Microphone permission is needed for voice task creation.")
        }
    }

    val handleMicClick = {
        if (isListening) {
            onStopVoiceInput()
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                onStartVoiceDictation { spoken ->
                    taskInput = spoken
                    onCreateTask(spoken, selectedHour, selectedMinute)
                    ensureNotificationPermission({}, null)
                }
            } else {
                audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val submitTask = {
        val clean = taskInput.trim()
        if (clean.isNotEmpty()) {
            taskInput = ""
            onCreateTask(clean, selectedHour, selectedMinute)
            ensureNotificationPermission({}, null)
            Toast.makeText(
                context,
                "Reminder set for ${formatScheduleLabel(selectedHour, selectedMinute)}",
                Toast.LENGTH_SHORT,
            ).show()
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
                            modifier = Modifier.testTag("tasks_menu_button"),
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
                            customShadowColor = glass.orbSecondary,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "Scheduled Tasks",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }

                        LiquidGlassIconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("tasks_back_button"),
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LiquidGlassPressableSurface(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            selectedHour = h
                                            selectedMinute = m
                                        },
                                        selectedHour,
                                        selectedMinute,
                                        false,
                                    ).show()
                                },
                                shape = CircleShape,
                                elevation = 8.dp,
                                customShadowColor = glass.orbPrimary,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("scheduled_task_time_picker"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = "Pick reminder time",
                                        tint = glass.orbPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = formatScheduleLabel(selectedHour, selectedMinute),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }

                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(34.dp),
                            elevation = 16.dp,
                            isHighlighted = isListening,
                            isDock = true,
                            customShadowColor = glass.orbSecondary,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                            TextField(
                                value = taskInput,
                                onValueChange = { taskInput = it },
                                placeholder = {
                                    Text(
                                        text = "Ask or schedule a new task…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scheduled_task_input"),
                                maxLines = 3,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitTask() }),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                ),
                            )

                            IconButton(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    handleMicClick()
                                },
                                modifier = Modifier.testTag("scheduled_task_mic_button"),
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                    contentDescription = if (isListening) "Stop voice" else "Speak new task",
                                    tint = if (isListening) glass.orbSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            LiquidGlassPressableSurface(
                                onClick = submitTask,
                                shape = CircleShape,
                                elevation = 10.dp,
                                customFillBrush = Brush.linearGradient(
                                    colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                ),
                                customBorderColor = Color.White.copy(alpha = 0.78f),
                                customShadowColor = glass.orbPrimary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("scheduled_task_create_button"),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Create scheduled task",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = tasks,
                        key = { it.id },
                    ) { task ->
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(24.dp),
                            elevation = 10.dp,
                            isHighlighted = task.isEnabled,
                            customShadowColor = if (task.isEnabled) glass.orbSecondary else glass.ambientShadow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .scrollDepthEffect(listState = listState, itemKey = task.id),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(glass.orbPrimary, glass.orbSecondary),
                                                ),
                                                shape = CircleShape,
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.68f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = task.scheduleLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = glass.orbPrimary,
                                        )
                                    }
                                    LiquidGlassToggleSwitch(
                                        checked = task.isEnabled,
                                        accentColor = glass.orbPrimary,
                                        onCheckedChange = { onToggleTask(task.id) },
                                        contentDescription = task.title,
                                        modifier = Modifier.testTag("task_switch_${task.id}"),
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = task.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (task.isCustom) {
                                        IconButton(
                                            onClick = {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                onDeleteTask(task.id)
                                            },
                                            modifier = Modifier.testTag("delete_task_${task.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete reminder",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }

                                    LiquidGlassPressableSurface(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            TimePickerDialog(
                                                context,
                                                { _, h, m ->
                                                    onUpdateTaskTime(task.id, h, m)
                                                },
                                                task.hour,
                                                task.minute,
                                                false,
                                            ).show()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 6.dp,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("edit_time_${task.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Schedule,
                                                contentDescription = "Change reminder time",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }

                                    LiquidGlassPressableSurface(
                                        onClick = {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            ensureNotificationPermission(
                                                {
                                                    if (onTestTaskNotification(task)) {
                                                        Toast.makeText(
                                                            context,
                                                            "Test reminder notification sent",
                                                            Toast.LENGTH_SHORT,
                                                        ).show()
                                                    }
                                                },
                                                task.id,
                                            )
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 6.dp,
                                        customShadowColor = glass.orbSecondary,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("test_task_${task.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                tint = glass.orbSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "Test",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }

                                    LiquidGlassPressableSurface(
                                        onClick = { onRunTaskInChat(task) },
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = 6.dp,
                                        customShadowColor = glass.orbPrimary,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("run_task_${task.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                tint = glass.orbPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Run",
                                                style = MaterialTheme.typography.labelMedium.copy(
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
                }
            }
        }
    }
}
