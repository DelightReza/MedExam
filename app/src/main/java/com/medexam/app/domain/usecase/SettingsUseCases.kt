package com.medexam.app.domain.usecase

import com.medexam.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class GetThemeModeUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    operator fun invoke(): Flow<SettingsRepository.ThemeMode> {
        return repository.observeThemeMode()
    }

    suspend fun execute(): SettingsRepository.ThemeMode {
        return repository.themeMode
    }
}

class SetThemeModeUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(mode: SettingsRepository.ThemeMode) {
        repository.themeMode = mode
    }
}

class GetPracticeSettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    data class PracticeSettings(
        val showExplanationImmediately: Boolean,
        val showConfidenceIndicator: Boolean,
        val enableHaptics: Boolean,
        val enableSound: Boolean,
        val autoAdvance: Boolean,
        val autoAdvanceDelayMs: Long
    )

    suspend fun execute(): PracticeSettings {
        return PracticeSettings(
            showExplanationImmediately = repository.showExplanationImmediately,
            showConfidenceIndicator = repository.showConfidenceIndicator,
            enableHaptics = repository.enableHaptics,
            enableSound = repository.enableSound,
            autoAdvance = repository.autoAdvance,
            autoAdvanceDelayMs = repository.autoAdvanceDelayMs
        )
    }
}

class UpdatePracticeSettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(
        showExplanationImmediately: Boolean? = null,
        showConfidenceIndicator: Boolean? = null,
        enableHaptics: Boolean? = null,
        enableSound: Boolean? = null,
        autoAdvance: Boolean? = null,
        autoAdvanceDelayMs: Long? = null
    ) {
        showExplanationImmediately?.let { repository.showExplanationImmediately = it }
        showConfidenceIndicator?.let { repository.showConfidenceIndicator = it }
        enableHaptics?.let { repository.enableHaptics = it }
        enableSound?.let { repository.enableSound = it }
        autoAdvance?.let { repository.autoAdvance = it }
        autoAdvanceDelayMs?.let { repository.autoAdvanceDelayMs = it }
    }
}

class GetMockTestSettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    data class MockTestSettings(
        val showTimer: Boolean,
        val warnAtMinutes: Int,
        val autoSubmit: Boolean
    )

    suspend fun execute(): MockTestSettings {
        return MockTestSettings(
            showTimer = repository.mockTestShowTimer,
            warnAtMinutes = repository.mockTestWarnAtMinutes,
            autoSubmit = repository.mockTestAutoSubmit
        )
    }
}

class UpdateMockTestSettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(
        showTimer: Boolean? = null,
        warnAtMinutes: Int? = null,
        autoSubmit: Boolean? = null
    ) {
        showTimer?.let { repository.mockTestShowTimer = it }
        warnAtMinutes?.let { repository.mockTestWarnAtMinutes = it }
        autoSubmit?.let { repository.mockTestAutoSubmit = it }
    }
}

class GetDisplaySettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    data class DisplaySettings(
        val fontSize: Float,
        val fontScale: Float,
        val enableNightMode: Boolean,
        val questionTextSize: Float,
        val optionTextSize: Float
    )

    suspend fun execute(): DisplaySettings {
        return DisplaySettings(
            fontSize = repository.fontSize,
            fontScale = repository.fontScale,
            enableNightMode = repository.enableNightMode,
            questionTextSize = repository.questionTextSize,
            optionTextSize = repository.optionTextSize
        )
    }
}

class UpdateDisplaySettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(
        fontSize: Float? = null,
        fontScale: Float? = null,
        enableNightMode: Boolean? = null,
        questionTextSize: Float? = null,
        optionTextSize: Float? = null
    ) {
        fontSize?.let { repository.fontSize = it }
        fontScale?.let { repository.fontScale = it }
        enableNightMode?.let { repository.enableNightMode = it }
        questionTextSize?.let { repository.questionTextSize = it }
        optionTextSize?.let { repository.optionTextSize = it }
    }
}

class GetNotificationSettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    data class NotificationSettings(
        val dailyReminderEnabled: Boolean,
        val dailyReminderTime: Long,
        val streakReminderEnabled: Boolean,
        val weeklyReportEnabled: Boolean
    )

    suspend fun execute(): NotificationSettings {
        return NotificationSettings(
            dailyReminderEnabled = repository.dailyReminderEnabled,
            dailyReminderTime = repository.dailyReminderTime,
            streakReminderEnabled = repository.streakReminderEnabled,
            weeklyReportEnabled = repository.weeklyReportEnabled
        )
    }
}

class UpdateNotificationSettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(
        dailyReminderEnabled: Boolean? = null,
        dailyReminderTime: Long? = null,
        streakReminderEnabled: Boolean? = null,
        weeklyReportEnabled: Boolean? = null
    ) {
        dailyReminderEnabled?.let { repository.dailyReminderEnabled = it }
        dailyReminderTime?.let { repository.dailyReminderTime = it }
        streakReminderEnabled?.let { repository.streakReminderEnabled = it }
        weeklyReportEnabled?.let { repository.weeklyReportEnabled = it }
    }
}

class GetPrivacySettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    data class PrivacySettings(
        val analyticsEnabled: Boolean,
        val crashReportingEnabled: Boolean
    )

    suspend fun execute(): PrivacySettings {
        return PrivacySettings(
            analyticsEnabled = repository.analyticsEnabled,
            crashReportingEnabled = repository.crashReportingEnabled
        )
    }
}

class UpdatePrivacySettingsUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(
        analyticsEnabled: Boolean? = null,
        crashReportingEnabled: Boolean? = null
    ) {
        analyticsEnabled?.let { repository.analyticsEnabled = it }
        crashReportingEnabled?.let { repository.crashReportingEnabled = it }
    }
}

class ExportDataUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(): String {
        return repository.exportData()
    }
}

class ImportDataUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke(json: String): Boolean {
        return repository.importData(json)
    }
}

class ClearAllDataUseCase @javax.inject.Inject constructor(
    private val repository: SettingsRepository
) {
    suspend fun invoke() {
        repository.clearAllData()
    }
}