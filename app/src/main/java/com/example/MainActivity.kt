package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.adhan.YomiNotificationHelper
import com.example.ai.YomiAiRepository
import com.example.core.AppUserPrefs
import com.example.core.NetworkMonitor
import com.example.core.SettingsDataStore
import com.example.core.configureAppCheck
import com.example.data.model.ScheduleItem
import com.example.data.repository.YomiRepository
import com.example.data.repository.YomiSocialAdminRepository
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AdminControlScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FriendsChatScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.PrayerAdhanScreen
import com.example.ui.screens.ProfileAndEditScreen
import com.example.ui.screens.RemindersNotificationsScreen
import com.example.ui.screens.ScheduleLessonsScreen
import com.example.ui.screens.SettingsAboutScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.YomiAiScreen
import com.example.ui.theme.YomiTheme
import com.example.ui.viewmodel.YomiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private data class YomiNavDest(
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)
        YomiNotificationHelper.ensureChannels(this)
        setContent {
            YomiAppRoot()
        }
    }
}

@Composable
private fun YomiAppRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val settingsStore = remember(appContext) { SettingsDataStore(appContext) }
    val networkMonitor = remember(appContext) { NetworkMonitor(appContext) }
    val repo = remember(appContext) { YomiRepository(appContext) }
    val socialRepo = remember(appContext) { YomiSocialAdminRepository(repo.db) }
    val aiRepo = remember { YomiAiRepository() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by settingsStore.prefsFlow.collectAsStateWithLifecycle(initialValue = AppUserPrefs())
    val isNetworkConnected by networkMonitor.isNetworkAvailable.collectAsStateWithLifecycle()
    val firebaseUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val isArabic = prefs.language == "ar"

    YomiTheme(themeMode = prefs.themeMode, isArabic = isArabic) {
        if (firebaseUser == null && !prefs.offlineWorkspaceActive) {
            AuthScreen(
                isArabic = isArabic,
                isNetworkConnected = isNetworkConnected,
                onToggleLanguage = {
                    scope.launch { settingsStore.setLanguage(if (isArabic) "en" else "ar") }
                },
                onAuthSuccess = {
                    scope.launch { settingsStore.setOfflineWorkspaceActive(false) }
                },
                onEnterOfflineMode = {
                    scope.launch { settingsStore.setOfflineWorkspaceActive(true) }
                }
            )
        } else {
            val activeUser = firebaseUser
            val isAuthenticated = activeUser != null
            val sessionUid = activeUser?.uid ?: YomiRepository.OFFLINE_UID
            val isAdmin = isAuthenticated && repo.isVerifiedPrimaryAdmin(activeUser)

            androidx.compose.runtime.key(sessionUid) {
                val vm: YomiViewModel = viewModel(
                    key = sessionUid,
                    factory = viewModelFactory {
                        initializer {
                            YomiViewModel(
                                appContext = appContext,
                                repo = repo,
                                socialRepo = socialRepo,
                                aiRepo = aiRepo,
                                settingsStore = settingsStore,
                                networkMonitor = networkMonitor,
                                currentUserId = sessionUid,
                                isAuthenticatedUser = isAuthenticated,
                                isAdminUser = isAdmin,
                                firebaseUser = activeUser
                            )
                        }
                    }
                )
                YomiMainWorkspace(
                    vm = vm,
                    onSignOut = {
                        signOutUser(credentialManager, scope) {
                            scope.launch { settingsStore.setOfflineWorkspaceActive(false) }
                        }
                    },
                    onSwitchToAuth = {
                        scope.launch { settingsStore.setOfflineWorkspaceActive(false) }
                    }
                )
            }
        }
    }
}

@Composable
private fun YomiMainWorkspace(
    vm: YomiViewModel,
    onSignOut: () -> Unit,
    onSwitchToAuth: () -> Unit
) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val isArabic = prefs.language == "ar"
    val isNetworkConnected by vm.isNetworkConnected.collectAsStateWithLifecycle()
    val isOnline by vm.isEffectiveOnline.collectAsStateWithLifecycle()
    val userAccount by vm.userAccount.collectAsStateWithLifecycle()
    val appSettings by vm.appSettings.collectAsStateWithLifecycle()
    val prayerSchedule by vm.dailyPrayerSchedule.collectAsStateWithLifecycle()
    val nowMillis by vm.nowMillis.collectAsStateWithLifecycle()
    val cloudTasks by vm.cloudTasks.collectAsStateWithLifecycle()
    val completions by vm.completions.collectAsStateWithLifecycle()
    val pointsLedger by vm.pointsLedger.collectAsStateWithLifecycle()
    val schedules by vm.schedules.collectAsStateWithLifecycle()
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val userNotifications by vm.userNotifications.collectAsStateWithLifecycle()
    val broadcasts by vm.broadcastNotifications.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val friendRequests by vm.friendRequests.collectAsStateWithLifecycle()
    val friendships by vm.friendships.collectAsStateWithLifecycle()
    val chats by vm.chats.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val withdrawals by vm.withdrawals.collectAsStateWithLifecycle()
    val tournaments by vm.tournaments.collectAsStateWithLifecycle()

    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val taskSearchQuery by vm.taskSearchQuery.collectAsStateWithLifecycle()
    val catalogPage by vm.catalogPage.collectAsStateWithLifecycle()
    val catalogTasks by vm.catalogTasks.collectAsStateWithLifecycle()

    val aiChatHistory by vm.aiChatHistory.collectAsStateWithLifecycle()
    val aiUiState by vm.aiUiState.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()

    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminWithdrawals by vm.adminWithdrawals.collectAsStateWithLifecycle()
    val adminReports by vm.adminReports.collectAsStateWithLifecycle()
    val adminAdRewards by vm.adminAdRewards.collectAsStateWithLifecycle()
    val adminLogs by vm.adminLogs.collectAsStateWithLifecycle()

    var currentRoute by rememberSaveable { mutableStateOf("dashboard") }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    if (currentRoute != "dashboard") {
        BackHandler { currentRoute = "dashboard" }
    }

    val primaryNav = listOf(
        YomiNavDest("dashboard", "الرئيسية", "Home", Icons.Default.Home),
        YomiNavDest("tasks", "المهام", "Tasks", Icons.Default.TaskAlt),
        YomiNavDest("prayer", "الصلاة", "Prayer", Icons.Default.Mosque),
        YomiNavDest("schedule", "الجدول", "Plan", Icons.Default.CalendarMonth),
        YomiNavDest("settings", "المزيد", "More", Icons.Default.Settings)
    )

    val railNav = buildList {
        addAll(primaryNav)
        add(YomiNavDest("friends", "الأصدقاء", "Social", Icons.Default.Chat))
        add(YomiNavDest("wallet", "المحفظة", "Wallet", Icons.Default.AccountBalanceWallet))
        add(YomiNavDest("leaderboard", "الصدارة", "Ranks", Icons.Default.EmojiEvents))
        add(YomiNavDest("ai", "YOMI AI", "AI", Icons.Default.Psychology))
        if (vm.isAdminUser) {
            add(YomiNavDest("admin", "الإدارة", "Admin", Icons.Default.AdminPanelSettings))
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWide) {
                    NavigationBar {
                        primaryNav.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentRoute = dest.route },
                                icon = { Icon(dest.icon, contentDescription = dest.labelEn) },
                                label = {
                                    Text(
                                        text = if (isArabic) dest.labelAr else dest.labelEn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        railNav.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { currentRoute = dest.route },
                                icon = { Icon(dest.icon, contentDescription = dest.labelEn) },
                                label = { Text(if (isArabic) dest.labelAr else dest.labelEn) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (isWide) 920.dp else 640.dp)
                    ) {
                        when (currentRoute) {
                            "dashboard" -> DashboardScreen(
                                user = userAccount,
                                isArabic = isArabic,
                                isOnline = isOnline,
                                isNetworkConnected = isNetworkConnected,
                                isAdmin = vm.isAdminUser,
                                appSettings = appSettings,
                                prayerSchedule = prayerSchedule,
                                nowMillis = nowMillis,
                                cloudTasks = cloudTasks,
                                completions = completions,
                                lessons = lessons,
                                schedules = schedules,
                                leaderboard = leaderboard,
                                userNotifications = userNotifications,
                                broadcasts = broadcasts,
                                onToggleOffline = { vm.setForceOfflineMode(!prefs.forceOfflineMode) },
                                onNavigateRoute = { currentRoute = it },
                                onQuickCompleteTask = { vm.completeTask(it) },
                                onClaimAdReward = { unitId, pts -> vm.claimRewardedAd(unitId, pts) }
                            )

                            "tasks" -> TasksScreen(
                                isArabic = isArabic,
                                selectedCategory = selectedCategory,
                                searchQuery = taskSearchQuery,
                                catalogPage = catalogPage,
                                catalogTasks = catalogTasks,
                                cloudTasks = cloudTasks,
                                completions = completions,
                                onSelectCategory = { vm.setCategoryFilter(it) },
                                onSearchChange = { vm.setTaskSearchQuery(it) },
                                onNextPage = { vm.nextCatalogPage() },
                                onPrevPage = { vm.prevCatalogPage() },
                                onCompleteTask = { task, proof -> vm.completeTask(task, proof) },
                                onCreatePersonalTask = { t, d, c, p, dur -> vm.createPersonalTask(t, d, c, p, dur) }
                            )

                            "prayer" -> PrayerAdhanScreen(
                                isArabic = isArabic,
                                prayerPrefs = prefs.prayer,
                                schedule = prayerSchedule,
                                nowMillis = nowMillis,
                                onUpdatePrayerPrefs = { vm.updatePrayerSettings(it) },
                                onSelectCity = { vm.selectCity(it) },
                                onTestAdhan = { id, shortMode -> vm.testAdhanVoice(id, shortMode) },
                                onStopAdhanTest = { vm.stopAdhanTest() },
                                onStatusNotice = { vm.postStatus(it) }
                            )

                            "schedule" -> ScheduleLessonsScreen(
                                isArabic = isArabic,
                                schedules = schedules,
                                lessons = lessons,
                                onSaveSchedule = { vm.saveScheduleItem(it) },
                                onDeleteSchedule = { vm.deleteScheduleItem(it) },
                                onSaveLesson = { vm.saveLessonItem(it) },
                                onDeleteLesson = { vm.deleteLessonItem(it) }
                            )

                            "friends" -> FriendsChatScreen(
                                currentUid = vm.currentUserId,
                                isArabic = isArabic,
                                isOnline = isOnline,
                                searchResults = searchResults,
                                friendRequests = friendRequests,
                                friendships = friendships,
                                chats = chats,
                                activeMessages = activeMessages,
                                onSearchFriends = { vm.searchFriends(it) },
                                onSendFriendRequest = { vm.sendFriendRequest(it) },
                                onRespondRequest = { r, accept -> vm.respondFriendRequest(r, accept) },
                                onBlockOrUnfriend = { id, block -> vm.blockOrUnfriend(id, block) },
                                onReportUser = { uid, reason -> vm.reportUser(uid, reason) },
                                onOpenChat = { vm.openChat(it) },
                                onCloseChat = { vm.closeChat() },
                                onSendMessage = { room, text, type, img -> vm.sendChatMessage(room, text, type, img) },
                                onCreateGroupChat = { title, members -> vm.createGroupChat(title, members) }
                            )

                            "wallet" -> WalletScreen(
                                user = userAccount,
                                appSettings = appSettings,
                                isArabic = isArabic,
                                isOnline = isOnline,
                                withdrawals = withdrawals,
                                pointsLedger = pointsLedger,
                                onSubmitWithdrawal = { pts, method, phone -> vm.submitWithdrawal(pts, method, phone) },
                                onClaimAdReward = { unitId, pts -> vm.claimRewardedAd(unitId, pts) }
                            )

                            "leaderboard" -> LeaderboardScreen(
                                currentUserId = vm.currentUserId,
                                isArabic = isArabic,
                                profiles = leaderboard,
                                friendships = friendships,
                                onSendFriendRequest = { vm.sendFriendRequest(it) }
                            )

                            "ai" -> YomiAiScreen(
                                isArabic = isArabic,
                                isOnline = isOnline,
                                chatHistory = aiChatHistory,
                                aiUiState = aiUiState,
                                onSendMessage = { vm.sendAiMessage(it) },
                                onGenerateDayPlan = { vm.generateAiDayPlan(it) },
                                onAddTaskSuggestion = { s ->
                                    vm.createPersonalTask(s.title, s.description, s.category, s.points, s.durationMinutes)
                                },
                                onAddScheduleSuggestion = { b ->
                                    vm.saveScheduleItem(
                                        ScheduleItem(
                                            title = b.title,
                                            timeText = b.timeText,
                                            priority = b.priority,
                                            description = b.description
                                        )
                                    )
                                }
                            )

                            "profile" -> ProfileAndEditScreen(
                                user = userAccount,
                                isArabic = isArabic,
                                isAuthenticated = vm.isAuthenticatedUser,
                                isAdmin = vm.isAdminUser,
                                completions = completions,
                                onSaveProfile = { d, u, b, ph, cv, sO, sL, shS, shA, aR ->
                                    vm.saveProfile(d, u, b, ph, cv, sO, sL, shS, shA, aR)
                                },
                                onSignOut = onSignOut,
                                onCopiedNotice = { vm.postStatus(it) },
                                onBack = { currentRoute = "dashboard" }
                            )

                            "reminders" -> RemindersNotificationsScreen(
                                isArabic = isArabic,
                                reminderPrefs = prefs.reminders,
                                userNotifications = userNotifications,
                                broadcasts = broadcasts,
                                onUpdateReminders = { vm.updateReminderSettings(it) },
                                onMarkRead = { vm.markNotificationRead(it) },
                                onBack = { currentRoute = "dashboard" }
                            )

                            "admin" -> AdminControlScreen(
                                isAdmin = vm.isAdminUser,
                                isArabic = isArabic,
                                appSettings = appSettings,
                                users = adminUsers,
                                withdrawals = adminWithdrawals,
                                reports = adminReports,
                                adRewards = adminAdRewards,
                                adminLogs = adminLogs,
                                tournaments = tournaments,
                                onBroadcast = { t, b, hp -> vm.adminBroadcast(t, b, hp) },
                                onAdjustPoints = { uid, d, r -> vm.adminAdjustPoints(uid, d, r) },
                                onToggleBan = { uid, ban -> vm.adminToggleBan(uid, ban) },
                                onProcessWithdrawal = { wd, st, ref -> vm.adminProcessWithdrawal(wd, st, ref) },
                                onPublishTask = { vm.adminPublishTask(it) },
                                onCreateTournament = { t, d, r -> vm.adminCreateTournament(t, d, r) },
                                onSaveSettings = { vm.adminSaveSettings(it) },
                                onResolveReport = { id, st -> vm.adminResolveReport(id, st) },
                                onBack = { currentRoute = "dashboard" }
                            )

                            else -> SettingsAboutScreen(
                                user = userAccount,
                                appSettings = appSettings,
                                prefs = prefs,
                                isOnline = isOnline,
                                isAuthenticated = vm.isAuthenticatedUser,
                                isAdmin = vm.isAdminUser,
                                onToggleLanguage = { vm.toggleLanguage() },
                                onSetThemeMode = { vm.setThemeMode(it) },
                                onSetOfflineMode = { vm.setForceOfflineMode(it) },
                                onNavigateRoute = { currentRoute = it },
                                onSignOut = onSignOut,
                                onGoToAuth = onSwitchToAuth
                            )
                        }
                    }
                }
            }
        }
    }
}
