package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.academyDataStore: DataStore<Preferences> by preferencesDataStore(name = "pg_academy_prefs")

data class UserPrefs(
    val languageCode: String = "en",
    val darkTheme: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val notifyReminders: Boolean = true,
    val notifyAttendance: Boolean = true,
    val notifyReports: Boolean = true,
    val notifyAnnouncements: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val NOTIFY_REMINDERS = booleanPreferencesKey("notify_reminders")
        val NOTIFY_ATTENDANCE = booleanPreferencesKey("notify_attendance")
        val NOTIFY_REPORTS = booleanPreferencesKey("notify_reports")
        val NOTIFY_ANNOUNCEMENTS = booleanPreferencesKey("notify_announcements")
    }

    val prefsFlow: Flow<UserPrefs> = context.academyDataStore.data.map { p ->
        UserPrefs(
            languageCode = p[Keys.LANGUAGE] ?: "en",
            darkTheme = p[Keys.DARK_THEME] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            notifyReminders = p[Keys.NOTIFY_REMINDERS] ?: true,
            notifyAttendance = p[Keys.NOTIFY_ATTENDANCE] ?: true,
            notifyReports = p[Keys.NOTIFY_REPORTS] ?: true,
            notifyAnnouncements = p[Keys.NOTIFY_ANNOUNCEMENTS] ?: true
        )
    }

    suspend fun setLanguage(code: String) {
        context.academyDataStore.edit { it[Keys.LANGUAGE] = if (code == "mr") "mr" else "en" }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.academyDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.academyDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setNotificationPrefs(
        reminders: Boolean,
        attendance: Boolean,
        reports: Boolean,
        announcements: Boolean
    ) {
        context.academyDataStore.edit {
            it[Keys.NOTIFY_REMINDERS] = reminders
            it[Keys.NOTIFY_ATTENDANCE] = attendance
            it[Keys.NOTIFY_REPORTS] = reports
            it[Keys.NOTIFY_ANNOUNCEMENTS] = announcements
        }
    }
}
