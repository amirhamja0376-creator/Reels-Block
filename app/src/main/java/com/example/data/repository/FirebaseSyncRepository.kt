package com.example.data.repository

import android.util.Log
import com.example.ReelsBlockApp
import com.example.data.model.AppTimeLimitRule
import com.example.data.model.BlockedWebsiteRule
import com.example.data.model.DefaultEducationalCatalogSeed
import com.example.data.model.EducationalVideoItem
import com.example.data.model.FirebaseUserProfile
import com.example.data.model.RemoteMotivationalMessage
import com.example.data.model.RestrictedYouTubeChannel
import com.example.data.model.StudyScheduleRule
import com.example.data.model.TrackedAppCatalog
import com.example.data.preferences.RemotePolicyCache
import com.example.util.DhakaTimeHelper
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirebaseSyncRepository(
    private val policyCache: RemotePolicyCache
) {
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance(ReelsBlockApp.FIREBASE_RTDB_URL)

    fun observeUserProfile(uid: String): Flow<FirebaseUserProfile?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val ref = database.getReference("users").child(uid)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val profile = snapshot.getValue(FirebaseUserProfile::class.java)?.let {
                    if (it.uid.isBlank()) it.copy(uid = uid) else it
                }
                trySend(profile)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeUserProfile cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    /**
     * Resolves active per-app limits for today in Asia/Dhaka:
     * Priority: date-specific (yyyy-MM-dd) > weekly_<dayOfWeek> > daily_default.
     * Preserves today's tracked usedMinutes cleanly without resetting on sync.
     */
    fun observeEffectiveLimitsForDate(
        uid: String,
        dateKey: String = DhakaTimeHelper.todayDateKey()
    ): Flow<Map<String, AppTimeLimitRule>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }
        val ref = database.getReference("user_limits").child(uid)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dailyDefaults = parseLimitsSnapshot(snapshot.child("daily_default"))
                val weeklyKey = DhakaTimeHelper.dayOfWeekKey(dateKey)
                val weeklyLimits = parseLimitsSnapshot(snapshot.child(weeklyKey))
                val dateLimits = parseLimitsSnapshot(snapshot.child(dateKey))

                val resolved = mutableMapOf<String, AppTimeLimitRule>()
                TrackedAppCatalog.targets.forEach { target ->
                    val dateRule = dateLimits[target.id]
                    val weeklyRule = weeklyLimits[target.id]
                    val dailyRule = dailyDefaults[target.id]

                    val baseRule = dateRule ?: weeklyRule ?: dailyRule ?: AppTimeLimitRule(
                        appId = target.id,
                        displayName = target.displayName,
                        unlimited = true,
                        limitType = "daily"
                    )
                    val todayUsed = dateRule?.usedMinutes ?: 0
                    resolved[target.id] = baseRule.copy(
                        appId = target.id,
                        displayName = target.displayName,
                        usedMinutes = todayUsed,
                        lastResetDate = dateKey
                    )
                }
                trySend(resolved)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeEffectiveLimits cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeWebsiteRestrictions(uid: String): Flow<List<BlockedWebsiteRule>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = database.getReference("website_restrictions").child(uid)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { child ->
                    child.getValue(BlockedWebsiteRule::class.java)?.let {
                        if (it.id.isBlank()) it.copy(id = child.key.orEmpty()) else it
                    }
                }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeWebsiteRestrictions cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeYouTubeRestrictions(uid: String): Flow<List<RestrictedYouTubeChannel>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val ref = database.getReference("youtube_restrictions").child(uid)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val items = snapshot.children.mapNotNull { child ->
                    child.getValue(RestrictedYouTubeChannel::class.java)?.let {
                        if (it.id.isBlank()) it.copy(id = child.key.orEmpty()) else it
                    }
                }
                trySend(items)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeYouTubeRestrictions cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeStudySchedules(uid: String): Flow<Map<String, StudyScheduleRule>> = callbackFlow {
        if (uid.isBlank()) {
            trySend(emptyMap())
            close()
            return@callbackFlow
        }
        val ref = database.getReference("study_schedules").child(uid)
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<String, StudyScheduleRule>()
                snapshot.children.forEach { child ->
                    val key = child.key ?: return@forEach
                    child.getValue(StudyScheduleRule::class.java)?.let {
                        map[key] = if (it.dateKey.isBlank()) it.copy(dateKey = key) else it
                    }
                }
                trySend(map)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeStudySchedules cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeMotivationalMessages(): Flow<List<RemoteMotivationalMessage>> = callbackFlow {
        val ref = database.getReference("motivational_messages")
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    child.getValue(RemoteMotivationalMessage::class.java)?.let {
                        if (it.id.isBlank()) it.copy(id = child.key.orEmpty()) else it
                    }
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeMotivationalMessages cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeEducationalVideos(currentUid: String): Flow<List<EducationalVideoItem>> = callbackFlow {
        val ref = database.getReference("educational_videos")
        runCatching { ref.keepSynced(true) }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val remote = snapshot.children.mapNotNull { child ->
                    val id = child.key.orEmpty()
                    val title = child.child("title").getValue(String::class.java).orEmpty()
                    if (title.isBlank()) return@mapNotNull null
                    val category = child.child("category").getValue(String::class.java) ?: "science_tech"
                    val channelName = child.child("channelName").getValue(String::class.java).orEmpty()
                    val channelId = child.child("channelId").getValue(String::class.java).orEmpty()
                    val channelUrl = child.child("channelUrl").getValue(String::class.java).orEmpty()
                    val videoUrl = child.child("videoURL").getValue(String::class.java).orEmpty()
                    val durationLabel = child.child("durationLabel").getValue(String::class.java) ?: "6 min"
                    val approved = child.child("approved").getValue(Boolean::class.java) ?: false
                    val likesNode = child.child("likes")
                    val likesCount = likesNode.childrenCount.toInt()
                    val likedByMe = currentUid.isNotBlank() && likesNode.hasChild(currentUid)
                    val savedByMe = currentUid.isNotBlank() && child.child("saves").hasChild(currentUid)
                    EducationalVideoItem(
                        id = id,
                        title = title,
                        category = category,
                        channelName = channelName,
                        channelId = channelId,
                        channelUrl = channelUrl,
                        videoURL = videoUrl,
                        durationLabel = durationLabel,
                        approved = approved,
                        likesCount = likesCount,
                        likedByMe = likedByMe,
                        savedByMe = savedByMe
                    )
                }
                val combined = if (remote.isEmpty()) DefaultEducationalCatalogSeed.curatedVideos else remote
                trySend(combined)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w(TAG, "observeEducationalVideos cancelled: ${error.message}")
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    suspend fun syncTodayUsageToFirebase(
        uid: String,
        dateKey: String,
        perAppMinutes: Map<String, Int>,
        studyMinutes: Int,
        restrictionCount: Int
    ) {
        if (uid.isBlank()) return
        try {
            perAppMinutes.forEach { (appId, minutes) ->
                val appRef = database.getReference("user_limits").child(uid).child(dateKey).child(appId)
                appRef.child("usedMinutes").setValue(minutes).awaitTask()
                appRef.child("lastResetDate").setValue(dateKey).awaitTask()
            }
            val activityRef = database.getReference("activity_logs").child(uid).child(dateKey)
            activityRef.child("appUsage").setValue(perAppMinutes).awaitTask()
            activityRef.child("studyMinutes").setValue(studyMinutes).awaitTask()
            activityRef.child("restrictionEventsCount").setValue(restrictionCount).awaitTask()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Offline or failed usage sync: ${e.message}")
        }
    }

    suspend fun saveUserStudySchedule(uid: String, schedule: StudyScheduleRule): Result<Unit> {
        return try {
            val key = schedule.dateKey.ifBlank { DhakaTimeHelper.todayDateKey() }
            database.getReference("study_schedules").child(uid).child(key)
                .setValue(schedule.copy(dateKey = key)).awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleEducationalVideoLike(uid: String, videoId: String, liked: Boolean): Result<Unit> {
        return try {
            val ref = database.getReference("educational_videos").child(videoId).child("likes").child(uid)
            if (liked) ref.setValue(true).awaitTask() else ref.removeValue().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleEducationalVideoSave(uid: String, videoId: String, saved: Boolean): Result<Unit> {
        return try {
            val ref = database.getReference("educational_videos").child(videoId).child("saves").child(uid)
            if (saved) ref.setValue(true).awaitTask() else ref.removeValue().awaitTask()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logRestrictionEvent(uid: String, source: String, reason: String) {
        if (uid.isBlank()) return
        val dateKey = DhakaTimeHelper.todayDateKey()
        runCatching {
            val eventRef = database.getReference("activity_logs").child(uid).child(dateKey)
                .child("restrictionEvents").push()
            eventRef.setValue(
                mapOf(
                    "source" to source,
                    "reason" to reason,
                    "timestamp" to ServerValue.TIMESTAMP
                )
            )
        }
    }

    private fun parseLimitsSnapshot(snapshot: DataSnapshot): Map<String, AppTimeLimitRule> {
        val result = mutableMapOf<String, AppTimeLimitRule>()
        snapshot.children.forEach { child ->
            val appId = child.key ?: return@forEach
            val rule = child.getValue(AppTimeLimitRule::class.java) ?: return@forEach
            result[appId] = rule.copy(appId = appId)
        }
        return result
    }

    companion object {
        private const val TAG = "FirebaseSyncRepo"
    }
}
