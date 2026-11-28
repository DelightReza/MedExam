package com.medexam.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medexam.app.domain.repository.SettingsRepository
import com.medexam.app.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getThemeModeUseCase: GetThemeModeUseCase,
    private val setThemeModeUseCase: SetThemeModeUseCase,
    private val getPracticeSettingsUseCase: GetPracticeSettingsUseCase,
    private val updatePracticeSettingsUseCase: UpdatePracticeSettingsUseCase,
    private val getMockTestSettingsUseCase: GetMockTestSettingsUseCase,
    private val updateMockTestSettingsUseCase: UpdateMockTestSettingsUseCase,
    private val getDisplaySettingsUseCase: GetDisplaySettingsUseCase,
    private val updateDisplaySettingsUseCase: UpdateDisplaySettingsUseCase,
    private val getNotificationSettingsUseCase: GetNotificationSettingsUseCase,
    private val updateNotificationSettingsUseCase: UpdateNotificationSettingsUseCase,
    private val getPrivacySettingsUseCase: GetPrivacySettingsUseCase,
    private val updatePrivacySettingsUseCase: UpdatePrivacySettingsUseCase,
    private val exportDataUseCase: ExportDataUseCase,
    private val importDataUseCase: ImportDataUseCase,
    private val clearAllDataUseCase: ClearAllDataUseCase
) : ViewModel() {

    // Theme
    val themeMode = getThemeModeUseCase().distinctUntilChanged()

    fun onThemeModeChanged(mode: SettingsRepository.ThemeMode) {
        viewModelScope.launch {
            setThemeModeUseCase.invoke(mode)
        }
    }

    // Practice Settings
    private val _practiceSettings = MutableStateFlow<GetPracticeSettingsUseCase.PracticeSettings?>(null)
    val practiceSettings = _practiceSettings.distinctUntilChanged()

    fun loadPracticeSettings() {
        viewModelScope.launch {
            _practiceSettings.value = getPracticeSettingsUseCase.execute()
        }
    }

    fun updatePracticeSettings(
        showExplanationImmediately: Boolean? = null,
        showConfidenceIndicator: Boolean? = null,
        enableHaptics: Boolean? = null,
        enableSound: Boolean? = null,
        autoAdvance: Boolean? = null,
        autoAdvanceDelayMs: Long? = null
    ) {
        viewModelScope.launch {
            updatePracticeSettingsUseCase(
                showExplanationImmediately = showExplanationImmediately,
                showConfidenceIndicator = showConfidenceIndicator,
                enableHaptics = enableHaptics,
                enableSound = enableSound,
                autoAdvance = autoAdvance,
                autoAdvanceDelayMs = autoAdvanceDelayMs
            )
            loadPracticeSettings()
        }
    }

    // Mock Test Settings
    private val _mockTestSettings = MutableStateFlow<GetMockTestSettingsUseCase.MockTestSettings?>(null)
    val mockTestSettings = _mockTestSettings.distinctUntilChanged()

    fun loadMockTestSettings() {
        viewModelScope.launch {
            _mockTestSettings.value = getMockTestSettingsUseCase.execute()
        }
    }

    fun updateMockTestSettings(
        showTimer: Boolean? = null,
        warnAtMinutes: Int? = null,
        autoSubmit: Boolean? = null
    ) {
        viewModelScope.launch {
            updateMockTestSettingsUseCase(
                showTimer = showTimer,
                warnAtMinutes = warnAtMinutes,
                autoSubmit = autoSubmit
            )
            loadMockTestSettings()
        }
    }

    // Display Settings
    private val _displaySettings = MutableStateFlow<GetDisplaySettingsUseCase.DisplaySettings?>(null)
    val displaySettings = _displaySettings.distinctUntilChanged()

    fun loadDisplaySettings() {
        viewModelScope.launch {
            _displaySettings.value = getDisplaySettingsUseCase.execute()
        }
    }

    fun updateDisplaySettings(
        fontSize: Float? = null,
        fontScale: Float? = null,
        enableNightMode: Boolean? = null,
        questionTextSize: Float? = null,
        optionTextSize: Float? = null
    ) {
        viewModelScope.launch {
            updateDisplaySettingsUseCase(
                fontSize = fontSize,
                fontScale = fontScale,
                enableNightMode = enableNightMode,
                questionTextSize = questionTextSize,
                optionTextSize = optionTextSize
            )
            loadDisplaySettings()
        }
    }

    // Notification Settings
    private val _notificationSettings = MutableStateFlow<GetNotificationSettingsUseCase.NotificationSettings?>(null)
    val notificationSettings = _notificationSettings.distinctUntilChanged()

    fun loadNotificationSettings() {
        viewModelScope.launch {
            _notificationSettings.value = getNotificationSettingsUseCase.execute()
        }
    }

    fun updateNotificationSettings(
        dailyReminderEnabled: Boolean? = null,
        dailyReminderTime: Long? = null,
        streakReminderEnabled: Boolean? = null,
        weeklyReportEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            updateNotificationSettingsUseCase(
                dailyReminderEnabled = dailyReminderEnabled,
                dailyReminderTime = dailyReminderTime,
                streakReminderEnabled = streakReminderEnabled,
                weeklyReportEnabled = weeklyReportEnabled
            )
            loadNotificationSettings()
        }
    }

    // Privacy Settings
    private val _privacySettings = MutableStateFlow<GetPrivacySettingsUseCase.PrivacySettings?>(null)
    val privacySettings = _privacySettings.distinctUntilChanged()

    fun loadPrivacySettings() {
        viewModelScope.launch {
            _privacySettings.value = getPrivacySettingsUseCase.execute()
        }
    }

    fun updatePrivacySettings(
        analyticsEnabled: Boolean? = null,
        crashReportingEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            updatePrivacySettingsUseCase(
                analyticsEnabled = analyticsEnabled,
                crashReportingEnabled = crashReportingEnabled
            )
            loadPrivacySettings()
        }
    }

    // Data Management
    fun exportData(): String {
        return exportDataUseCase.invoke()
    }

    fun importData(json: String): Boolean {
        return importDataUseCase.invoke(json)
    }

    fun clearAllData() {
        viewModelScope.launch {
            clearAllDataUseCase.invoke()
            // Reload all settings
            loadPracticeSettings()
            loadMockTestSettings()
            loadDisplaySettings()
            loadNotificationSettings()
            loadPrivacySettings()
        }
    }

    // Combined settings state for UI
    val allSettingsLoaded = combine(
        practiceSettings,
        mockTestSettings,
        displaySettings,
        notificationSettings,
        privacySettings
    ) { practice, mock, display, notification, privacy ->
        practice != null && mock != null && display != null && notification != null && privacy != null
    }
}