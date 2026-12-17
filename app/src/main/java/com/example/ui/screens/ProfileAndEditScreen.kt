package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.TaskCompletion
import com.example.data.model.UserAccount
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SapphireBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndEditScreen(
    user: UserAccount,
    isArabic: Boolean,
    isAuthenticated: Boolean,
    isAdmin: Boolean,
    completions: List<TaskCompletion>,
    onSaveProfile: (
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
    ) -> Unit,
    onSignOut: () -> Unit,
    onCopiedNotice: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    var editMode by remember { mutableStateOf(false) }

    var displayName by remember(user.displayName) { mutableStateOf(user.displayName) }
    var username by remember(user.username) { mutableStateOf(user.username) }
    var bio by remember(user.bio) { mutableStateOf(user.bio) }
    var photoUrl by remember(user.photoUrl) { mutableStateOf(user.photoUrl) }
    var coverUrl by remember(user.coverUrl) { mutableStateOf(user.coverUrl) }

    var showOnline by remember(user.privacyShowOnline) { mutableStateOf(user.privacyShowOnline) }
    var showLastSeen by remember(user.privacyShowLastSeen) { mutableStateOf(user.privacyShowLastSeen) }
    var shareSchedule by remember(user.privacyShareSchedule) { mutableStateOf(user.privacyShareSchedule) }
    var showAchievements by remember(user.privacyShowAchievements) { mutableStateOf(user.privacyShowAchievements) }
    var allowRequests by remember(user.privacyAllowFriendRequests) { mutableStateOf(user.privacyAllowFriendRequests) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUrl = uri.toString()
    }
    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) coverUrl = uri.toString()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = if (isArabic) "الملف الشخصي والخصوصية" else "Profile & Privacy",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = { editMode = !editMode },
                    modifier = Modifier.testTag("toggle_edit_profile_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (editMode) (if (isArabic) "عرض" else "View") else (if (isArabic) "تعديل" else "Edit"))
                }
            }
        }

        // Cover & Avatar Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .background(Brush.linearGradient(listOf(RoyalPurpleDeep, RoyalPurple, SapphireBlue)))
                    ) {
                        if (coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = coverUrl,
                                contentDescription = "Cover",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (editMode) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.55f),
                                onClick = {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .testTag("pick_cover_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text(if (isArabic) "تغيير الغلاف" else "Cover", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(RoyalPurple)
                                .border(2.dp, GoldBright, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = user.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(user.displayName.ifBlank { "YOMI Member" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (isAdmin) {
                                    Icon(Icons.Default.Verified, contentDescription = "Admin", tint = GoldBright, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text("@${user.username.ifBlank { "yomi" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldBright.copy(alpha = 0.16f),
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("YOMI ID", user.publicId))
                                    onCopiedNotice(if (isArabic) "تم نسخ المعرف ${user.publicId}" else "Copied ID ${user.publicId}")
                                },
                                modifier = Modifier.testTag("copy_public_id_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy ID", tint = GoldBright, modifier = Modifier.size(14.dp))
                                    Text("ID: ${user.publicId}", style = MaterialTheme.typography.labelMedium, color = GoldBright, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (user.bio.isNotBlank() && !editMode) {
                        Text(
                            text = user.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }

        // Stats Summary
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileStatBox(
                    title = if (isArabic) "النقاط" else "Points",
                    value = "${user.availablePoints}",
                    color = GoldBright,
                    modifier = Modifier.weight(1f)
                )
                ProfileStatBox(
                    title = if (isArabic) "المستوى" else "Level",
                    value = "Lv.${user.level}",
                    color = RoyalPurple,
                    modifier = Modifier.weight(1f)
                )
                ProfileStatBox(
                    title = if (isArabic) "الإنجازات" else "Done",
                    value = "${user.completedTasksCount}",
                    color = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (editMode) {
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (isArabic) "تعديل بيانات الحساب" else "Edit Account Info", fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth().testTag("pick_avatar_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "اختيار صورة شخصية من المعرض" else "Pick Avatar from Gallery")
                        }
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(if (isArabic) "الاسم المعروض" else "Display Name") },
                            modifier = Modifier.fillMaxWidth().testTag("edit_display_name_input")
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(if (isArabic) "اسم المستخدم" else "Username") },
                            modifier = Modifier.fillMaxWidth().testTag("edit_username_input")
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text(if (isArabic) "النبذة الشخصية" else "Bio") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("edit_bio_input")
                        )
                        Button(
                            onClick = {
                                onSaveProfile(
                                    displayName, username, bio, photoUrl, coverUrl,
                                    showOnline, showLastSeen, shareSchedule, showAchievements, allowRequests
                                )
                                editMode = false
                            },
                            modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "حفظ التغييرات" else "Save Changes")
                        }
                    }
                }
            }
        }

        // Privacy Controls
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SapphireBlue)
                        Text(if (isArabic) "إعدادات الخصوصية" else "Privacy Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    PrivacySwitchRow(
                        label = if (isArabic) "إظهار حالة الاتصال (متصل الآن)" else "Show online status",
                        checked = showOnline,
                        onCheckedChange = {
                            showOnline = it
                            onSaveProfile(displayName, username, bio, photoUrl, coverUrl, it, showLastSeen, shareSchedule, showAchievements, allowRequests)
                        }
                    )
                    PrivacySwitchRow(
                        label = if (isArabic) "إظهار آخر ظهور" else "Show last seen",
                        checked = showLastSeen,
                        onCheckedChange = {
                            showLastSeen = it
                            onSaveProfile(displayName, username, bio, photoUrl, coverUrl, showOnline, it, shareSchedule, showAchievements, allowRequests)
                        }
                    )
                    PrivacySwitchRow(
                        label = if (isArabic) "مشاركة الجدول اليومي مع الأصدقاء" else "Share schedule with friends",
                        checked = shareSchedule,
                        onCheckedChange = {
                            shareSchedule = it
                            onSaveProfile(displayName, username, bio, photoUrl, coverUrl, showOnline, showLastSeen, it, showAchievements, allowRequests)
                        }
                    )
                    PrivacySwitchRow(
                        label = if (isArabic) "إظهار الإنجازات والأوسمة" else "Show achievements & badges",
                        checked = showAchievements,
                        onCheckedChange = {
                            showAchievements = it
                            onSaveProfile(displayName, username, bio, photoUrl, coverUrl, showOnline, showLastSeen, shareSchedule, it, allowRequests)
                        }
                    )
                    PrivacySwitchRow(
                        label = if (isArabic) "السماح بطلبات الصداقة" else "Allow friend requests",
                        checked = allowRequests,
                        onCheckedChange = {
                            allowRequests = it
                            onSaveProfile(displayName, username, bio, photoUrl, coverUrl, showOnline, showLastSeen, shareSchedule, showAchievements, it)
                        }
                    )
                }
            }
        }

        // Badges & Achievements
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GoldBright)
                        Text(if (isArabic) "الأوسمة وسجل الإنجازات" else "Badges & Recent History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val badges = user.badges.ifEmpty { listOf("بداية موفقة", "صانع أثر") }
                        badges.forEach { b ->
                            Surface(shape = RoundedCornerShape(50), color = RoyalPurple.copy(alpha = 0.16f)) {
                                Text(b, color = RoyalPurple, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (completions.isEmpty()) {
                        Text(if (isArabic) "أتمم مهمة اليوم ليظهر سجلك هنا." else "Complete a task to see history here.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        completions.take(6).forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                    Text(c.taskTitle, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                                Text("+${c.pointsAwarded}", style = MaterialTheme.typography.labelMedium, color = GoldBright, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (isAuthenticated) {
            item {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth().testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isArabic) "تسجيل الخروج من الحساب" else "Sign Out")
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ProfileStatBox(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrivacySwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
