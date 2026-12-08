package com.enthes.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enthes.domain.model.ThemeMode
import com.enthes.domain.model.UserPreferences
import com.enthes.presentation.backup.rememberBackupFilePicker
import com.enthes.presentation.settings.components.DataAndBackupSectionCard
import com.enthes.presentation.settings.components.LanguageSectionCard
import com.enthes.presentation.settings.components.toDisplayMessage
import com.enthes.presentation.theme.EnthesTheme
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.settings_section_appearance
import enthes.shared.generated.resources.settings_theme_dark
import enthes.shared.generated.resources.settings_theme_dark_description
import enthes.shared.generated.resources.settings_theme_light
import enthes.shared.generated.resources.settings_theme_light_description
import enthes.shared.generated.resources.settings_theme_subtitle
import enthes.shared.generated.resources.settings_theme_system
import enthes.shared.generated.resources.settings_theme_system_description
import enthes.shared.generated.resources.settings_theme_title
import enthes.shared.generated.resources.settings_title
import org.jetbrains.compose.resources.StringResource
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
        onEvent = viewModel::onEvent,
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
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
private fun AppearanceSectionCard(
    selectedThemeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_section_appearance),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.settings_theme_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(Res.string.settings_theme_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    ThemeModeOptionCard(
                        themeMode = mode,
                        isSelected = mode == selectedThemeMode,
                        onSelect = { onSelectThemeMode(mode) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeOptionCard(
    themeMode: ThemeMode,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (isSelected) {
        BorderStroke(width = 2.dp, color = MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .selectable(
                selected = isSelected,
                onClick = onSelect,
                role = Role.RadioButton,
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        ThemeModeOptionRow(
            themeMode = themeMode,
            isSelected = isSelected,
            titleColor = contentColor,
            descriptionColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun ThemeModeOptionRow(
    themeMode: ThemeMode,
    isSelected: Boolean,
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
        RadioButton(
            selected = isSelected,
            onClick = null,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(themeMode.labelRes()),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = titleColor,
            )
            Text(
                text = stringResource(themeMode.descriptionRes()),
                style = MaterialTheme.typography.bodySmall,
                color = descriptionColor,
            )
        }
    }
}

private fun ThemeMode.labelRes(): StringResource = when (this) {
    ThemeMode.SYSTEM -> Res.string.settings_theme_system
    ThemeMode.LIGHT -> Res.string.settings_theme_light
    ThemeMode.DARK -> Res.string.settings_theme_dark
}

private fun ThemeMode.descriptionRes(): StringResource = when (this) {
    ThemeMode.SYSTEM -> Res.string.settings_theme_system_description
    ThemeMode.LIGHT -> Res.string.settings_theme_light_description
    ThemeMode.DARK -> Res.string.settings_theme_dark_description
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
                preferences = UserPreferences(themeMode = ThemeMode.DARK),
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}
