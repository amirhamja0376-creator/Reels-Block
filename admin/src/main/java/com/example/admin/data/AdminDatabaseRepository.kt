package com.example.admin.data

import com.example.admin.AdminApp
import com.example.admin.util.DhakaTimeHelper
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf

class AdminDatabaseRepository {

    private val db: FirebaseDatabase?
        get() = if (AdminApp.isFirebaseConfigured) FirebaseDatabase.getInstance(AdminApp.FIREBASE_RTDB_URL) else null

    private fun rootRef(): DatabaseReference? = db?.reference

    fun observeAllUsers(): Flow<List<FirebaseUserProfile>> {
        val ref = rootRef()?.child("users") ?: return flowOf(emptyList())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val users = snapshot.children.mapNotNull { child ->
                        child.getValue(FirebaseUserProfile::class.java)?.copy(uid = child.key.orEmpty())
                    }.sortedByDescending { it.createdAt }
                    trySend(users)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    fun observeGlobalAdminSettings(): Flow<GlobalAdminSettings> {
        val ref = rootRef()?.child("admin_settings") ?: return flowOf(GlobalAdminSettings())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    trySend(snapshot.getValue(GlobalAdminSettings::class.java) ?: GlobalAdminSettings())
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    fun observeMotivationalMessages(): Flow<List<RemoteMotivationalMessage>> {
        val ref = rootRef()?.child("motivational_messages") ?: return flowOf(emptyList())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = snapshot.children.mapNotNull { child ->
                        child.getValue(RemoteMotivationalMessage::class.java)?.copy(id = child.key.orEmpty())
                    }
                    trySend(list)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    fun observeEducationalVideos(): Flow<List<EducationalVideoItem>> {
        val ref = rootRef()?.child("educational_videos") ?: return flowOf(emptyList())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = snapshot.children.mapNotNull { child ->
                        val id = child.key.orEmpty()
                        val title = child.child("title").getValue(String::class.java).orEmpty()
                        if (title.isBlank()) return@mapNotNull null
                        EducationalVideoItem(
                            id = id,
                            title = title,
                            category = child.child("category").getValue(String::class.java) ?: "science_tech",
                            channelName = child.child("channelName").getValue(String::class.java).orEmpty(),
                            channelId = child.child("channelId").getValue(String::class.java).orEmpty(),
                            channelUrl = child.child("channelUrl").getValue(String::class.java).orEmpty(),
                            videoURL = child.child("videoURL").getValue(String::class.java).orEmpty(),
                            durationLabel = child.child("durationLabel").getValue(String::class.java) ?: "5 min",
                            approved = child.child("approved").getValue(Boolean::class.java) ?: true,
                            likesCount = child.child("likes").childrenCount.toInt()
                        )
                    }
                    trySend(list)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    fun observeEffectiveLimitsForDate(uid: String, dateKey: String): Flow<Map<String, AppTimeLimitRule>> {
        val ref = rootRef()?.child("user_limits")?.child(uid) ?: return flowOf(emptyMap())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val daily = readLimitsBranch(snapshot.child("daily_default"))
                    val weekly = readLimitsBranch(snapshot.child(DhakaTimeHelper.dayOfWeekKey(dateKey)))
                    val specific = readLimitsBranch(snapshot.child(dateKey))
                    val merged = LinkedHashMap<String, AppTimeLimitRule>(daily)
                    weekly.forEach { (k, v) -> merged[k] = v }
                    specific.forEach { (k, v) -> merged[k] = v }
                    trySend(merged)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    private fun readLimitsBranch(branch: DataSnapshot): Map<String, AppTimeLimitRule> {
        val map = LinkedHashMap<String, AppTimeLimitRule>()
        branch.children.forEach { child ->
            val key = child.key ?: return@forEach
            val parsed = child.getValue(AppTimeLimitRule::class.java) ?: return@forEach
            map[key] = parsed.copy(appId = parsed.appId.ifBlank { key })
        }
        return map
    }

    fun observeWebsiteRestrictions(uid: String): Flow<List<BlockedWebsiteRule>> {
        val ref = rootRef()?.child("website_restrictions")?.child(uid) ?: return flowOf(emptyList())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = snapshot.children.mapNotNull { child ->
                        child.getValue(BlockedWebsiteRule::class.java)?.copy(id = child.key.orEmpty())
                    }
                    trySend(list)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    fun observeYouTubeRestrictions(uid: String): Flow<List<RestrictedYouTubeChannel>> {
        val ref = rootRef()?.child("youtube_restrictions")?.child(uid) ?: return flowOf(emptyList())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = snapshot.children.mapNotNull { child ->
                        child.getValue(RestrictedYouTubeChannel::class.java)?.copy(id = child.key.orEmpty())
                    }
                    trySend(list)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    fun observeStudySchedules(uid: String): Flow<Map<String, StudyScheduleRule>> {
        val ref = rootRef()?.child("study_schedules")?.child(uid) ?: return flowOf(emptyMap())
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val map = LinkedHashMap<String, StudyScheduleRule>()
                    snapshot.children.forEach { child ->
                        val key = child.key ?: return@forEach
                        val value = child.getValue(StudyScheduleRule::class.java) ?: return@forEach
                        map[key] = value.copy(dateKey = key)
                    }
                    trySend(map)
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    suspend fun loadUserActivity(uid: String): Result<List<UserActivitySummary>> {
        val root = rootRef() ?: return Result.success(emptyList())
        return runCatching {
            val snap = root.child("activity_logs").child(uid).get().awaitTask()
            snap.children.mapNotNull { dateNode ->
                val dateKey = dateNode.key ?: return@mapNotNull null
                val usageMap = mutableMapOf<String, Int>()
                dateNode.child("appUsage").children.forEach { appChild ->
                    val appId = appChild.key ?: return@forEach
                    val mins = (appChild.value as? Number)?.toInt() ?: 0
                    usageMap[appId] = mins
                }
                val studyMinutes = (dateNode.child("studyMinutes").value as? Number)?.toInt() ?: 0
                val restrictionCount = (dateNode.child("restrictionEventsCount").value as? Number)?.toInt()
                    ?: dateNode.child("restrictionEvents").childrenCount.toInt()
                UserActivitySummary(
                    dateKey = dateKey,
                    appUsage = usageMap,
                    restrictionEventsCount = restrictionCount,
                    studyMinutes = studyMinutes
                )
            }.sortedByDescending { it.dateKey }
        }
    }

    suspend fun loadAllRestrictedCounts(): Result<Pair<Int, Int>> {
        val root = rootRef() ?: return Result.success(0 to 0)
        return runCatching {
            val limitsSnap = root.child("user_limits").get().awaitTask()
            var restrictedApps = 0
            limitsSnap.children.forEach { userNode ->
                userNode.children.forEach { schedNode ->
                    schedNode.children.forEach { appNode ->
                        val unlimited = appNode.child("unlimited").getValue(Boolean::class.java) ?: true
                        if (!unlimited) restrictedApps++
                    }
                }
            }
            val webSnap = root.child("website_restrictions").get().awaitTask()
            var webCount = 0
            webSnap.children.forEach { userNode ->
                webCount += userNode.childrenCount.toInt()
            }
            restrictedApps to webCount
        }
    }

    suspend fun updateUserStatus(targetUid: String, status: String): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("users").child(targetUid).child("status").setValue(status).awaitTask()
            Unit
        }
    }

    suspend fun saveAppLimit(targetUid: String, scheduleKey: String, rule: AppTimeLimitRule): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            val payload = rule.copy(updatedAt = System.currentTimeMillis())
            root.child("user_limits").child(targetUid).child(scheduleKey).child(rule.appId).setValue(payload).awaitTask()
            Unit
        }
    }

    suspend fun resetAppUsage(targetUid: String, dateKey: String, appId: String): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("user_limits").child(targetUid).child(dateKey).child(appId)
                .child("usedMinutes").setValue(0).awaitTask()
            root.child("user_limits").child(targetUid).child("daily_default").child(appId)
                .child("usedMinutes").setValue(0).awaitTask()
            Unit
        }
    }

    suspend fun saveWebsiteRestriction(targetUid: String, rule: BlockedWebsiteRule): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            val id = rule.id.ifBlank { root.child("website_restrictions").child(targetUid).push().key ?: "site" }
            val normalized = rule.copy(
                id = id,
                domain = rule.domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/")
            )
            root.child("website_restrictions").child(targetUid).child(id).setValue(normalized).awaitTask()
            Unit
        }
    }

    suspend fun deleteWebsiteRestriction(targetUid: String, siteId: String): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("website_restrictions").child(targetUid).child(siteId).removeValue().awaitTask()
            Unit
        }
    }

    suspend fun addYouTubeChannel(targetUid: String, channel: RestrictedYouTubeChannel): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            val id = channel.id.ifBlank { root.child("youtube_restrictions").child(targetUid).push().key ?: "ch" }
            root.child("youtube_restrictions").child(targetUid).child(id).setValue(channel.copy(id = id)).awaitTask()
            Unit
        }
    }

    suspend fun removeYouTubeChannel(targetUid: String, recordId: String): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("youtube_restrictions").child(targetUid).child(recordId).removeValue().awaitTask()
            Unit
        }
    }

    suspend fun saveStudySchedule(targetUid: String, schedule: StudyScheduleRule): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("study_schedules").child(targetUid).child(schedule.dateKey).setValue(schedule).awaitTask()
            Unit
        }
    }

    suspend fun saveMotivationalMessage(msg: RemoteMotivationalMessage): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            val id = msg.id.ifBlank { root.child("motivational_messages").push().key ?: "msg" }
            root.child("motivational_messages").child(id).setValue(msg.copy(id = id)).awaitTask()
            Unit
        }
    }

    suspend fun deleteMotivationalMessage(id: String): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("motivational_messages").child(id).removeValue().awaitTask()
            Unit
        }
    }

    suspend fun saveEducationalVideo(video: EducationalVideoItem): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            val id = video.id.ifBlank { root.child("educational_videos").push().key ?: "vid" }
            val payload = mapOf(
                "title" to video.title,
                "category" to video.category,
                "channelName" to video.channelName,
                "channelId" to video.channelId,
                "channelUrl" to video.channelUrl,
                "videoURL" to video.videoURL,
                "durationLabel" to video.durationLabel,
                "approved" to video.approved
            )
            root.child("educational_videos").child(id).updateChildren(payload).awaitTask()
            Unit
        }
    }

    suspend fun deleteEducationalVideo(id: String): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("educational_videos").child(id).removeValue().awaitTask()
            Unit
        }
    }

    suspend fun sendNotification(payload: AdminNotificationPayload): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            val outboxRef = root.child("notifications_outbox").push()
            val data = mapOf(
                "title" to payload.title,
                "body" to payload.body,
                "targetUid" to payload.targetUid.ifBlank { "all" },
                "type" to payload.type,
                "createdAt" to ServerValue.TIMESTAMP
            )
            outboxRef.setValue(data).awaitTask()
            Unit
        }
    }

    suspend fun saveGlobalSettings(settings: GlobalAdminSettings): Result<Unit> {
        val root = rootRef() ?: return Result.failure(IllegalStateException("Firebase not initialized"))
        return runCatching {
            root.child("admin_settings").setValue(settings).awaitTask()
            Unit
        }
    }
}
