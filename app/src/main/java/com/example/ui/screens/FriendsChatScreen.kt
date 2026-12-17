package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.FriendRequest
import com.example.data.model.Friendship
import com.example.data.model.PublicProfile
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SapphireBlue

@Composable
fun FriendsChatScreen(
    currentUid: String,
    isArabic: Boolean,
    isOnline: Boolean,
    searchResults: List<PublicProfile>,
    friendRequests: List<FriendRequest>,
    friendships: List<Friendship>,
    chats: List<ChatRoom>,
    activeMessages: List<ChatMessage>,
    onSearchFriends: (String) -> Unit,
    onSendFriendRequest: (PublicProfile) -> Unit,
    onRespondRequest: (FriendRequest, Boolean) -> Unit,
    onBlockOrUnfriend: (String, Boolean) -> Unit,
    onReportUser: (String, String) -> Unit,
    onOpenChat: (String) -> Unit,
    onCloseChat: () -> Unit,
    onSendMessage: (ChatRoom, String, String, String) -> Unit,
    onCreateGroupChat: (String, List<String>) -> Unit
) {
    var activeChat by remember { mutableStateOf<ChatRoom?>(null) }
    if (activeChat != null) {
        ChatRoomDetailView(
            chat = activeChat!!,
            currentUid = currentUid,
            isArabic = isArabic,
            messages = activeMessages,
            onSend = { txt, type -> onSendMessage(activeChat!!, txt, type, "") },
            onBack = {
                activeChat = null
                onCloseChat()
            }
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showGroupDialog by remember { mutableStateOf(false) }
    var reportTargetUid by remember { mutableStateOf<String?>(null) }

    val incoming = friendRequests.filter { it.toUid == currentUid && it.status == "PENDING" }
    val activeFriends = friendships.filter { it.status == "ACTIVE" }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(if (isArabic) "الدردشات (${chats.size})" else "Chats (${chats.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(if (isArabic) "الأصدقاء (${activeFriends.size})" else "Friends (${activeFriends.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(if (isArabic) "الطلبات والبحث" else "Requests & Find") }
            )
        }

        if (!isOnline) {
            Surface(
                color = GoldBright.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (isArabic) "الدردشة الحية وإضافة الأصدقاء تتطلب الاتصال بحسابك في وضع الأونلاين." else "Live chats & friend search require online signed-in mode.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedButton(
                            onClick = { showGroupDialog = true },
                            enabled = activeFriends.isNotEmpty() && isOnline,
                            modifier = Modifier.fillMaxWidth().testTag("create_group_chat_button")
                        ) {
                            Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "إنشاء مجموعة أصدقاء جديدة" else "Create Group Chat")
                        }
                    }
                    if (chats.isEmpty()) {
                        item {
                            Text(
                                text = if (isArabic) "لا توجد محادثات بعد. اقبل طلب صداقة أو ابدأ محادثة من تبويب الأصدقاء." else "No chats yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(chats, key = { it.id }) { room ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        activeChat = room
                                        onOpenChat(room.id)
                                    }
                                    .testTag("chat_room_${room.id}")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(CircleShape).background(RoyalPurple),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(room.title.ifBlank { if (isArabic) "محادثة صديق" else "Friend Chat" }, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = room.lastMessage.ifBlank { if (isArabic) "اضغط لبدء المحادثة" else "Tap to start chatting" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeFriends.isEmpty()) {
                        item {
                            Text(
                                text = if (isArabic) "قائمة الأصدقاء فارغة حاليًا. ابحث عن صديق برقم الـ ID من التبويب الثالث." else "No friends yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(activeFriends, key = { it.id }) { fr ->
                        val peerUid = fr.memberUids.firstOrNull { it != currentUid }.orEmpty()
                        val peerName = fr.memberNames[peerUid] ?: peerUid
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(peerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Button(
                                        onClick = {
                                            val directRoom = chats.firstOrNull { !it.groupChat && peerUid in it.memberUids }
                                                ?: ChatRoom(id = fr.id, memberUids = fr.memberUids, title = peerName)
                                            activeChat = directRoom
                                            onOpenChat(directRoom.id)
                                        },
                                        modifier = Modifier.testTag("open_friend_chat_$peerUid")
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isArabic) "محادثة" else "Chat")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onBlockOrUnfriend(fr.id, false) }) {
                                        Text(if (isArabic) "إلغاء الصداقة" else "Unfriend")
                                    }
                                    OutlinedButton(onClick = { onBlockOrUnfriend(fr.id, true) }) {
                                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isArabic) "حظر" else "Block")
                                    }
                                    IconButton(onClick = { reportTargetUid = peerUid }) {
                                        Icon(Icons.Default.Flag, contentDescription = "Report", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text(if (isArabic) "ابحث بالـ ID (مثل YM...) أو الاسم" else "Search by ID or Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("friend_search_input")
                            )
                            Button(
                                onClick = { onSearchFriends(searchQuery) },
                                enabled = isOnline && searchQuery.isNotBlank(),
                                modifier = Modifier.testTag("friend_search_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Search")
                            }
                        }
                    }

                    if (incoming.isNotEmpty()) {
                        item {
                            Text(if (isArabic) "طلبات صداقة واردة (${incoming.size})" else "Incoming Requests", fontWeight = FontWeight.Bold)
                        }
                        items(incoming, key = { it.id }) { req ->
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.fromName, fontWeight = FontWeight.Bold)
                                        Text("ID: ${req.fromPublicId}", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconButton(onClick = { onRespondRequest(req, true) }, modifier = Modifier.testTag("accept_friend_${req.id}")) {
                                            Icon(Icons.Default.Check, contentDescription = "Accept", tint = EmeraldSuccess)
                                        }
                                        IconButton(onClick = { onRespondRequest(req, false) }, modifier = Modifier.testTag("reject_friend_${req.id}")) {
                                            Icon(Icons.Default.Close, contentDescription = "Reject", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (searchResults.isNotEmpty()) {
                        item {
                            Text(if (isArabic) "نتائج البحث" else "Search Results", fontWeight = FontWeight.Bold)
                        }
                        items(searchResults, key = { it.userId }) { profile ->
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(profile.displayName, fontWeight = FontWeight.Bold)
                                        Text("@${profile.username} • ${profile.publicId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = { onSendFriendRequest(profile) },
                                        enabled = profile.privacyAllowFriendRequests,
                                        modifier = Modifier.testTag("send_friend_req_${profile.userId}")
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isArabic) "إضافة" else "Add")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showGroupDialog) {
        var groupTitle by remember { mutableStateOf("") }
        var selectedUids by remember { mutableStateOf(setOf<String>()) }
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            title = { Text(if (isArabic) "مجموعة أصدقاء جديدة" else "New Friend Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        label = { Text(if (isArabic) "اسم المجموعة" else "Group Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    activeFriends.forEach { fr ->
                        val peerUid = fr.memberUids.firstOrNull { it != currentUid }.orEmpty()
                        val peerName = fr.memberNames[peerUid] ?: peerUid
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = peerUid in selectedUids,
                                onCheckedChange = { checked ->
                                    selectedUids = if (checked) selectedUids + peerUid else selectedUids - peerUid
                                }
                            )
                            Text(peerName)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGroupChat(groupTitle.ifBlank { "مجموعة يومي" }, selectedUids.toList())
                        showGroupDialog = false
                    },
                    enabled = selectedUids.isNotEmpty()
                ) {
                    Text(if (isArabic) "إنشاء" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGroupDialog = false }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }

    if (reportTargetUid != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportTargetUid = null },
            title = { Text(if (isArabic) "الإبلاغ عن إساءة" else "Report Abuse") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(if (isArabic) "سبب البلاغ" else "Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onReportUser(reportTargetUid!!, reason.ifBlank { "سلوك غير لائق" })
                    reportTargetUid = null
                }) { Text(if (isArabic) "إرسال" else "Submit") }
            },
            dismissButton = {
                TextButton(onClick = { reportTargetUid = null }) { Text(if (isArabic) "إلغاء" else "Cancel") }
            }
        )
    }
}

@Composable
private fun ChatRoomDetailView(
    chat: ChatRoom,
    currentUid: String,
    isArabic: Boolean,
    messages: List<ChatMessage>,
    onSend: (String, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var textInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(chat.title.ifBlank { if (isArabic) "محادثة" else "Chat" }, fontWeight = FontWeight.Bold)
                    Text(if (chat.groupChat) (if (isArabic) "مجموعة أصدقاء" else "Group") else (if (isArabic) "متصل • محادثة مباشرة" else "Direct chat"), style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                }
                IconButton(onClick = {
                    onSend(if (isArabic) "أشارك معكم إنجاز مهمة اليوم!" else "Sharing today's task milestone!", "TASK_SHARE")
                }) {
                    Icon(Icons.Default.TaskAlt, contentDescription = "Share Task", tint = GoldBright)
                }
                IconButton(onClick = {
                    onSend(if (isArabic) "أشارك معكم جدولي اليومي المنظم في يومي." else "Sharing my organized YOMI schedule.", "SCHEDULE_SHARE")
                }) {
                    Icon(Icons.Default.CalendarToday, contentDescription = "Share Schedule", tint = SapphireBlue)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isMine) RoyalPurple else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!isMine) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = GoldBright, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = msg.text,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text(if (isArabic) "اكتب رسالتك..." else "Type message...") },
                    modifier = Modifier.weight(1f).testTag("chat_message_input"),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            onSend(textInput, "TEXT")
                            textInput = ""
                        }
                    },
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = RoyalPurple)
                }
            }
        }
    }
}
