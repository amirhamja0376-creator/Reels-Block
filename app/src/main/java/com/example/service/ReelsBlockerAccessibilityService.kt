package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.db.ReelsBlockDatabase
import com.example.data.model.SupportedApp
import com.example.data.model.SupportedAppCatalog
import com.example.data.preferences.RemotePolicyCache
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirebaseSyncRepository
import com.example.data.repository.ReelsBlockRepository
import com.example.ui.InterruptionActivity
import com.example.util.ProtectionNotificationManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReelsBlockerAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var prefsRepository: UserPreferencesRepository
    private lateinit var blockRepository: ReelsBlockRepository
    private lateinit var policyCache: RemotePolicyCache
    private lateinit var firebaseSyncRepo: FirebaseSyncRepository

    @Volatile
    private var latestPrefs: UserPreferences = UserPreferences()

    @Volatile
    private var lastScanTimestampMs: Long = 0L

    @Volatile
    private var lastBlockTimestampMs: Long = 0L

    @Volatile
    private var lastLimitCheckTimestampMs: Long = 0L

    @Volatile
    private var lastEducationalLogTimestampMs: Long = 0L

    @Volatile
    private var consecutiveBlocksInShortWindow: Int = 0

    override fun onCreate() {
        super.onCreate()
        prefsRepository = UserPreferencesRepository(applicationContext)
        policyCache = RemotePolicyCache(applicationContext)
        firebaseSyncRepo = FirebaseSyncRepository(policyCache)
        val db = ReelsBlockDatabase.getInstance(applicationContext)
        blockRepository = ReelsBlockRepository(db.blockEventDao(), db.productivityEventDao())

        serviceScope.launch {
            prefsRepository.userPreferences.collect { prefs ->
                latestPrefs = prefs
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isConnected.value = true
        serviceScope.launch {
            val prefs = prefsRepository.userPreferences.first()
            latestPrefs = prefs
            val enabledAppsCount = SupportedAppCatalog.allApps.count { app ->
                app.packageNames.any { it in prefs.enabledPackages }
            }
            ProtectionNotificationManager.syncProtectionStatusNotification(
                context = applicationContext,
                isProtectionEnabled = prefs.isProtectionEnabled,
                isServiceActive = true,
                enabledAppCount = enabledAppsCount,
                notificationsEnabled = prefs.notificationsEnabled,
                ongoingStatusEnabled = prefs.ongoingStatusNotification
            )
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == applicationContext.packageName) return

        val now = System.currentTimeMillis()

        // 1. Check per-app time limits, Asia/Dhaka schedules, and account status periodically
        if (now - lastLimitCheckTimestampMs >= LIMIT_CHECK_INTERVAL_MS &&
            now - lastBlockTimestampMs >= BLOCK_COOLDOWN_MS
        ) {
            lastLimitCheckTimestampMs = now
            serviceScope.launch {
                val decision = AppTimeLimitEvaluator.evaluatePackageForForeground(
                    context = applicationContext,
                    packageName = pkg,
                    policyCache = policyCache
                )
                if (decision is AppEnforcementDecision.Restricted) {
                    lastBlockTimestampMs = System.currentTimeMillis()
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    ProtectionNotificationManager.notifyTimeLimitReached(
                        context = applicationContext,
                        appName = decision.appName,
                        reason = decision.reasonTitle
                    )
                    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                    firebaseSyncRepo.logRestrictionEvent(uid, decision.appName, decision.reasonTitle)

                    val policy = policyCache.getSnapshot()
                    val (msg, overrideText) = AppTimeLimitEvaluator.pickCombinedMotivationalMessage(
                        policy = policy,
                        lastIndex = latestPrefs.lastMotivationalMessageIndex
                    )
                    blockRepository.recordMotivationalMessageShown(decision.appId, decision.reasonTitle)
                    val intent = InterruptionActivity.createIntent(
                        context = applicationContext,
                        messageId = msg.id,
                        blockedSource = decision.detailLabel,
                        reasonTitle = decision.reasonTitle,
                        fromAppBlock = true,
                        customMessageText = overrideText
                    )
                    runCatching { startActivity(intent) }
                }
            }
        }

        // 2. Existing Short-Form Reels & Shorts Blocking (100% preserved)
        val prefs = latestPrefs
        if (!prefs.isProtectionEnabled) return
        if (pkg !in prefs.enabledPackages) return

        val supportedApp = SupportedAppCatalog.findByPackage(pkg) ?: return

        // Honor temporary learning grace window when user taps "Continue Learning"
        if (now < temporaryLearningGraceUntilMs) return

        // Throttle scans to preserve battery
        if (now - lastScanTimestampMs < SCAN_THROTTLE_MS) return
        lastScanTimestampMs = now

        // Cooldown right after a block action to avoid duplicate triggers
        if (now - lastBlockTimestampMs < BLOCK_COOLDOWN_MS) return

        val className = event.className?.toString().orEmpty()
        val rootNode = rootInActiveWindow

        val isShortVideo = isShortFormVideoActive(
            app = supportedApp,
            className = className,
            root = rootNode,
            strictMode = prefs.strictModeEnabled
        )

        if (!isShortVideo) return

        // Smart Educational Reels Filter classification when Study Mode is active
        val visibleText = if (prefs.studyModeEnabled) {
            EducationalContentClassifier.collectVisibleText(rootNode)
        } else {
            ""
        }

        val classification = EducationalContentClassifier.classifyText(
            rawVisibleText = visibleText,
            studyModeEnabled = prefs.studyModeEnabled,
            enabledEducationalCategoryIds = prefs.enabledEducationalCategories
        )

        when (classification) {
            is ContentClassification.EducationalAllowed -> {
                if (now - lastEducationalLogTimestampMs >= EDUCATIONAL_LOG_COOLDOWN_MS) {
                    lastEducationalLogTimestampMs = now
                    serviceScope.launch {
                        blockRepository.recordEducationalContentAllowed(
                            appId = supportedApp.id,
                            categoryTitle = classification.categoryTitle
                        )
                    }
                }
            }

            is ContentClassification.Restricted -> {
                triggerBlockAction(
                    app = supportedApp,
                    packageName = pkg,
                    reasonTitle = classification.reasonTitle,
                    prefs = prefs,
                    now = now
                )
            }
        }
    }

    private fun triggerBlockAction(
        app: SupportedApp,
        packageName: String,
        reasonTitle: String,
        prefs: UserPreferences,
        now: Long
    ) {
        if (now - lastBlockTimestampMs < 2_500L) {
            consecutiveBlocksInShortWindow++
        } else {
            consecutiveBlocksInShortWindow = 1
        }
        lastBlockTimestampMs = now

        val action = if (app.isFullAppBlock || consecutiveBlocksInShortWindow >= 2) {
            GLOBAL_ACTION_HOME
        } else {
            GLOBAL_ACTION_BACK
        }
        performGlobalAction(action)

        serviceScope.launch {
            blockRepository.recordBlockEvent(app, packageName)
            val todayCount = blockRepository.observeTodayBlockedCount().first()
            ProtectionNotificationManager.notifyReelBlocked(
                context = applicationContext,
                contentType = app.targetContentName,
                todayCount = todayCount,
                notificationsEnabled = prefs.notificationsEnabled,
                blockAlertsEnabled = prefs.blockAlertNotification
            )

            val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
            firebaseSyncRepo.logRestrictionEvent(uid, app.targetContentName, reasonTitle)

            if (prefs.interruptionScreenEnabled) {
                val message = prefsRepository.pickAndSaveNextMotivationalMessage()
                val policy = policyCache.getSnapshot()
                val (_, overrideText) = AppTimeLimitEvaluator.pickCombinedMotivationalMessage(
                    policy = policy,
                    lastIndex = message.id
                )
                blockRepository.recordMotivationalMessageShown(app.id, reasonTitle)
                val intent = InterruptionActivity.createIntent(
                    context = applicationContext,
                    messageId = message.id,
                    blockedSource = app.targetContentName,
                    reasonTitle = reasonTitle,
                    fromAppBlock = true,
                    customMessageText = overrideText
                )
                runCatching { startActivity(intent) }
            }
        }
    }

    private fun isShortFormVideoActive(
        app: SupportedApp,
        className: String,
        root: AccessibilityNodeInfo?,
        strictMode: Boolean
    ): Boolean {
        if (app.isFullAppBlock) {
            return true
        }

        val lowerClass = className.lowercase()
        when (app.id) {
            "instagram" -> {
                if (lowerClass.contains("clips") || lowerClass.contains("reelviewer")) {
                    return true
                }
            }
            "facebook" -> {
                if (lowerClass.contains("reels") || lowerClass.contains("fbshorts")) {
                    return true
                }
            }
            "youtube" -> {
                if (lowerClass.contains("reelwatch") || lowerClass.contains("shorts")) {
                    return true
                }
            }
        }

        if (root == null) return false
        return scanNodeTree(root, app.id, strictMode)
    }

    private fun scanNodeTree(
        root: AccessibilityNodeInfo,
        appId: String,
        strictMode: Boolean
    ): Boolean {
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.addLast(root to 0)
        var visited = 0

        while (stack.isNotEmpty() && visited < MAX_NODES_TO_INSPECT) {
            val (node, depth) = stack.removeLast()
            visited++

            val viewId = node.viewIdResourceName?.lowercase().orEmpty()
            val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
            val text = node.text?.toString()?.lowercase().orEmpty()
            val selected = node.isSelected

            val matched = when (appId) {
                "instagram" -> matchesInstagramReels(viewId, desc, text, selected, strictMode)
                "facebook" -> matchesFacebookReels(viewId, desc, text, selected)
                "youtube" -> matchesYouTubeShorts(viewId, desc, text, selected)
                "snapchat" -> matchesSnapchatSpotlight(viewId, desc, text, selected)
                else -> false
            }

            if (matched) return true

            if (depth < MAX_TREE_DEPTH) {
                val count = node.childCount
                for (i in 0 until count) {
                    val child = node.getChild(i)
                    if (child != null) {
                        stack.addLast(child to (depth + 1))
                    }
                }
            }
        }
        return false
    }

    private fun matchesInstagramReels(
        viewId: String,
        desc: String,
        text: String,
        selected: Boolean,
        strictMode: Boolean
    ): Boolean {
        if (viewId.contains("clips_viewer") ||
            viewId.contains("clips_video_container") ||
            viewId.contains("clips_ufi") ||
            viewId.contains("reel_viewer") ||
            viewId.contains("reels_viewer")
        ) {
            return true
        }
        if (selected && (desc == "reels" || text == "reels")) {
            return true
        }
        if (strictMode && (viewId.contains("clips_grid") || viewId.contains("clips_preview"))) {
            return true
        }
        return false
    }

    private fun matchesFacebookReels(
        viewId: String,
        desc: String,
        text: String,
        selected: Boolean
    ): Boolean {
        if (viewId.contains("reels_viewer") ||
            viewId.contains("fb_shorts") ||
            viewId.contains("shorts_viewer") ||
            viewId.contains("video_reels")
        ) {
            return true
        }
        if (selected && (desc.contains("reels") || text == "reels")) {
            return true
        }
        return false
    }

    private fun matchesYouTubeShorts(
        viewId: String,
        desc: String,
        text: String,
        selected: Boolean
    ): Boolean {
        if (viewId.contains("reel_watch") ||
            viewId.contains("reel_recycler") ||
            viewId.contains("reel_player_page_container") ||
            viewId.contains("shorts_player")
        ) {
            return true
        }
        if (selected && (desc == "shorts" || text == "shorts")) {
            return true
        }
        return false
    }

    private fun matchesSnapchatSpotlight(
        viewId: String,
        desc: String,
        text: String,
        selected: Boolean
    ): Boolean {
        if (viewId.contains("spotlight_feed") || viewId.contains("spotlight_player")) {
            return true
        }
        if (selected && (desc.contains("spotlight") || text == "spotlight")) {
            return true
        }
        return false
    }

    override fun onInterrupt() {
        _isConnected.value = false
    }

    override fun onDestroy() {
        super.onDestroy()
        _isConnected.value = false
        serviceScope.cancel()
    }

    companion object {
        private const val SCAN_THROTTLE_MS = 250L
        private const val BLOCK_COOLDOWN_MS = 1_400L
        private const val LIMIT_CHECK_INTERVAL_MS = 3_500L
        private const val EDUCATIONAL_LOG_COOLDOWN_MS = 15_000L
        private const val MAX_TREE_DEPTH = 14
        private const val MAX_NODES_TO_INSPECT = 160

        @Volatile
        private var temporaryLearningGraceUntilMs: Long = 0L

        fun grantTemporaryLearningGrace(durationMs: Long) {
            temporaryLearningGraceUntilMs = System.currentTimeMillis() + durationMs
        }

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
