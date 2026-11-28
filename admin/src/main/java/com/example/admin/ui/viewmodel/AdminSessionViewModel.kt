package com.example.admin.ui.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.admin.AdminApp
import com.example.admin.data.AdminAuthRepository
import com.example.admin.data.AdminDatabaseRepository
import com.example.admin.data.AdminNotificationPayload
import com.example.admin.data.AppTimeLimitRule
import com.example.admin.data.BlockedWebsiteRule
import com.example.admin.data.EducationalVideoItem
import com.example.admin.data.FirebaseUserProfile
import com.example.admin.data.GlobalAdminSettings
import com.example.admin.data.RemoteMotivationalMessage
import com.example.admin.data.RestrictedYouTubeChannel
import com.example.admin.data.StudyScheduleRule
import com.example.admin.data.UserActivitySummary
import com.example.admin.util.DhakaTimeHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val activeUsers: Int = 0,
    val suspendedUsers: Int = 0,
    val totalRestrictedApps: Int = 0,
    val totalBlockedWebsites: Int = 0
)

data class AdminUiState(
    val isFirebaseConfigured: Boolean = AdminApp.isFirebaseConfigured,
    val isAuthInitialized: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isVerifiedAdmin: Boolean = false,
    val currentUid: String = "",
    val currentEmail: String = "",
    val isBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
    val statusFeedback: String? = null,
    val allUsers: List<FirebaseUserProfile> = emptyList(),
    val adminStats: AdminDashboardStats = AdminDashboardStats(),
    val globalAdminSettings: GlobalAdminSettings = GlobalAdminSettings(),
    val motivationalMessages: List<RemoteMotivationalMessage> = emptyList(),
    val educationalVideos: List<EducationalVideoItem> = emptyList(),
    val selectedUserLimits: Map<String, AppTimeLimitRule> = emptyMap(),
    val selectedUserWebsites: List<BlockedWebsiteRule> = emptyList(),
    val selectedUserYouTube: List<RestrictedYouTubeChannel> = emptyList(),
    val selectedUserSchedules: Map<String, StudyScheduleRule> = emptyMap(),
    val selectedUserActivity: List<UserActivitySummary> = emptyList()
)

class AdminSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepo = AdminAuthRepository(application.applicationContext)
    private val dbRepo = AdminDatabaseRepository()

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    private var adminSyncJob: Job? = null
    private var inspectUserJob: Job? = null

    init {
        initializeAuthObserver()
    }

    private fun initializeAuthObserver() {
        viewModelScope.launch {
            authRepo.observeAuthState().collect { user ->
                adminSyncJob?.cancel()
                inspectUserJob?.cancel()

                if (user == null) {
                    _uiState.update {
                        it.copy(
                            isAuthInitialized = true,
                            isAuthenticated = false,
                            isVerifiedAdmin = false,
                            currentUid = "",
                            currentEmail = "",
                            allUsers = emptyList()
                        )
                    }
                } else {
                    val isAdmin = authRepo.checkIsVerifiedAdmin(forceRefresh = true)
                    _uiState.update {
                        it.copy(
                            isAuthInitialized = true,
                            isAuthenticated = true,
                            isVerifiedAdmin = isAdmin,
                            currentUid = user.uid,
                            currentEmail = user.email.orEmpty(),
                            authError = null
                        )
                    }
                    if (isAdmin) {
                        startAdminRealtimeSync()
                    }
                }
            }
        }
    }

    private fun startAdminRealtimeSync() {
        adminSyncJob?.cancel()
        adminSyncJob = viewModelScope.launch {
            launch {
                dbRepo.observeAllUsers().collect { users ->
                    val counts = dbRepo.loadAllRestrictedCounts().getOrDefault(0 to 0)
                    _uiState.update {
                        it.copy(
                            allUsers = users,
                            adminStats = AdminDashboardStats(
                                totalUsers = users.size,
                                activeUsers = users.count { u -> !u.isSuspended },
                                suspendedUsers = users.count { u -> u.isSuspended },
                                totalRestrictedApps = counts.first,
                                totalBlockedWebsites = counts.second
                            )
                        )
                    }
                }
            }
            launch {
                dbRepo.observeGlobalAdminSettings().collect { settings ->
                    _uiState.update { it.copy(globalAdminSettings = settings) }
                }
            }
            launch {
                dbRepo.observeMotivationalMessages().collect { msgs ->
                    _uiState.update { it.copy(motivationalMessages = msgs) }
                }
            }
            launch {
                dbRepo.observeEducationalVideos().collect { videos ->
                    _uiState.update { it.copy(educationalVideos = videos) }
                }
            }
        }
    }

    fun inspectUser(uid: String) {
        if (!_uiState.value.isVerifiedAdmin || uid.isBlank()) return
        inspectUserJob?.cancel()
        inspectUserJob = viewModelScope.launch {
            launch {
                dbRepo.observeEffectiveLimitsForDate(uid, DhakaTimeHelper.todayDateKey())
                    .collect { limits -> _uiState.update { it.copy(selectedUserLimits = limits) } }
            }
            launch {
                dbRepo.observeWebsiteRestrictions(uid).collect { sites ->
                    _uiState.update { it.copy(selectedUserWebsites = sites) }
                }
            }
            launch {
                dbRepo.observeYouTubeRestrictions(uid).collect { channels ->
                    _uiState.update { it.copy(selectedUserYouTube = channels) }
                }
            }
            launch {
                dbRepo.observeStudySchedules(uid).collect { schedules ->
                    _uiState.update { it.copy(selectedUserSchedules = schedules) }
                }
            }
            launch {
                val logs = dbRepo.loadUserActivity(uid).getOrDefault(emptyList())
                _uiState.update { it.copy(selectedUserActivity = logs) }
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null, authNotice = null) }
            val res = authRepo.signInWithGoogle(activity)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    authError = res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.update { it.copy(authError = "Enter a valid admin email and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null, authNotice = null) }
            val res = authRepo.signInWithEmail(email, password)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    authError = res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (!email.contains("@")) {
            _uiState.update { it.copy(authError = "Enter your email address first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null) }
            val res = authRepo.sendPasswordReset(email)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    authNotice = if (res.isSuccess) "Password reset email sent to $email." else null,
                    authError = res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun refreshAdminClaim() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val isAdmin = authRepo.checkIsVerifiedAdmin(forceRefresh = true)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    isVerifiedAdmin = isAdmin,
                    authNotice = if (isAdmin) "Verified Admin custom claim active." else null,
                    authError = if (!isAdmin) "Firebase Custom Claim (admin: true) is not assigned to this account yet." else null
                )
            }
            if (isAdmin) {
                startAdminRealtimeSync()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            adminSyncJob?.cancel()
            inspectUserJob?.cancel()
            authRepo.signOut()
        }
    }

    fun updateUserStatus(targetUid: String, status: String) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.updateUserStatus(targetUid, status)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "User marked $status." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun saveAppLimit(targetUid: String, scheduleKey: String, rule: AppTimeLimitRule) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.saveAppLimit(targetUid, scheduleKey, rule)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Saved ${rule.displayName} limit ($scheduleKey)." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun resetAppUsage(targetUid: String, dateKey: String, appId: String) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.resetAppUsage(targetUid, dateKey, appId)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Usage reset for $appId ($dateKey)." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun saveWebsite(targetUid: String, rule: BlockedWebsiteRule) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.saveWebsiteRestriction(targetUid, rule)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Website rule saved." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteWebsite(targetUid: String, siteId: String) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.deleteWebsiteRestriction(targetUid, siteId)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Website removed." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun addYouTubeChannel(targetUid: String, channel: RestrictedYouTubeChannel) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.addYouTubeChannel(targetUid, channel)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Channel restricted." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun removeYouTubeChannel(targetUid: String, recordId: String) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.removeYouTubeChannel(targetUid, recordId)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Channel removed." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun saveStudySchedule(targetUid: String, schedule: StudyScheduleRule) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.saveStudySchedule(targetUid, schedule)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Study schedule assigned." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun saveMotivationalMessage(msg: RemoteMotivationalMessage) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.saveMotivationalMessage(msg)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Motivational quote published." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteMotivationalMessage(id: String) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch { dbRepo.deleteMotivationalMessage(id) }
    }

    fun saveEducationalVideo(video: EducationalVideoItem) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.saveEducationalVideo(video)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Educational video published." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun deleteEducationalVideo(id: String) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.deleteEducationalVideo(id)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Educational video removed." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun sendNotification(title: String, body: String, targetUid: String) {
        if (!_uiState.value.isVerifiedAdmin || title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            val res = dbRepo.sendNotification(
                AdminNotificationPayload(title = title.trim(), body = body.trim(), targetUid = targetUid)
            )
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Notification queued for FCM dispatch." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun saveGlobalSettings(settings: GlobalAdminSettings) {
        if (!_uiState.value.isVerifiedAdmin) return
        viewModelScope.launch {
            val res = dbRepo.saveGlobalSettings(settings)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Admin settings saved." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(statusFeedback = null, authError = null, authNotice = null) }
    }
}
