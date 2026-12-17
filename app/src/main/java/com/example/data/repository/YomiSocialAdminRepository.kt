package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AbuseReport
import com.example.data.model.AdReward
import com.example.data.model.AdminLog
import com.example.data.model.AppSettings
import com.example.data.model.BroadcastNotification
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.PublicProfile
import com.example.data.model.ScheduleItem
import com.example.data.model.TaskItem
import com.example.data.model.Tournament
import com.example.data.model.UserAccount
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class YomiSocialAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in.")
    }

    // --- LEADERBOARD & PUBLIC PROFILES ---
    fun observeLeaderboard(): Flow<List<PublicProfile>> = flow {
        val path = "publicProfiles"
        emitAll(
            db.collection("publicProfiles")
                .whereEqualTo("searchable", true)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun searchPublicProfileByIdOrName(query: String): Result<List<PublicProfile>> {
        val path = "publicProfiles"
        return try {
            requireUserId()
            val q = query.trim().lowercase()
            val snap = db.collection("publicProfiles")
                .whereEqualTo("searchable", true)
                .limit(100)
                .get()
                .await()
            val all = snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val filtered = all.filter {
                it.publicId.lowercase().contains(q) ||
                    it.username.lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q)
            }
            Result.success(filtered)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchSharedSchedulesForUser(targetUid: String): Result<List<ScheduleItem>> {
        val path = "users/$targetUid/dailySchedules"
        return try {
            requireUserId()
            val snap = db.collection("users").document(targetUid).collection("dailySchedules")
                .whereEqualTo("sharedWithFriends", true)
                .limit(30)
                .get()
                .await()
            Result.success(snap.toObjects(ScheduleItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    // --- FRIENDS & FRIEND REQUESTS ---
    fun observeFriendRequests(uid: String): Flow<List<FriendRequest>> = flow {
        val path = "friendRequests"
        emitAll(
            db.collection("friendRequests")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeFriendships(uid: String): Flow<List<Friendship>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun sendFriendRequest(fromUser: UserAccount, target: PublicProfile): Result<Unit> {
        val uid = requireUserId()
        if (target.userId == uid) return Result.failure(IllegalArgumentException("لا يمكنك إرسال طلب صداقة لنفسك"))
        val pair = listOf(uid, target.userId).sorted()
        val reqId = "req_${pair[0]}_${pair[1]}".take(120)
        val path = "friendRequests/$reqId"
        return try {
            db.collection("friendRequests").document(reqId).set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to fromUser.displayName.take(80),
                    "fromPublicId" to fromUser.publicId.take(32),
                    "toUid" to target.userId,
                    "toName" to target.displayName.take(80),
                    "memberUids" to listOf(uid, target.userId),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(request: FriendRequest, accept: Boolean): Result<Unit> {
        val uid = requireUserId()
        val path = "friendRequests/${request.id}"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("friendRequests").document(request.id),
                mapOf(
                    "status" to if (accept) "ACCEPTED" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (accept) {
                val pair = listOf(request.fromUid, request.toUid).sorted()
                val fsId = "fs_${pair[0]}_${pair[1]}".take(120)
                batch.set(
                    db.collection("friendships").document(fsId),
                    mapOf(
                        "memberUids" to pair,
                        "memberNames" to mapOf(request.fromUid to request.fromName, request.toUid to request.toName),
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val chatId = "chat_${pair[0]}_${pair[1]}".take(120)
                batch.set(
                    db.collection("chats").document(chatId),
                    mapOf(
                        "memberUids" to pair,
                        "title" to "${request.fromName} & ${request.toName}".take(120),
                        "groupChat" to false,
                        "lastMessage" to "مرحباً! أصبحنا أصدقاء في يومي",
                        "typingUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockOrUnfriend(friendshipId: String, block: Boolean): Result<Unit> {
        val uid = requireUserId()
        val path = "friendships/$friendshipId"
        return try {
            if (block) {
                db.collection("friendships").document(friendshipId).update(
                    mapOf("status" to "BLOCKED", "blockedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else {
                db.collection("friendships").document(friendshipId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reportUser(targetUid: String, reason: String): Result<Unit> {
        val uid = requireUserId()
        val reportId = "rep_${UUID.randomUUID().toString().take(12)}"
        val path = "reports/$reportId"
        return try {
            db.collection("reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "targetUid" to targetUid,
                    "reason" to reason.trim().take(500),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- CHATS & MESSAGES ---
    fun observeChats(uid: String): Flow<List<ChatRoom>> = flow {
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createGroupChat(title: String, memberUids: List<String>): Result<String> {
        val uid = requireUserId()
        val members = (memberUids + uid).distinct().take(30)
        val chatId = "grp_${UUID.randomUUID().toString().take(12)}"
        val path = "chats/$chatId"
        return try {
            db.collection("chats").document(chatId).set(
                mapOf(
                    "memberUids" to members,
                    "title" to title.trim().take(120),
                    "groupChat" to true,
                    "lastMessage" to "تم إنشاء المجموعة",
                    "typingUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chat: ChatRoom,
        senderName: String,
        text: String,
        messageType: String = "TEXT",
        imageUrl: String = ""
    ): Result<Unit> {
        val uid = requireUserId()
        val msgId = "msg_${UUID.randomUUID().toString().take(12)}"
        val path = "chats/${chat.id}/messages/$msgId"
        return try {
            val batch = db.batch()
            val chatRef = db.collection("chats").document(chat.id)
            val payload = mutableMapOf<String, Any>(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to senderName.take(80),
                "memberUids" to chat.memberUids,
                "text" to text.trim().take(1500),
                "messageType" to messageType,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (imageUrl.isNotBlank()) payload["imageUrl"] = imageUrl.take(1000)
            batch.set(chatRef.collection("messages").document(msgId), payload)
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to text.trim().take(200),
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

    // --- GLOBAL BROADCAST NOTIFICATIONS & TOURNAMENTS ---
    fun observeBroadcastNotifications(): Flow<List<BroadcastNotification>> = flow {
        val path = "broadcastNotifications"
        emitAll(
            db.collection("broadcastNotifications")
                .whereEqualTo("active", true)
                .limit(30)
                .snapshots()
                .map { snap -> snap.toObjects(BroadcastNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereEqualTo("active", true)
                .limit(20)
                .snapshots()
                .map { snap -> snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // --- ADMIN CONTROL ROOM OPERATIONS ---
    fun observeAllUsersForAdmin(): Flow<List<UserAccount>> = flow {
        val path = "users"
        emitAll(
            db.collection("users").limit(100).snapshots()
                .map { snap -> snap.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllWithdrawalsForAdmin(): Flow<List<WithdrawalRequest>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals").limit(100).snapshots()
                .map { snap -> snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllReportsForAdmin(): Flow<List<AbuseReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection("reports").limit(60).snapshots()
                .map { snap -> snap.toObjects(AbuseReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllAdRewardsForAdmin(): Flow<List<AdReward>> = flow {
        val path = "adRewards"
        emitAll(
            db.collection("adRewards").limit(100).snapshots()
                .map { snap -> snap.toObjects(AdReward::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = flow {
        val path = "adminLogs"
        emitAll(
            db.collection("adminLogs").orderBy("createdAt", Query.Direction.DESCENDING).limit(80).snapshots()
                .map { snap -> snap.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun adminSendBroadcastNotification(title: String, body: String, highPriority: Boolean): Result<Unit> {
        val uid = requireUserId()
        val email = auth.currentUser?.email.orEmpty()
        val bcId = "bc_${UUID.randomUUID().toString().take(12)}"
        val path = "broadcastNotifications/$bcId"
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("broadcastNotifications").document(bcId),
                mapOf(
                    "title" to title.trim().take(160),
                    "body" to body.trim().take(800),
                    "priority" to if (highPriority) "HIGH" else "NORMAL",
                    "sentByEmail" to email,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to uid,
                    "adminEmail" to email,
                    "action" to "BROADCAST_NOTIFICATION",
                    "targetId" to bcId,
                    "details" to title.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun adminAdjustUserPoints(targetUid: String, delta: Long, reason: String): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email.orEmpty()
        val path = "users/$targetUid"
        return try {
            require(reason.isNotBlank()) { "يجب كتابة سبب التعديل" }
            val userRef = db.collection("users").document(targetUid)
            val snap = userRef.get().await()
            val avail = (snap.getLong("availablePoints") ?: 0L) + delta
            val total = (snap.getLong("totalEarnedPoints") ?: 0L) + (if (delta > 0) delta else 0L)
            val safeAvail = avail.coerceAtLeast(0L)
            val newLevel = (total / 300L) + 1L

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "availablePoints" to safeAvail,
                    "totalEarnedPoints" to total,
                    "level" to newLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("publicProfiles").document(targetUid),
                mapOf(
                    "availablePoints" to safeAvail,
                    "totalEarnedPoints" to total,
                    "level" to newLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userRef.collection("pointsLedger").document("led_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "userId" to targetUid,
                    "delta" to delta,
                    "entryType" to "ADMIN_ADJUST",
                    "reason" to "تعديل إداري: ${reason.take(160)}",
                    "refId" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "ADJUST_POINTS",
                    "targetId" to targetUid,
                    "details" to "Delta=$delta | $reason",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun adminToggleUserBan(targetUid: String, ban: Boolean): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email.orEmpty()
        val path = "users/$targetUid"
        return try {
            val batch = db.batch()
            batch.update(db.collection("users").document(targetUid), mapOf("banned" to ban, "updatedAt" to FieldValue.serverTimestamp()))
            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to if (ban) "BAN_USER" else "UNBAN_USER",
                    "targetId" to targetUid,
                    "details" to "banned=$ban",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun adminProcessWithdrawal(
        withdrawal: WithdrawalRequest,
        newStatus: String,
        transferRef: String = ""
    ): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email.orEmpty()
        val path = "withdrawals/${withdrawal.id}"
        return try {
            val userRef = db.collection("users").document(withdrawal.userId)
            val userSnap = userRef.get().await()
            val avail = userSnap.getLong("availablePoints") ?: 0L
            val reserved = userSnap.getLong("reservedPoints") ?: 0L

            val batch = db.batch()
            batch.update(
                db.collection("withdrawals").document(withdrawal.id),
                mapOf(
                    "status" to newStatus,
                    "transferRef" to transferRef.trim().take(80),
                    "reviewedBy" to adminEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (newStatus == "Paid") {
                batch.update(
                    userRef,
                    mapOf(
                        "reservedPoints" to (reserved - withdrawal.pointsRequested).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userRef.collection("pointsLedger").document("led_paid_${withdrawal.id}"),
                    mapOf(
                        "userId" to withdrawal.userId,
                        "delta" to -withdrawal.pointsRequested,
                        "entryType" to "PAID_WITHDRAWAL",
                        "reason" to "تم الدفع (${withdrawal.referenceCode}) مرجع: $transferRef",
                        "refId" to withdrawal.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (newStatus == "Rejected") {
                batch.update(
                    userRef,
                    mapOf(
                        "availablePoints" to (avail + withdrawal.pointsRequested),
                        "reservedPoints" to (reserved - withdrawal.pointsRequested).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userRef.collection("pointsLedger").document("led_ref_${withdrawal.id}"),
                    mapOf(
                        "userId" to withdrawal.userId,
                        "delta" to withdrawal.pointsRequested,
                        "entryType" to "REFUND_WITHDRAWAL",
                        "reason" to "إرجاع نقاط طلب مرفوض (${withdrawal.referenceCode})",
                        "refId" to withdrawal.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "WITHDRAWAL_$newStatus",
                    "targetId" to withdrawal.id,
                    "details" to "Points=${withdrawal.pointsRequested} | Ref=$transferRef",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun adminPublishTask(task: TaskItem): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email.orEmpty()
        val taskId = task.id.ifBlank { "adm_task_${UUID.randomUUID().toString().take(10)}" }
        val path = "tasks/$taskId"
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("tasks").document(taskId),
                mapOf(
                    "title" to task.title.trim().take(140),
                    "description" to task.description.trim().take(600),
                    "category" to task.category.ifBlank { "CHALLENGE" },
                    "points" to task.points.coerceIn(5L, 5000L),
                    "difficulty" to task.difficulty.ifBlank { "MEDIUM" },
                    "durationMinutes" to task.durationMinutes.coerceIn(1L, 1440L),
                    "taskType" to task.taskType.ifBlank { "ADMIN" },
                    "proofType" to task.proofType.ifBlank { "SELF" },
                    "featuredDaily" to task.featuredDaily,
                    "weeklyChallenge" to task.weeklyChallenge,
                    "active" to task.active,
                    "createdBy" to adminUid,
                    "expiresAtText" to task.expiresAtText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "PUBLISH_TASK",
                    "targetId" to taskId,
                    "details" to task.title.take(140),
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun adminCreateTournament(title: String, description: String, rewardPoints: Long): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email.orEmpty()
        val id = "trn_${UUID.randomUUID().toString().take(10)}"
        val path = "tournaments/$id"
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("tournaments").document(id),
                mapOf(
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(600),
                    "rewardPoints" to rewardPoints.coerceIn(50L, 50000L),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "CREATE_TOURNAMENT",
                    "targetId" to id,
                    "details" to title.take(140),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveAppSettings(settings: AppSettings): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email.orEmpty()
        val path = "appSettings/global"
        return try {
            val batch = db.batch()
            batch.set(
                db.collection("appSettings").document("global"),
                mapOf(
                    "appName" to settings.appName.ifBlank { "YOMI" }.take(50),
                    "supportPhone" to settings.supportPhone.trim().ifBlank { "01129962482" }.take(25),
                    "pointsPer20Egp" to settings.pointsPer20Egp.coerceAtLeast(10L),
                    "minWithdrawalPoints" to settings.minWithdrawalPoints.coerceAtLeast(100L),
                    "tasksEnabled" to settings.tasksEnabled,
                    "challengesEnabled" to settings.challengesEnabled,
                    "adsEnabled" to settings.adsEnabled,
                    "admobBannerId" to settings.admobBannerId.take(120),
                    "admobInterstitialId" to settings.admobInterstitialId.take(120),
                    "admobRewardedId" to settings.admobRewardedId.take(120),
                    "rewardAdPoints" to settings.rewardAdPoints.coerceIn(0L, 100L),
                    "defaultLanguage" to settings.defaultLanguage.ifBlank { "ar" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "UPDATE_APP_SETTINGS",
                    "targetId" to "global",
                    "details" to "SupportPhone=${settings.supportPhone} | Ads=${settings.adsEnabled}",
                    "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun adminResolveReport(reportId: String, status: String): Result<Unit> {
        val adminUid = requireUserId()
        val adminEmail = auth.currentUser?.email.orEmpty()
        val path = "reports/$reportId"
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("reports").document(reportId),
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("adminLogs").document("log_${UUID.randomUUID().toString().take(12)}"),
                mapOf(
                    "adminUid" to adminUid,
                    "adminEmail" to adminEmail,
                    "action" to "RESOLVE_REPORT",
                    "targetId" to reportId,
                    "details" to "status=$status",
                    "createdAt" to FieldValue.serverTimestamp()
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
}
