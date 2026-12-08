package com.enthes.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enthes.domain.model.ReminderConfig
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import com.enthes.presentation.backup.rememberBackupFilePicker
import com.enthes.presentation.reminder.rememberNotificationPermissionRequester
import com.enthes.presentation.settings.components.AppearanceSectionCard
import com.enthes.presentation.settings.components.DailyReminderSectionCard
import com.enthes.presentation.settings.components.DataAndBackupSectionCard
import com.enthes.presentation.settings.components.LanguageSectionCard
import com.enthes.presentation.settings.components.toDisplayMessage
import com.enthes.presentation.theme.EnthesTheme
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.settings_reminder_permission_denied
import enthes.shared.generated.resources.settings_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backupFilePicker = rememberBackupFilePicker(
        onExportResult = { result ->
            viewModel.onEvent(SettingsEvent.OnExportWriteResult(result))
        },
        onImportResult = { result ->
            viewModel.onEvent(SettingsEvent.OnImportReadResult(result))
        },
    )

    val notificationPermissionRequester = rememberNotificationPermissionRequester(
        onResult = { granted ->
            if (granted) {
                viewModel.onEvent(SettingsEvent.OnToggleReminder(enabled = true))
            } else {
                viewModel.onEvent(SettingsEvent.OnReminderPermissionDenied)
            }
        },
    )

    LaunchedEffect(viewModel, backupFilePicker) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.LaunchExport -> {
                    backupFilePicker.launchExport(
                        suggestedFileName = effect.suggestedFileName,
                        content = effect.jsonContent,
                    )
                }
                SettingsEffect.LaunchImport -> backupFilePicker.launchImport()
            }
        }
    }

    SettingsContent(
        state = uiState,
        onEvent = { event ->
            if (event is SettingsEvent.OnToggleReminder && event.enabled) {
                notificationPermissionRequester.requestPermission()
            } else {
                viewModel.onEvent(event)
            }
        },
        modifier = modifier,
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    BackupFeedbackSnackbarEffect(
        feedback = state.backupFeedback,
        snackbarHostState = snackbarHostState,
        onDismiss = { onEvent(SettingsEvent.OnDismissBackupFeedback) },
    )
    NotificationPermissionSnackbarEffect(
        showPermissionDenied = state.showNotificationPermissionDenied,
        snackbarHostState = snackbarHostState,
        onDismiss = { onEvent(SettingsEvent.OnDismissReminderPermissionFeedback) },
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            SettingsSectionsList(
                state = state,
                onEvent = onEvent,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            )
        }
    }
}

@Composable
private fun SettingsSectionsList(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AppearanceSectionCard(
            selectedThemeMode = state.preferences.themeMode,
            onSelectThemeMode = { mode ->
                onEvent(SettingsEvent.OnSelectThemeMode(mode))
            },
        )
        LanguageSectionCard(
            selectedLanguage = state.preferences.language,
            onSelectLanguage = { language ->
                onEvent(SettingsEvent.OnSelectLanguage(language))
            },
        )
        DailyReminderSectionCard(
            reminder = state.preferences.reminder,
            onToggleReminder = { enabled ->
                onEvent(SettingsEvent.OnToggleReminder(enabled))
            },
            onUpdateReminderTime = { hour, minute ->
                onEvent(SettingsEvent.OnUpdateReminderTime(hour = hour, minute = minute))
            },
        )
        DataAndBackupSectionCard(
            isBackupInProgress = state.isBackupInProgress,
            onExportBackupClick = {
                onEvent(SettingsEvent.OnExportBackupClick)
            },
            onImportBackupClick = {
                onEvent(SettingsEvent.OnImportBackupClick)
            },
        )
    }
}

@Composable
private fun BackupFeedbackSnackbarEffect(
    feedback: BackupFeedback?,
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit,
) {
    if (feedback != null) {
        val message = feedback.toDisplayMessage()
        LaunchedEffect(feedback) {
            snackbarHostState.showSnackbar(message = message)
            onDismiss()
        }
    }
}

@Composable
private fun NotificationPermissionSnackbarEffect(
    showPermissionDenied: Boolean,
    snackbarHostState: SnackbarHostState,
    onDismiss: () -> Unit,
) {
    if (showPermissionDenied) {
        val message = stringResource(Res.string.settings_reminder_permission_denied)
        LaunchedEffect(showPermissionDenied) {
            snackbarHostState.showSnackbar(message = message)
            onDismiss()
        }
    }
}

@Preview
@Composable
private fun SettingsContentLightPreview() {
    EnthesTheme(darkTheme = false) {
        SettingsContent(
            state = SettingsUiState(
                preferences = UserPreferences(themeMode = ThemeMode.SYSTEM),
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}

@Preview
@Composable
private fun SettingsContentDarkPreview() {
    EnthesTheme(darkTheme = true) {
        SettingsContent(
            state = SettingsUiState(
                preferences = UserPreferences(
                    themeMode = ThemeMode.DARK,
                    reminder = ReminderConfig(enabled = true, hour = 20, minute = 0),
                ),
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}
