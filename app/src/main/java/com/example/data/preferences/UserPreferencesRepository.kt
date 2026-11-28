package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EducationalContentCatalog
import com.example.data.model.MotivationalMessage
import com.example.data.model.MotivationalMessages
import com.example.data.model.SupportedAppCatalog
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "reels_block_prefs")

data class UserPreferences(
    val isProtectionEnabled: Boolean = true,
    val strictModeEnabled: Boolean = false,
    val enabledPackages: Set<String> = SupportedAppCatalog.defaultEnabledPackageNames,
    val notificationsEnabled: Boolean = true,
    val ongoingStatusNotification: Boolean = true,
    val blockAlertNotification: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val studyModeEnabled: Boolean = true,
    val enabledEducationalCategories: Set<String> = EducationalContentCatalog.defaultEnabledCategoryIds,
    val interruptionScreenEnabled: Boolean = true,
    val lastMotivationalMessageIndex: Int = -1
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
        val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
        val ENABLED_PACKAGES = stringSetPreferencesKey("enabled_packages")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ONGOING_NOTIFICATION = booleanPreferencesKey("ongoing_notification")
        val BLOCK_ALERT_NOTIFICATION = booleanPreferencesKey("block_alert_notification")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STUDY_MODE_ENABLED = booleanPreferencesKey("study_mode_enabled")
        val ENABLED_EDU_CATEGORIES = stringSetPreferencesKey("enabled_edu_categories")
        val INTERRUPTION_SCREEN_ENABLED = booleanPreferencesKey("interruption_screen_enabled")
        val LAST_MESSAGE_INDEX = intPreferencesKey("last_motivational_message_index")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        UserPreferences(
            isProtectionEnabled = prefs[Keys.PROTECTION_ENABLED] ?: true,
            strictModeEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
            enabledPackages = prefs[Keys.ENABLED_PACKAGES] ?: SupportedAppCatalog.defaultEnabledPackageNames,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            ongoingStatusNotification = prefs[Keys.ONGOING_NOTIFICATION] ?: true,
            blockAlertNotification = prefs[Keys.BLOCK_ALERT_NOTIFICATION] ?: true,
            themeMode = themeMode,
            studyModeEnabled = prefs[Keys.STUDY_MODE_ENABLED] ?: true,
            enabledEducationalCategories = prefs[Keys.ENABLED_EDU_CATEGORIES]
                ?: EducationalContentCatalog.defaultEnabledCategoryIds,
            interruptionScreenEnabled = prefs[Keys.INTERRUPTION_SCREEN_ENABLED] ?: true,
            lastMotivationalMessageIndex = prefs[Keys.LAST_MESSAGE_INDEX] ?: -1
        )
    }

    suspend fun setProtectionEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROTECTION_ENABLED] = enabled
        }
    }

    suspend fun setStrictModeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STRICT_MODE_ENABLED] = enabled
        }
    }

    suspend fun setAppPackageGroupEnabled(packageNames: List<String>, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_PACKAGES]
                ?: SupportedAppCatalog.defaultEnabledPackageNames).toMutableSet()
            if (enabled) {
                current.addAll(packageNames)
            } else {
                current.removeAll(packageNames.toSet())
            }
            prefs[Keys.ENABLED_PACKAGES] = current
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setOngoingStatusNotification(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONGOING_NOTIFICATION] = enabled
        }
    }

    suspend fun setBlockAlertNotification(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BLOCK_ALERT_NOTIFICATION] = enabled
        }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun setStudyModeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STUDY_MODE_ENABLED] = enabled
        }
    }

    suspend fun setEducationalCategoryEnabled(categoryId: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_EDU_CATEGORIES]
                ?: EducationalContentCatalog.defaultEnabledCategoryIds).toMutableSet()
            if (enabled) {
                current.add(categoryId)
            } else {
                current.remove(categoryId)
            }
            prefs[Keys.ENABLED_EDU_CATEGORIES] = current
        }
    }

    suspend fun selectAllEducationalCategories() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENABLED_EDU_CATEGORIES] = EducationalContentCatalog.defaultEnabledCategoryIds
        }
    }

    suspend fun setInterruptionScreenEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INTERRUPTION_SCREEN_ENABLED] = enabled
        }
    }

    suspend fun pickAndSaveNextMotivationalMessage(): MotivationalMessage {
        var selected = MotivationalMessages.allMessages.first()
        context.dataStore.edit { prefs ->
            val lastIdx = prefs[Keys.LAST_MESSAGE_INDEX] ?: -1
            selected = MotivationalMessages.pickNextMessage(lastIdx)
            prefs[Keys.LAST_MESSAGE_INDEX] = selected.id
        }
        return selected
    }
}
