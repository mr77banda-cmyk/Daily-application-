package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Friendship
import com.example.data.model.PublicProfile
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SapphireBlue

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    isArabic: Boolean,
    profiles: List<PublicProfile>,
    friendships: List<Friendship>,
    onSendFriendRequest: (PublicProfile) -> Unit
) {
    var mode by remember { mutableStateOf("GENERAL") }
    var selectedProfile by remember { mutableStateOf<PublicProfile?>(null) }

    val friendIds = remember(friendships, currentUserId) {
        friendships.filter { it.status == "ACTIVE" }.flatMap { it.memberUids }.toSet() + currentUserId
    }

    val sorted = remember(profiles, mode, friendIds) {
        val base = if (mode == "FRIENDS") profiles.filter { it.userId in friendIds } else profiles
        when (mode) {
            "TODAY" -> base.sortedByDescending { it.dailyPoints }
            "WEEK" -> base.sortedByDescending { it.weeklyPoints }
            "MONTH" -> base.sortedByDescending { it.monthlyPoints }
            else -> base.sortedByDescending { it.totalEarnedPoints }
        }
    }

    val myIndex = sorted.indexOfFirst { it.userId == currentUserId }

    selectedProfile?.let { p ->
        AlertDialog(
            onDismissRequest = { selectedProfile = null },
            title = { Text(p.displayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${p.publicId} • @${p.username}", color = GoldBright, fontWeight = FontWeight.SemiBold)
                    Text(p.bio)
                    Text(
                        text = if (isArabic) {
                            "المستوى: ${p.level} • النقاط: ${p.totalEarnedPoints} • الإنجازات: ${p.completedTasksCount}"
                        } else {
                            "Level: ${p.level} • Points: ${p.totalEarnedPoints} • Achievements: ${p.completedTasksCount}"
                        }
                    )
                }
            },
            confirmButton = {
                if (p.userId != currentUserId && p.privacyAllowFriendRequests) {
                    Button(onClick = {
                        onSendFriendRequest(p)
                        selectedProfile = null
                    }) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "إضافة صديق" else "Add Friend")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedProfile = null }) {
                    Text(if (isArabic) "إغلاق" else "Close")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val tabs = listOf(
            "TODAY" to if (isArabic) "اليوم" else "Today",
            "WEEK" to if (isArabic) "الأسبوع" else "Week",
            "MONTH" to if (isArabic) "الشهر" else "Month",
            "GENERAL" to if (isArabic) "العام" else "All-Time",
            "FRIENDS" to if (isArabic) "الأصدقاء" else "Friends"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs.size) { i ->
                val (key, label) = tabs[i]
                FilterChip(
                    selected = mode == key,
                    onClick = { mode = key },
                    label = { Text(label) }
                )
            }
        }

        if (myIndex >= 0) {
            Surface(
                color = RoyalPurple.copy(alpha = 0.2f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Text(
                    text = if (isArabic) {
                        "مركزك الحالي: #${myIndex + 1} • يفصلك عن المتصدر ${myIndex} مراكز"
                    } else {
                        "Your Rank: #${myIndex + 1} • $myIndex spots behind #1"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldBright,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (sorted.isNotEmpty()) {
                item {
                    PodiumHeader(
                        top3 = sorted.take(3),
                        mode = mode,
                        isArabic = isArabic,
                        onClick = { selectedProfile = it }
                    )
                }
            }
            itemsIndexed(sorted, key = { _, item -> item.userId }) { idx, p ->
                val score = when (mode) {
                    "TODAY" -> p.dailyPoints
                    "WEEK" -> p.weeklyPoints
                    "MONTH" -> p.monthlyPoints
                    else -> p.totalEarnedPoints
                }
                val isFirst = idx == 0
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isFirst) GoldBright.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (isFirst) 1.5.dp else 0.dp,
                            color = if (isFirst) GoldBright else Color.Transparent,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { selectedProfile = p }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (idx < 3) GoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AvatarBubble(p)
                            Column {
                                Text(p.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${p.publicId} • ${if (isArabic) "مستوى" else "Lvl"} ${p.level} • ${p.completedTasksCount} ${if (isArabic) "إنجاز" else "wins"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "$score",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = GoldBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumHeader(
    top3: List<PublicProfile>,
    mode: String,
    isArabic: Boolean,
    onClick: (PublicProfile) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(RoyalPurple, SapphireBlue)))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            top3.forEachIndexed { idx, p ->
                val pts = when (mode) {
                    "TODAY" -> p.dailyPoints
                    "WEEK" -> p.weeklyPoints
                    "MONTH" -> p.monthlyPoints
                    else -> p.totalEarnedPoints
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onClick(p) }
                ) {
                    Icon(
                        Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = if (idx == 0) GoldBright else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(if (idx == 0) 32.dp else 22.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    AvatarBubble(p)
                    Spacer(Modifier.height(4.dp))
                    Text(p.displayName, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("$pts ${if (isArabic) "نقطة" else "pts"}", color = GoldBright, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun AvatarBubble(p: PublicProfile) {
    if (p.photoUrl.isNotBlank()) {
        AsyncImage(
            model = p.photoUrl,
            contentDescription = p.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(RoyalPurple),
            contentAlignment = Alignment.Center
        ) {
            Text(p.displayName.take(1), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}
