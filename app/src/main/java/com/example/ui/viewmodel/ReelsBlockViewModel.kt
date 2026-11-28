package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.BlockEventEntity
import com.example.data.db.DailyBlockSummary
import com.example.data.db.ReelsBlockDatabase
import com.example.data.model.EducationalCategory
import com.example.data.model.EducationalContentCatalog
import com.example.data.model.SupportedApp
import com.example.data.model.SupportedAppCatalog
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ReelsBlockRepository
import com.example.service.ReelsBlockerAccessibilityService
import com.example.ui.InterruptionActivity
import com.example.ui.theme.ThemeMode
import com.example.util.PermissionChecker
import com.example.util.PermissionStatus
import com.example.util.ProtectionNotificationManager
import com.example.util.UsageStatsHelper
import com.example.util.UsageStatsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class EffectiveProtectionState {
    ACTIVE,
    SERVICE_INACTIVE,
    PAUSED
}

data class DailyChartPoint(
    val dateKey: String,
    val dayLabel: String,
    val blockedCount: Int,
    val studyFocusUnits: Int = 0
)

data class SupportedAppUiItem(
    val app: SupportedApp,
    val isEnabled: Boolean,
    val isInstalled: Boolean
)

data class EducationalCategoryUiItem(
    val category: EducationalCategory,
    val isEnabled: Boolean
)

data class ReelsBlockUiState(
    val preferences: UserPreferences = UserPreferences(),
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val effectiveProtectionState: EffectiveProtectionState = EffectiveProtectionState.SERVICE_INACTIVE,
    val totalBlockedCount: Int = 0,
    val todayBlockedCount: Int = 0,
    val totalMotivationalMessagesShown: Int = 0,
    val todayMotivationalMessagesShown: Int = 0,
    val todayStudyMinutes: Int = 0,
    val todayEducationalAllowedCount: Int = 0,
    val weeklyChart: List<DailyChartPoint> = emptyList(),
    val recentEvents: List<BlockEventEntity> = emptyList(),
    val usageStats: UsageStatsResult = UsageStatsResult.PermissionRequired,
    val supportedApps: List<SupportedAppUiItem> = emptyList(),
    val educationalCategories: List<EducationalCategoryUiItem> = emptyList(),
    val installedAppIds: Set<String> = emptySet(),
    val showServiceSetupPrompt: Boolean = false
) {
    val enabledAppsCount: Int
        get() = supportedApps.count { it.isEnabled }

    val enabledEducationalCategoriesCount: Int
        get() = educationalCategories.count { it.isEnabled }

    val readyPermissionsCount: Int
        get() = listOf(
            permissionStatus.isAccessibilityActive,
            permissionStatus.notificationsGranted,
            permissionStatus.usageAccessGranted
        ).count { it }

    val dailyProtectionActivityCount: Int
        get() = todayBlockedCount + todayEducationalAllowedCount
}

class ReelsBlockViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = UserPreferencesRepository(appContext)
    private val blockRepo = run {
        val db = ReelsBlockDatabase.getInstance(appContext)
        ReelsBlockRepository(db.blockEventDao(), db.productivityEventDao())
    }

    private val _permissionStatus = MutableStateFlow(PermissionChecker.checkAll(appContext))
    private val _usageStats = MutableStateFlow<UsageStatsResult>(UsageStatsResult.PermissionRequired)
    private val _installedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _showServiceSetupPrompt = MutableStateFlow(false)

    private data class SystemSnapshot(
        val permissions: PermissionStatus,
        val serviceConnected: Boolean,
        val usage: UsageStatsResult,
        val installedIds: Set<String>,
        val showSetupPrompt: Boolean
    )

    private data class BlockStatsSnapshot(
        val totalBlocked: Int,
        val todayBlocked: Int,
        val sevenDaysBlocked: List<DailyBlockSummary>,
        val recentEvents: List<BlockEventEntity>
    )

    private data class ProductivitySnapshot(
        val totalMotivational: Int,
        val todayMotivational: Int,
        val todayStudyMinutes: Int,
        val todayEducationalAllowed: Int,
        val weeklyStudyMinutes: List<DailyBlockSummary>,
        val weeklyEducationalAllowed: List<DailyBlockSummary>
    )

    private val systemSnapshotFlow = combine(
        _permissionStatus,
        ReelsBlockerAccessibilityService.isConnected,
        _usageStats,
        _installedIds,
        _showServiceSetupPrompt
    ) { perms, connected, usage, installed, showPrompt ->
        SystemSnapshot(
            permissions = perms.copy(accessibilityServiceConnected = connected),
            serviceConnected = connected,
            usage = usage,
            installedIds = installed,
            showSetupPrompt = showPrompt
        )
    }

    private val blockStatsFlow = combine(
        blockRepo.observeTotalBlockedCount(),
        blockRepo.observeTodayBlockedCount(),
        blockRepo.observeLastSevenDays(),
        blockRepo.observeRecentEvents(12)
    ) { total, today, sevenDays, recent ->
        BlockStatsSnapshot(total, today, sevenDays, recent)
    }

    private val productivityFlow = combine(
        blockRepo.observeTotalMotivationalMessages() ?: flowOf(0),
        blockRepo.observeTodayMotivationalMessages() ?: flowOf(0),
        blockRepo.observeTodayStudyMinutes() ?: flowOf(0),
        blockRepo.observeTodayEducationalAllowedCount() ?: flowOf(0),
        combine(
            blockRepo.observeLastSevenDaysStudyMinutes() ?: flowOf(emptyList()),
            blockRepo.observeLastSevenDaysEducationalAllowed() ?: flowOf(emptyList())
        ) { studyMins, eduAllowed -> studyMins to eduAllowed }
    ) { totalMot, todayMot, studyMins, eduAllowed, weeklyPair ->
        ProductivitySnapshot(
            totalMotivational = totalMot,
            todayMotivational = todayMot,
            todayStudyMinutes = studyMins,
            todayEducationalAllowed = eduAllowed,
            weeklyStudyMinutes = weeklyPair.first,
            weeklyEducationalAllowed = weeklyPair.second
        )
    }

    val uiState: StateFlow<ReelsBlockUiState> = combine(
        prefsRepo.userPreferences,
        systemSnapshotFlow,
        blockStatsFlow,
        productivityFlow
    ) { prefs, sys, stats, prod ->
        val perms = sys.permissions
        val effectiveState = when {
            !prefs.isProtectionEnabled -> EffectiveProtectionState.PAUSED
            perms.isAccessibilityActive -> EffectiveProtectionState.ACTIVE
            else -> EffectiveProtectionState.SERVICE_INACTIVE
        }

        val countsByDate = stats.sevenDaysBlocked.associate { it.dateKey to it.count }
        val studyMinsByDate = prod.weeklyStudyMinutes.associate { it.dateKey to it.count }
        val eduAllowedByDate = prod.weeklyEducationalAllowed.associate { it.dateKey to it.count }

        val chart = ReelsBlockRepository.lastSevenDateKeys().map { key ->
            DailyChartPoint(
                dateKey = key,
                dayLabel = ReelsBlockRepository.shortDayLabel(key),
                blockedCount = countsByDate[key] ?: 0,
                studyFocusUnits = (studyMinsByDate[key] ?: 0) + (eduAllowedByDate[key] ?: 0)
            )
        }

        val appItems = SupportedAppCatalog.allApps.map { app ->
            SupportedAppUiItem(
                app = app,
                isEnabled = app.packageNames.any { it in prefs.enabledPackages },
                isInstalled = app.id in sys.installedIds
            )
        }

        val eduCategories = EducationalContentCatalog.allowedCategories.map { cat ->
            EducationalCategoryUiItem(
                category = cat,
                isEnabled = cat.id in prefs.enabledEducationalCategories
            )
        }

        ReelsBlockUiState(
            preferences = prefs,
            permissionStatus = perms,
            effectiveProtectionState = effectiveState,
            totalBlockedCount = stats.totalBlocked,
            todayBlockedCount = stats.todayBlocked,
            totalMotivationalMessagesShown = prod.totalMotivational,
            todayMotivationalMessagesShown = prod.todayMotivational,
            todayStudyMinutes = prod.todayStudyMinutes,
            todayEducationalAllowedCount = prod.todayEducationalAllowed,
            weeklyChart = chart,
            recentEvents = stats.recentEvents,
            usageStats = sys.usage,
            supportedApps = appItems,
            educationalCategories = eduCategories,
            installedAppIds = sys.installedIds,
            showServiceSetupPrompt = sys.showSetupPrompt
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReelsBlockUiState()
    )

    init {
        ProtectionNotificationManager.ensureChannels(appContext)
        refreshSystemStatus()
    }

    fun refreshSystemStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val perms = PermissionChecker.checkAll(appContext)
            _permissionStatus.value = perms
            _installedIds.value = SupportedAppCatalog.allApps
                .filter { PermissionChecker.isAppInstalled(appContext, it) }
                .map { it.id }
                .toSet()
            _usageStats.value = UsageStatsHelper.queryTodaySocialUsage(appContext)
        }
    }

    fun toggleProtection(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setProtectionEnabled(enabled)
            val current = uiState.value
            val serviceActive = PermissionChecker.checkAll(appContext).isAccessibilityActive
            if (enabled && !serviceActive) {
                _showServiceSetupPrompt.value = true
            }
            ProtectionNotificationManager.syncProtectionStatusNotification(
                context = appContext,
                isProtectionEnabled = enabled,
                isServiceActive = serviceActive,
                enabledAppCount = current.enabledAppsCount,
                notificationsEnabled = current.preferences.notificationsEnabled,
                ongoingStatusEnabled = current.preferences.ongoingStatusNotification,
                explicitToggleAction = true
            )
        }
    }

    fun dismissServiceSetupPrompt() {
        _showServiceSetupPrompt.value = false
    }

    fun openAccessibilitySettings() {
        _showServiceSetupPrompt.value = false
        PermissionChecker.openAccessibilitySettings(appContext)
    }

    fun openUsageAccessSettings() {
        PermissionChecker.openUsageAccessSettings(appContext)
    }

    fun openNotificationSettings() {
        PermissionChecker.openAppNotificationSettings(appContext)
    }

    fun openBatterySettings() {
        PermissionChecker.openBatteryOptimizationSettings(appContext)
    }

    fun toggleSupportedApp(app: SupportedApp, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAppPackageGroupEnabled(app.packageNames, enabled)
        }
    }

    fun setStrictMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setStrictModeEnabled(enabled)
        }
    }

    fun setStudyModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setStudyModeEnabled(enabled)
        }
    }

    fun toggleEducationalCategory(categoryId: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setEducationalCategoryEnabled(categoryId, enabled)
        }
    }

    fun selectAllEducationalCategories() {
        viewModelScope.launch {
            prefsRepo.selectAllEducationalCategories()
        }
    }

    fun setInterruptionScreenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setInterruptionScreenEnabled(enabled)
        }
    }

    fun logStudyFocusSession(minutes: Int) {
        viewModelScope.launch {
            blockRepo.recordStudySessionMinutes(minutes, "Dedicated Study Session")
        }
    }

    fun openInterruptionPreview() {
        viewModelScope.launch {
            val message = prefsRepo.pickAndSaveNextMotivationalMessage()
            blockRepo.recordMotivationalMessageShown("preview", "Study Reminder")
            val intent = InterruptionActivity.createIntent(
                context = appContext,
                messageId = message.id,
                blockedSource = "Study Focus Reminder",
                reasonTitle = "Study Mode Active",
                fromAppBlock = false
            )
            appContext.startActivity(intent)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationsEnabled(enabled)
            val state = uiState.value
            ProtectionNotificationManager.syncProtectionStatusNotification(
                context = appContext,
                isProtectionEnabled = state.preferences.isProtectionEnabled,
                isServiceActive = state.permissionStatus.isAccessibilityActive,
                enabledAppCount = state.enabledAppsCount,
                notificationsEnabled = enabled,
                ongoingStatusEnabled = state.preferences.ongoingStatusNotification
            )
        }
    }

    fun setOngoingStatusNotification(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOngoingStatusNotification(enabled)
            val state = uiState.value
            ProtectionNotificationManager.syncProtectionStatusNotification(
                context = appContext,
                isProtectionEnabled = state.preferences.isProtectionEnabled,
                isServiceActive = state.permissionStatus.isAccessibilityActive,
                enabledAppCount = state.enabledAppsCount,
                notificationsEnabled = state.preferences.notificationsEnabled,
                ongoingStatusEnabled = enabled
            )
        }
    }

    fun setBlockAlertNotification(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBlockAlertNotification(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun clearBlockHistory() {
        viewModelScope.launch {
            blockRepo.clearHistory()
        }
    }
}
