package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val coverUrl: String = "",
    val role: String = "USER",
    val banned: Boolean = false,
    val availablePoints: Long = 0L,
    val reservedPoints: Long = 0L,
    val totalEarnedPoints: Long = 0L,
    val level: Long = 1L,
    val streakDays: Long = 0L,
    val completedTasksCount: Long = 0L,
    val online: Boolean = true,
    val privacyShowOnline: Boolean = true,
    val privacyShowLastSeen: Boolean = true,
    val privacyShareSchedule: Boolean = true,
    val privacyShowAchievements: Boolean = true,
    val privacyAllowFriendRequests: Boolean = true,
    val badges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val defaultWalletPhone: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val availablePoints: Long = 0L,
    val totalEarnedPoints: Long = 0L,
    val dailyPoints: Long = 0L,
    val weeklyPoints: Long = 0L,
    val monthlyPoints: Long = 0L,
    val level: Long = 1L,
    val completedTasksCount: Long = 0L,
    val searchable: Boolean = true,
    val online: Boolean = false,
    val privacyShowOnline: Boolean = true,
    val privacyShareSchedule: Boolean = true,
    val privacyShowAchievements: Boolean = true,
    val privacyAllowFriendRequests: Boolean = true,
    val badges: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val points: Long = 20L,
    val difficulty: String = "MEDIUM",
    val durationMinutes: Long = 15L,
    val taskType: String = "DAILY",
    val proofType: String = "SELF",
    val featuredDaily: Boolean = false,
    val weeklyChallenge: Boolean = false,
    val active: Boolean = true,
    val createdBy: String = "",
    val expiresAtText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskCompletion(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskId: String = "",
    val taskTitle: String = "",
    val periodKey: String = "",
    val pointsAwarded: Long = 0L,
    val proofNote: String = "",
    val proofStatus: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PointsLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val delta: Long = 0L,
    val entryType: String = "EARN_TASK",
    val reason: String = "",
    val refId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduleItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val dateKey: String = "",
    val timeText: String = "",
    val repeatRule: String = "NONE",
    val priority: String = "MEDIUM",
    val colorHex: String = "#6D28D9",
    val reminderMinutes: Long = 15L,
    val completed: Boolean = false,
    val sharedWithFriends: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val lessonTitle: String = "",
    val teacherName: String = "",
    val timeText: String = "",
    val dateKey: String = "",
    val lessonUrl: String = "",
    val homework: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "GENERAL",
    val targetRoute: String = "",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromPublicId: String = "",
    val toUid: String = "",
    val toName: String = "",
    val memberUids: List<String> = emptyList(),
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val status: String = "ACTIVE",
    val blockedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val groupChat: Boolean = false,
    val lastMessage: String = "",
    val typingUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val imageUrl: String = "",
    val messageType: String = "TEXT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val pointsRequested: Long = 300L,
    val amountEgp: Double = 20.0,
    val method: String = "VODAFONE_CASH",
    val walletPhone: String = "",
    val referenceCode: String = "",
    val transferRef: String = "",
    val status: String = "Pending",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BroadcastNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val priority: String = "NORMAL",
    val sentByEmail: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val rewardPoints: Long = 500L,
    val startDateText: String = "",
    val endDateText: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AbuseReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetUid: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdReward(
    @DocumentId val id: String = "",
    val userId: String = "",
    val adUnitId: String = "",
    val placement: String = "REWARDED_BOOST",
    val pointsAwarded: Long = 15L,
    val verified: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val appName: String = "YOMI",
    val supportPhone: String = "01129962482",
    val pointsPer20Egp: Long = 300L,
    val minWithdrawalPoints: Long = 300L,
    val tasksEnabled: Boolean = true,
    val challengesEnabled: Boolean = true,
    val adsEnabled: Boolean = true,
    val admobBannerId: String = "ca-app-pub-3940256099942544/6300978111",
    val admobInterstitialId: String = "ca-app-pub-3940256099942544/1033173712",
    val admobRewardedId: String = "ca-app-pub-3940256099942544/5224354917",
    val rewardAdPoints: Long = 15L,
    val defaultLanguage: String = "ar",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
