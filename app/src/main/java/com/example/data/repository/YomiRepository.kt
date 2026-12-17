package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.catalog.TaskCatalogEngine
import com.example.data.local.LocalLessonEntity
import com.example.data.local.LocalNotificationEntity
import com.example.data.local.LocalPointsLedgerEntity
import com.example.data.local.LocalScheduleEntity
import com.example.data.local.LocalTaskCompletionEntity
import com.example.data.local.LocalUserSnapshotEntity
import com.example.data.local.YomiLocalDao
import com.example.data.local.YomiLocalDatabase
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AdReward
import com.example.data.model.AppSettings
import com.example.data.model.LessonItem
import com.example.data.model.PointsLedgerEntry
import com.example.data.model.ScheduleItem
import com.example.data.model.TaskCompletion
import com.example.data.model.TaskItem
import com.example.data.model.UserAccount
import com.example.data.model.UserNotification
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class YomiRepository(
    val db: FirebaseFirestore,
    val localDao: YomiLocalDao,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDao = YomiLocalDatabase.getInstance(context.applicationContext).dao()
    )

    companion object {
        const val ADMIN_EMAIL = "mr77banda@gmail.com"
        const val OFFLINE_UID = "offline_local"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing cloud data.")
    }

    fun isVerifiedPrimaryAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    // --- BOOTSTRAP & USER PROFILE SYNC ---
    suspend fun ensureUserInitialized(firebaseUser: FirebaseUser): Result<Unit> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val email = firebaseUser.email.orEmpty()
            val displayName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                ?: email.substringBefore("@").ifBlank { "عضو يومي" }
            val publicId = "YM" + uid.take(6).uppercase()
            val safeUsername = displayName.replace(Regex("[^a-zA-Z0-9_\\u0600-\\u06FF]"), "_").take(25).ifBlank { "yomi_${uid.take(5)}" }

            if (!snap.exists()) {
                val batch = db.batch()
                val userMap = mapOf(
                    "userId" to uid,
                    "publicId" to publicId,
                    "username" to safeUsername,
                    "displayName" to displayName,
                    "bio" to "أسعى لإنجاز أفضل كل يوم",
                    "photoUrl" to (firebaseUser.photoUrl?.toString().orEmpty()),
                    "coverUrl" to "",
                    "role" to "USER",
                    "banned" to false,
                    "availablePoints" to 0L,
                    "reservedPoints" to 0L,
                    "totalEarnedPoints" to 0L,
                    "level" to 1L,
                    "streakDays" to 1L,
                    "completedTasksCount" to 0L,
                    "online" to true,
                    "privacyShowOnline" to true,
                    "privacyShowLastSeen" to true,
                    "privacyShareSchedule" to true,
                    "privacyShowAchievements" to true,
                    "privacyAllowFriendRequests" to true,
                    "badges" to listOf("بداية موفقة"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, userMap)

                val privateMap = mapOf(
                    "userId" to uid,
                    "email" to email,
                    "defaultWalletPhone" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef.collection("private").document("info"), privateMap)

                val publicMap = mapOf(
                    "userId" to uid,
                    "publicId" to publicId,
                    "username" to safeUsername,
                    "displayName" to displayName,
                    "bio" to "أسعى لإنجاز أفضل كل يوم",
                    "photoUrl" to (firebaseUser.photoUrl?.toString().orEmpty()),
                    "availablePoints" to 0L,
                    "totalEarnedPoints" to 0L,
                    "dailyPoints" to 0L,
                    "weeklyPoints" to 0L,
                    "monthlyPoints" to 0L,
                    "level" to 1L,
                    "completedTasksCount" to 0L,
                    "searchable" to true,
                    "online" to true,
                    "privacyShowOnline" to true,
                    "privacyShareSchedule" to true,
                    "privacyShowAchievements" to true,
                    "privacyAllowFriendRequests" to true,
                    "badges" to listOf("بداية موفقة"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("publicProfiles").document(uid), publicMap)

                if (isVerifiedPrimaryAdmin(firebaseUser)) {
                    batch.set(
                        db.collection("admins").document(uid),
                        mapOf("email" to email, "grantedAt" to FieldValue.serverTimestamp())
                    )
                }
                batch.commit().await()
            } else if (isVerifiedPrimaryAdmin(firebaseUser)) {
                val adminRef = db.collection("admins").document(uid)
                if (!adminRef.get().await().exists()) {
                    adminRef.set(mapOf("email" to email, "grantedAt" to FieldValue.serverTimestamp())).await()
                }
            }

            // Ensure default global settings exist if Admin logs in
            if (isVerifiedPrimaryAdmin(firebaseUser)) {
                val settingsRef = db.collection("appSettings").document("global")
                if (!settingsRef.get().await().exists()) {
                    settingsRef.set(
                        mapOf(
                            "appName" to "YOMI",
                            "supportPhone" to "01129962482",
                            "pointsPer20Egp" to 300L,
                            "minWithdrawalPoints" to 300L,
                            "tasksEnabled" to true,
                            "challengesEnabled" to true,
                            "adsEnabled" to true,
                            "admobBannerId" to "ca-app-pub-3940256099942544/6300978111",
                            "admobInterstitialId" to "ca-app-pub-3940256099942544/1033173712",
                            "admobRewardedId" to "ca-app-pub-3940256099942544/5224354917",
                            "rewardAdPoints" to 15L,
                            "defaultLanguage" to "ar",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Sync any offline local completions/schedules when returning online
            syncOfflineQueueToCloud(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncOfflineQueueToCloud(uid: String) {
        try {
            val unsyncedTasks = localDao.getUnsyncedCompletions(uid)
            unsyncedTasks.forEach { local ->
                val res = completeTaskCloud(
                    uid = uid,
                    task = TaskItem(
                        id = local.taskId,
                        title = local.taskTitle,
                        points = local.pointsAwarded,
                        taskType = "DAILY",
                        proofType = "SELF"
                    ),
                    proofNote = "مزامنة أوفلاين"
                )
                if (res.isSuccess) localDao.markCompletionSynced(local.completionKey)
            }
            val unsyncedSched = localDao.getUnsyncedSchedules(uid)
            unsyncedSched.forEach { s ->
                val item = ScheduleItem(
                    id = s.id,
                    userId = uid,
                    title = s.title,
                    description = s.description,
                    dateKey = s.dateKey,
                    timeText = s.timeText,
                    repeatRule = s.repeatRule,
                    priority = s.priority,
                    colorHex = s.colorHex,
                    reminderMinutes = s.reminderMinutes,
                    completed = s.completed,
                    sharedWithFriends = s.sharedWithFriends
                )
                if (saveScheduleCloud(uid, item).isSuccess) {
                    localDao.upsertSchedule(s.copy(syncedToCloud = true))
                }
            }
            val unsyncedLessons = localDao.getUnsyncedLessons(uid)
            unsyncedLessons.forEach { l ->
                val item = LessonItem(
                    id = l.id,
                    userId = uid,
                    subject = l.subject,
                    lessonTitle = l.lessonTitle,
                    teacherName = l.teacherName,
                    timeText = l.timeText,
                    dateKey = l.dateKey,
                    lessonUrl = l.lessonUrl,
                    homework = l.homework,
                    completed = l.completed
                )
                if (saveLessonCloud(uid, item).isSuccess) {
                    localDao.upsertLesson(l.copy(syncedToCloud = true))
                }
            }
        } catch (_: Exception) {
        }
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    val acct = snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (acct != null) {
                        localDao.upsertUserSnapshot(
                            LocalUserSnapshotEntity(
                                uid = uid,
                                displayName = acct.displayName,
                                username = acct.username,
                                publicId = acct.publicId,
                                bio = acct.bio,
                                availablePoints = acct.availablePoints,
                                reservedPoints = acct.reservedPoints,
                                totalEarnedPoints = acct.totalEarnedPoints,
                                level = acct.level,
                                streakDays = acct.streakDays,
                                completedTasksCount = acct.completedTasksCount,
                                supportPhone = "01129962482",
                                updatedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                    acct
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppSettings(): Flow<AppSettings> = flow {
        val path = "appSettings/global"
        emitAll(
            db.collection("appSettings").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppSettings()
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    emit(AppSettings())
                }
        )
    }

    // --- PROFILE EDITING ---
    suspend fun updateProfile(
        uid: String,
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String,
        coverUrl: String,
        privacyShowOnline: Boolean,
        privacyShowLastSeen: Boolean,
        privacyShareSchedule: Boolean,
        privacyShowAchievements: Boolean,
        privacyAllowFriendRequests: Boolean
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            val cleanDisplay = displayName.trim().take(60)
            val cleanUser = username.trim().take(40)
            require(cleanDisplay.isNotEmpty() && cleanUser.length >= 2) { "Invalid profile fields" }

            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "displayName" to cleanDisplay,
                    "username" to cleanUser,
                    "bio" to bio.trim().take(240),
                    "photoUrl" to photoUrl.take(1000),
                    "coverUrl" to coverUrl.take(1000),
                    "privacyShowOnline" to privacyShowOnline,
                    "privacyShowLastSeen" to privacyShowLastSeen,
                    "privacyShareSchedule" to privacyShareSchedule,
                    "privacyShowAchievements" to privacyShowAchievements,
                    "privacyAllowFriendRequests" to privacyAllowFriendRequests,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(uid),
                mapOf(
                    "displayName" to cleanDisplay,
                    "username" to cleanUser,
                    "bio" to bio.trim().take(240),
                    "photoUrl" to photoUrl.take(1000),
                    "privacyShowOnline" to privacyShowOnline,
                    "privacyShareSchedule" to privacyShareSchedule,
                    "privacyShowAchievements" to privacyShowAchievements,
                    "privacyAllowFriendRequests" to privacyAllowFriendRequests,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- TASKS & COMPLETIONS (ONLINE + OFFLINE) ---
    fun observeCloudTasks(): Flow<List<TaskItem>> = flow {
        val path = "tasks"
        emitAll(
            db.collection("tasks")
                .whereEqualTo("active", true)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTaskCompletions(uid: String): Flow<List<TaskCompletion>> = flow {
        val path = "users/$uid/taskCompletions"
        emitAll(
            db.collection("users").document(uid).collection("taskCompletions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(TaskCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createPersonalTask(uid: String, task: TaskItem): Result<Unit> {
        val docId = "personal_${UUID.randomUUID().toString().take(10)}"
        val path = "tasks/$docId"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            val safePoints = task.points.coerceIn(5L, 150L)
            val payload = mapOf(
                "title" to task.title.trim().take(140),
                "description" to task.description.trim().take(600),
                "category" to task.category.ifBlank { "SELF_DEV" },
                "points" to safePoints,
                "difficulty" to task.difficulty.ifBlank { "MEDIUM" },
                "durationMinutes" to task.durationMinutes.coerceIn(1L, 1440L),
                "taskType" to "PERSONAL",
                "proofType" to task.proofType.ifBlank { "SELF" },
                "featuredDaily" to false,
                "weeklyChallenge" to false,
                "active" to true,
                "createdBy" to uid,
                "expiresAtText" to task.expiresAtText,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("tasks").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeTaskOffline(uid: String, task: TaskItem): Result<Unit> {
        return try {
            val periodKey = TaskCatalogEngine.periodKeyFor(task.taskType)
            val completionKey = "${task.id}_$periodKey".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            if (localDao.hasCompletion(completionKey)) {
                return Result.failure(IllegalStateException("تم إنجاز هذه المهمة بالفعل في هذه الفترة."))
            }
            val now = System.currentTimeMillis()
            val points = task.points.coerceIn(1L, 250L)
            localDao.insertCompletion(
                LocalTaskCompletionEntity(
                    completionKey = completionKey,
                    userId = uid,
                    taskId = task.id,
                    taskTitle = task.title,
                    periodKey = periodKey,
                    pointsAwarded = points,
                    syncedToCloud = false,
                    createdAtMillis = now
                )
            )
            localDao.insertPointsEntry(
                LocalPointsLedgerEntity(
                    id = "loc_${UUID.randomUUID().toString().take(8)}",
                    userId = uid,
                    delta = points,
                    entryType = "EARN_TASK",
                    reason = "إنجاز (أوفلاين): ${task.title}",
                    createdAtMillis = now
                )
            )
            val snap = localDao.getUserSnapshot(uid) ?: LocalUserSnapshotEntity(
                uid = uid,
                displayName = "ضيف يومي",
                username = "yomi_offline",
                publicId = "YMOFFLINE",
                bio = "وضع العمل بدون إنترنت",
                availablePoints = 0L,
                reservedPoints = 0L,
                totalEarnedPoints = 0L,
                level = 1L,
                streakDays = 1L,
                completedTasksCount = 0L,
                supportPhone = "01129962482",
                updatedAtMillis = now
            )
            val newTotal = snap.totalEarnedPoints + points
            val newLevel = (newTotal / 300L) + 1L
            localDao.upsertUserSnapshot(
                snap.copy(
                    availablePoints = snap.availablePoints + points,
                    totalEarnedPoints = newTotal,
                    level = newLevel,
                    completedTasksCount = snap.completedTasksCount + 1L,
                    updatedAtMillis = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completeTaskCloud(uid: String, task: TaskItem, proofNote: String = ""): Result<Unit> {
        val periodKey = TaskCatalogEngine.periodKeyFor(task.taskType)
        val completionId = "${task.id}_$periodKey".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val path = "users/$uid/taskCompletions/$completionId"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            val compRef = db.collection("users").document(uid).collection("taskCompletions").document(completionId)
            if (compRef.get().await().exists()) {
                return Result.failure(IllegalStateException("تم احتساب هذه المهمة مسبقًا لهذه الفترة."))
            }

            val requiresReview = task.proofType == "PHOTO" || (task.proofType == "TEXT" && task.taskType == "ADMIN")
            val awardedPoints = if (requiresReview) 0L else task.points.coerceIn(1L, 250L)
            val status = if (requiresReview) "PENDING_REVIEW" else "APPROVED"

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val curAvail = userSnap.getLong("availablePoints") ?: 0L
            val curTotal = userSnap.getLong("totalEarnedPoints") ?: 0L
            val curCompleted = userSnap.getLong("completedTasksCount") ?: 0L
            val newTotal = curTotal + awardedPoints
            val newLevel = (newTotal / 300L) + 1L

            val batch = db.batch()
            batch.set(
                compRef,
                mapOf(
                    "userId" to uid,
                    "taskId" to task.id,
                    "taskTitle" to task.title.take(140),
                    "periodKey" to periodKey,
                    "pointsAwarded" to if (requiresReview) task.points.coerceIn(1L, 500L) else awardedPoints,
                    "proofNote" to proofNote.take(500),
                    "proofStatus" to status,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            if (!requiresReview) {
                val ledgerId = "led_${UUID.randomUUID().toString().take(12)}"
                batch.set(
                    userRef.collection("pointsLedger").document(ledgerId),
                    mapOf(
                        "userId" to uid,
                        "delta" to awardedPoints,
                        "entryType" to "EARN_TASK",
                        "reason" to "إنجاز: ${task.title.take(120)}",
                        "refId" to completionId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    userRef,
                    mapOf(
                        "availablePoints" to (curAvail + awardedPoints),
                        "totalEarnedPoints" to newTotal,
                        "level" to newLevel,
                        "completedTasksCount" to (curCompleted + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("publicProfiles").document(uid),
                    mapOf(
                        "availablePoints" to (curAvail + awardedPoints),
                        "totalEarnedPoints" to newTotal,
                        "dailyPoints" to FieldValue.increment(awardedPoints),
                        "weeklyPoints" to FieldValue.increment(awardedPoints),
                        "monthlyPoints" to FieldValue.increment(awardedPoints),
                        "level" to newLevel,
                        "completedTasksCount" to (curCompleted + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            localDao.insertCompletion(
                LocalTaskCompletionEntity(
                    completionKey = completionId,
                    userId = uid,
                    taskId = task.id,
                    taskTitle = task.title,
                    periodKey = periodKey,
                    pointsAwarded = awardedPoints,
                    syncedToCloud = true,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- POINTS LEDGER & REWARDED ADS ---
    fun observePointsLedger(uid: String): Flow<List<PointsLedgerEntry>> = flow {
        val path = "users/$uid/pointsLedger"
        emitAll(
            db.collection("users").document(uid).collection("pointsLedger")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap -> snap.toObjects(PointsLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun claimVerifiedAdReward(uid: String, adUnitId: String, points: Long): Result<Unit> {
        val rewardId = "ad_${UUID.randomUUID().toString().take(12)}"
        val path = "adRewards/$rewardId"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            val safePoints = points.coerceIn(1L, 50L)
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val curAvail = userSnap.getLong("availablePoints") ?: 0L
            val curTotal = userSnap.getLong("totalEarnedPoints") ?: 0L
            val newTotal = curTotal + safePoints
            val newLevel = (newTotal / 300L) + 1L

            val batch = db.batch()
            batch.set(
                db.collection("adRewards").document(rewardId),
                mapOf(
                    "userId" to uid,
                    "adUnitId" to adUnitId.take(120),
                    "placement" to "REWARDED_BOOST",
                    "pointsAwarded" to safePoints,
                    "verified" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("pointsLedger").document("led_$rewardId"),
                mapOf(
                    "userId" to uid,
                    "delta" to safePoints,
                    "entryType" to "EARN_AD",
                    "reason" to "مكافأة مشاهدة إعلان معتمدة",
                    "refId" to rewardId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "availablePoints" to (curAvail + safePoints),
                    "totalEarnedPoints" to newTotal,
                    "level" to newLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(uid),
                mapOf(
                    "availablePoints" to (curAvail + safePoints),
                    "totalEarnedPoints" to newTotal,
                    "dailyPoints" to FieldValue.increment(safePoints),
                    "weeklyPoints" to FieldValue.increment(safePoints),
                    "monthlyPoints" to FieldValue.increment(safePoints),
                    "level" to newLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- WALLET & WITHDRAWALS (300 PTS = 20 EGP, RESERVATION PATTERN) ---
    fun observeUserWithdrawals(uid: String): Flow<List<WithdrawalRequest>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun requestWithdrawal(
        uid: String,
        userName: String,
        pointsRequested: Long,
        method: String,
        walletPhone: String
    ): Result<String> {
        val wdId = "wd_${UUID.randomUUID().toString().take(12)}"
        val path = "withdrawals/$wdId"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            require(pointsRequested >= 300L) { "الحد الأدنى للسحب 300 نقطة (20 جنيهًا)" }
            val cleanPhone = walletPhone.trim()
            require(Regex("^01[0125][0-9]{8}$").matches(cleanPhone)) { "أدخل رقم محفظة مصري صحيح (11 رقمًا)" }
            require(method in listOf("VODAFONE_CASH", "ETISALAT_CASH")) { "وسيلة سحب غير صالحة" }

            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val avail = snap.getLong("availablePoints") ?: 0L
            val reserved = snap.getLong("reservedPoints") ?: 0L
            if (avail < pointsRequested) {
                return Result.failure(IllegalStateException("رصيد النقاط المتاح غير كافٍ."))
            }

            val amountEgp = (pointsRequested / 300.0) * 20.0
            val refCode = "YOMI-${System.currentTimeMillis().toString().takeLast(6)}"

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "availablePoints" to (avail - pointsRequested),
                    "reservedPoints" to (reserved + pointsRequested),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("withdrawals").document(wdId),
                mapOf(
                    "userId" to uid,
                    "userName" to userName.take(80),
                    "pointsRequested" to pointsRequested,
                    "amountEgp" to amountEgp,
                    "method" to method,
                    "walletPhone" to cleanPhone,
                    "referenceCode" to refCode,
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("pointsLedger").document("led_$wdId"),
                mapOf(
                    "userId" to uid,
                    "delta" to -pointsRequested,
                    "entryType" to "RESERVE_WITHDRAWAL",
                    "reason" to "حجز نقاط لطلب سحب ($refCode)",
                    "refId" to wdId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- SCHEDULE & LESSONS (CLOUD + OFFLINE) ---
    fun observeSchedules(uid: String): Flow<List<ScheduleItem>> = flow {
        val path = "users/$uid/dailySchedules"
        emitAll(
            db.collection("users").document(uid).collection("dailySchedules")
                .snapshots()
                .map { snap -> snap.toObjects(ScheduleItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveSchedule(uid: String, item: ScheduleItem, isOnline: Boolean): Result<Unit> {
        val id = item.id.ifBlank { "sch_${UUID.randomUUID().toString().take(10)}" }
        localDao.upsertSchedule(
            LocalScheduleEntity(
                id = id,
                userId = uid,
                title = item.title,
                description = item.description,
                dateKey = item.dateKey,
                timeText = item.timeText,
                repeatRule = item.repeatRule,
                priority = item.priority,
                colorHex = item.colorHex,
                reminderMinutes = item.reminderMinutes,
                completed = item.completed,
                sharedWithFriends = item.sharedWithFriends,
                syncedToCloud = false,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        if (!isOnline || auth.currentUser?.uid != uid) return Result.success(Unit)
        val cloudRes = saveScheduleCloud(uid, item.copy(id = id))
        if (cloudRes.isSuccess) {
            localDao.upsertSchedule(
                LocalScheduleEntity(
                    id = id, userId = uid, title = item.title, description = item.description,
                    dateKey = item.dateKey, timeText = item.timeText, repeatRule = item.repeatRule,
                    priority = item.priority, colorHex = item.colorHex, reminderMinutes = item.reminderMinutes,
                    completed = item.completed, sharedWithFriends = item.sharedWithFriends,
                    syncedToCloud = true, updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        return cloudRes
    }

    private suspend fun saveScheduleCloud(uid: String, item: ScheduleItem): Result<Unit> {
        val id = item.id.ifBlank { "sch_${UUID.randomUUID().toString().take(10)}" }
        val path = "users/$uid/dailySchedules/$id"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            val ref = db.collection("users").document(uid).collection("dailySchedules").document(id)
            val exists = ref.get().await().exists()
            if (!exists) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to item.title.take(140),
                        "description" to item.description.take(500),
                        "dateKey" to item.dateKey.ifBlank { TaskCatalogEngine.currentDailyPeriodKey() },
                        "timeText" to item.timeText.ifBlank { "09:00" },
                        "repeatRule" to item.repeatRule,
                        "priority" to item.priority,
                        "colorHex" to item.colorHex,
                        "reminderMinutes" to item.reminderMinutes,
                        "completed" to item.completed,
                        "sharedWithFriends" to item.sharedWithFriends,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to item.title.take(140),
                        "description" to item.description.take(500),
                        "dateKey" to item.dateKey,
                        "timeText" to item.timeText,
                        "repeatRule" to item.repeatRule,
                        "priority" to item.priority,
                        "colorHex" to item.colorHex,
                        "reminderMinutes" to item.reminderMinutes,
                        "completed" to item.completed,
                        "sharedWithFriends" to item.sharedWithFriends,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSchedule(uid: String, id: String, isOnline: Boolean): Result<Unit> {
        localDao.deleteSchedule(id)
        if (!isOnline || auth.currentUser?.uid != uid) return Result.success(Unit)
        val path = "users/$uid/dailySchedules/$id"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            db.collection("users").document(uid).collection("dailySchedules").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeLessons(uid: String): Flow<List<LessonItem>> = flow {
        val path = "users/$uid/lessons"
        emitAll(
            db.collection("users").document(uid).collection("lessons")
                .snapshots()
                .map { snap -> snap.toObjects(LessonItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveLesson(uid: String, item: LessonItem, isOnline: Boolean): Result<Unit> {
        val id = item.id.ifBlank { "les_${UUID.randomUUID().toString().take(10)}" }
        localDao.upsertLesson(
            LocalLessonEntity(
                id = id, userId = uid, subject = item.subject, lessonTitle = item.lessonTitle,
                teacherName = item.teacherName, timeText = item.timeText, dateKey = item.dateKey,
                lessonUrl = item.lessonUrl, homework = item.homework, completed = item.completed,
                syncedToCloud = false, updatedAtMillis = System.currentTimeMillis()
            )
        )
        if (!isOnline || auth.currentUser?.uid != uid) return Result.success(Unit)
        val res = saveLessonCloud(uid, item.copy(id = id))
        if (res.isSuccess) {
            localDao.upsertLesson(
                LocalLessonEntity(
                    id = id, userId = uid, subject = item.subject, lessonTitle = item.lessonTitle,
                    teacherName = item.teacherName, timeText = item.timeText, dateKey = item.dateKey,
                    lessonUrl = item.lessonUrl, homework = item.homework, completed = item.completed,
                    syncedToCloud = true, updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
        return res
    }

    private suspend fun saveLessonCloud(uid: String, item: LessonItem): Result<Unit> {
        val id = item.id.ifBlank { "les_${UUID.randomUUID().toString().take(10)}" }
        val path = "users/$uid/lessons/$id"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            val ref = db.collection("users").document(uid).collection("lessons").document(id)
            if (!ref.get().await().exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "subject" to item.subject.take(100),
                        "lessonTitle" to item.lessonTitle.take(140),
                        "teacherName" to item.teacherName.take(100),
                        "timeText" to item.timeText.ifBlank { "16:00" },
                        "dateKey" to item.dateKey.ifBlank { TaskCatalogEngine.currentDailyPeriodKey() },
                        "lessonUrl" to item.lessonUrl.take(500),
                        "homework" to item.homework.take(400),
                        "completed" to item.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "subject" to item.subject.take(100),
                        "lessonTitle" to item.lessonTitle.take(140),
                        "teacherName" to item.teacherName.take(100),
                        "timeText" to item.timeText,
                        "dateKey" to item.dateKey,
                        "lessonUrl" to item.lessonUrl.take(500),
                        "homework" to item.homework.take(400),
                        "completed" to item.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(uid: String, id: String, isOnline: Boolean): Result<Unit> {
        localDao.deleteLesson(id)
        if (!isOnline || auth.currentUser?.uid != uid) return Result.success(Unit)
        val path = "users/$uid/lessons/$id"
        return try {
            require(requireUserId() == uid) { "UID mismatch" }
            db.collection("users").document(uid).collection("lessons").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- USER NOTIFICATIONS ---
    fun observeUserNotifications(uid: String): Flow<List<UserNotification>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(uid: String, notifId: String, isOnline: Boolean): Result<Unit> {
        localDao.markNotificationRead(notifId)
        if (!isOnline || auth.currentUser?.uid != uid) return Result.success(Unit)
        val path = "users/$uid/notifications/$notifId"
        return try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update("readStatus", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLocalNotification(uid: String, title: String, body: String, type: String, targetRoute: String = "") {
        localDao.insertNotification(
            LocalNotificationEntity(
                id = "notif_${UUID.randomUUID().toString().take(10)}",
                userId = uid,
                title = title,
                body = body,
                type = type,
                targetRoute = targetRoute,
                readStatus = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }
}
