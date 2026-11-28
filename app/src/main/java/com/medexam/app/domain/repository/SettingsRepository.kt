package com.medexam.app.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

interface SettingsRepository {
    // Theme
    var themeMode: ThemeMode
    fun observeThemeMode(): Flow<ThemeMode>

    // Practice Settings
    var showExplanationImmediately: Boolean
    var showConfidenceIndicator: Boolean
    var enableHaptics: Boolean
    var enableSound: Boolean
    var autoAdvance: Boolean
    var autoAdvanceDelayMs: Long

    // Mock Test Settings
    var mockTestShowTimer: Boolean
    var mockTestWarnAtMinutes: Int
    var mockTestAutoSubmit: Boolean

    // Display Settings
    var fontSize: Float
    var fontScale: Float
    var enableNightMode: Boolean
    var questionTextSize: Float
    var optionTextSize: Float

    // Data Settings
    var autoSync: Boolean
    var syncOnWifiOnly: Boolean
    var downloadImagesOnWifi: Boolean
    var clearCacheOnExit: Boolean

    // Notifications
    var dailyReminderEnabled: Boolean
    var dailyReminderTime: Long // minutes from midnight
    var streakReminderEnabled: Boolean
    var weeklyReportEnabled: Boolean

    // Privacy
    var analyticsEnabled: Boolean
    var crashReportingEnabled: Boolean

    // Backup
    suspend fun exportData(): String
    suspend fun importData(json: String): Boolean
    suspend fun clearAllData()

    enum class ThemeMode { SYSTEM, LIGHT, DARK }
}