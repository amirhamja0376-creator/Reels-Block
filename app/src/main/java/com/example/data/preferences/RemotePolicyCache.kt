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
import com.example.data.model.AppTimeLimitRule
import com.example.data.model.BlockedWebsiteRule
import com.example.data.model.RemoteMotivationalMessage
import com.example.data.model.RestrictedYouTubeChannel
import com.example.data.model.StudyScheduleRule
import com.example.util.DhakaTimeHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.remotePolicyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "reels_block_remote_policy_cache"
)

data class CachedRemotePolicy(
    val activeUid: String = "",
    val accountStatus: String = "active",
    val rememberLogin: Boolean = true,
    val vpnBlockingEnabled: Boolean = false,
    val studyStreakDays: Int = 1,
    val lastStreakDate: String = "",
    val appLimits: Map<String, AppTimeLimitRule> = emptyMap(),
    val blockedWebsites: List<BlockedWebsiteRule> = emptyList(),
    val restrictedYouTubeChannels: List<RestrictedYouTubeChannel> = emptyList(),
    val studySchedules: Map<String, StudyScheduleRule> = emptyMap(),
    val remoteMotivationalMessages: List<RemoteMotivationalMessage> = emptyList(),
    val cachedLimitsDateKey: String = "",
    val warnedLimitAppsDateKey: String = "",
    val warnedLimitAppIds: Set<String> = emptySet()
) {
    val isSuspended: Boolean get() = accountStatus.equals("suspended", ignoreCase = true)
}

/**
 * Local persistent policy cache backed by Jetpack DataStore.
 * Guarantees that remote restrictions, per-app limits, study schedules, and blocked domains
 * keep enforcing seamlessly when the device is offline or restarted.
 */
class RemotePolicyCache(private val context: Context) {

    private object Keys {
        val ACTIVE_UID = stringPreferencesKey("active_uid")
        val ACCOUNT_STATUS = stringPreferencesKey("account_status")
        val REMEMBER_LOGIN = booleanPreferencesKey("remember_login")
        val VPN_BLOCKING_ENABLED = booleanPreferencesKey("vpn_blocking_enabled")
        val STUDY_STREAK_DAYS = intPreferencesKey("study_streak_days")
        val LAST_STREAK_DATE = stringPreferencesKey("last_streak_date")
        val APP_LIMITS_JSON = stringPreferencesKey("app_limits_json")
        val WEBSITES_JSON = stringPreferencesKey("websites_json")
        val YOUTUBE_JSON = stringPreferencesKey("youtube_json")
        val SCHEDULES_JSON = stringPreferencesKey("schedules_json")
        val MESSAGES_JSON = stringPreferencesKey("messages_json")
        val CACHED_LIMITS_DATE_KEY = stringPreferencesKey("cached_limits_date_key")
        val WARNED_LIMIT_DATE = stringPreferencesKey("warned_limit_date")
        val WARNED_LIMIT_APPS = stringSetPreferencesKey("warned_limit_apps")
    }

    val policyFlow: Flow<CachedRemotePolicy> = context.remotePolicyDataStore.data.map { prefs ->
        val today = DhakaTimeHelper.todayDateKey()
        val cachedDate = prefs[Keys.CACHED_LIMITS_DATE_KEY].orEmpty()
        val warnedDate = prefs[Keys.WARNED_LIMIT_DATE].orEmpty()
        val rawLimits = parseLimits(prefs[Keys.APP_LIMITS_JSON])
        // Date-change safety: never carry yesterday's usedMinutes into today's counter!
        val safeLimits = if (cachedDate.isNotEmpty() && cachedDate != today) {
            rawLimits.mapValues { (_, rule) ->
                if (rule.limitType == "date_specific") {
                    AppTimeLimitRule(appId = rule.appId, displayName = rule.displayName, unlimited = true)
                } else {
                    rule.copy(usedMinutes = 0, lastResetDate = today)
                }
            }
        } else {
            rawLimits
        }

        CachedRemotePolicy(
            activeUid = prefs[Keys.ACTIVE_UID].orEmpty(),
            accountStatus = prefs[Keys.ACCOUNT_STATUS] ?: "active",
            rememberLogin = prefs[Keys.REMEMBER_LOGIN] ?: true,
            vpnBlockingEnabled = prefs[Keys.VPN_BLOCKING_ENABLED] ?: false,
            studyStreakDays = prefs[Keys.STUDY_STREAK_DAYS] ?: 1,
            lastStreakDate = prefs[Keys.LAST_STREAK_DATE].orEmpty(),
            appLimits = safeLimits,
            blockedWebsites = parseWebsites(prefs[Keys.WEBSITES_JSON]),
            restrictedYouTubeChannels = parseYouTubeChannels(prefs[Keys.YOUTUBE_JSON]),
            studySchedules = parseSchedules(prefs[Keys.SCHEDULES_JSON]),
            remoteMotivationalMessages = parseMessages(prefs[Keys.MESSAGES_JSON]),
            cachedLimitsDateKey = cachedDate,
            warnedLimitAppsDateKey = warnedDate,
            warnedLimitAppIds = if (warnedDate == today) prefs[Keys.WARNED_LIMIT_APPS] ?: emptySet() else emptySet()
        )
    }

    suspend fun getSnapshot(): CachedRemotePolicy = policyFlow.first()

    suspend fun setRememberLogin(remember: Boolean) {
        context.remotePolicyDataStore.edit { it[Keys.REMEMBER_LOGIN] = remember }
    }

    suspend fun setVpnBlockingEnabled(enabled: Boolean) {
        context.remotePolicyDataStore.edit { it[Keys.VPN_BLOCKING_ENABLED] = enabled }
    }

    suspend fun setActiveUserMeta(uid: String, status: String) {
        context.remotePolicyDataStore.edit {
            it[Keys.ACTIVE_UID] = uid
            it[Keys.ACCOUNT_STATUS] = status
        }
    }

    suspend fun saveAppLimits(dateKey: String, limits: Map<String, AppTimeLimitRule>) {
        val arr = JSONArray()
        limits.values.forEach { rule ->
            arr.put(JSONObject().apply {
                put("appId", rule.appId)
                put("displayName", rule.displayName)
                put("allowedMinutes", rule.allowedMinutes)
                put("usedMinutes", rule.usedMinutes)
                put("unlimited", rule.unlimited)
                put("limitType", rule.limitType)
                put("startTime", rule.startTime)
                put("endTime", rule.endTime)
                put("lastResetDate", rule.lastResetDate)
                put("updatedAt", rule.updatedAt)
            })
        }
        context.remotePolicyDataStore.edit {
            it[Keys.CACHED_LIMITS_DATE_KEY] = dateKey
            it[Keys.APP_LIMITS_JSON] = arr.toString()
        }
    }

    suspend fun saveBlockedWebsites(sites: List<BlockedWebsiteRule>) {
        val arr = JSONArray()
        sites.forEach { site ->
            arr.put(JSONObject().apply {
                put("id", site.id)
                put("domain", site.domain)
                put("mode", site.mode)
                put("dateKey", site.dateKey)
                put("startTime", site.startTime)
                put("endTime", site.endTime)
                put("enabled", site.enabled)
            })
        }
        context.remotePolicyDataStore.edit { it[Keys.WEBSITES_JSON] = arr.toString() }
    }

    suspend fun saveRestrictedYouTubeChannels(channels: List<RestrictedYouTubeChannel>) {
        val arr = JSONArray()
        channels.forEach { ch ->
            arr.put(JSONObject().apply {
                put("id", ch.id)
                put("channelName", ch.channelName)
                put("channelUrl", ch.channelUrl)
                put("channelId", ch.channelId)
                put("reason", ch.reason)
            })
        }
        context.remotePolicyDataStore.edit { it[Keys.YOUTUBE_JSON] = arr.toString() }
    }

    suspend fun saveStudySchedules(schedules: Map<String, StudyScheduleRule>) {
        val arr = JSONArray()
        schedules.values.forEach { s ->
            arr.put(JSONObject().apply {
                put("dateKey", s.dateKey)
                put("title", s.title)
                put("startTime", s.startTime)
                put("endTime", s.endTime)
                put("goalMinutes", s.goalMinutes)
                put("restrictAppsDuringStudy", s.restrictAppsDuringStudy)
                put("enabled", s.enabled)
            })
        }
        context.remotePolicyDataStore.edit { it[Keys.SCHEDULES_JSON] = arr.toString() }
    }

    suspend fun saveMotivationalMessages(messages: List<RemoteMotivationalMessage>) {
        val arr = JSONArray()
        messages.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("text", m.text)
                put("supportingText", m.supportingText)
                put("language", m.language)
                put("active", m.active)
            })
        }
        context.remotePolicyDataStore.edit { it[Keys.MESSAGES_JSON] = arr.toString() }
    }

    suspend fun markAppLimitWarnedToday(appId: String) {
        val today = DhakaTimeHelper.todayDateKey()
        context.remotePolicyDataStore.edit { prefs ->
            val currentDate = prefs[Keys.WARNED_LIMIT_DATE]
            val currentSet = if (currentDate == today) {
                (prefs[Keys.WARNED_LIMIT_APPS] ?: emptySet()).toMutableSet()
            } else {
                mutableSetOf()
            }
            currentSet.add(appId)
            prefs[Keys.WARNED_LIMIT_DATE] = today
            prefs[Keys.WARNED_LIMIT_APPS] = currentSet
        }
    }

    suspend fun recordStudyActivityForStreak() {
        val today = DhakaTimeHelper.todayDateKey()
        val yesterday = DhakaTimeHelper.yesterdayDateKey()
        context.remotePolicyDataStore.edit { prefs ->
            val last = prefs[Keys.LAST_STREAK_DATE].orEmpty()
            val streak = prefs[Keys.STUDY_STREAK_DAYS] ?: 0
            when (last) {
                today -> { /* Already counted today */ }
                yesterday -> {
                    prefs[Keys.STUDY_STREAK_DAYS] = streak + 1
                    prefs[Keys.LAST_STREAK_DATE] = today
                }
                else -> {
                    prefs[Keys.STUDY_STREAK_DAYS] = 1
                    prefs[Keys.LAST_STREAK_DATE] = today
                }
            }
        }
    }

    suspend fun clearOnSignOut() {
        context.remotePolicyDataStore.edit { prefs ->
            val keepRemember = prefs[Keys.REMEMBER_LOGIN] ?: true
            prefs.clear()
            prefs[Keys.REMEMBER_LOGIN] = keepRemember
        }
    }

    fun getActiveBlockedDomainsNow(snapshot: CachedRemotePolicy): Set<String> {
        val today = DhakaTimeHelper.todayDateKey()
        return snapshot.blockedWebsites
            .asSequence()
            .filter { it.enabled && it.domain.isNotBlank() }
            .filter { rule ->
                when (rule.mode) {
                    "permanent" -> true
                    "date_specific" -> rule.dateKey == today &&
                        DhakaTimeHelper.isWithinTimeWindow(rule.startTime, rule.endTime)
                    "scheduled" -> (rule.dateKey.isBlank() || rule.dateKey == today) &&
                        DhakaTimeHelper.isWithinTimeWindow(rule.startTime, rule.endTime)
                    else -> true
                }
            }
            .map { normalizeDomain(it.domain) }
            .filter { it.isNotBlank() }
            .toSet()
    }

    companion object {
        fun normalizeDomain(raw: String): String {
            return raw.trim()
                .lowercase()
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("/")
                .substringBefore("?")
                .trim('.')
        }

        private fun parseLimits(raw: String?): Map<String, AppTimeLimitRule> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val arr = JSONArray(raw)
                val map = mutableMapOf<String, AppTimeLimitRule>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val appId = o.optString("appId")
                    if (appId.isNotBlank()) {
                        map[appId] = AppTimeLimitRule(
                            appId = appId,
                            displayName = o.optString("displayName"),
                            allowedMinutes = o.optInt("allowedMinutes", 0),
                            usedMinutes = o.optInt("usedMinutes", 0),
                            unlimited = o.optBoolean("unlimited", true),
                            limitType = o.optString("limitType", "daily"),
                            startTime = o.optString("startTime"),
                            endTime = o.optString("endTime"),
                            lastResetDate = o.optString("lastResetDate"),
                            updatedAt = o.optLong("updatedAt", 0L)
                        )
                    }
                }
                map
            }.getOrDefault(emptyMap())
        }

        private fun parseWebsites(raw: String?): List<BlockedWebsiteRule> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BlockedWebsiteRule(
                        id = o.optString("id"),
                        domain = o.optString("domain"),
                        mode = o.optString("mode", "permanent"),
                        dateKey = o.optString("dateKey"),
                        startTime = o.optString("startTime"),
                        endTime = o.optString("endTime"),
                        enabled = o.optBoolean("enabled", true)
                    )
                }
            }.getOrDefault(emptyList())
        }

        private fun parseYouTubeChannels(raw: String?): List<RestrictedYouTubeChannel> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RestrictedYouTubeChannel(
                        id = o.optString("id"),
                        channelName = o.optString("channelName"),
                        channelUrl = o.optString("channelUrl"),
                        channelId = o.optString("channelId"),
                        reason = o.optString("reason")
                    )
                }
            }.getOrDefault(emptyList())
        }

        private fun parseSchedules(raw: String?): Map<String, StudyScheduleRule> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val arr = JSONArray(raw)
                val map = mutableMapOf<String, StudyScheduleRule>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dateKey = o.optString("dateKey")
                    if (dateKey.isNotBlank()) {
                        map[dateKey] = StudyScheduleRule(
                            dateKey = dateKey,
                            title = o.optString("title", "Dedicated Study Session"),
                            startTime = o.optString("startTime"),
                            endTime = o.optString("endTime"),
                            goalMinutes = o.optInt("goalMinutes", 60),
                            restrictAppsDuringStudy = o.optBoolean("restrictAppsDuringStudy", true),
                            enabled = o.optBoolean("enabled", true)
                        )
                    }
                }
                map
            }.getOrDefault(emptyMap())
        }

        private fun parseMessages(raw: String?): List<RemoteMotivationalMessage> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RemoteMotivationalMessage(
                        id = o.optString("id"),
                        text = o.optString("text"),
                        supportingText = o.optString("supportingText"),
                        language = o.optString("language", "bn"),
                        active = o.optBoolean("active", true)
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
