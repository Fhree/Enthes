package com.enthes.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enthes.domain.backup.BackupError
import com.enthes.domain.backup.BackupException
import com.enthes.domain.backup.ExportBackupJsonUseCase
import com.enthes.domain.backup.ImportBackupJsonUseCase
import com.enthes.domain.reminder.DailyReminderScheduler
import com.enthes.domain.repository.UserPreferencesRepository
import com.enthes.presentation.backup.BackupFileReadResult
import com.enthes.presentation.backup.BackupFileWriteResult
import com.enthes.presentation.locale.AppLocaleController
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

private const val STOP_TIMEOUT_MILLIS = 5_000L

private data class BackupUiState(
    val isInProgress: Boolean = false,
    val feedback: BackupFeedback? = null,
)

class SettingsViewModel(
    private val repository: UserPreferencesRepository,
    private val appLocaleController: AppLocaleController,
    private val dailyReminderScheduler: DailyReminderScheduler,
    private val exportBackupJsonUseCase: ExportBackupJsonUseCase,
    private val importBackupJsonUseCase: ImportBackupJsonUseCase,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {

    private val backupState = MutableStateFlow(BackupUiState())
    private val showNotificationPermissionDenied = MutableStateFlow(false)

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.preferences,
        backupState,
        showNotificationPermissionDenied,
    ) { preferences, backup, permissionDenied ->
        SettingsUiState(
            preferences = preferences,
            isLoading = false,
            isBackupInProgress = backup.isInProgress,
            backupFeedback = backup.feedback,
            showNotificationPermissionDenied = permissionDenied,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SettingsUiState(isLoading = true),
    )

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.OnSelectThemeMode -> {
                viewModelScope.launch {
                    repository.setThemeMode(event.themeMode)
                }
            }
            is SettingsEvent.OnSelectLanguage -> {
                viewModelScope.launch {
                    repository.setLanguage(event.language)
                    appLocaleController.applyLanguage(event.language)
                }
            }
            is SettingsEvent.OnToggleReminder -> toggleReminder(event.enabled)
            SettingsEvent.OnReminderPermissionDenied -> handleReminderPermissionDenied()
            SettingsEvent.OnDismissReminderPermissionFeedback -> {
                showNotificationPermissionDenied.value = false
            }
            is SettingsEvent.OnUpdateReminderTime -> updateReminderTime(
                hour = event.hour,
                minute = event.minute,
            )
            SettingsEvent.OnExportBackupClick -> startExport()
            SettingsEvent.OnImportBackupClick -> startImport()
            is SettingsEvent.OnExportWriteResult -> handleExportWriteResult(event.result)
            is SettingsEvent.OnImportReadResult -> handleImportReadResult(event.result)
            SettingsEvent.OnDismissBackupFeedback -> {
                backupState.update { it.copy(feedback = null) }
            }
        }
    }

    private fun toggleReminder(enabled: Boolean) {
        viewModelScope.launch {
            val updatedReminder = repository.preferences.first().reminder.copy(enabled = enabled)
            repository.setReminder(updatedReminder)
            if (updatedReminder.enabled) {
                showNotificationPermissionDenied.value = false
                dailyReminderScheduler.scheduleDaily(
                    hour = updatedReminder.hour,
                    minute = updatedReminder.minute,
                )
            } else {
                dailyReminderScheduler.cancel()
            }
        }
    }

    private fun handleReminderPermissionDenied() {
        viewModelScope.launch {
            val currentReminder = repository.preferences.first().reminder
            if (currentReminder.enabled) {
                repository.setReminder(currentReminder.copy(enabled = false))
                dailyReminderScheduler.cancel()
            }
            showNotificationPermissionDenied.value = true
        }
    }

    private fun updateReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val updatedReminder = repository.preferences.first().reminder.copy(
                hour = hour,
                minute = minute,
            )
            repository.setReminder(updatedReminder)
            if (updatedReminder.enabled) {
                dailyReminderScheduler.scheduleDaily(
                    hour = updatedReminder.hour,
                    minute = updatedReminder.minute,
                )
            }
        }
    }

    private fun startExport() {
        if (backupState.value.isInProgress) return
        backupState.value = BackupUiState(isInProgress = true, feedback = null)
        viewModelScope.launch {
            exportBackupJsonUseCase().fold(
                onSuccess = { jsonContent ->
                    val suggestedFileName = exportBackupJsonUseCase.suggestedFileName(timeZone)
                    _effects.send(
                        SettingsEffect.LaunchExport(
                            suggestedFileName = suggestedFileName,
                            jsonContent = jsonContent,
                        ),
                    )
                },
                onFailure = { failure ->
                    backupState.value = BackupUiState(
                        isInProgress = false,
                        feedback = BackupFeedback.Error(failure.toBackupError()),
                    )
                },
            )
        }
    }

    private fun startImport() {
        if (backupState.value.isInProgress) return
        backupState.value = BackupUiState(isInProgress = true, feedback = null)
        viewModelScope.launch {
            _effects.send(SettingsEffect.LaunchImport)
        }
    }

    private fun handleExportWriteResult(result: BackupFileWriteResult) {
        backupState.value = when (result) {
            BackupFileWriteResult.Success -> BackupUiState(
                isInProgress = false,
                feedback = BackupFeedback.ExportSuccess,
            )
            BackupFileWriteResult.Cancelled -> BackupUiState(
                isInProgress = false,
                feedback = null,
            )
            BackupFileWriteResult.Failure -> BackupUiState(
                isInProgress = false,
                feedback = BackupFeedback.Error(BackupError.IoFailure),
            )
        }
    }

    private fun handleImportReadResult(result: BackupFileReadResult) {
        when (result) {
            BackupFileReadResult.Cancelled -> {
                backupState.value = BackupUiState(isInProgress = false, feedback = null)
            }
            BackupFileReadResult.Failure -> {
                backupState.value = BackupUiState(
                    isInProgress = false,
                    feedback = BackupFeedback.Error(BackupError.IoFailure),
                )
            }
            is BackupFileReadResult.Success -> {
                backupState.value = BackupUiState(isInProgress = true, feedback = null)
                viewModelScope.launch {
                    importBackupJsonUseCase(result.content).fold(
                        onSuccess = { summary ->
                            backupState.value = BackupUiState(
                                isInProgress = false,
                                feedback = BackupFeedback.ImportSuccess(summary),
                            )
                        },
                        onFailure = { failure ->
                            backupState.value = BackupUiState(
                                isInProgress = false,
                                feedback = BackupFeedback.Error(failure.toBackupError()),
                            )
                        },
                    )
                }
            }
        }
    }
}

private fun Throwable.toBackupError(): BackupError =
    (this as? BackupException)?.error ?: BackupError.IoFailure
