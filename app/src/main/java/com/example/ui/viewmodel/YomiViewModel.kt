package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.adhan.AdhanAlarmScheduler
import com.example.adhan.AdhanCatalog
import com.example.adhan.YomiNotificationHelper
import com.example.ai.AiGeneratedScheduleBlock
import com.example.ai.AiGeneratedTaskSuggestion
import com.example.ai.YomiAiRepository
import com.example.core.AppUserPrefs
import com.example.core.NetworkMonitor
import com.example.core.PrayerPrefs
import com.example.core.ReminderPrefs
import com.example.core.SettingsDataStore
import com.example.data.catalog.TaskCatalogEngine
import com.example.data.model.AbuseReport
import com.example.data.model.AdReward
import com.example.data.model.AdminLog
import com.example.data.model.AppSettings
import com.example.data.model.BroadcastNotification
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.LessonItem
import com.example.data.model.PointsLedgerEntry
import com.example.data.model.PublicProfile
import com.example.data.model.ScheduleItem
import com.example.data.model.TaskCompletion
import com.example.data.model.TaskItem
import com.example.data.model.Tournament
import com.example.data.model.UserAccount
import com.example.data.model.UserNotification
import com.example.data.model.WithdrawalRequest
import com.example.data.repository.YomiRepository
import com.example.data.repository.YomiSocialAdminRepository
import com.example.prayer.CityOption
import com.example.prayer.DailyPrayerSchedule
import com.example.prayer.PrayerTimeCalculator
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AiChatEntry(val isUser: Boolean, val text: String)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class PlanReady(
        val summary: String,
        val tasks: List<AiGeneratedTaskSuggestion>,
        val blocks: List<AiGeneratedScheduleBlock>
    ) : AiUiState
    data class Error(val message: String) : AiUiState
}

class YomiViewModel(
    private val appContext: Context,
    private val repo: YomiRepository,
    private val socialRepo: YomiSocialAdminRepository,
    private val aiRepo: YomiAiRepository,
    private val settingsStore: SettingsDataStore,
    private val networkMonitor: NetworkMonitor,
    val currentUserId: String,
    val isAuthenticatedUser: Boolean,
    val isAdminUser: Boolean,
    firebaseUser: FirebaseUser?
) : ViewModel() {

    val prefs: StateFlow<AppUserPrefs> = settingsStore.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppUserPrefs())

    val isNetworkConnected: StateFlow<Boolean> = networkMonitor.isNetworkAvailable

    val isEffectiveOnline: StateFlow<Boolean> = combine(isNetworkConnected, prefs) { net, p ->
        net && !p.forceOfflineMode && isAuthenticatedUser
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun clearStatusMessage() { _statusMessage.value = null }
    fun postStatus(msg: String) { _statusMessage.value = msg }

    // --- USER ACCOUNT (CLOUD OR OFFLINE CACHE) ---
    val userAccount: StateFlow<UserAccount> = if (isAuthenticatedUser) {
        repo.observeUserAccount(currentUserId)
            .map { it ?: defaultFallbackAccount() }
            .catch { error ->
                val fe = generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                Log.w(TAG, "UserAccount stream fallback", fe ?: error)
                emit(defaultFallbackAccount())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultFallbackAccount())
    } else {
        repo.localDao.observeUserSnapshot(currentUserId)
            .map { snap ->
                if (snap == null) defaultFallbackAccount()
                else UserAccount(
                    id = snap.uid,
                    userId = snap.uid,
                    publicId = snap.publicId,
                    username = snap.username,
                    displayName = snap.displayName,
                    bio = snap.bio,
                    role = "USER",
                    availablePoints = snap.availablePoints,
                    reservedPoints = snap.reservedPoints,
                    totalEarnedPoints = snap.totalEarnedPoints,
                    level = snap.level,
                    streakDays = snap.streakDays,
                    completedTasksCount = snap.completedTasksCount
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultFallbackAccount())
    }

    val appSettings: StateFlow<AppSettings> = if (isAuthenticatedUser) {
        repo.observeAppSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())
    } else {
        MutableStateFlow(AppSettings()).asStateFlow()
    }

    val cloudTasks: StateFlow<List<TaskItem>> = flowIfAuth { repo.observeCloudTasks() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completions: StateFlow<List<TaskCompletion>> = if (isAuthenticatedUser) {
        repo.observeTaskCompletions(currentUserId)
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        repo.localDao.observeCompletions(currentUserId)
            .map { list ->
                list.map {
                    TaskCompletion(
                        id = it.completionKey,
                        userId = it.userId,
                        taskId = it.taskId,
                        taskTitle = it.taskTitle,
                        periodKey = it.periodKey,
                        pointsAwarded = it.pointsAwarded,
                        proofStatus = "APPROVED",
                        createdAt = Timestamp(it.createdAtMillis / 1000, 0)
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val pointsLedger: StateFlow<List<PointsLedgerEntry>> = if (isAuthenticatedUser) {
        repo.observePointsLedger(currentUserId)
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        repo.localDao.observePointsLedger(currentUserId)
            .map { list ->
                list.map {
                    PointsLedgerEntry(
                        id = it.id,
                        userId = it.userId,
                        delta = it.delta,
                        entryType = it.entryType,
                        reason = it.reason,
                        createdAt = Timestamp(it.createdAtMillis / 1000, 0)
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val schedules: StateFlow<List<ScheduleItem>> = if (isAuthenticatedUser) {
        repo.observeSchedules(currentUserId)
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        repo.localDao.observeSchedules(currentUserId)
            .map { list ->
                list.map {
                    ScheduleItem(
                        id = it.id, userId = it.userId, title = it.title, description = it.description,
                        dateKey = it.dateKey, timeText = it.timeText, repeatRule = it.repeatRule,
                        priority = it.priority, colorHex = it.colorHex, reminderMinutes = it.reminderMinutes,
                        completed = it.completed, sharedWithFriends = it.sharedWithFriends
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val lessons: StateFlow<List<LessonItem>> = if (isAuthenticatedUser) {
        repo.observeLessons(currentUserId)
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        repo.localDao.observeLessons(currentUserId)
            .map { list ->
                list.map {
                    LessonItem(
                        id = it.id, userId = it.userId, subject = it.subject, lessonTitle = it.lessonTitle,
                        teacherName = it.teacherName, timeText = it.timeText, dateKey = it.dateKey,
                        lessonUrl = it.lessonUrl, homework = it.homework, completed = it.completed
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val userNotifications: StateFlow<List<UserNotification>> = if (isAuthenticatedUser) {
        repo.observeUserNotifications(currentUserId)
            .catch { error ->
                if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        repo.localDao.observeNotifications(currentUserId)
            .map { list ->
                list.map {
                    UserNotification(
                        id = it.id, userId = it.userId, title = it.title, body = it.body,
                        type = it.type, targetRoute = it.targetRoute, readStatus = it.readStatus,
                        createdAt = Timestamp(it.createdAtMillis / 1000, 0)
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    val broadcastNotifications: StateFlow<List<BroadcastNotification>> = flowIfAuth {
        socialRepo.observeBroadcastNotifications()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leaderboard: StateFlow<List<PublicProfile>> = flowIfAuth {
        socialRepo.observeLeaderboard()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendRequests: StateFlow<List<FriendRequest>> = flowIfAuth {
        socialRepo.observeFriendRequests(currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendships: StateFlow<List<Friendship>> = flowIfAuth {
        socialRepo.observeFriendships(currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chats: StateFlow<List<ChatRoom>> = flowIfAuth {
        socialRepo.observeChats(currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val withdrawals: StateFlow<List<WithdrawalRequest>> = flowIfAuth {
        repo.observeUserWithdrawals(currentUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tournaments: StateFlow<List<Tournament>> = flowIfAuth {
        socialRepo.observeTournaments()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Admin streams (active only when isAdminUser == true)
    val adminUsers: StateFlow<List<UserAccount>> = flowIfAdmin { socialRepo.observeAllUsersForAdmin() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminWithdrawals: StateFlow<List<WithdrawalRequest>> = flowIfAdmin { socialRepo.observeAllWithdrawalsForAdmin() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminReports: StateFlow<List<AbuseReport>> = flowIfAdmin { socialRepo.observeAllReportsForAdmin() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminAdRewards: StateFlow<List<AdReward>> = flowIfAdmin { socialRepo.observeAllAdRewardsForAdmin() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val adminLogs: StateFlow<List<AdminLog>> = flowIfAdmin { socialRepo.observeAdminLogs() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Prayer Schedule (always computed locally 100% offline/online + live ticker)
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    val dailyPrayerSchedule: StateFlow<DailyPrayerSchedule> = combine(prefs, _nowMillis) { p, now ->
        PrayerTimeCalculator.calculateSchedule(
            latitude = p.prayer.latitude,
            longitude = p.prayer.longitude,
            timeZoneId = p.prayer.timeZoneId,
            methodId = p.prayer.calculationMethod,
            asrMethod = p.prayer.asrMethod,
            nowMillis = now
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        PrayerTimeCalculator.calculateSchedule(30.0444, 31.2357, "Africa/Cairo", "EGYPT", "SHAFI")
    )

    // Catalog pagination state (90,000 tasks)
    private val _selectedCategory = MutableStateFlow("ALL")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()
    private val _taskSearchQuery = MutableStateFlow("")
    val taskSearchQuery: StateFlow<String> = _taskSearchQuery.asStateFlow()
    private val _catalogPage = MutableStateFlow(0)
    val catalogPage: StateFlow<Int> = _catalogPage.asStateFlow()

    val catalogTasks: StateFlow<List<TaskItem>> = combine(
        _selectedCategory, _taskSearchQuery, _catalogPage, prefs
    ) { cat, query, page, p ->
        TaskCatalogEngine.getPage(
            categoryId = cat,
            query = query,
            page = page,
            pageSize = 20,
            isArabic = p.language == "ar"
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Chat Messages
    private val _activeChatId = MutableStateFlow<String?>(null)
    private var chatJob: Job? = null
    private val _activeMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessage>> = _activeMessages.asStateFlow()

    // Friend Search Results
    private val _searchResults = MutableStateFlow<List<PublicProfile>>(emptyList())
    val searchResults: StateFlow<List<PublicProfile>> = _searchResults.asStateFlow()

    // YOMI AI State
    private val _aiChatHistory = MutableStateFlow<List<AiChatEntry>>(emptyList())
    val aiChatHistory: StateFlow<List<AiChatEntry>> = _aiChatHistory.asStateFlow()
    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    init {
        if (isAuthenticatedUser && firebaseUser != null) {
            viewModelScope.launch {
                repo.ensureUserInitialized(firebaseUser)
            }
            // Listen to admin broadcast notifications and trigger Android system notification for new ones
            viewModelScope.launch {
                combine(broadcastNotifications, prefs) { list, p -> list to p.lastBroadcastSeenId }
                    .collect { (list, lastSeen) ->
                        val newest = list.maxByOrNull { it.createdAt?.seconds ?: 0L }
                        if (newest != null && newest.id.isNotBlank() && newest.id != lastSeen) {
                            settingsStore.setLastBroadcastSeenId(newest.id)
                            YomiNotificationHelper.showNotification(
                                context = appContext,
                                channelId = YomiNotificationHelper.CHANNEL_BROADCAST,
                                notificationId = 7000 + newest.id.hashCode(),
                                title = newest.title,
                                body = newest.body
                            )
                        }
                    }
            }
        }
        // Live 1-second prayer countdown & Adhan scheduler
        viewModelScope.launch {
            AdhanAlarmScheduler.scheduleAllForToday(appContext, prefs.value.prayer)
            while (true) {
                delay(1000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    private fun defaultFallbackAccount(): UserAccount = UserAccount(
        id = currentUserId,
        userId = currentUserId,
        publicId = if (isAuthenticatedUser) "YM${currentUserId.take(6).uppercase()}" else "YMOFFLINE",
        username = if (isAuthenticatedUser) "yomi_user" else "offline_guest",
        displayName = if (isAuthenticatedUser) "عضو يومي" else prefs.value.offlineDisplayName,
        bio = "يومك له قيمة... وكل إنجاز يقربك من هدفك",
        role = if (isAdminUser) "ADMIN" else "USER"
    )

    private fun <T> flowIfAuth(block: () -> kotlinx.coroutines.flow.Flow<List<T>>): kotlinx.coroutines.flow.Flow<List<T>> {
        if (!isAuthenticatedUser) return flowOf(emptyList())
        return block().catch { error ->
            val fe = generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
    }

    private fun <T> flowIfAdmin(block: () -> kotlinx.coroutines.flow.Flow<List<T>>): kotlinx.coroutines.flow.Flow<List<T>> {
        if (!isAuthenticatedUser || !isAdminUser) return flowOf(emptyList())
        return block().catch { error ->
            val fe = generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
    }

    // --- SETTINGS & PREFS ---
    fun toggleLanguage() = viewModelScope.launch {
        settingsStore.setLanguage(if (prefs.value.language == "ar") "en" else "ar")
    }

    fun setThemeMode(mode: String) = viewModelScope.launch {
        settingsStore.setThemeMode(mode)
    }

    fun setForceOfflineMode(offline: Boolean) = viewModelScope.launch {
        settingsStore.setForceOfflineMode(offline)
        postStatus(if (offline) "تم تفعيل وضع الأوفلاين بنجاح" else "تم تفعيل وضع الأونلاين والمزامنة")
        if (!offline && isAuthenticatedUser && isNetworkConnected.value) {
            repo.syncOfflineQueueToCloud(currentUserId)
        }
    }

    fun updatePrayerSettings(transform: (PrayerPrefs) -> PrayerPrefs) = viewModelScope.launch {
        settingsStore.updatePrayerPrefs(transform)
        AdhanAlarmScheduler.scheduleAllForToday(appContext, prefs.value.prayer)
    }

    fun selectCity(city: CityOption) = updatePrayerSettings {
        it.copy(
            cityId = city.id,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            latitude = city.lat,
            longitude = city.lon,
            timeZoneId = city.timeZoneId,
            calculationMethod = city.defaultMethod
        )
    }

    fun updateReminderSettings(transform: (ReminderPrefs) -> ReminderPrefs) = viewModelScope.launch {
        settingsStore.updateReminderPrefs(transform)
    }

    fun testAdhanVoice(muezzinId: String, shortMode: Boolean = false) {
        AdhanCatalog.playPreview(appContext, muezzinId, shortMode)
    }

    fun stopAdhanTest() {
        AdhanCatalog.stopPreview()
    }

    // --- TASK ACTIONS ---
    fun setCategoryFilter(cat: String) {
        _selectedCategory.value = cat
        _catalogPage.value = 0
    }

    fun setTaskSearchQuery(q: String) {
        _taskSearchQuery.value = q
        _catalogPage.value = 0
    }

    fun nextCatalogPage() { _catalogPage.value += 1 }
    fun prevCatalogPage() { if (_catalogPage.value > 0) _catalogPage.value -= 1 }

    fun completeTask(task: TaskItem, proofNote: String = "") = viewModelScope.launch {
        val online = isEffectiveOnline.value
        val res = if (online) repo.completeTaskCloud(currentUserId, task, proofNote)
        else repo.completeTaskOffline(currentUserId, task)
        res.onSuccess {
            postStatus("تم تسجيل الإنجاز (+${task.points} نقطة)")
        }.onFailure { err ->
            postStatus(err.localizedMessage ?: "تعذر إتمام المهمة")
        }
    }

    fun createPersonalTask(title: String, desc: String, category: String, points: Long, duration: Long) = viewModelScope.launch {
        if (!isEffectiveOnline.value) {
            postStatus("يرجى الاتصال بالإنترنت لحفظ المهام المخصصة في السحابة")
            return@launch
        }
        val res = repo.createPersonalTask(
            currentUserId,
            TaskItem(
                title = title,
                description = desc,
                category = category,
                points = points,
                durationMinutes = duration,
                taskType = "PERSONAL",
                proofType = "SELF"
            )
        )
        res.onSuccess { postStatus("تمت إضافة مهمتك بنجاح") }
            .onFailure { postStatus(it.localizedMessage ?: "تعذر إضافة المهمة") }
    }

    // --- PROFILE & WALLET & ADS ---
    fun saveProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String,
        coverUrl: String,
        showOnline: Boolean,
        showLastSeen: Boolean,
        shareSchedule: Boolean,
        showAchievements: Boolean,
        allowRequests: Boolean
    ) = viewModelScope.launch {
        if (!isEffectiveOnline.value) {
            postStatus("تعديل الحساب السحابي يتطلب وضع الأونلاين")
            return@launch
        }
        repo.updateProfile(
            currentUserId, displayName, username, bio, photoUrl, coverUrl,
            showOnline, showLastSeen, shareSchedule, showAchievements, allowRequests
        ).onSuccess { postStatus("تم تحديث الملف الشخصي بنجاح") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل تحديث الملف الشخصي") }
    }

    fun claimRewardedAd(adUnitId: String, points: Long) = viewModelScope.launch {
        if (!isEffectiveOnline.value) {
            postStatus("التحقق من مكافأة الإعلان يتطلب الاتصال بالإنترنت")
            return@launch
        }
        repo.claimVerifiedAdReward(currentUserId, adUnitId, points)
            .onSuccess { postStatus("تم التحقق وإضافة +$points نقطة إلى رصيدك!") }
            .onFailure { postStatus(it.localizedMessage ?: "تعذر التحقق من مكافأة الإعلان") }
    }

    fun submitWithdrawal(pointsRequested: Long, method: String, walletPhone: String) = viewModelScope.launch {
        if (!isEffectiveOnline.value) {
            postStatus("طلبات السحب تتطلب الاتصال بالإنترنت")
            return@launch
        }
        repo.requestWithdrawal(
            uid = currentUserId,
            userName = userAccount.value.displayName,
            pointsRequested = pointsRequested,
            method = method,
            walletPhone = walletPhone
        ).onSuccess { ref ->
            postStatus("تم إرسال طلب السحب وحجز النقاط بنجاح. رقم المرجع: $ref")
        }.onFailure { err ->
            postStatus(err.localizedMessage ?: "تعذر تقديم طلب السحب")
        }
    }

    // --- SCHEDULE & LESSONS ---
    fun saveScheduleItem(item: ScheduleItem) = viewModelScope.launch {
        repo.saveSchedule(currentUserId, item, isEffectiveOnline.value)
            .onSuccess { postStatus("تم حفظ الموعد في جدولك") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل حفظ الموعد") }
    }

    fun deleteScheduleItem(id: String) = viewModelScope.launch {
        repo.deleteSchedule(currentUserId, id, isEffectiveOnline.value)
    }

    fun saveLessonItem(item: LessonItem) = viewModelScope.launch {
        repo.saveLesson(currentUserId, item, isEffectiveOnline.value)
            .onSuccess { postStatus("تم حفظ الدرس بنجاح") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل حفظ الدرس") }
    }

    fun deleteLessonItem(id: String) = viewModelScope.launch {
        repo.deleteLesson(currentUserId, id, isEffectiveOnline.value)
    }

    fun markNotificationRead(id: String) = viewModelScope.launch {
        repo.markNotificationRead(currentUserId, id, isEffectiveOnline.value)
    }

    // --- SOCIAL & CHAT ---
    fun searchFriends(query: String) = viewModelScope.launch {
        if (!isEffectiveOnline.value || query.isBlank()) return@launch
        socialRepo.searchPublicProfileByIdOrName(query)
            .onSuccess { _searchResults.value = it.filter { p -> p.userId != currentUserId } }
            .onFailure { postStatus(it.localizedMessage ?: "تعذر البحث") }
    }

    fun sendFriendRequest(target: PublicProfile) = viewModelScope.launch {
        socialRepo.sendFriendRequest(userAccount.value, target)
            .onSuccess { postStatus("تم إرسال طلب الصداقة إلى ${target.displayName}") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل إرسال الطلب") }
    }

    fun respondFriendRequest(req: FriendRequest, accept: Boolean) = viewModelScope.launch {
        socialRepo.respondFriendRequest(req, accept)
            .onSuccess { postStatus(if (accept) "تم قبول الصداقة" else "تم رفض الطلب") }
            .onFailure { postStatus(it.localizedMessage ?: "تعذر تنفيذ العملية") }
    }

    fun blockOrUnfriend(friendshipId: String, block: Boolean) = viewModelScope.launch {
        socialRepo.blockOrUnfriend(friendshipId, block)
            .onSuccess { postStatus(if (block) "تم حظر المستخدم" else "تم حذف الصديق") }
    }

    fun reportUser(targetUid: String, reason: String) = viewModelScope.launch {
        socialRepo.reportUser(targetUid, reason)
            .onSuccess { postStatus("تم إرسال البلاغ للمراجعة الإدارية") }
    }

    fun openChat(chatId: String) {
        if (_activeChatId.value == chatId) return
        _activeChatId.value = chatId
        chatJob?.cancel()
        if (!isAuthenticatedUser) return
        chatJob = viewModelScope.launch {
            socialRepo.observeMessages(chatId)
                .catch { error ->
                    if (error is CancellationException && generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }) throw error
                    emit(emptyList())
                }
                .collect { _activeMessages.value = it }
        }
    }

    fun closeChat() {
        _activeChatId.value = null
        chatJob?.cancel()
        _activeMessages.value = emptyList()
    }

    fun sendChatMessage(chat: ChatRoom, text: String, type: String = "TEXT", imageUrl: String = "") = viewModelScope.launch {
        if (text.isBlank() && imageUrl.isBlank()) return@launch
        socialRepo.sendMessage(chat, userAccount.value.displayName, text, type, imageUrl)
            .onFailure { postStatus(it.localizedMessage ?: "تعذر إرسال الرسالة") }
    }

    fun createGroupChat(title: String, memberUids: List<String>) = viewModelScope.launch {
        socialRepo.createGroupChat(title, memberUids)
            .onSuccess { postStatus("تم إنشاء مجموعة الأصدقاء") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل إنشاء المجموعة") }
    }

    // --- YOMI AI ---
    fun sendAiMessage(prompt: String) = viewModelScope.launch {
        if (prompt.isBlank()) return@launch
        val historyPairs = _aiChatHistory.value.windowed(2, 2, false)
            .filter { it.size == 2 && it[0].isUser && !it[1].isUser }
            .map { it[0].text to it[1].text }
        _aiChatHistory.value = _aiChatHistory.value + AiChatEntry(true, prompt)
        _aiUiState.value = AiUiState.Loading
        try {
            aiRepo.streamChatReply(historyPairs, prompt).collect { reply ->
                _aiChatHistory.value = _aiChatHistory.value + AiChatEntry(false, reply)
                _aiUiState.value = AiUiState.Idle
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _aiUiState.value = AiUiState.Error(e.localizedMessage ?: "تعذر الاتصال بمساعد YOMI AI")
        }
    }

    fun generateAiDayPlan(goal: String) = viewModelScope.launch {
        _aiUiState.value = AiUiState.Loading
        val acct = userAccount.value
        val res = aiRepo.generateStructuredDayPlan(
            goalPrompt = goal.ifBlank { "نظم يومي بمهام متوازنة للعبادة والدراسة والرياضة" },
            completedCount = acct.completedTasksCount,
            points = acct.availablePoints,
            isArabic = prefs.value.language == "ar"
        )
        res.onSuccess { (summary, tasks, blocks) ->
            _aiUiState.value = AiUiState.PlanReady(summary, tasks, blocks)
        }.onFailure { err ->
            _aiUiState.value = AiUiState.Error(err.localizedMessage ?: "تعذر توليد الخطة الذكية")
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminBroadcast(title: String, body: String, highPriority: Boolean) = viewModelScope.launch {
        socialRepo.adminSendBroadcastNotification(title, body, highPriority)
            .onSuccess { postStatus("تم إرسال الإشعار الجماعي لجميع المستخدمين") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل إرسال الإشعار") }
    }

    fun adminAdjustPoints(targetUid: String, delta: Long, reason: String) = viewModelScope.launch {
        socialRepo.adminAdjustUserPoints(targetUid, delta, reason)
            .onSuccess { postStatus("تم تعديل النقاط وتسجيل العملية في سجل المراجعة") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل تعديل النقاط") }
    }

    fun adminToggleBan(targetUid: String, ban: Boolean) = viewModelScope.launch {
        socialRepo.adminToggleUserBan(targetUid, ban)
            .onSuccess { postStatus(if (ban) "تم حظر الحساب" else "تم رفع الحظر") }
    }

    fun adminProcessWithdrawal(wd: WithdrawalRequest, status: String, transferRef: String) = viewModelScope.launch {
        socialRepo.adminProcessWithdrawal(wd, status, transferRef)
            .onSuccess { postStatus("تم تحديث حالة طلب السحب إلى $status") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل تحديث الطلب") }
    }

    fun adminPublishTask(task: TaskItem) = viewModelScope.launch {
        socialRepo.adminPublishTask(task)
            .onSuccess { postStatus("تم نشر المهمة لجميع المستخدمين") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل نشر المهمة") }
    }

    fun adminCreateTournament(title: String, desc: String, reward: Long) = viewModelScope.launch {
        socialRepo.adminCreateTournament(title, desc, reward)
            .onSuccess { postStatus("تم إنشاء البطولة الشهرية") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل إنشاء البطولة") }
    }

    fun adminSaveSettings(settings: AppSettings) = viewModelScope.launch {
        socialRepo.adminSaveAppSettings(settings)
            .onSuccess { postStatus("تم حفظ إعدادات التطبيق والدعم بنجاح") }
            .onFailure { postStatus(it.localizedMessage ?: "فشل حفظ الإعدادات") }
    }

    fun adminResolveReport(reportId: String, status: String) = viewModelScope.launch {
        socialRepo.adminResolveReport(reportId, status)
            .onSuccess { postStatus("تم تحديث حالة البلاغ") }
    }

    private companion object {
        const val TAG = "YomiViewModel"
    }
}
