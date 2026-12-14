package com.enthes.presentation.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enthes.domain.model.ReminderConfig
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.action_cancel
import enthes.shared.generated.resources.action_confirm
import enthes.shared.generated.resources.settings_reminder_subtitle
import enthes.shared.generated.resources.settings_reminder_time_disabled_hint
import enthes.shared.generated.resources.settings_reminder_time_label
import enthes.shared.generated.resources.settings_reminder_time_picker_title
import enthes.shared.generated.resources.settings_reminder_time_tap_to_change
import enthes.shared.generated.resources.settings_reminder_title
import enthes.shared.generated.resources.settings_reminder_toggle_disabled_description
import enthes.shared.generated.resources.settings_reminder_toggle_enabled_description
import enthes.shared.generated.resources.settings_reminder_toggle_label
import enthes.shared.generated.resources.settings_section_daily_reminder
import org.jetbrains.compose.resources.stringResource

private const val TIME_COMPONENT_WIDTH = 2
private const val DISABLED_CONTAINER_ALPHA = 0.6f
private const val DISABLED_CONTENT_ALPHA = 0.38f

internal fun formatReminderTime(hour: Int, minute: Int): String {
    val formattedHour = hour.toString().padStart(TIME_COMPONENT_WIDTH, '0')
    val formattedMinute = minute.toString().padStart(TIME_COMPONENT_WIDTH, '0')
    return "$formattedHour:$formattedMinute"
}

@Composable
internal fun DailyReminderSectionCard(
    reminder: ReminderConfig,
    onToggleReminder: (Boolean) -> Unit,
    onUpdateReminderTime: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker && reminder.enabled) {
        ReminderTimePickerDialog(
            initialHour = reminder.hour,
            initialMinute = reminder.minute,
            onDismiss = { showTimePicker = false },
            onConfirmTime = { hour, minute ->
                onUpdateReminderTime(hour, minute)
                showTimePicker = false
            },
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DailyReminderHeader()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReminderToggleCard(
                    enabled = reminder.enabled,
                    onToggle = { isEnabled ->
                        if (!isEnabled) showTimePicker = false
                        onToggleReminder(isEnabled)
                    },
                )
                ReminderTimeCard(
                    reminder = reminder,
                    onClick = { showTimePicker = true },
                )
            }
        }
    }
}

@Composable
private fun DailyReminderHeader(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_section_daily_reminder),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(Res.string.settings_reminder_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.settings_reminder_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReminderToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (enabled) {
        BorderStroke(width = 2.dp, color = MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .toggleable(
                value = enabled,
                onValueChange = onToggle,
                role = Role.Switch,
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        ReminderToggleRowContent(
            enabled = enabled,
            titleColor = contentColor,
            descriptionColor = if (enabled) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun ReminderToggleRowContent(
    enabled: Boolean,
    titleColor: Color,
    descriptionColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_reminder_toggle_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                color = titleColor,
            )
            Text(
                text = stringResource(
                    if (enabled) {
                        Res.string.settings_reminder_toggle_enabled_description
                    } else {
                        Res.string.settings_reminder_toggle_disabled_description
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = descriptionColor,
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun ReminderTimeCard(
    reminder: ReminderConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val isEnabled = reminder.enabled
    val containerColor = if (isEnabled) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = DISABLED_CONTAINER_ALPHA)
    }
    val titleColor = if (isEnabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .clickable(
                enabled = isEnabled,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
        contentColor = titleColor,
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
    ) {
        ReminderTimeRowContent(
            reminder = reminder,
            titleColor = titleColor,
            subtitleColor = if (isEnabled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DISABLED_CONTENT_ALPHA)
            },
            timeColor = if (isEnabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
            },
        )
    }
}

@Composable
private fun ReminderTimeRowContent(
    reminder: ReminderConfig,
    titleColor: Color,
    subtitleColor: Color,
    timeColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_reminder_time_label),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = titleColor,
            )
            Text(
                text = stringResource(
                    if (reminder.enabled) {
                        Res.string.settings_reminder_time_tap_to_change
                    } else {
                        Res.string.settings_reminder_time_disabled_hint
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
            )
        }
        Text(
            text = formatReminderTime(hour = reminder.hour, minute = reminder.minute),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = timeColor,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirmTime: (hour: Int, minute: Int) -> Unit,
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true,
    )

    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.settings_reminder_time_picker_title),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(bottom = 20.dp),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirmTime(timePickerState.hour, timePickerState.minute)
                },
            ) {
                Text(stringResource(Res.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
    ) {
        TimePicker(state = timePickerState)
    }
}
