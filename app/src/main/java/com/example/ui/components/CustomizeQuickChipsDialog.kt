package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.QuickChipItem
import com.example.ui.theme.LocalMonoGlassTokens

private val QUICK_CHIP_ICON_KEYS = listOf(
    "spark",
    "translate",
    "mail",
    "bolt",
    "book",
    "doc",
)

fun iconForQuickChipKey(key: String): ImageVector = when (key) {
    "translate" -> Icons.Filled.Translate
    "mail" -> Icons.Filled.MailOutline
    "bolt" -> Icons.Filled.Bolt
    "book" -> Icons.AutoMirrored.Filled.MenuBook
    "doc" -> Icons.Filled.Description
    else -> Icons.Filled.AutoAwesome
}

@Composable
fun CustomizeQuickChipsDialog(
    chips: List<QuickChipItem>,
    onDismiss: () -> Unit,
    onSave: (List<QuickChipItem>) -> Unit,
    onResetDefaults: () -> Unit,
) {
    val glass = LocalMonoGlassTokens.current
    var editableChips by remember(chips) { mutableStateOf(chips) }
    var editingChipId by remember { mutableStateOf<String?>(null) }
    var newLabel by remember { mutableStateOf("") }
    var newPrompt by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("spark") }

    val clearForm: () -> Unit = {
        editingChipId = null
        newLabel = ""
        newPrompt = ""
        selectedIconKey = "spark"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.customize_chips_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newLabel,
                    onValueChange = { newLabel = it },
                    placeholder = { Text(stringResource(R.string.customize_chips_label_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customize_chip_label_input"),
                )
                OutlinedTextField(
                    value = newPrompt,
                    onValueChange = { newPrompt = it },
                    placeholder = { Text(stringResource(R.string.customize_chips_prompt_hint)) },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customize_chip_prompt_input"),
                )

                // Compact icon picker row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(QUICK_CHIP_ICON_KEYS, key = { it }) { key ->
                        val isSelected = selectedIconKey == key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        glass.orbPrimary.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
                                    },
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) glass.orbPrimary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape,
                                )
                                .clickable { selectedIconKey = key }
                                .testTag("chip_icon_option_$key"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = iconForQuickChipKey(key),
                                contentDescription = key,
                                tint = if (isSelected) glass.orbPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.testTag("customize_chips_reset_button"),
                    ) {
                        Text(stringResource(R.string.customize_chips_reset))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (editingChipId != null) {
                            TextButton(onClick = clearForm) {
                                Text(stringResource(R.string.edit_message_cancel))
                            }
                        }
                        TextButton(
                            onClick = {
                                val label = newLabel.trim()
                                val prompt = newPrompt.trim().ifBlank { label }
                                if (label.isNotEmpty()) {
                                    val targetId = editingChipId
                                    editableChips = if (targetId != null) {
                                        editableChips.map { existing ->
                                            if (existing.id == targetId) {
                                                existing.copy(
                                                    label = label,
                                                    prompt = prompt,
                                                    iconKey = selectedIconKey,
                                                )
                                            } else {
                                                existing
                                            }
                                        }
                                    } else {
                                        editableChips + QuickChipItem(
                                            label = label,
                                            prompt = prompt,
                                            iconKey = selectedIconKey,
                                        )
                                    }
                                    clearForm()
                                }
                            },
                            enabled = newLabel.isNotBlank(),
                            modifier = Modifier.testTag("customize_chips_add_button"),
                        ) {
                            Text(
                                if (editingChipId != null) {
                                    "Update"
                                } else {
                                    stringResource(R.string.customize_chips_add)
                                },
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(editableChips, key = { it.id }) { chip ->
                        val isEditingThis = editingChipId == chip.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isEditingThis) {
                                        glass.orbPrimary.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
                                    },
                                    RoundedCornerShape(14.dp),
                                )
                                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(glass.orbPrimary.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = iconForQuickChipKey(chip.iconKey),
                                    contentDescription = null,
                                    tint = glass.orbPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                            ) {
                                Text(
                                    text = chip.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = chip.prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingChipId = chip.id
                                    newLabel = chip.label
                                    newPrompt = chip.prompt
                                    selectedIconKey = chip.iconKey
                                },
                                modifier = Modifier.testTag("edit_chip_${chip.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit ${chip.label}",
                                    tint = glass.orbPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (editingChipId == chip.id) clearForm()
                                    editableChips = editableChips.filterNot { it.id == chip.id }
                                },
                                modifier = Modifier.testTag("remove_chip_${chip.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Remove ${chip.label}",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(editableChips) },
                modifier = Modifier.testTag("customize_chips_save_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.edit_message_cancel))
            }
        },
    )
}
