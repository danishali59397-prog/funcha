package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.VibeNoteEntry
import com.example.ui.FunChatUiState
import com.example.ui.components.EditAvatarSheet
import com.example.ui.components.FriendVibeNoteSheet
import com.example.ui.components.VibeNoteEditSheet
import com.example.ui.theme.LocalFunPalette
import com.example.ui.theme.avatarGradients
import com.example.ui.theme.presetAvatarEmojis
import com.example.utils.InviteCodec
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatsListScreen(
    state: FunChatUiState,
    onSearchChange: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenMemories: () -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePinChat: (String) -> Unit,
    onToggleMuteChat: (String) -> Unit,
    onClearChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onCreatePrivateRoom: (String, String, String?, Int) -> ChatThread?,
    onCreateGroupRoom: (String, String, String?, Int) -> ChatThread?,
    onJoinRoom: (String, String, String, String, Boolean) -> Boolean,
    onConnectByFriendId: (String, String, String?, Int) -> ChatThread? = { _, _, _, _ -> null },
    onUpdateAvatar: (String, String, Int, String?) -> Unit = { _, _, _, _ -> },
    onUpdateVibeNote: (String) -> Unit = {},
    onReactVibeNote: (VibeNoteEntry, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalFunPalette.current
    var showNewChatSheet by remember { mutableStateOf(false) }
    var actionTargetChat by remember { mutableStateOf<ChatThread?>(null) }
    var editAvatarTargetChat by remember { mutableStateOf<ChatThread?>(null) }
    var confirmDeleteChat by remember { mutableStateOf<ChatThread?>(null) }
    var confirmClearChat by remember { mutableStateOf<ChatThread?>(null) }
    var showMyVibeSheet by remember { mutableStateOf(false) }
    var selectedFriendVibe by remember { mutableStateOf<VibeNoteEntry?>(null) }

    val vibeEntries = remember(state.chats, state.remoteVibeNotesByChat, state.settings.myVibeNote) {
        buildList {
            state.chats.firstOrNull { it.type == ChatType.DEMO_BOT }?.let { bot ->
                add(
                    VibeNoteEntry(
                        id = "demo_vibe_${bot.id}",
                        ownerName = bot.name.substringBefore(" /"),
                        avatarEmoji = bot.avatarEmoji,
                        note = "Movie night? 🍿",
                        isMine = false,
                        chatId = bot.id
                    )
                )
            }
            state.remoteVibeNotesByChat.values.flatten()
                .distinctBy { "${it.chatId}:${it.ownerName}" }
                .forEach { add(it) }
        }
    }

    val chats = state.filteredSortedChats
    val totalPinned = state.allPinnedMemories.size

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar: Brand + Quick Memory Wall & Settings icons
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                tonalElevation = 2.dp,
                border = BorderStroke(0.5.dp, palette.borderColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(palette.colorScheme.primary, palette.colorScheme.secondary)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✨", fontSize = 20.sp)
                            }
                            Column {
                                Text(
                                    "FunChat",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                                Text(
                                    "Isolated • Encrypted • Zero Tracking",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onOpenMemories,
                                modifier = Modifier.testTag("home_memories_button")
                            ) {
                                Box {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = "Memory Wall",
                                        tint = palette.sparkColor
                                    )
                                    if (totalPinned > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(14.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = totalPinned.coerceAtMost(9).toString(),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                            }
                        }
                    }

                    // Search Bar
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search chats or messages...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.colorScheme.primary,
                            unfocusedBorderColor = palette.borderColor.copy(alpha = 0.55f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chats_search_input")
                    )

                    // Mini Vibe Notes Strip (zero online/lastSeen)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VibeNoteBubbleCard(
                            name = "You",
                            emoji = "✨",
                            note = state.settings.myVibeNote.ifBlank { "Tap to set vibe…" },
                            isMine = true,
                            onClick = { showMyVibeSheet = true },
                            modifier = Modifier.testTag("my_vibe_note_card")
                        )
                        vibeEntries.forEach { entry ->
                            VibeNoteBubbleCard(
                                name = entry.ownerName,
                                emoji = entry.avatarEmoji,
                                note = entry.note,
                                isMine = false,
                                onClick = { selectedFriendVibe = entry },
                                modifier = Modifier.testTag("vibe_note_${entry.id}")
                            )
                        }
                    }
                }
            }

            if (chats.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🔍", fontSize = 36.sp)
                        Text("No matching chats", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Try a different search or tap + New Chat below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp, start = 12.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(chats, key = { it.id }) { chat ->
                        val lastMsg = state.messagesByChat[chat.id]?.lastOrNull()
                        val syncOnline = state.syncOnlineByChat[chat.id] ?: false
                        val syncLabel = state.syncStatusByChat[chat.id]
                        ChatRowCard(
                            chat = chat,
                            lastMessage = lastMsg,
                            syncOnline = syncOnline,
                            syncLabel = syncLabel,
                            onClick = { onOpenChat(chat.id) },
                            onLongClick = { actionTargetChat = chat }
                        )
                    }
                }
            }
        }

        // Sleek "+ New Chat / Join Room" FAB
        ExtendedFloatingActionButton(
            onClick = { showNewChatSheet = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("New Chat") },
            containerColor = palette.colorScheme.primary,
            contentColor = palette.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp)
                .testTag("new_chat_fab")
        )
    }

    if (showNewChatSheet) {
        NewChatRoomSheet(
            myFunChatId = state.settings.myFunChatId,
            onConnectByFriendId = onConnectByFriendId,
            onCreatePrivateRoom = onCreatePrivateRoom,
            onCreateGroupRoom = onCreateGroupRoom,
            onJoinRoom = onJoinRoom,
            onOpenChat = { id ->
                showNewChatSheet = false
                onOpenChat(id)
            },
            onDismiss = { showNewChatSheet = false }
        )
    }

    actionTargetChat?.let { target ->
        ChatRowActionsSheet(
            chat = target,
            onPinToggle = { onTogglePinChat(target.id); actionTargetChat = null },
            onMuteToggle = { onToggleMuteChat(target.id); actionTargetChat = null },
            onEditAvatar = { actionTargetChat = null; editAvatarTargetChat = target },
            onClear = { actionTargetChat = null; confirmClearChat = target },
            onDelete = { actionTargetChat = null; confirmDeleteChat = target },
            onDismiss = { actionTargetChat = null }
        )
    }

    editAvatarTargetChat?.let { target ->
        EditAvatarSheet(
            chatId = target.id,
            currentEmoji = target.avatarEmoji,
            currentColorIndex = target.avatarColorIndex,
            currentPhotoPath = target.avatarPhotoPath,
            onSave = { emo, colorIdx, photo ->
                onUpdateAvatar(target.id, emo, colorIdx, photo)
            },
            onDismiss = { editAvatarTargetChat = null }
        )
    }

    confirmClearChat?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmClearChat = null },
            title = { Text("Clear '${target.name}'?") },
            text = { Text("All messages in this chat will be removed locally. Your other chats stay untouched.") },
            confirmButton = {
                Button(onClick = { onClearChat(target.id); confirmClearChat = null }) {
                    Text("Clear Messages")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearChat = null }) { Text("Cancel") }
            }
        )
    }

    confirmDeleteChat?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteChat = null },
            title = { Text("Delete '${target.name}'?") },
            text = { Text("This deletes only this chat and its local history. All other chats remain completely isolated and safe.") },
            confirmButton = {
                Button(
                    onClick = { onDeleteChat(target.id); confirmDeleteChat = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Chat") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteChat = null }) { Text("Cancel") }
            }
        )
    }

    if (showMyVibeSheet) {
        VibeNoteEditSheet(
            currentNote = state.settings.myVibeNote,
            onSave = onUpdateVibeNote,
            onDismiss = { showMyVibeSheet = false }
        )
    }

    selectedFriendVibe?.let { entry ->
        FriendVibeNoteSheet(
            entry = entry,
            onReact = { emoji -> onReactVibeNote(entry, emoji) },
            onReplyInChat = {
                entry.chatId?.let { onOpenChat(it) }
            },
            onDismiss = { selectedFriendVibe = null }
        )
    }
}

@Composable
private fun VibeNoteBubbleCard(
    name: String,
    emoji: String,
    note: String,
    isMine: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFunPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isMine) {
            palette.colorScheme.primaryContainer.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isMine) palette.colorScheme.primary.copy(alpha = 0.55f) else palette.borderColor.copy(alpha = 0.45f)
        ),
        onClick = onClick,
        modifier = modifier.width(126.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(emoji, fontSize = 13.sp)
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isMine) palette.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = (if (isMine) palette.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRowCard(
    chat: ChatThread,
    lastMessage: ChatMessage?,
    syncOnline: Boolean,
    syncLabel: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalFunPalette.current
    val isSoloAi = chat.type == ChatType.SOLO_AI
    val isGroup = chat.type == ChatType.GROUP_ROOM
    val isEncrypted = chat.type == ChatType.PRIVATE_ROOM || chat.type == ChatType.GROUP_ROOM

    val avatarBrush = when (chat.type) {
        ChatType.SOLO_AI -> Brush.linearGradient(listOf(Color(0xFF7B61FF), Color(0xFFFF6B9D)))
        else -> Brush.linearGradient(avatarGradients[chat.avatarColorIndex % avatarGradients.size])
    }

    val previewText = when {
        lastMessage != null -> lastMessage.text.replace("\n", " ")
        isSoloAi -> "Ask for jokes, shayari, roasts or advice!"
        isEncrypted && !syncLabel.isNullOrBlank() -> syncLabel
        else -> "Say salam or drop a vibe bomb!"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSoloAi) {
            palette.aiBubble.copy(alpha = 0.88f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        },
        border = BorderStroke(
            width = if (isSoloAi) 1.2.dp else 0.6.dp,
            color = if (isSoloAi) palette.sparkColor.copy(alpha = 0.6f) else palette.borderColor.copy(alpha = 0.4f)
        ),
        tonalElevation = if (isSoloAi) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("chat_row_${chat.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(avatarBrush),
                contentAlignment = Alignment.Center
            ) {
                if (!chat.avatarPhotoPath.isNullOrBlank() && File(chat.avatarPhotoPath).exists()) {
                    AsyncImage(
                        model = File(chat.avatarPhotoPath),
                        contentDescription = "${chat.name} avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text(
                        text = chat.avatarEmoji,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Middle content
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = chat.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isSoloAi) palette.onAiBubble else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isEncrypted) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Encrypted live room",
                            tint = if (syncOnline) palette.accentGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (isGroup) {
                        Icon(
                            Icons.Rounded.Groups,
                            contentDescription = "Group room",
                            tint = palette.sparkColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (isSoloAi) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.sparkColor.copy(alpha = 0.25f)
                        ) {
                            Text(
                                "LOCAL AI",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.sparkColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = (if (isSoloAi) palette.onAiBubble else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Subtle mood pill row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "${chat.mood.emoji} ${chat.mood.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (chat.stats.streakDays > 0 && !isSoloAi) {
                        Text(
                            text = "🔥${chat.stats.streakDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.sparkColor
                        )
                    }
                }
            }

            // Right column: timestamp, badges
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = formatShortTime(lastMessage?.timestamp ?: chat.lastActivityAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (chat.unreadCount > 0) palette.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (chat.isPinned) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = palette.sparkColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (chat.isMuted) {
                        Icon(
                            Icons.Rounded.NotificationsOff,
                            contentDescription = "Muted",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (chat.unreadCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = palette.colorScheme.primary
                        ) {
                            Text(
                                text = chat.unreadCount.coerceAtMost(99).toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatRowActionsSheet(
    chat: ChatThread,
    onPinToggle: () -> Unit,
    onMuteToggle: () -> Unit,
    onEditAvatar: () -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(chat.name, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            SheetActionRow(
                icon = Icons.Rounded.Face,
                label = "Edit Avatar",
                onClick = onEditAvatar
            )
            if (chat.type != ChatType.SOLO_AI) {
                SheetActionRow(
                    icon = Icons.Rounded.PushPin,
                    label = if (chat.isPinned) "Unpin Chat" else "Pin to Top",
                    onClick = onPinToggle
                )
            }
            SheetActionRow(
                icon = Icons.Rounded.NotificationsOff,
                label = if (chat.isMuted) "Unmute Chat" else "Mute Chat",
                onClick = onMuteToggle
            )
            SheetActionRow(
                icon = Icons.Rounded.CleaningServices,
                label = "Clear Messages",
                onClick = onClear
            )
            if (chat.type != ChatType.SOLO_AI) {
                SheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete Chat",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDelete
                )
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint)
            Text(label, style = MaterialTheme.typography.titleSmall, color = tint)
        }
    }
}

private enum class NewChatMode { CONNECT_FRIEND, GROUP_ROOM, JOIN_INVITE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatRoomSheet(
    myFunChatId: String,
    onConnectByFriendId: (String, String, String?, Int) -> ChatThread?,
    onCreatePrivateRoom: (String, String, String?, Int) -> ChatThread?,
    onCreateGroupRoom: (String, String, String?, Int) -> ChatThread?,
    onJoinRoom: (String, String, String, String, Boolean) -> Boolean,
    onOpenChat: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFunPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableStateOf(NewChatMode.CONNECT_FRIEND) }
    var nameInput by remember { mutableStateOf("") }
    var friendIdInput by remember { mutableStateOf("") }
    var roomIdInput by remember { mutableStateOf("") }
    var passInput by remember { mutableStateOf("") }
    var joinDbUrlOverride by remember { mutableStateOf("") }
    var joinIsGroup by remember { mutableStateOf(false) }
    var pasteNotice by remember { mutableStateOf<String?>(null) }
    var pickedEmoji by remember { mutableStateOf("✨") }
    var pickedColorIdx by remember { mutableStateOf(1) }
    var createdThread by remember { mutableStateOf<ChatThread?>(null) }
    var copiedMyId by remember { mutableStateOf(false) }
    var copiedInvite by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (createdThread != null) {
                val t = createdThread!!
                Text("🎉 Room Ready!", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Share this encrypted invite with ${if (t.isGroup) "your group" else t.name}:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Room ID: ${t.roomConfig.roomId}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Secret Passphrase: ${t.roomConfig.passphrase}", style = MaterialTheme.typography.titleSmall)
                        Text("Live Sync: Ready (AES-256-GCM)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val invite = InviteCodec.formatInvite(t)
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("FunChat Invite", invite))
                            copiedInvite = true
                        },
                        modifier = Modifier.weight(1f).testTag("copy_full_invite_btn")
                    ) {
                        Icon(if (copiedInvite) Icons.Rounded.Check else Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (copiedInvite) "Copied!" else "Copy Invite")
                    }
                    Button(onClick = { onOpenChat(t.id) }, modifier = Modifier.weight(1f)) {
                        Text("Open Chat")
                    }
                }
            } else {
                // Your FunChat ID Card (always visible at top with one-tap Copy)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.colorScheme.primaryContainer.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, palette.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YOUR FUNCHAT ID",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = myFunChatId.ifBlank { "FC-...." },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = palette.colorScheme.onPrimaryContainer
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("FunChat ID", myFunChatId))
                                copiedMyId = true
                            },
                            modifier = Modifier.testTag("sheet_copy_my_id_btn")
                        ) {
                            Icon(
                                if (copiedMyId) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy FunChat ID",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (copiedMyId) "Copied" else "Copy ID")
                        }
                    }
                }

                when (mode) {
                    NewChatMode.CONNECT_FRIEND -> {
                        Text("💬 Connect with a Friend", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Enter your friend's FunChat ID. Both phones automatically join the same encrypted room!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CompactAvatarPickerRow(
                            selectedEmoji = pickedEmoji,
                            selectedColorIdx = pickedColorIdx,
                            onSelectEmoji = { pickedEmoji = it },
                            onSelectColor = { pickedColorIdx = it }
                        )
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Friend's Name / Nickname") },
                            placeholder = { Text("e.g. Ali, Sara, Bestie") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("private_room_name")
                        )
                        OutlinedTextField(
                            value = friendIdInput,
                            onValueChange = { friendIdInput = it.uppercase().take(12) },
                            label = { Text("Friend's FunChat ID") },
                            placeholder = { Text("FC-XXXX-XXXX") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = cb.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                        friendIdInput = clip.trim().uppercase().take(12)
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste Friend ID")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("friend_funchat_id_input")
                        )
                        Button(
                            onClick = {
                                val t = onConnectByFriendId(nameInput, friendIdInput, pickedEmoji, pickedColorIdx)
                                if (t != null) onDismiss()
                            },
                            enabled = nameInput.isNotBlank() && friendIdInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("connect_by_friend_id_btn")
                        ) {
                            Text("Connect & Start Chatting")
                        }

                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { mode = NewChatMode.GROUP_ROOM; nameInput = "" },
                                modifier = Modifier.weight(1f).testTag("opt_new_group_room")
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Group Room")
                            }
                            OutlinedButton(
                                onClick = { mode = NewChatMode.JOIN_INVITE; nameInput = ""; roomIdInput = ""; passInput = "" },
                                modifier = Modifier.weight(1f).testTag("opt_join_room")
                            ) {
                                Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Join Invite")
                            }
                        }
                    }

                    NewChatMode.GROUP_ROOM -> {
                        Text("🎉 New Fun Group Room", style = MaterialTheme.typography.titleLarge)
                        CompactAvatarPickerRow(
                            selectedEmoji = pickedEmoji,
                            selectedColorIdx = pickedColorIdx,
                            onSelectEmoji = { pickedEmoji = it },
                            onSelectColor = { pickedColorIdx = it }
                        )
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Group Name") },
                            placeholder = { Text("e.g. Chai Gang, Squad Goals") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("group_room_name")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { mode = NewChatMode.CONNECT_FRIEND }, modifier = Modifier.weight(1f)) { Text("Back") }
                            Button(
                                onClick = {
                                    val t = onCreateGroupRoom(nameInput, "", pickedEmoji, pickedColorIdx)
                                    if (t != null) createdThread = t
                                },
                                enabled = nameInput.isNotBlank(),
                                modifier = Modifier.weight(1f).testTag("create_group_room_btn")
                            ) { Text("Create Group") }
                        }
                    }

                    NewChatMode.JOIN_INVITE -> {
                        Text("🔑 Join by Invite / Code", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text = cb.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                val parsed = InviteCodec.parseInvite(text)
                                if (parsed != null) {
                                    roomIdInput = parsed.roomId
                                    passInput = parsed.passphrase
                                    joinIsGroup = parsed.isGroup
                                    joinDbUrlOverride = parsed.databaseUrl
                                    pasteNotice = "Filled ${if (parsed.isGroup) "Group" else "1-on-1"} room ${parsed.roomId}!"
                                } else {
                                    pasteNotice = "No FunChat invite found in clipboard."
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("paste_invite_autofill_btn")
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Paste Invite & Auto-Fill")
                        }
                        if (!pasteNotice.isNullOrBlank()) {
                            Text(
                                text = pasteNotice!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Local Chat Name") },
                            placeholder = { Text("e.g. Chai Squad") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = roomIdInput,
                            onValueChange = { roomIdInput = it.trim() },
                            label = { Text("Room ID (8–24 chars)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("join_room_id")
                        )
                        OutlinedTextField(
                            value = passInput,
                            onValueChange = { passInput = it },
                            label = { Text("Shared Secret Passphrase") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("join_room_pass")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { mode = NewChatMode.CONNECT_FRIEND }, modifier = Modifier.weight(1f)) { Text("Back") }
                            Button(
                                onClick = {
                                    val ok = onJoinRoom(nameInput, roomIdInput, passInput, joinDbUrlOverride, joinIsGroup)
                                    if (ok) onDismiss()
                                },
                                enabled = roomIdInput.length >= 8 && passInput.length >= 4,
                                modifier = Modifier.weight(1f).testTag("join_room_submit_btn")
                            ) { Text("Join Room") }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SheetOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalFunPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.45f)),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = palette.colorScheme.primary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CompactAvatarPickerRow(
    selectedEmoji: String,
    selectedColorIdx: Int,
    onSelectEmoji: (String) -> Unit,
    onSelectColor: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Pick Avatar Badge", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            avatarGradients.forEachIndexed { idx, cols ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(cols))
                        .border(
                            width = if (idx == selectedColorIdx) 3.dp else 1.dp,
                            color = if (idx == selectedColorIdx) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    if (idx == selectedColorIdx) Text(selectedEmoji, fontSize = 20.sp)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            presetAvatarEmojis.forEach { emo ->
                val active = emo == selectedEmoji
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectEmoji(emo) }
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(emo, fontSize = 20.sp) }
                }
            }
        }
    }
}

private fun formatShortTime(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    return when {
        diff < 60_000L -> "Now"
        diff < 24L * 60L * 60L * 1000L -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ts))
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ts))
    }
}
