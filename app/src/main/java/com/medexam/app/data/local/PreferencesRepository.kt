package com.medexam.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.medexam.app.domain.ExamType
import com.medexam.app.domain.FontSizeScale
import com.medexam.app.domain.ThemeMode
import com.medexam.app.domain.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.medExamDataStore by preferencesDataStore(name = "medexam_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val TARGET_EXAM = stringPreferencesKey("target_exam")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val COUNTDOWN_DAYS = intPreferencesKey("countdown_days")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUND = booleanPreferencesKey("sound_enabled")
        val GITHUB_OWNER = stringPreferencesKey("github_owner")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val GITHUB_BRANCH = stringPreferencesKey("github_branch")
        val LIBRARY_VERSION = stringPreferencesKey("library_version")
        val LAST_SYNCED = stringPreferencesKey("last_synced_label")
        val ENABLE_PRERELEASE_UPDATES = booleanPreferencesKey("enable_prerelease_updates")
    }

    val preferencesFlow: Flow<UserPreferences> = context.medExamDataStore.data.map { prefs ->
        UserPreferences(
            targetExam = ExamType.entries.firstOrNull { it.name == prefs[Keys.TARGET_EXAM] }
                ?: ExamType.NEET_PG,
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            fontSizeScale = FontSizeScale.entries.firstOrNull { it.name == prefs[Keys.FONT_SCALE] }
                ?: FontSizeScale.M,
            dailyGoalQuestions = prefs[Keys.DAILY_GOAL] ?: 75,
            streakDays = prefs[Keys.STREAK_DAYS] ?: 1,
            examCountdownDays = prefs[Keys.COUNTDOWN_DAYS] ?: 84,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            soundEnabled = prefs[Keys.SOUND] ?: true,
            githubOwner = prefs[Keys.GITHUB_OWNER] ?: "DelightReza",
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "MedExam",
            githubBranch = prefs[Keys.GITHUB_BRANCH] ?: "main",
            libraryVersion = prefs[Keys.LIBRARY_VERSION] ?: "Not synced",
            lastSyncedLabel = prefs[Keys.LAST_SYNCED] ?: "Not synced yet",
            enablePrereleaseUpdates = prefs[Keys.ENABLE_PRERELEASE_UPDATES] ?: false
        )
    }

    suspend fun setTargetExam(exam: ExamType) {
        context.medExamDataStore.edit { it[Keys.TARGET_EXAM] = exam.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.medExamDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.medExamDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setFontSizeScale(scale: FontSizeScale) {
        context.medExamDataStore.edit { it[Keys.FONT_SCALE] = scale.name }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.medExamDataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(25, 300) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.medExamDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.medExamDataStore.edit { it[Keys.SOUND] = enabled }
    }

    suspend fun setGitHubRepoConfig(owner: String, repo: String, branch: String) {
        context.medExamDataStore.edit {
            it[Keys.GITHUB_OWNER] = owner.trim().ifBlank { "DelightReza" }
            it[Keys.GITHUB_REPO] = repo.trim().ifBlank { "MedExam" }
            it[Keys.GITHUB_BRANCH] = branch.trim().ifBlank { "main" }
        }
    }

    suspend fun updateSyncMetadata(version: String, label: String) {
        context.medExamDataStore.edit {
            it[Keys.LIBRARY_VERSION] = version
            it[Keys.LAST_SYNCED] = label
        }
    }

    suspend fun setEnablePrereleaseUpdates(enabled: Boolean) {
        context.medExamDataStore.edit { it[Keys.ENABLE_PRERELEASE_UPDATES] = enabled }
    }
}
