package com.medexam.app.data.local.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.mutations
import androidx.datastore.preferences.core.preferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.rxjava2.RxPreferenceDataStoreBuilder
import androidx.datastore.preferences.rxjava2.multiProcessDataStore
import com.medexam.app.domain.repository.SettingsRepository
import io.reactivex.rxjava3.core.Flowable
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.kotlin.subscribeBy
import io.reactivex.rxjava3.schedulers.Schedulers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val context: Context
) : SettingsRepository {

    private val dataStore = multiProcessDataStore(
        context = context,
        name = "settings",
        migrations = emptyList()
    )

    // Keys
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_SHOW_EXPLANATION = booleanPreferencesKey("show_explanation_immediately")
    private val KEY_SHOW_CONFIDENCE = booleanPreferencesKey("show_confidence_indicator")
    private val KEY_ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
    private val KEY_ENABLE_SOUND = booleanPreferencesKey("enable_sound")
    private val KEY_AUTO_ADVANCE = booleanPreferencesKey("auto_advance")
    private val KEY_AUTO_ADVANCE_DELAY = longPreferencesKey("auto_advance_delay_ms")

    private val KEY_MOCK_SHOW_TIMER = booleanPreferencesKey("mock_show_timer")
    private val KEY_MOCK_WARN_AT = intPreferencesKey("mock_warn_at_minutes")
    private val KEY_MOCK_AUTO_SUBMIT = booleanPreferencesKey("mock_auto_submit")

    private val KEY_FONT_SIZE = floatPreferencesKey("font_size")
    private val KEY_FONT_SCALE = floatPreferencesKey("font_scale")
    private val KEY_NIGHT_MODE = booleanPreferencesKey("enable_night_mode")
    private val KEY_QUESTION_TEXT_SIZE = floatPreferencesKey("question_text_size")
    private val KEY_OPTION_TEXT_SIZE = floatPreferencesKey("option_text_size")

    private val KEY_AUTO_SYNC = booleanPreferencesKey("auto_sync")
    private val KEY_SYNC_WIFI_ONLY = booleanPreferencesKey("sync_on_wifi_only")
    private val KEY_DOWNLOAD_IMAGES_WIFI = booleanPreferencesKey("download_images_on_wifi")
    private val KEY_CLEAR_CACHE_EXIT = booleanPreferencesKey("clear_cache_on_exit")

    private val KEY_DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
    private val KEY_DAILY_REMINDER_TIME = longPreferencesKey("daily_reminder_time")
    private val KEY_STREAK_REMINDER = booleanPreferencesKey("streak_reminder_enabled")
    private val KEY_WEEKLY_REPORT = booleanPreferencesKey("weekly_report_enabled")

    private val KEY_ANALYTICS = booleanPreferencesKey("analytics_enabled")
    private val KEY_CRASH_REPORTING = booleanPreferencesKey("crash_reporting_enabled")

    // In-memory state flows for reactive UI
    private val _themeMode = MutableStateFlow(SettingsRepository.ThemeMode.SYSTEM)
    override val observeThemeMode: Flow<SettingsRepository.ThemeMode> = _themeMode.asStateFlow()

    private val _showExplanationImmediately = MutableStateFlow(true)
    override var showExplanationImmediately: Boolean
        get() = _showExplanationImmediately.value
        set(value) { _showExplanationImmediately.value = value; saveBool(KEY_SHOW_EXPLANATION, value) }

    private val _showConfidenceIndicator = MutableStateFlow(true)
    override var showConfidenceIndicator: Boolean
        get() = _showConfidenceIndicator.value
        set(value) { _showConfidenceIndicator.value = value; saveBool(KEY_SHOW_CONFIDENCE, value) }

    private val _enableHaptics = MutableStateFlow(true)
    override var enableHaptics: Boolean
        get() = _enableHaptics.value
        set(value) { _enableHaptics.value = value; saveBool(KEY_ENABLE_HAPTICS, value) }

    private val _enableSound = MutableStateFlow(true)
    override var enableSound: Boolean
        get() = _enableSound.value
        set(value) { _enableSound.value = value; saveBool(KEY_ENABLE_SOUND, value) }

    private val _autoAdvance = MutableStateFlow(false)
    override var autoAdvance: Boolean
        get() = _autoAdvance.value
        set(value) { _autoAdvance.value = value; saveBool(KEY_AUTO_ADVANCE, value) }

    private val _autoAdvanceDelayMs = MutableStateFlow(3000L)
    override var autoAdvanceDelayMs: Long
        get() = _autoAdvanceDelayMs.value
        set(value) { _autoAdvanceDelayMs.value = value; saveLong(KEY_AUTO_ADVANCE_DELAY, value) }

    private val _mockTestShowTimer = MutableStateFlow(true)
    override var mockTestShowTimer: Boolean
        get() = _mockTestShowTimer.value
        set(value) { _mockTestShowTimer.value = value; saveBool(KEY_MOCK_SHOW_TIMER, value) }

    private val _mockTestWarnAtMinutes = MutableStateFlow(10)
    override var mockTestWarnAtMinutes: Int
        get() = _mockTestWarnAtMinutes.value
        set(value) { _mockTestWarnAtMinutes.value = value; saveInt(KEY_MOCK_WARN_AT, value) }

    private val _mockTestAutoSubmit = MutableStateFlow(true)
    override var mockTestAutoSubmit: Boolean
        get() = _mockTestAutoSubmit.value
        set(value) { _mockTestAutoSubmit.value = value; saveBool(KEY_MOCK_AUTO_SUBMIT, value) }

    private val _fontSize = MutableStateFlow(16f)
    override var fontSize: Float
        get() = _fontSize.value
        set(value) { _fontSize.value = value; saveFloat(KEY_FONT_SIZE, value) }

    private val _fontScale = MutableStateFlow(1.0f)
    override var fontScale: Float
        get() = _fontScale.value
        set(value) { _fontScale.value = value; saveFloat(KEY_FONT_SCALE, value) }

    private val _enableNightMode = MutableStateFlow(false)
    override var enableNightMode: Boolean
        get() = _enableNightMode.value
        set(value) { _enableNightMode.value = value; saveBool(KEY_NIGHT_MODE, value) }

    private val _questionTextSize = MutableStateFlow(16f)
    override var questionTextSize: Float
        get() = _questionTextSize.value
        set(value) { _questionTextSize.value = value; saveFloat(KEY_QUESTION_TEXT_SIZE, value) }

    private val _optionTextSize = MutableStateFlow(14f)
    override var optionTextSize: Float
        get() = _optionTextSize.value
        set(value) { _optionTextSize.value = value; saveFloat(KEY_OPTION_TEXT_SIZE, value) }

    private val _autoSync = MutableStateFlow(true)
    override var autoSync: Boolean
        get() = _autoSync.value
        set(value) { _autoSync.value = value; saveBool(KEY_AUTO_SYNC, value) }

    private val _syncOnWifiOnly = MutableStateFlow(true)
    override var syncOnWifiOnly: Boolean
        get() = _syncOnWifiOnly.value
        set(value) { _syncOnWifiOnly.value = value; saveBool(KEY_SYNC_WIFI_ONLY, value) }

    private val _downloadImagesOnWifi = MutableStateFlow(true)
    override var downloadImagesOnWifi: Boolean
        get() = _downloadImagesOnWifi.value
        set(value) { _downloadImagesOnWifi.value = value; saveBool(KEY_DOWNLOAD_IMAGES_WIFI, value) }

    private val _clearCacheOnExit = MutableStateFlow(false)
    override var clearCacheOnExit: Boolean
        get() = _clearCacheOnExit.value
        set(value) { _clearCacheOnExit.value = value; saveBool(KEY_CLEAR_CACHE_EXIT, value) }

    private val _dailyReminderEnabled = MutableStateFlow(false)
    override var dailyReminderEnabled: Boolean
        get() = _dailyReminderEnabled.value
        set(value) { _dailyReminderEnabled.value = value; saveBool(KEY_DAILY_REMINDER_ENABLED, value) }

    private val _dailyReminderTime = MutableStateFlow(9 * 60L) // 9:00 AM in minutes
    override var dailyReminderTime: Long
        get() = _dailyReminderTime.value
        set(value) { _dailyReminderTime.value = value; saveLong(KEY_DAILY_REMINDER_TIME, value) }

    private val _streakReminderEnabled = MutableStateFlow(true)
    override var streakReminderEnabled: Boolean
        get() = _streakReminderEnabled.value
        set(value) { _streakReminderEnabled.value = value; saveBool(KEY_STREAK_REMINDER, value) }

    private val _weeklyReportEnabled = MutableStateFlow(true)
    override var weeklyReportEnabled: Boolean
        get() = _weeklyReportEnabled.value
        set(value) { _weeklyReportEnabled.value = value; saveBool(KEY_WEEKLY_REPORT, value) }

    private val _analyticsEnabled = MutableStateFlow(true)
    override var analyticsEnabled: Boolean
        get() = _analyticsEnabled.value
        set(value) { _analyticsEnabled.value = value; saveBool(KEY_ANALYTICS, value) }

    private val _crashReportingEnabled = MutableStateFlow(true)
    override var crashReportingEnabled: Boolean
        get() = _crashReportingEnabled.value
        set(value) { _crashReportingEnabled.value = value; saveBool(KEY_CRASH_REPORTING, value) }

    // Theme mode is special - stored as string
    override var themeMode: SettingsRepository.ThemeMode
        get() = _themeMode.value
        set(value) {
            _themeMode.value = value
            saveString(KEY_THEME_MODE, value.name)
        }

    init {
        loadAllSettings()
    }

    private fun loadAllSettings() {
        CoroutineScope(Dispatchers.IO).launch {
            // Load theme mode
            dataStore.data
                .map { prefs -> prefs[KEY_THEME_MODE] ?: "SYSTEM" }
                .firstOrNull()
                .subscribeBy(
                    onSuccess = { modeStr ->
                        val mode = SettingsRepository.ThemeMode.valueOf(modeStr)
                        _themeMode.value = mode
                    },
                    onError = { _themeMode.value = SettingsRepository.ThemeMode.SYSTEM }
                )

            // Load all other settings
            loadSetting(KEY_SHOW_EXPLANATION, true) { _showExplanationImmediately.value = it }
            loadSetting(KEY_SHOW_CONFIDENCE, true) { _showConfidenceIndicator.value = it }
            loadSetting(KEY_ENABLE_HAPTICS, true) { _enableHaptics.value = it }
            loadSetting(KEY_ENABLE_SOUND, true) { _enableSound.value = it }
            loadSetting(KEY_AUTO_ADVANCE, false) { _autoAdvance.value = it }
            loadSetting(KEY_AUTO_ADVANCE_DELAY, 3000L) { _autoAdvanceDelayMs.value = it }
            loadSetting(KEY_MOCK_SHOW_TIMER, true) { _mockTestShowTimer.value = it }
            loadSetting(KEY_MOCK_WARN_AT, 10) { _mockTestWarnAtMinutes.value = it }
            loadSetting(KEY_MOCK_AUTO_SUBMIT, true) { _mockTestAutoSubmit.value = it }
            loadSetting(KEY_FONT_SIZE, 16f) { _fontSize.value = it }
            loadSetting(KEY_FONT_SCALE, 1.0f) { _fontScale.value = it }
            loadSetting(KEY_NIGHT_MODE, false) { _enableNightMode.value = it }
            loadSetting(KEY_QUESTION_TEXT_SIZE, 16f) { _questionTextSize.value = it }
            loadSetting(KEY_OPTION_TEXT_SIZE, 14f) { _optionTextSize.value = it }
            loadSetting(KEY_AUTO_SYNC, true) { _autoSync.value = it }
            loadSetting(KEY_SYNC_WIFI_ONLY, true) { _syncOnWifiOnly.value = it }
            loadSetting(KEY_DOWNLOAD_IMAGES_WIFI, true) { _downloadImagesOnWifi.value = it }
            loadSetting(KEY_CLEAR_CACHE_EXIT, false) { _clearCacheOnExit.value = it }
            loadSetting(KEY_DAILY_REMINDER_ENABLED, false) { _dailyReminderEnabled.value = it }
            loadSetting(KEY_DAILY_REMINDER_TIME, 9 * 60L) { _dailyReminderTime.value = it }
            loadSetting(KEY_STREAK_REMINDER, true) { _streakReminderEnabled.value = it }
            loadSetting(KEY_WEEKLY_REPORT, true) { _weeklyReportEnabled.value = it }
            loadSetting(KEY_ANALYTICS, true) { _analyticsEnabled.value = it }
            loadSetting(KEY_CRASH_REPORTING, true) { _crashReportingEnabled.value = it }
        }
    }

    private fun <T> loadSetting(key: androidx.datastore.preferences.core.Preferences.Key<T>, defaultValue: T, onLoad: (T) -> Unit) {
        dataStore.data
            .map { prefs -> prefs[key] ?: defaultValue }
            .firstOrNull()
            .subscribeBy(
                onSuccess = onLoad,
                onError = { onLoad(defaultValue) }
            )
    }

    private fun saveBool(key: androidx.datastore.preferences.core.Preferences.Key<Boolean>, value: Boolean) {
        dataStore.updateDataAsync { it.mutations.set(key, value) }
    }

    private fun saveInt(key: androidx.datastore.preferences.core.Preferences.Key<Int>, value: Int) {
        dataStore.updateDataAsync { it.mutations.set(key, value) }
    }

    private fun saveLong(key: androidx.datastore.preferences.core.Preferences.Key<Long>, value: Long) {
        dataStore.updateDataAsync { it.mutations.set(key, value) }
    }

    private fun saveFloat(key: androidx.datastore.preferences.core.Preferences.Key<Float>, value: Float) {
        dataStore.updateDataAsync { it.mutations.set(key, value) }
    }

    private fun saveString(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: String) {
        dataStore.updateDataAsync { it.mutations.set(key, value) }
    }

    override suspend fun exportData(): String {
        val json = Json { prettyPrint = true }
        val data = mapOf(
            "themeMode" to themeMode.name,
            "showExplanationImmediately" to showExplanationImmediately,
            "showConfidenceIndicator" to showConfidenceIndicator,
            "enableHaptics" to enableHaptics,
            "enableSound" to enableSound,
            "autoAdvance" to autoAdvance,
            "autoAdvanceDelayMs" to autoAdvanceDelayMs,
            "mockTestShowTimer" to mockTestShowTimer,
            "mockTestWarnAtMinutes" to mockTestWarnAtMinutes,
            "mockTestAutoSubmit" to mockTestAutoSubmit,
            "fontSize" to fontSize,
            "fontScale" to fontScale,
            "enableNightMode" to enableNightMode,
            "questionTextSize" to questionTextSize,
            "optionTextSize" to optionTextSize,
            "autoSync" to autoSync,
            "syncOnWifiOnly" to syncOnWifiOnly,
            "downloadImagesOnWifi" to downloadImagesOnWifi,
            "clearCacheOnExit" to clearCacheOnExit,
            "dailyReminderEnabled" to dailyReminderEnabled,
            "dailyReminderTime" to dailyReminderTime,
            "streakReminderEnabled" to streakReminderEnabled,
            "weeklyReportEnabled" to weeklyReportEnabled,
            "analyticsEnabled" to analyticsEnabled,
            "crashReportingEnabled" to crashReportingEnabled
        )
        return json.encodeToString(data)
    }

    override suspend fun importData(jsonStr: String): Boolean {
        return try {
            val json = Json { ignoreUnknownKeys = true }
            val data = json.decodeFromString<Map<String, Any>>(jsonStr)

            data["themeMode"]?.let { themeMode = SettingsRepository.ThemeMode.valueOf(it.toString()) }
            data["showExplanationImmediately"]?.let { showExplanationImmediately = it.toString().toBoolean() }
            data["showConfidenceIndicator"]?.let { showConfidenceIndicator = it.toString().toBoolean() }
            data["enableHaptics"]?.let { enableHaptics = it.toString().toBoolean() }
            data["enableSound"]?.let { enableSound = it.toString().toBoolean() }
            data["autoAdvance"]?.let { autoAdvance = it.toString().toBoolean() }
            data["autoAdvanceDelayMs"]?.let { autoAdvanceDelayMs = it.toString().toLong() }
            data["mockTestShowTimer"]?.let { mockTestShowTimer = it.toString().toBoolean() }
            data["mockTestWarnAtMinutes"]?.let { mockTestWarnAtMinutes = it.toString().toInt() }
            data["mockTestAutoSubmit"]?.let { mockTestAutoSubmit = it.toString().toBoolean() }
            data["fontSize"]?.let { fontSize = it.toString().toFloat() }
            data["fontScale"]?.let { fontScale = it.toString().toFloat() }
            data["enableNightMode"]?.let { enableNightMode = it.toString().toBoolean() }
            data["questionTextSize"]?.let { questionTextSize = it.toString().toFloat() }
            data["optionTextSize"]?.let { optionTextSize = it.toString().toFloat() }
            data["autoSync"]?.let { autoSync = it.toString().toBoolean() }
            data["syncOnWifiOnly"]?.let { syncOnWifiOnly = it.toString().toBoolean() }
            data["downloadImagesOnWifi"]?.let { downloadImagesOnWifi = it.toString().toBoolean() }
            data["clearCacheOnExit"]?.let { clearCacheOnExit = it.toString().toBoolean() }
            data["dailyReminderEnabled"]?.let { dailyReminderEnabled = it.toString().toBoolean() }
            data["dailyReminderTime"]?.let { dailyReminderTime = it.toString().toLong() }
            data["streakReminderEnabled"]?.let { streakReminderEnabled = it.toString().toBoolean() }
            data["weeklyReportEnabled"]?.let { weeklyReportEnabled = it.toString().toBoolean() }
            data["analyticsEnabled"]?.let { analyticsEnabled = it.toString().toBoolean() }
            data["crashReportingEnabled"]?.let { crashReportingEnabled = it.toString().toBoolean() }

            true
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun clearAllData() {
        dataStore.updateDataAsync { it.clear() }
        loadAllSettings()
    }
}