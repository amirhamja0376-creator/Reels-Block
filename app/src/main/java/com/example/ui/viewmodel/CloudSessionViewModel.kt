package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppTimeLimitRule
import com.example.data.model.BlockedWebsiteRule
import com.example.data.model.EducationalVideoItem
import com.example.data.model.FirebaseUserProfile
import com.example.data.model.RemoteMotivationalMessage
import com.example.data.model.RestrictedYouTubeChannel
import com.example.data.model.StudyScheduleRule
import com.example.data.preferences.CachedRemotePolicy
import com.example.data.preferences.RemotePolicyCache
import com.example.data.repository.AuthRepository
import com.example.data.repository.FirebaseSyncRepository
import com.example.service.WebsiteBlockVpnService
import com.example.util.DhakaTimeHelper
import com.example.util.UsageStatsHelper
import com.example.util.UsageStatsResult
import com.example.worker.LimitSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CloudSessionUiState(
    val isAuthInitialized: Boolean = false,
    val isAuthenticated: Boolean = false,
    val currentUid: String = "",
    val currentEmail: String = "",
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
    val rememberLogin: Boolean = true,
    val userProfile: FirebaseUserProfile? = null,
    val cachedPolicy: CachedRemotePolicy = CachedRemotePolicy(),
    val effectiveAppLimits: Map<String, AppTimeLimitRule> = emptyMap(),
    val deviceUsageByApp: Map<String, Int> = emptyMap(),
    val blockedWebsites: List<BlockedWebsiteRule> = emptyList(),
    val restrictedYouTubeChannels: List<RestrictedYouTubeChannel> = emptyList(),
    val studySchedules: Map<String, StudyScheduleRule> = emptyMap(),
    val motivationalMessages: List<RemoteMotivationalMessage> = emptyList(),
    val educationalVideos: List<EducationalVideoItem> = emptyList(),
    val isVpnRunning: Boolean = false,
    val vpnBlockedAttempts: Int = 0,
    val statusFeedback: String? = null
)

class CloudSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val policyCache = RemotePolicyCache(appContext)
    private val authRepo = AuthRepository(appContext, policyCache)
    private val syncRepo = FirebaseSyncRepository(policyCache)

    private val _uiState = MutableStateFlow(CloudSessionUiState())
    val uiState: StateFlow<CloudSessionUiState> = _uiState.asStateFlow()

    private var userListenersJob: Job? = null

    init {
        viewModelScope.launch {
            policyCache.policyFlow.collect { cached ->
                _uiState.update {
                    it.copy(
                        cachedPolicy = cached,
                        rememberLogin = cached.rememberLogin
                    )
                }
            }
        }
        viewModelScope.launch {
            WebsiteBlockVpnService.isRunning.collect { running ->
                _uiState.update { it.copy(isVpnRunning = running) }
            }
        }
        viewModelScope.launch {
            WebsiteBlockVpnService.blockedAttemptsCount.collect { count ->
                _uiState.update { it.copy(vpnBlockedAttempts = count) }
            }
        }
        initializeAuthSession()
    }

    private fun initializeAuthSession() {
        viewModelScope.launch {
            val policy = policyCache.getSnapshot()
            if (!policy.rememberLogin && authRepo.currentUser() != null) {
                authRepo.signOut()
            } else if (authRepo.currentUser() == null && policy.rememberLogin) {
                authRepo.attemptSilentGoogleSignIn()
            }
            authRepo.observeAuthState().collect { user ->
                userListenersJob?.cancel()

                if (user == null) {
                    _uiState.update {
                        it.copy(
                            isAuthInitialized = true,
                            isAuthenticated = false,
                            currentUid = "",
                            currentEmail = "",
                            userProfile = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isAuthInitialized = true,
                            isAuthenticated = true,
                            currentUid = user.uid,
                            currentEmail = user.email.orEmpty(),
                            authError = null
                        )
                    }
                    authRepo.ensureUserProfileExists(user)
                    authRepo.syncFcmToken(user.uid)
                    startUserRealtimeSync(user.uid)
                    refreshDeviceUsageAndSync()
                }
            }
        }
    }

    private fun startUserRealtimeSync(uid: String) {
        val today = DhakaTimeHelper.todayDateKey()
        userListenersJob = viewModelScope.launch {
            launch {
                syncRepo.observeUserProfile(uid).collect { profile ->
                    if (profile != null) {
                        policyCache.setActiveUserMeta(uid, profile.status)
                    }
                    _uiState.update { it.copy(userProfile = profile) }
                }
            }
            launch {
                syncRepo.observeEffectiveLimitsForDate(uid, today).collect { limits ->
                    policyCache.saveAppLimits(today, limits)
                    _uiState.update { it.copy(effectiveAppLimits = limits) }
                }
            }
            launch {
                syncRepo.observeWebsiteRestrictions(uid).collect { sites ->
                    policyCache.saveBlockedWebsites(sites)
                    _uiState.update { it.copy(blockedWebsites = sites) }
                }
            }
            launch {
                syncRepo.observeYouTubeRestrictions(uid).collect { channels ->
                    policyCache.saveRestrictedYouTubeChannels(channels)
                    _uiState.update { it.copy(restrictedYouTubeChannels = channels) }
                }
            }
            launch {
                syncRepo.observeStudySchedules(uid).collect { schedules ->
                    policyCache.saveStudySchedules(schedules)
                    _uiState.update { it.copy(studySchedules = schedules) }
                }
            }
            launch {
                syncRepo.observeMotivationalMessages().collect { messages ->
                    policyCache.saveMotivationalMessages(messages)
                    _uiState.update { it.copy(motivationalMessages = messages) }
                }
            }
            launch {
                syncRepo.observeEducationalVideos(uid).collect { videos ->
                    _uiState.update { it.copy(educationalVideos = videos) }
                }
            }
        }
    }

    fun refreshDeviceUsageAndSync() {
        viewModelScope.launch(Dispatchers.IO) {
            val stats = UsageStatsHelper.queryTodaySocialUsage(appContext)
            if (stats is UsageStatsResult.Available) {
                _uiState.update { it.copy(deviceUsageByApp = stats.minutesByTargetId) }
                val uid = _uiState.value.currentUid
                if (uid.isNotBlank()) {
                    LimitSyncWorker.runImmediateSync(appContext)
                }
            }
        }
    }

    fun setRememberLogin(remember: Boolean) {
        viewModelScope.launch { policyCache.setRememberLogin(remember) }
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            val result = authRepo.signInWithGoogle(activity)
            _uiState.update {
                it.copy(
                    isAuthBusy = false,
                    authError = result.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.update { it.copy(authError = "Enter a valid email and password (min 6 chars).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            val res = authRepo.signInWithEmail(email, password)
            _uiState.update {
                it.copy(
                    isAuthBusy = false,
                    authError = res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun registerWithEmail(fullName: String, email: String, password: String, confirm: String, photoUri: Uri?) {
        when {
            fullName.isBlank() -> {
                _uiState.update { it.copy(authError = "Please enter your full name.") }
                return
            }
            !email.contains("@") -> {
                _uiState.update { it.copy(authError = "Please enter a valid email address.") }
                return
            }
            password.length < 6 -> {
                _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
                return
            }
            password != confirm -> {
                _uiState.update { it.copy(authError = "Passwords do not match.") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null, authNotice = null) }
            val res = authRepo.registerWithEmail(fullName, email, password, photoUri)
            _uiState.update {
                it.copy(
                    isAuthBusy = false,
                    authError = res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (!email.contains("@")) {
            _uiState.update { it.copy(authError = "Enter your account email to reset password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authError = null) }
            val res = authRepo.sendPasswordReset(email)
            _uiState.update {
                it.copy(
                    isAuthBusy = false,
                    authNotice = if (res.isSuccess) "Password reset link sent to $email." else null,
                    authError = res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun updateUserProfile(name: String, photoUri: Uri?) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val res = authRepo.updateProfile(name, photoUri)
            _uiState.update {
                it.copy(
                    userProfile = res.getOrNull() ?: it.userProfile,
                    statusFeedback = if (res.isSuccess) "Profile updated in Firebase." else res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            userListenersJob?.cancel()
            WebsiteBlockVpnService.stop(appContext)
            authRepo.signOut()
        }
    }

    fun savePersonalStudySchedule(schedule: StudyScheduleRule) {
        val uid = _uiState.value.currentUid.ifBlank { return }
        viewModelScope.launch {
            val res = syncRepo.saveUserStudySchedule(uid, schedule)
            _uiState.update {
                it.copy(statusFeedback = if (res.isSuccess) "Study schedule saved." else res.exceptionOrNull()?.localizedMessage)
            }
        }
    }

    fun toggleVideoLike(video: EducationalVideoItem) {
        val uid = _uiState.value.currentUid.ifBlank { return }
        viewModelScope.launch {
            syncRepo.toggleEducationalVideoLike(uid, video.id, !video.likedByMe)
        }
    }

    fun toggleVideoSave(video: EducationalVideoItem) {
        val uid = _uiState.value.currentUid.ifBlank { return }
        viewModelScope.launch {
            syncRepo.toggleEducationalVideoSave(uid, video.id, !video.savedByMe)
        }
    }

    fun setVpnActive(enabled: Boolean) {
        viewModelScope.launch { policyCache.setVpnBlockingEnabled(enabled) }
        if (enabled) WebsiteBlockVpnService.start(appContext)
        else WebsiteBlockVpnService.stop(appContext)
    }

    fun clearFeedback() {
        _uiState.update { it.copy(statusFeedback = null, authError = null, authNotice = null) }
    }
}
