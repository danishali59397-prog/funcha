package com.example.ui

import android.app.Application
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppConfig
import com.example.audio.SoundboardSynth
import com.example.audio.VoiceChangerEngine
import com.example.data.FunChatStore
import com.example.data.FunPacks
import com.example.model.AiPersona
import com.example.model.AiProvider
import com.example.model.AppSettings
import com.example.model.AutoClearOption
import com.example.model.BubbleStyle
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.DoodleStroke
import com.example.model.FunThemeId
import com.example.model.GhostwriterOption
import com.example.model.LikelyState
import com.example.model.LiveRoomConfig
import com.example.model.MessageEffect
import com.example.model.MessageKind
import com.example.model.MessageSender
import com.example.model.MoodStatus
import com.example.model.NewsState
import com.example.model.PollState
import com.example.model.QuizState
import com.example.model.SoundEffectType
import com.example.model.TruthsState
import com.example.model.TttState
import com.example.model.UserStats
import com.example.model.VibeType
import com.example.model.VoiceNoteState
import com.example.model.VoicePreset
import com.example.model.WallpaperId
import com.example.model.ChecklistItem
import com.example.model.ChecklistState
import com.example.model.ChatPetType
import com.example.model.DecisionWheelState
import com.example.model.DedicationState
import com.example.model.DeliveryStatus
import com.example.model.EmojiGuessState
import com.example.model.GiftState
import com.example.model.RpsState
import com.example.model.StickerState
import com.example.model.TruthDareCardState
import com.example.model.VibeNoteEntry
import com.example.model.WheelState
import com.example.network.AiWingmanClient
import com.example.network.FirebaseRestSync
import com.example.security.PinHasher
import com.example.security.RoomCrypto
import com.example.utils.StickerManager
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random

data class PinnedMemoryEntry(
    val chatId: String,
    val chatName: String,
    val message: ChatMessage
)

data class FunChatUiState(
    val chats: List<ChatThread> = emptyList(),
    val messagesByChat: Map<String, List<ChatMessage>> = emptyMap(),
    val activeChatId: String? = null,
    val searchQuery: String = "",
    val settings: AppSettings = AppSettings(),
    val isLoaded: Boolean = false,
    val isLocked: Boolean = false,
    val typingChatIds: Set<String> = emptySet(),
    val friendTypingChatIds: Set<String> = emptySet(),
    val boredomAlertChatIds: Set<String> = emptySet(),
    val selectedEffect: MessageEffect = MessageEffect.NORMAL,
    val selectedCapsuleMinutes: Int = 5,
    val replyTargetByChat: Map<String, ChatMessage?> = emptyMap(),
    val activeVibe: VibeType? = null,
    val vibeTriggerKey: Int = 0,
    val pendingNudgeEventId: String? = null,
    val nudgeBannerText: String? = null,
    val reactionBurstEmoji: String? = null,
    val reactionBurstKey: Int = 0,
    val playingSoundId: String? = null,
    val playingVoiceId: String? = null,
    val playingVoiceProgress: Float = 0f,
    val voiceSpeedMultiplier: Float = 1.0f,
    val syncStatusByChat: Map<String, String> = emptyMap(),
    val syncOnlineByChat: Map<String, Boolean> = emptyMap(),
    val statusBanner: String? = null,
    val ghostwriterTarget: String? = null,
    val ghostwriterOptions: List<GhostwriterOption> = emptyList(),
    val ghostwriterLoading: Boolean = false,
    val ghostwriterLiveBadge: Boolean = false,
    val replySuggestionsByChat: Map<String, List<String>> = emptyMap(),
    val replySuggestionsLoading: Boolean = false,
    val remoteVibeNotesByChat: Map<String, List<VibeNoteEntry>> = emptyMap()
) {
    val activeChat: ChatThread?
        get() = activeChatId?.let { id -> chats.firstOrNull { it.id == id } }

    val activeMessages: List<ChatMessage>
        get() = activeChatId?.let { messagesByChat[it] } ?: emptyList()

    val activeReplyTarget: ChatMessage?
        get() = activeChatId?.let { replyTargetByChat[it] }

    val isTypingActive: Boolean
        get() = activeChatId != null && activeChatId in typingChatIds

    val isBoredomAlertActive: Boolean
        get() = activeChatId != null && activeChatId in boredomAlertChatIds

    val activeSyncStatus: String
        get() {
            val chat = activeChat ?: return "Ready"
            return when (chat.type) {
                ChatType.SOLO_AI -> {
                    val label = settings.aiProvider.label
                    if (settings.activeAiApiKey.isBlank()) "Add $label key in Settings" else "Private • $label"
                }
                ChatType.DEMO_BOT -> "Demo Mode"
                ChatType.PRIVATE_ROOM, ChatType.GROUP_ROOM -> {
                    syncStatusByChat[chat.id] ?: if (chat.roomConfig.enabled) {
                        "E2E Encrypted"
                    } else {
                        "Offline"
                    }
                }
            }
        }

    val isActiveSyncOnline: Boolean
        get() = activeChatId?.let { syncOnlineByChat[it] } ?: false

    val allPinnedMemories: List<PinnedMemoryEntry>
        get() = chats.flatMap { chat ->
            messagesByChat[chat.id].orEmpty()
                .filter { it.isPinned }
                .map { msg -> PinnedMemoryEntry(chat.id, chat.name, msg) }
        }.sortedByDescending { it.message.timestamp }

    val filteredSortedChats: List<ChatThread>
        get() {
            val q = searchQuery.trim().lowercase()
            val matches = if (q.isEmpty()) {
                chats
            } else {
                chats.filter { chat ->
                    chat.name.lowercase().contains(q) ||
                        messagesByChat[chat.id].orEmpty().any { it.text.lowercase().contains(q) }
                }
            }
            return matches.sortedWith(
                compareByDescending<ChatThread> { it.type == ChatType.SOLO_AI }
                    .thenByDescending { it.isPinned }
                    .thenByDescending { it.lastActivityAt }
            )
        }
}

class FunChatViewModel(app: Application) : AndroidViewModel(app) {

    private val store = FunChatStore(app.applicationContext)
    private val safeHandler = CoroutineExceptionHandler { _, throwable ->
        _uiState.update {
            it.copy(
                typingChatIds = emptySet(),
                ghostwriterLoading = false,
                statusBanner = "Recovered safely: ${throwable.localizedMessage?.take(60) ?: "oops"}"
            )
        }
    }

    private val _uiState = MutableStateFlow(
        FunChatUiState(isLocked = FunChatStore.isAppLockEnabledSync(app.applicationContext))
    )
    val uiState: StateFlow<FunChatUiState> = _uiState.asStateFlow()

    private var syncJob: Job? = null
    private var typingIdleJob: Job? = null
    private val syncWakeSignal = Channel<Unit>(Channel.CONFLATED)
    private var appInForeground: Boolean = true
    private var lastTypingPushMs: Long = 0L
    private var lastNudgeSentMs: Long = 0L
    private var lastHandledNudgeId: String? = null
    private val seenNudgeIds = mutableSetOf<String>()
    private val seenVibeIds = mutableSetOf<String>()
    private val roomKeys = mutableMapOf<String, SecretKeySpec>()
    private val roomEtags = mutableMapOf<String, String?>()
    private val envelopeFingerprintsByChat = mutableMapOf<String, Map<String, String>>()
    private val friendTypingLastSeenMsByChat = mutableMapOf<String, Long>()
    private var inboxEtag: String? = null
    private var lastInboxPollMs: Long = 0L
    private val dryStreaksByChat = mutableMapOf<String, Int>()

    private val deviceTag: String by lazy {
        val raw = runCatching {
            Settings.Secure.getString(app.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull() ?: Build.MODEL
        raw.replace(Regex("[^A-Za-z0-9]"), "").take(12).ifBlank { "peer" }
    }

    init {
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            StickerManager.pruneStaleTempCache(getApplication())
            val loaded = store.load()
            loaded.chats.forEach { chat ->
                if (chat.isLiveRoom) {
                    deriveRoomKeyOrNull(chat.roomConfig)?.let { roomKeys[chat.id] = it }
                }
            }
            // Seed seen nudge/vibe IDs (including persisted SharedPreferences) so reopening chat never replays old shake/vibe
            seenNudgeIds.addAll(FunChatStore.loadSeenNudgeIds(getApplication()))
            loaded.messagesByChat.values.flatten().forEach { msg ->
                if (msg.kind == MessageKind.NUDGE) {
                    seenNudgeIds.add(msg.id)
                    FunChatStore.markNudgeTriggered(getApplication(), msg.id)
                }
                if (msg.kind == MessageKind.VIBE_BOMB) seenVibeIds.add(msg.id)
            }
            _uiState.update {
                it.copy(
                    chats = loaded.chats,
                    messagesByChat = loaded.messagesByChat,
                    settings = loaded.settings,
                    isLoaded = true,
                    isLocked = loaded.settings.pinEnabled && loaded.settings.pinHash.isNotBlank()
                )
            }
            startMultiRoomSyncLoop()
        }
    }

    fun onAppForegrounded() {
        appInForeground = true
        if (_uiState.value.isLoaded && syncJob?.isActive != true) {
            startMultiRoomSyncLoop()
        }
        _uiState.value.activeChatId?.let { markIncomingMessagesRead(it) }
    }

    fun onAppBackgrounded() {
        clearMyTyping(_uiState.value.activeChatId)
        appInForeground = false
        syncJob?.cancel()
        VoiceChangerEngine.releaseAll()
        cleanupVoiceTempDirs()
        _uiState.update { it.copy(playingVoiceId = null, playingVoiceProgress = 0f) }
        val s = _uiState.value.settings
        val syncLocked = FunChatStore.isAppLockEnabledSync(getApplication())
        if (syncLocked || (s.pinEnabled && s.pinHash.isNotBlank())) {
            _uiState.update { it.copy(isLocked = true) }
        }
    }

    private fun cleanupVoiceTempDirs() {
        runCatching {
            val cache = getApplication<Application>().cacheDir
            File(cache, "voice_play").deleteRecursively()
            File(cache, "voice_notes").deleteRecursively()
        }
    }

    fun verifyPin(pin: String): Boolean {
        val s = _uiState.value.settings
        return PinHasher.verify(pin, s.pinHash, s.pinSalt)
    }

    fun unlockApp() = _uiState.update { it.copy(isLocked = false) }

    fun setPin(newPin: String) {
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) return
        val hashed = PinHasher.createHash(newPin)
        updateSettings { it.copy(pinEnabled = true, pinHash = hashed.hashHex, pinSalt = hashed.saltB64) }
        showBanner("App Lock PIN enabled (hashed locally).")
    }

    fun disablePin() {
        updateSettings { it.copy(pinEnabled = false, pinHash = "", pinSalt = "") }
        _uiState.update { it.copy(isLocked = false) }
        showBanner("App Lock PIN disabled.")
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openChat(chatId: String) {
        _uiState.update { state ->
            val updatedChats = state.chats.map {
                if (it.id == chatId && it.unreadCount > 0) it.copy(unreadCount = 0) else it
            }
            state.copy(
                chats = updatedChats,
                activeChatId = chatId,
                selectedEffect = MessageEffect.NORMAL
            )
        }
        persistAll()
        markIncomingMessagesRead(chatId)
    }

    fun closeActiveChat() {
        clearMyTyping(_uiState.value.activeChatId)
        _uiState.update {
            it.copy(
                activeChatId = null,
                selectedEffect = MessageEffect.NORMAL,
                pendingNudgeEventId = null,
                nudgeBannerText = null
            )
        }
    }

    fun connectByFriendId(
        friendName: String,
        rawFriendId: String,
        avatarEmoji: String? = null,
        avatarColorIndex: Int = 1
    ): ChatThread? {
        val cleanName = friendName.trim()
        if (cleanName.isEmpty()) {
            showBanner("Enter a nickname for your friend.")
            return null
        }
        val friendId = RoomCrypto.normalizeFunChatId(rawFriendId)
        if (friendId == null) {
            showBanner("Enter a valid FunChat ID (e.g. FC-7K2M-9P4Q).")
            return null
        }
        val myId = _uiState.value.settings.myFunChatId.ifBlank {
            RoomCrypto.generateFunChatId().also { generated ->
                updateSettings { it.copy(myFunChatId = generated) }
            }
        }
        if (friendId == myId) {
            showBanner("That's your own FunChat ID — enter your friend's ID.")
            return null
        }
        val effectiveUrl = AppConfig.DEFAULT_FIREBASE_RTDB_URL
        val roomId = RoomCrypto.derivePairRoomId(myId, friendId)
        val canonicalSecret = RoomCrypto.derivePairCanonicalSecret(myId, friendId)
        val pairKey = RoomCrypto.derivePairKey(myId, friendId)

        // Reuse existing chat if both IDs are already paired
        val existing = _uiState.value.chats.firstOrNull { it.roomConfig.roomId == roomId }
        if (existing != null) {
            roomKeys[existing.id] = pairKey
            _uiState.update { it.copy(activeChatId = existing.id) }
            showBanner("Already connected with '${existing.name}'!")
            return existing
        }

        val myDisplayName = sanitizeRealName(
            _uiState.value.settings.roomConfig.displayName,
            fallback = if (myId.isNotBlank()) "User ${myId.takeLast(4).uppercase()}" else "Member"
        )
        val cfg = LiveRoomConfig(
            enabled = true,
            databaseUrl = effectiveUrl,
            roomId = roomId,
            passphrase = canonicalSecret,
            displayName = myDisplayName,
            friendId = friendId
        )
        val thread = ChatThread(
            id = "pair_$roomId",
            name = cleanName,
            avatarEmoji = avatarEmoji?.takeIf { it.isNotBlank() } ?: cleanName.first().uppercase(),
            avatarColorIndex = avatarColorIndex,
            type = ChatType.PRIVATE_ROOM,
            roomConfig = cfg,
            stats = UserStats(xp = 15, streakDays = 1)
        )
        roomKeys[thread.id] = pairKey
        addThreadWithIntro(
            thread = thread,
            intro = "Connected with $cleanName ($friendId)! End-to-end encrypted automatically."
        )
        _uiState.update { it.copy(activeChatId = thread.id) }

        // Notify friend's inbox on Dispatchers.IO so they auto-receive this chat without adding back
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            val pingRes = FirebaseRestSync.pushInboxPing(
                databaseUrl = effectiveUrl,
                targetFriendId = friendId,
                ping = FirebaseRestSync.InboxPing(
                    senderId = myId,
                    senderName = myDisplayName,
                    avatarEmoji = myDisplayName.firstOrNull()?.uppercase() ?: "💬",
                    avatarColorIndex = avatarColorIndex,
                    roomId = roomId,
                    ts = System.currentTimeMillis(),
                    previewText = "Started a new encrypted chat"
                )
            )
            if (pingRes.isFailure) {
                showBanner("Network issue — will keep retrying automatically.")
            }
        }
        return thread
    }

    fun createPrivateRoom(
        friendName: String,
        dbUrlOverride: String = "",
        avatarEmoji: String? = null,
        avatarColorIndex: Int = 1
    ): ChatThread? {
        val cleanName = friendName.trim()
        if (cleanName.isEmpty()) return null
        val effectiveUrl = dbUrlOverride.trim()
            .ifBlank { _uiState.value.settings.roomConfig.databaseUrl.trim() }
            .ifBlank { AppConfig.DEFAULT_FIREBASE_RTDB_URL }
        val validatedUrl = FirebaseRestSync.sanitizeAndValidateBaseUrl(effectiveUrl).getOrElse {
            showBanner(it.message ?: "Invalid Firebase URL")
            return null
        }

        val roomId = RoomCrypto.generateRoomId(12)
        val passphrase = RoomCrypto.generateRoomId(12)
        val displayName = sanitizeRealName(_uiState.value.settings.roomConfig.displayName, fallback = fallbackSelfName())
        val cfg = LiveRoomConfig(
            enabled = true,
            databaseUrl = validatedUrl,
            roomId = roomId,
            passphrase = passphrase,
            displayName = displayName
        )
        val thread = ChatThread(
            id = "chat_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            name = cleanName,
            avatarEmoji = avatarEmoji?.takeIf { it.isNotBlank() } ?: cleanName.first().uppercase(),
            avatarColorIndex = avatarColorIndex,
            type = ChatType.PRIVATE_ROOM,
            roomConfig = cfg,
            stats = UserStats(xp = 15, streakDays = 1)
        )
        addThreadWithIntro(
            thread = thread,
            intro = "Private AES-256 encrypted room created! Share Room ID: $roomId"
        )
        return thread
    }

    fun createGroupRoom(
        groupName: String,
        dbUrlOverride: String = "",
        avatarEmoji: String? = null,
        avatarColorIndex: Int = 2
    ): ChatThread? {
        val cleanName = groupName.trim()
        if (cleanName.isEmpty()) return null
        val effectiveUrl = dbUrlOverride.trim()
            .ifBlank { _uiState.value.settings.roomConfig.databaseUrl.trim() }
            .ifBlank { AppConfig.DEFAULT_FIREBASE_RTDB_URL }
        val validatedUrl = FirebaseRestSync.sanitizeAndValidateBaseUrl(effectiveUrl).getOrElse {
            showBanner(it.message ?: "Invalid Firebase URL")
            return null
        }

        val roomId = RoomCrypto.generateRoomId(12)
        val passphrase = RoomCrypto.generateRoomId(12)
        val displayName = sanitizeRealName(_uiState.value.settings.roomConfig.displayName, fallback = fallbackSelfName())
        val cfg = LiveRoomConfig(
            enabled = true,
            databaseUrl = validatedUrl,
            roomId = roomId,
            passphrase = passphrase,
            displayName = displayName
        )
        val thread = ChatThread(
            id = "grp_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            name = cleanName,
            avatarEmoji = avatarEmoji?.takeIf { it.isNotBlank() } ?: "🎉",
            avatarColorIndex = avatarColorIndex,
            type = ChatType.GROUP_ROOM,
            roomConfig = cfg,
            stats = UserStats(xp = 20, streakDays = 1)
        )
        addThreadWithIntro(
            thread = thread,
            intro = "Fun Group Room ready! Friends join with Room ID: $roomId"
        )
        return thread
    }

    fun updateChatAvatar(chatId: String, emoji: String, colorIndex: Int, photoPath: String? = null) {
        _uiState.update { state ->
            state.copy(
                chats = state.chats.map { c ->
                    if (c.id == chatId) c.copy(
                        avatarEmoji = emoji.ifBlank { c.avatarEmoji },
                        avatarColorIndex = colorIndex,
                        avatarPhotoPath = photoPath
                    ) else c
                }
            )
        }
        persistAll()
        showBanner("Chat avatar updated!")
    }

    fun joinFriendRoom(
        label: String,
        roomId: String,
        passphrase: String,
        dbUrlOverride: String = "",
        isGroup: Boolean = false
    ): Boolean {
        val cleanName = label.trim().ifBlank { "Live Room" }
        val cleanRoomId = roomId.trim()
        val cleanPass = passphrase.trim()
        if (!FirebaseRestSync.isValidRoomId(cleanRoomId)) {
            showBanner("Room ID must be 8–24 letters or numbers.")
            return false
        }
        if (cleanPass.length < 4) {
            showBanner("Passphrase must be at least 4 characters.")
            return false
        }
        val effectiveUrl = dbUrlOverride.trim()
            .ifBlank { _uiState.value.settings.roomConfig.databaseUrl.trim() }
            .ifBlank { AppConfig.DEFAULT_FIREBASE_RTDB_URL }
        val validatedUrl = FirebaseRestSync.sanitizeAndValidateBaseUrl(effectiveUrl).getOrElse {
            showBanner(it.message ?: "Invalid Firebase URL")
            return false
        }

        val displayName = sanitizeRealName(_uiState.value.settings.roomConfig.displayName, fallback = fallbackSelfName())
        val cfg = LiveRoomConfig(
            enabled = true,
            databaseUrl = validatedUrl,
            roomId = cleanRoomId,
            passphrase = cleanPass,
            displayName = displayName
        )
        val thread = ChatThread(
            id = "join_${UUID.randomUUID().toString().replace("-", "").take(10)}",
            name = cleanName,
            avatarEmoji = if (isGroup) "🎉" else "🔒",
            type = if (isGroup) ChatType.GROUP_ROOM else ChatType.PRIVATE_ROOM,
            roomConfig = cfg
        )
        addThreadWithIntro(
            thread = thread,
            intro = "Joined encrypted room $cleanRoomId. Messages sync with AES-256-GCM."
        )
        _uiState.update { it.copy(activeChatId = thread.id) }
        return true
    }

    private fun addThreadWithIntro(thread: ChatThread, intro: String) {
        if (thread.isLiveRoom) {
            deriveRoomKeyOrNull(thread.roomConfig)?.let { roomKeys[thread.id] = it }
        }
        val sysMsg = ChatMessage(
            id = newId(),
            sender = MessageSender.SYSTEM,
            senderName = "FunChat",
            text = intro
        )
        _uiState.update { state ->
            state.copy(
                chats = listOf(thread) + state.chats,
                messagesByChat = state.messagesByChat + (thread.id to listOf(sysMsg))
            )
        }
        persistAll()
        startMultiRoomSyncLoop()
    }

    fun togglePinChat(chatId: String) {
        _uiState.update { state ->
            state.copy(chats = state.chats.map {
                if (it.id == chatId) {
                    if (it.type == ChatType.SOLO_AI) it else it.copy(isPinned = !it.isPinned)
                } else it
            })
        }
        persistAll()
    }

    fun toggleMuteChat(chatId: String) {
        _uiState.update { state ->
            state.copy(chats = state.chats.map {
                if (it.id == chatId) it.copy(isMuted = !it.isMuted) else it
            })
        }
        persistAll()
    }

    fun clearChatMessages(chatId: String) {
        _uiState.update { state ->
            state.copy(
                messagesByChat = state.messagesByChat + (chatId to emptyList()),
                replyTargetByChat = state.replyTargetByChat - chatId
            )
        }
        persistAll()
        showBanner("Chat messages cleared.")
    }

    fun deleteChat(chatId: String) {
        val target = _uiState.value.chats.firstOrNull { it.id == chatId } ?: return
        if (target.type == ChatType.SOLO_AI) {
            showBanner("Solo @AI Companion stays pinned — use Clear Messages instead.")
            return
        }
        roomKeys.remove(chatId)
        dryStreaksByChat.remove(chatId)
        _uiState.update { state ->
            state.copy(
                chats = state.chats.filterNot { it.id == chatId },
                messagesByChat = state.messagesByChat - chatId,
                replyTargetByChat = state.replyTargetByChat - chatId,
                syncStatusByChat = state.syncStatusByChat - chatId,
                syncOnlineByChat = state.syncOnlineByChat - chatId,
                activeChatId = if (state.activeChatId == chatId) null else state.activeChatId
            )
        }
        persistAll()
        showBanner("Deleted chat '${target.name}'.")
    }

    fun updateActiveRoomConfig(config: LiveRoomConfig) {
        val targetChatId = _uiState.value.activeChatId ?: FunChatStore.DEMO_ZOYA_CHAT_ID
        val target = _uiState.value.chats.firstOrNull { it.id == targetChatId }
        if (target == null || target.type == ChatType.SOLO_AI) {
            // Create a new private room cleanly if invoked from Settings/Home without a live room open
            updateSettings { it.copy(roomConfig = config) }
            val thread = ChatThread(
                id = "chat_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                name = config.displayName.ifBlank { "Live Room" },
                avatarEmoji = "🔒",
                type = ChatType.PRIVATE_ROOM,
                roomConfig = config
            )
            addThreadWithIntro(thread, "Connected to encrypted room ${config.roomId}!")
            return
        }

        val updatedConfig = config
        if (updatedConfig.enabled) {
            deriveRoomKeyOrNull(updatedConfig)?.let { roomKeys[targetChatId] = it }
        } else {
            roomKeys.remove(targetChatId)
        }

        _uiState.update { state ->
            state.copy(
                chats = state.chats.map { c ->
                    if (c.id == targetChatId) c.copy(
                        roomConfig = updatedConfig,
                        type = if (updatedConfig.enabled && c.type == ChatType.DEMO_BOT) ChatType.PRIVATE_ROOM else c.type
                    ) else c
                }
            )
        }
        updateSettings { it.copy(roomConfig = it.roomConfig.copy(databaseUrl = updatedConfig.databaseUrl, displayName = updatedConfig.displayName)) }
        persistAll()
        startMultiRoomSyncLoop()
        showBanner(if (updatedConfig.enabled) "Connected to encrypted room ${updatedConfig.roomId}!" else "Room switched to offline mode.")
    }

    fun disconnectRoom(chatId: String) {
        roomKeys.remove(chatId)
        _uiState.update { state ->
            state.copy(
                chats = state.chats.map { c ->
                    if (c.id == chatId) c.copy(roomConfig = c.roomConfig.copy(enabled = false)) else c
                },
                syncStatusByChat = state.syncStatusByChat + (chatId to "Demo / Offline"),
                syncOnlineByChat = state.syncOnlineByChat + (chatId to false)
            )
        }
        persistAll()
        showBanner("Room disconnected — messages remain saved locally.")
    }

    fun deleteActiveFirebaseRoom() {
        val chat = _uiState.value.activeChat ?: _uiState.value.chats.firstOrNull { it.isLiveRoom }
        if (chat == null || !chat.isLiveRoom) {
            showBanner("No active Live Room selected to delete.")
            return
        }
        viewModelScope.launch(safeHandler) {
            val res = FirebaseRestSync.deleteRoom(chat.roomConfig)
            if (res.isSuccess) {
                disconnectRoom(chat.id)
                showBanner("Deleted room node ${chat.roomConfig.roomId} from Firebase.")
            } else {
                showBanner("Could not delete room: ${res.exceptionOrNull()?.message ?: "offline"}")
            }
        }
    }

    fun selectEffect(effect: MessageEffect) = _uiState.update { it.copy(selectedEffect = effect) }
    fun selectCapsuleMinutes(minutes: Int) = _uiState.update { it.copy(selectedCapsuleMinutes = minutes) }

    fun setReplyTarget(msg: ChatMessage?) {
        val chatId = _uiState.value.activeChatId ?: return
        _uiState.update { it.copy(replyTargetByChat = it.replyTargetByChat + (chatId to msg)) }
    }

    fun dismissBanner() = _uiState.update { it.copy(statusBanner = null) }
    fun clearVibeOverlay() = _uiState.update { it.copy(activeVibe = null) }
    fun clearNudgeBanner() = _uiState.update { it.copy(nudgeBannerText = null) }

    fun consumeNudgeEvent(eventId: String) {
        if (eventId.isBlank()) return
        lastHandledNudgeId = eventId
        seenNudgeIds.add(eventId)
        FunChatStore.markNudgeTriggered(getApplication(), eventId)
        _uiState.update { state ->
            if (state.pendingNudgeEventId == eventId) state.copy(pendingNudgeEventId = null) else state
        }
    }

    fun clearMyTyping(chatId: String? = _uiState.value.activeChatId) {
        typingIdleJob?.cancel()
        typingIdleJob = null
        lastTypingPushMs = 0L
        val targetId = chatId ?: return
        val chat = _uiState.value.chats.firstOrNull { it.id == targetId } ?: return
        if (!chat.isLiveRoom) return
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            FirebaseRestSync.clearTyping(chat.roomConfig, deviceTag)
        }
    }

    fun onComposerTextChanged(text: String) {
        val chat = _uiState.value.activeChat ?: return
        if (!chat.isLiveRoom) return
        if (text.isBlank()) {
            clearMyTyping(chat.id)
            return
        }
        val key = roomKeys[chat.id] ?: deriveRoomKeyOrNull(chat.roomConfig)?.also { roomKeys[chat.id] = it } ?: return
        val now = System.currentTimeMillis()
        if (now - lastTypingPushMs >= 2_000L) {
            lastTypingPushMs = now
            viewModelScope.launch(Dispatchers.IO + safeHandler) {
                FirebaseRestSync.pushTyping(chat.roomConfig, key, deviceTag, true)
            }
        }
        typingIdleJob?.cancel()
        typingIdleJob = viewModelScope.launch(Dispatchers.IO + safeHandler) {
            delay(2_500L)
            lastTypingPushMs = 0L
            FirebaseRestSync.clearTyping(chat.roomConfig, deviceTag)
        }
    }

    fun sendUserText(rawText: String, overrideEffect: MessageEffect? = null) {
        val chat = _uiState.value.activeChat ?: return
        val text = rawText.trim()
        if (text.isEmpty()) return

        clearMyTyping(chat.id)

        val effect = overrideEffect ?: _uiState.value.selectedEffect
        val unlockAtMs = if (effect == MessageEffect.TIME_CAPSULE) {
            computeCapsuleUnlockMs(_uiState.value.selectedCapsuleMinutes)
        } else 0L

        clearReplySuggestions(chat.id)

        val replyTarget = _uiState.value.replyTargetByChat[chat.id]
        val isReplyingToAi = replyTarget?.sender == MessageSender.AI
        val shouldTriggerAi = chat.type == ChatType.SOLO_AI ||
            containsExplicitAiMention(text) ||
            isReplyingToAi

        // Trigger Groq/Gemini @AI for: (a) Solo @AI chat, (b) explicit @AI mention (including quoting a friend!), or (c) reply/quote to an AI message
        if (shouldTriggerAi) {
            val cleanPrompt = stripAiMention(text)
            val myId = myRealId()
            val myRealName = myDisplayNameFor(chat)
            val friendDisplayName = if (chat.type == ChatType.SOLO_AI) "Friend" else sanitizeRealName(chat.name, fallback = "Friend")
            // Resolve quoted message directly from original message object by ID
            val originalQuoted = replyTarget?.id?.let { qId ->
                _uiState.value.messagesByChat[chat.id]?.firstOrNull { it.id == qId }
            } ?: replyTarget
            val quotedText = originalQuoted?.text.orEmpty()
            val quotedId = originalQuoted?.id
            val quotedSenderId = originalQuoted?.senderId.orEmpty()
            val quotedIsAi = originalQuoted?.let {
                it.sender == MessageSender.AI || it.kind == MessageKind.AI_REPLY || it.senderId == "funchat_ai"
            } ?: false
            val quotedIsMe = originalQuoted != null && !quotedIsAi && (
                (quotedSenderId.isNotBlank() && myId.isNotBlank() && quotedSenderId.equals(myId, ignoreCase = true)) ||
                    (quotedSenderId.isBlank() && originalQuoted.sender == MessageSender.ME)
                )
            val quotedSender = when {
                originalQuoted == null -> ""
                quotedIsAi -> "@AI"
                quotedIsMe -> sanitizeRealName(originalQuoted.senderName, fallback = myRealName)
                else -> sanitizeRealName(originalQuoted.senderName, fallback = friendDisplayName)
            }
            // Snapshot prior 12-15 history BEFORE appending this user question so it isn't duplicated
            val priorHistory = buildAiContextMessages(
                chatId = chat.id,
                quotedMessageId = quotedId,
                quotedMessageText = quotedText,
                quotedSenderName = quotedSender,
                quotedSenderId = quotedSenderId,
                quotedIsAi = quotedIsAi
            )
            appendUserMessage(chat.id, text, effect, unlockAtMs)
            _uiState.update { it.copy(selectedEffect = MessageEffect.NORMAL, replyTargetByChat = it.replyTargetByChat - chat.id) }
            summonAiInChat(
                chatId = chat.id,
                prompt = cleanPrompt,
                quotedMessage = quotedText,
                quotedMessageId = quotedId,
                quotedSenderName = quotedSender,
                quotedSenderId = quotedSenderId,
                quotedIsAi = quotedIsAi,
                userName = myRealName,
                friendName = friendDisplayName,
                precomputedContext = priorHistory
            )
            return
        }

        appendUserMessage(chat.id, text, effect, unlockAtMs)
        _uiState.update { it.copy(selectedEffect = MessageEffect.NORMAL, replyTargetByChat = it.replyTargetByChat - chat.id) }

        // Local per-chat Anti-Boredom Radar
        if (FunPacks.isDryReply(text)) {
            val count = (dryStreaksByChat[chat.id] ?: 0) + 1
            dryStreaksByChat[chat.id] = count
            if (count >= 2) {
                _uiState.update { it.copy(boredomAlertChatIds = it.boredomAlertChatIds + chat.id) }
            }
        } else {
            dryStreaksByChat[chat.id] = 0
            _uiState.update { it.copy(boredomAlertChatIds = it.boredomAlertChatIds - chat.id) }
        }

        if (chat.type == ChatType.DEMO_BOT) {
            triggerDemoBotReply(chat.id, text)
        }
    }

    private fun containsExplicitAiMention(text: String): Boolean =
        AI_MENTION_REGEX.containsMatchIn(text)

    private fun stripAiMention(raw: String): String {
        val cleaned = raw.replaceFirst(AI_MENTION_REGEX, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return cleaned.ifBlank { raw.trim() }
    }

    private fun computeCapsuleUnlockMs(minutes: Int): Long {
        if (minutes > 0) return System.currentTimeMillis() + minutes * 60_000L
        val cal = java.util.Calendar.getInstance().apply {
            add(java.util.Calendar.DAY_OF_YEAR, 1)
            set(java.util.Calendar.HOUR_OF_DAY, 9)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun appendUserMessage(chatId: String, text: String, effect: MessageEffect, unlockAtMs: Long = 0L) {
        val state = _uiState.value
        val chat = state.chats.firstOrNull { it.id == chatId } ?: return
        val reply = state.replyTargetByChat[chatId]
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            senderId = myRealId(),
            text = text,
            effect = effect,
            unlockAtMs = unlockAtMs,
            replyToId = reply?.id,
            replyPreview = reply?.text?.take(48)
        )
        addAndPersist(chatId, msg, xpGain = 8, isMessage = true)
    }

    fun triggerIcebreaker() {
        val chatId = _uiState.value.activeChatId ?: return
        dryStreaksByChat[chatId] = 0
        _uiState.update { it.copy(boredomAlertChatIds = it.boredomAlertChatIds - chatId) }
        summonAiInChat(
            chatId = chatId,
            prompt = "Drop one short, super fun icebreaker question for this chat based on our recent vibe."
        )
    }

    private fun buildAiContextMessages(
        chatId: String,
        quotedMessageId: String? = null,
        quotedMessageText: String = "",
        quotedSenderName: String = "",
        quotedSenderId: String = "",
        quotedIsAi: Boolean = false
    ): List<AiWingmanClient.ContextMessage> {
        val chat = _uiState.value.chats.firstOrNull { it.id == chatId }
        val myId = myRealId()
        val myRealName = if (chat != null) myDisplayNameFor(chat) else fallbackSelfName()
        val fallbackFriend = if (chat == null || chat.type == ChatType.SOLO_AI) "Friend" else sanitizeRealName(chat.name, fallback = "Friend")
        val recent = _uiState.value.messagesByChat[chatId].orEmpty()
            .filter {
                it.sender != MessageSender.SYSTEM &&
                    !it.viewOnceBurned &&
                    !it.decryptError &&
                    it.text.isNotBlank() &&
                    it.text != AiWingmanClient.MISSING_OR_FAILED_MESSAGE &&
                    it.text != AiWingmanClient.MISSING_OR_FAILED_GEMINI_MESSAGE &&
                    !it.text.startsWith("Groq error (") &&
                    !it.text.startsWith("Gemini error (")
            }
        val tail = recent.takeLast(20)
        val hasQuotedInTail = quotedMessageId != null && tail.any { it.id == quotedMessageId }
        val prepended = if (quotedMessageText.isNotBlank() && !hasQuotedInTail) {
            listOf(
                AiWingmanClient.ContextMessage(
                    senderName = when {
                        quotedIsAi || quotedSenderId == "funchat_ai" -> "@AI"
                        else -> sanitizeRealName(quotedSenderName, fallback = fallbackFriend)
                    },
                    text = quotedMessageText,
                    isAi = quotedIsAi || quotedSenderId == "funchat_ai",
                    senderId = quotedSenderId
                )
            )
        } else {
            emptyList()
        }
        return prepended + tail.map {
            val isAiMsg = it.sender == MessageSender.AI || it.kind == MessageKind.AI_REPLY || it.senderId == "funchat_ai"
            val isMine = !isAiMsg && if (it.senderId.isNotBlank() && myId.isNotBlank()) {
                it.senderId.equals(myId, ignoreCase = true)
            } else {
                it.sender == MessageSender.ME
            }
            val label = when {
                isAiMsg -> "@AI"
                isMine -> sanitizeRealName(it.senderName, fallback = myRealName)
                else -> sanitizeRealName(it.senderName, fallback = fallbackFriend)
            }
            AiWingmanClient.ContextMessage(
                senderName = label,
                text = it.text,
                isAi = isAiMsg,
                senderId = it.senderId
            )
        }
    }

    fun summonAi(prompt: String) {
        val chatId = _uiState.value.activeChatId ?: FunChatStore.SOLO_AI_CHAT_ID
        summonAiInChat(chatId, prompt)
    }

    private fun summonAiInChat(
        chatId: String,
        prompt: String,
        quotedMessage: String = "",
        quotedMessageId: String? = null,
        quotedSenderName: String = "",
        quotedSenderId: String = "",
        quotedIsAi: Boolean = false,
        userName: String = "",
        friendName: String = "Friend",
        precomputedContext: List<AiWingmanClient.ContextMessage>? = null
    ) {
        val settings = _uiState.value.settings
        val chat = _uiState.value.chats.firstOrNull { it.id == chatId }
        val myId = myRealId()
        val resolvedUser = sanitizeRealName(userName, fallback = if (chat != null) myDisplayNameFor(chat) else fallbackSelfName())
        val resolvedFriend = sanitizeRealName(
            friendName,
            fallback = if (chat == null || chat.type == ChatType.SOLO_AI) "Friend" else sanitizeRealName(chat.name, fallback = "Friend")
        )
        val ctxMessages = precomputedContext ?: buildAiContextMessages(
            chatId = chatId,
            quotedMessageId = quotedMessageId,
            quotedMessageText = quotedMessage,
            quotedSenderName = quotedSenderName,
            quotedSenderId = quotedSenderId,
            quotedIsAi = quotedIsAi
        )
        _uiState.update { it.copy(typingChatIds = it.typingChatIds + chatId) }
        viewModelScope.launch(safeHandler) {
            val result = AiWingmanClient.generateReply(
                prompt = prompt,
                apiKey = settings.activeAiApiKey,
                modelId = settings.activeAiModelId,
                contextMessages = ctxMessages,
                provider = settings.aiProvider,
                quotedContext = quotedMessage,
                quotedSenderName = quotedSenderName,
                quotedSenderId = quotedSenderId,
                quotedIsAi = quotedIsAi,
                userName = resolvedUser,
                friendName = resolvedFriend,
                currentUserId = myId
            )
            val isError = result.isError
            val aiMsg = ChatMessage(
                id = newId(),
                sender = if (isError) MessageSender.SYSTEM else MessageSender.AI,
                senderName = "@AI",
                senderId = if (isError) "" else "funchat_ai",
                text = result.text,
                kind = if (isError) MessageKind.TEXT else MessageKind.AI_REPLY,
                aiPersona = null,
                sentToLiveAi = result.sentToLiveApi
            )
            _uiState.update { it.copy(typingChatIds = it.typingChatIds - chatId) }
            addAndPersist(chatId, aiMsg, xpGain = 0)
        }
    }

    fun fetchReplySuggestions() {
        val chatId = _uiState.value.activeChatId ?: return
        val msgs = _uiState.value.messagesByChat[chatId].orEmpty()
        val latest = msgs.lastOrNull { it.sender == MessageSender.FRIEND && it.text.isNotBlank() } ?: return
        val settings = _uiState.value.settings
        val ctxMessages = buildAiContextMessages(chatId)
        _uiState.update { it.copy(replySuggestionsLoading = true) }
        viewModelScope.launch(safeHandler) {
            val chips = AiWingmanClient.generateReplySuggestions(
                latestMessage = latest.text,
                recentContext = emptyList(),
                apiKey = settings.activeAiApiKey,
                modelId = settings.activeAiModelId,
                contextMessages = ctxMessages,
                provider = settings.aiProvider
            )
            if (chips.isEmpty()) {
                showBanner(AiWingmanClient.errorMessageFor(settings.aiProvider))
            }
            _uiState.update {
                it.copy(
                    replySuggestionsLoading = false,
                    replySuggestionsByChat = it.replySuggestionsByChat + (chatId to chips)
                )
            }
        }
    }

    fun clearReplySuggestions(chatId: String) {
        _uiState.update { it.copy(replySuggestionsByChat = it.replySuggestionsByChat - chatId) }
    }

    fun openGhostwriterFor(messageText: String) {
        val chatId = _uiState.value.activeChatId ?: FunChatStore.SOLO_AI_CHAT_ID
        val settings = _uiState.value.settings
        val ctxMessages = buildAiContextMessages(chatId)
        _uiState.update {
            it.copy(
                ghostwriterTarget = messageText,
                ghostwriterOptions = emptyList(),
                ghostwriterLoading = true,
                ghostwriterLiveBadge = false
            )
        }
        viewModelScope.launch(safeHandler) {
            val (options, isLive) = AiWingmanClient.generateGhostwriter(
                sourceMessage = messageText,
                apiKey = settings.activeAiApiKey,
                modelId = settings.activeAiModelId,
                contextMessages = ctxMessages,
                provider = settings.aiProvider
            )
            if (options.isEmpty()) {
                showBanner(AiWingmanClient.errorMessageFor(settings.aiProvider))
            }
            _uiState.update {
                it.copy(
                    ghostwriterOptions = options,
                    ghostwriterLoading = false,
                    ghostwriterLiveBadge = isLive
                )
            }
        }
    }

    fun clearGhostwriterTarget() = _uiState.update { it.copy(ghostwriterTarget = null) }

    fun roastOrHypeMessage(targetMsg: ChatMessage, isRoast: Boolean) {
        val chatId = _uiState.value.activeChatId ?: return
        val settings = _uiState.value.settings
        val persona = if (isRoast) AiPersona.ROASTER else AiPersona.COACH
        val ctxMessages = buildAiContextMessages(chatId)
        _uiState.update { it.copy(typingChatIds = it.typingChatIds + chatId) }
        viewModelScope.launch(safeHandler) {
            val result = AiWingmanClient.generateRoastOrHype(
                targetMessage = targetMsg.text,
                isRoast = isRoast,
                apiKey = settings.activeAiApiKey,
                modelId = settings.activeAiModelId,
                contextMessages = ctxMessages,
                provider = settings.aiProvider
            )
            val aiMsg = ChatMessage(
                id = newId(),
                sender = if (result.isError) MessageSender.SYSTEM else MessageSender.AI,
                senderName = if (isRoast) "@AI Roast" else "@AI Hype",
                text = result.text,
                kind = if (result.isError) MessageKind.TEXT else MessageKind.AI_REPLY,
                aiPersona = persona,
                sentToLiveAi = result.sentToLiveApi,
                replyToId = targetMsg.id,
                replyPreview = targetMsg.text.take(48)
            )
            _uiState.update { it.copy(typingChatIds = it.typingChatIds - chatId) }
            addAndPersist(chatId, aiMsg, xpGain = 0)
        }
    }

    fun sendVoiceNote(audioBase64: String, durationMs: Long, preset: VoicePreset) {
        val chat = _uiState.value.activeChat ?: return
        if (audioBase64.isBlank()) {
            showBanner("Voice note too short — hold or speak a bit longer.")
            return
        }
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "${preset.emoji} Voice Note (${(durationMs / 1000L).coerceAtLeast(1)}s • ${preset.label})",
            kind = MessageKind.VOICE_NOTE,
            voiceNote = VoiceNoteState(
                audioBase64 = audioBase64,
                durationMs = durationMs,
                preset = preset
            )
        )
        addAndPersist(chat.id, msg, xpGain = 14, isMessage = true)
    }

    fun updateVoiceNotePreset(msgId: String, preset: VoicePreset) {
        val chatId = _uiState.value.activeChatId ?: return
        val msg = _uiState.value.messagesByChat[chatId]?.firstOrNull { it.id == msgId } ?: return
        val vn = msg.voiceNote ?: return
        val updated = vn.copy(preset = preset)
        updateMessage(chatId, msgId) {
            it.copy(
                voiceNote = updated,
                text = "${preset.emoji} Voice Note (${(vn.durationMs / 1000L).coerceAtLeast(1)}s • ${preset.label})"
            )
        }
        if (_uiState.value.playingVoiceId == msgId) {
            playVoiceNote(msgId, updated, preset)
        }
    }

    fun playVoiceNote(msgId: String, voiceNote: VoiceNoteState, preset: VoicePreset) {
        if (!_uiState.value.settings.soundEnabled) {
            showBanner("Audio playback is muted in Settings.")
            return
        }
        _uiState.update { it.copy(playingVoiceId = msgId, playingVoiceProgress = 0f) }
        VoiceChangerEngine.playBase64(
            context = getApplication(),
            audioBase64 = voiceNote.audioBase64,
            preset = preset,
            scope = viewModelScope,
            speedMultiplier = _uiState.value.voiceSpeedMultiplier,
            onProgress = { p ->
                _uiState.update { if (it.playingVoiceId == msgId) it.copy(playingVoiceProgress = p) else it }
            },
            onFinished = {
                _uiState.update {
                    if (it.playingVoiceId == msgId) it.copy(playingVoiceId = null, playingVoiceProgress = 0f) else it
                }
            }
        )
    }

    fun cycleVoiceSpeed() {
        val next = when (_uiState.value.voiceSpeedMultiplier) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        _uiState.update { it.copy(voiceSpeedMultiplier = next) }
    }

    fun stopVoicePlayback() {
        VoiceChangerEngine.stopPlayback()
        _uiState.update { it.copy(playingVoiceId = null, playingVoiceProgress = 0f) }
    }

    fun launchPoll(question: String, options: List<String>) {
        val chat = _uiState.value.activeChat ?: return
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
        if (cleanQ.isBlank() || cleanOpts.size < 2) {
            showBanner("Enter a question and at least 2 poll options.")
            return
        }
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "📊 Poll: $cleanQ",
            kind = MessageKind.LIVE_POLL,
            pollState = PollState(question = cleanQ, options = cleanOpts)
        )
        addAndPersist(chat.id, msg, xpGain = 12, isGame = true)
    }

    fun votePoll(msgId: String, optionIdx: Int) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { msg ->
            val poll = msg.pollState ?: return@updateMessage msg
            if (optionIdx !in poll.options.indices) return@updateMessage msg
            val nextVotes = poll.votesByOption.toMutableMap()
            if (poll.myVoteIndex == optionIdx) return@updateMessage msg
            if (poll.myVoteIndex in poll.options.indices) {
                val prevCount = (nextVotes[poll.myVoteIndex] ?: 1) - 1
                if (prevCount <= 0) nextVotes.remove(poll.myVoteIndex) else nextVotes[poll.myVoteIndex] = prevCount
            }
            nextVotes[optionIdx] = (nextVotes[optionIdx] ?: 0) + 1
            msg.copy(pollState = poll.copy(votesByOption = nextVotes, myVoteIndex = optionIdx))
        }
        awardXp(chatId, 5)
    }

    fun updateMyVibeNote(note: String) {
        val clean = note.trim().take(72)
        updateSettings { it.copy(myVibeNote = clean) }
        val liveChats = _uiState.value.chats.filter { it.isLiveRoom }
        liveChats.forEach { chat ->
            val key = roomKeys[chat.id] ?: deriveRoomKeyOrNull(chat.roomConfig)?.also { roomKeys[chat.id] = it } ?: return@forEach
            viewModelScope.launch(safeHandler) {
                FirebaseRestSync.pushVibeNote(
                    config = chat.roomConfig,
                    key = key,
                    peerId = deviceTag,
                    displayName = myDisplayNameFor(chat),
                    note = clean
                )
            }
        }
        showBanner(if (clean.isBlank()) "Vibe note cleared." else "Vibe note updated!")
    }

    fun reactToVibeNote(entry: VibeNoteEntry, emoji: String) {
        val targetChatId = entry.chatId ?: return
        val chat = _uiState.value.chats.firstOrNull { it.id == targetChatId } ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "$emoji Reacted to \"${entry.note.take(36)}\"",
            effect = MessageEffect.NORMAL
        )
        addAndPersist(chat.id, msg, xpGain = 5, isMessage = true)
        _uiState.update { it.copy(reactionBurstEmoji = emoji, reactionBurstKey = it.reactionBurstKey + 1) }
        showBanner("Sent $emoji to ${entry.ownerName}!")
    }

    fun sendGift(gift: GiftState) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "🎁 ${gift.title}",
            kind = MessageKind.GIFT_BOX,
            giftState = gift.copy(opened = false)
        )
        addAndPersist(chat.id, msg, xpGain = 15, isMessage = true)
    }

    fun openGift(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        var newlyOpened = false
        updateMessage(chatId, msgId) { m ->
            val g = m.giftState ?: return@updateMessage m
            if (g.opened) return@updateMessage m
            newlyOpened = true
            m.copy(giftState = g.copy(opened = true))
        }
        if (newlyOpened) {
            awardXp(chatId, 10)
            triggerVibeOverlay(VibeType.CONFETTI)
        }
    }

    fun sendDedication(dedication: DedicationState) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "${dedication.moodEmoji} Dedicated: ${dedication.title}",
            kind = MessageKind.DEDICATION,
            dedicationState = dedication
        )
        addAndPersist(chat.id, msg, xpGain = 12, isMessage = true)
    }

    fun sendChecklist(title: String, itemTexts: List<String>) {
        val chat = _uiState.value.activeChat ?: return
        val cleanTitle = title.trim().ifBlank { "Shared Checklist" }
        val items = itemTexts.map { it.trim() }.filter { it.isNotEmpty() }.take(6).mapIndexed { i, t ->
            ChecklistItem(id = "ci_${System.currentTimeMillis()}_$i", text = t, checked = false)
        }
        if (items.isEmpty()) {
            showBanner("Add at least 1 item to your checklist.")
            return
        }
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "☑️ $cleanTitle",
            kind = MessageKind.CHECKLIST,
            checklistState = ChecklistState(title = cleanTitle, items = items)
        )
        addAndPersist(chat.id, msg, xpGain = 12, isGame = true)
    }

    fun toggleChecklistItem(msgId: String, itemId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { m ->
            val cl = m.checklistState ?: return@updateMessage m
            val nextItems = cl.items.map { item ->
                if (item.id == itemId) item.copy(checked = !item.checked) else item
            }
            m.copy(checklistState = cl.copy(items = nextItems))
        }
        awardXp(chatId, 3)
    }

    fun sendTruthDareCard(category: String, prompt: String) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "[$category] $prompt",
            kind = MessageKind.TRUTH_DARE_CARD,
            truthDareState = TruthDareCardState(category = category, prompt = prompt)
        )
        addAndPersist(chat.id, msg, xpGain = 10, isGame = true)
    }

    suspend fun createEncryptedBackupPayload(password: String): Result<String> = withContext(Dispatchers.IO) {
        val state = _uiState.value
        val plainJson = store.encodeBackupSnapshot(state.chats, state.messagesByChat, state.settings)
        RoomCrypto.encryptBackup(plainJson, password)
    }

    suspend fun restoreFromEncryptedBackup(envelopeText: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val plainJson = RoomCrypto.decryptBackup(envelopeText, password).getOrThrow()
            val restored = store.restoreFromBackupJson(plainJson, _uiState.value.settings).getOrThrow()
            roomKeys.clear()
            restored.chats.forEach { chat ->
                if (chat.isLiveRoom) deriveRoomKeyOrNull(chat.roomConfig)?.let { roomKeys[chat.id] = it }
            }
            _uiState.update {
                it.copy(
                    chats = restored.chats,
                    messagesByChat = restored.messagesByChat,
                    settings = restored.settings,
                    activeChatId = null,
                    statusBanner = "Restored ${restored.chats.size} chats safely!"
                )
            }
            startMultiRoomSyncLoop()
        }
    }

    fun sendVibeBomb(vibe: VibeType) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "${vibe.emoji} ${vibe.label} Vibe Bomb!",
            kind = MessageKind.VIBE_BOMB,
            vibeType = vibe
        )
        seenVibeIds.add(msg.id)
        triggerVibeOverlay(vibe)
        addAndPersist(chat.id, msg, xpGain = 12)
    }

    fun triggerVibeOverlay(vibe: VibeType) {
        _uiState.update { it.copy(activeVibe = vibe, vibeTriggerKey = it.vibeTriggerKey + 1) }
        if (_uiState.value.settings.soundEnabled) {
            viewModelScope.launch(safeHandler) { SoundboardSynth.playVibeChime(vibe) }
        }
    }

    fun sendSound(sound: SoundEffectType) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "${sound.emoji} ${sound.label}",
            kind = MessageKind.SOUND,
            soundType = sound
        )
        addAndPersist(chat.id, msg, xpGain = 10)
        playSoundEffect(msg.id, sound)
    }

    fun playSoundEffect(msgId: String, sound: SoundEffectType) {
        if (!_uiState.value.settings.soundEnabled) {
            showBanner("Soundboard is muted in Settings.")
            return
        }
        viewModelScope.launch(safeHandler) {
            _uiState.update { it.copy(playingSoundId = msgId) }
            SoundboardSynth.playSound(sound)
            _uiState.update { if (it.playingSoundId == msgId) it.copy(playingSoundId = null) else it }
        }
    }

    fun sendDoodle(strokes: List<DoodleStroke>, caption: String) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = caption,
            kind = MessageKind.DOODLE,
            doodleStrokes = strokes
        )
        addAndPersist(chat.id, msg, xpGain = 18)
    }

    fun sendPhoto(uriString: String) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "Shared a photo 📸",
            kind = MessageKind.PHOTO,
            photoUri = uriString
        )
        addAndPersist(chat.id, msg, xpGain = 10)
    }

    fun sendBreakingNews(news: NewsState) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = news.headline,
            kind = MessageKind.BREAKING_NEWS,
            newsState = news
        )
        addAndPersist(chat.id, msg, xpGain = 15)
    }

    fun launchWheelGame() {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "Spin the Fun Wheel!",
            kind = MessageKind.GAME_WHEEL,
            wheelState = WheelState()
        )
        addAndPersist(chat.id, msg, xpGain = 15, isGame = true)
    }

    fun updateWheelResult(msgId: String, idx: Int, label: String, challenge: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) {
            it.copy(
                wheelState = WheelState(
                    selectedIndex = idx,
                    resultLabel = label,
                    challengeText = challenge,
                    spinCount = (it.wheelState?.spinCount ?: 0) + 1
                )
            )
        }
        awardXp(chatId, 10)
        triggerVibeOverlay(VibeType.CONFETTI)
    }

    fun launchTttGame() {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "Tic-Tac-Toe Duel!",
            kind = MessageKind.GAME_TTT,
            tttState = TttState()
        )
        addAndPersist(chat.id, msg, xpGain = 15, isGame = true)
    }

    fun playTttMove(msgId: String, cellIdx: Int) {
        val chat = _uiState.value.activeChat ?: return
        val current = _uiState.value.messagesByChat[chat.id]?.firstOrNull { it.id == msgId }?.tttState ?: return
        if (current.winner.isNotEmpty() || current.board.getOrNull(cellIdx) != ' ') return
        val mark = current.turn.first()
        val chars = current.board.toCharArray()
        chars[cellIdx] = mark
        var board = String(chars)
        var winner = checkTttWinner(board)
        var nextTurn = if (mark == 'X') "O" else "X"

        if (!chat.isLiveRoom && winner.isEmpty() && nextTurn == "O") {
            val emptyCells = board.indices.filter { board[it] == ' ' }
            if (emptyCells.isNotEmpty()) {
                val aiCell = emptyCells.random()
                val aiChars = board.toCharArray()
                aiChars[aiCell] = 'O'
                board = String(aiChars)
                winner = checkTttWinner(board)
                nextTurn = "X"
            }
        }
        updateMessage(chat.id, msgId) {
            it.copy(tttState = current.copy(board = board, turn = nextTurn, winner = winner))
        }
        if (winner == "X" || winner == "O") {
            awardXp(chat.id, 20)
            triggerVibeOverlay(VibeType.CROWN)
        }
    }

    fun resetTtt(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { it.copy(tttState = TttState()) }
    }

    fun launchLikelyGame() {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "Who's more likely?",
            kind = MessageKind.GAME_LIKELY,
            likelyState = LikelyState(prompt = FunPacks.randomLikelyPrompt())
        )
        addAndPersist(chat.id, msg, xpGain = 15, isGame = true)
    }

    fun voteLikely(msgId: String, vote: String) {
        val chat = _uiState.value.activeChat ?: return
        updateMessage(chat.id, msgId) { m ->
            val st = m.likelyState ?: return@updateMessage m
            val botVote = if (!chat.isLiveRoom && st.friendVote.isEmpty()) {
                listOf("ME", "FRIEND", "BOTH").random()
            } else st.friendVote
            m.copy(likelyState = st.copy(myVote = vote, friendVote = botVote))
        }
        awardXp(chat.id, 8)
    }

    fun launchQuizGame() {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "Match Quiz!",
            kind = MessageKind.GAME_QUIZ,
            quizState = QuizState()
        )
        addAndPersist(chat.id, msg, xpGain = 15, isGame = true)
    }

    fun answerQuiz(msgId: String, optionIdx: Int) {
        val chatId = _uiState.value.activeChatId ?: return
        var finishedNow = false
        updateMessage(chatId, msgId) { m ->
            val st = m.quizState ?: return@updateMessage m
            if (st.completed) return@updateMessage m
            val nextMy = st.myAnswers + optionIdx
            val nextFriend = st.friendAnswers + Random.nextInt(3)
            val done = nextMy.size >= 5
            val pct = if (done) {
                val matches = nextMy.zip(nextFriend).count { (a, b) -> a == b }
                (45 + matches * 11).coerceAtMost(100)
            } else 0
            if (done) finishedNow = true
            m.copy(
                quizState = st.copy(
                    currentIndex = (st.currentIndex + 1) % FunPacks.quizQuestions.size,
                    myAnswers = nextMy,
                    friendAnswers = nextFriend,
                    completed = done,
                    matchPercent = pct
                )
            )
        }
        if (finishedNow) {
            awardXp(chatId, 25)
            triggerVibeOverlay(VibeType.CONFETTI)
        }
    }

    fun resetQuiz(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { it.copy(quizState = QuizState()) }
    }

    fun launchTruthsGame(state: TruthsState) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "Two Truths & a Lie",
            kind = MessageKind.GAME_TRUTHS,
            truthsState = state
        )
        addAndPersist(chat.id, msg, xpGain = 15, isGame = true)
    }

    fun guessTruth(msgId: String, index: Int) {
        val chatId = _uiState.value.activeChatId ?: return
        var right = false
        updateMessage(chatId, msgId) { m ->
            val st = m.truthsState ?: return@updateMessage m
            if (st.guessedIndex >= 0) return@updateMessage m
            right = index == st.lieIndex
            m.copy(truthsState = st.copy(guessedIndex = index))
        }
        if (right) {
            awardXp(chatId, 15)
            triggerVibeOverlay(VibeType.CONFETTI)
        }
    }

    fun toggleReaction(msgId: String, emoji: String) {
        val chatId = _uiState.value.activeChatId ?: return
        var added = false
        updateMessage(chatId, msgId) { msg ->
            val updated = msg.reactions.toMutableMap()
            if ((updated[emoji] ?: 0) >= 1) {
                updated.remove(emoji)
            } else {
                updated[emoji] = 1
                added = true
            }
            msg.copy(reactions = updated)
        }
        if (added) {
            _uiState.update { it.copy(reactionBurstEmoji = emoji, reactionBurstKey = it.reactionBurstKey + 1) }
        }
        awardXp(chatId, 2)
    }

    fun clearReactionBurst() {
        _uiState.update { it.copy(reactionBurstEmoji = null) }
    }

    fun togglePin(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { it.copy(isPinned = !it.isPinned) }
    }

    fun unpinInChat(chatId: String, msgId: String) {
        updateMessage(chatId, msgId) { it.copy(isPinned = false) }
    }

    fun markScratchRevealed(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { it.copy(scratchRevealed = true) }
        awardXp(chatId, 6)
    }

    fun markSpoilerRevealed(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { it.copy(spoilerRevealed = true) }
    }

    fun openViewOnceSecret(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { m ->
            if (m.viewOnceBurned || m.viewOnceOpenedAt > 0L) m
            else m.copy(viewOnceOpenedAt = System.currentTimeMillis())
        }
    }

    fun burnViewOnceSecret(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { m ->
            m.copy(text = "🔥 Secret vanished", viewOnceBurned = true)
        }
    }

    fun sendSticker(base64Webp: String, caption: String) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = caption.ifBlank { "Sticker 🎨" },
            kind = MessageKind.STICKER,
            stickerState = StickerState(base64Webp = base64Webp, caption = caption)
        )
        addAndPersist(chat.id, msg, xpGain = 10, isMessage = true)
    }

    fun sendNudge() {
        val chat = _uiState.value.activeChat ?: return
        val now = System.currentTimeMillis()
        val elapsed = now - lastNudgeSentMs
        if (elapsed < 15_000L) {
            val waitSec = ((15_000L - elapsed) / 1000L).coerceAtLeast(1L)
            showBanner("Nudge cooldown: wait ${waitSec}s! 👋")
            return
        }
        lastNudgeSentMs = now
        val myName = myDisplayNameFor(chat)
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myName,
            text = "$myName nudged you! 👋",
            kind = MessageKind.NUDGE
        )
        seenNudgeIds.add(msg.id)
        lastHandledNudgeId = null
        FunChatStore.markNudgeTriggered(getApplication(), msg.id)
        addAndPersist(chat.id, msg, xpGain = 6)
        _uiState.update { it.copy(pendingNudgeEventId = msg.id, nudgeBannerText = "You nudged ${chat.name}! 👋") }
    }

    fun selectChatPet(pet: ChatPetType) {
        val chatId = _uiState.value.activeChatId ?: return
        _uiState.update { state ->
            state.copy(chats = state.chats.map { c ->
                if (c.id == chatId) c.copy(stats = c.stats.copy(chatPet = pet)) else c
            })
        }
        persistAll()
    }

    fun launchRpsGame() {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "Secret Rock-Paper-Scissors!",
            kind = MessageKind.GAME_RPS,
            rpsState = RpsState()
        )
        addAndPersist(chat.id, msg, xpGain = 12, isGame = true)
    }

    fun playRpsPick(msgId: String, pick: String) {
        val chat = _uiState.value.activeChat ?: return
        var won = false
        updateMessage(chat.id, msgId) { m ->
            val st = m.rpsState ?: return@updateMessage m
            if (st.myPick.isNotBlank()) return@updateMessage m
            val friendPick = if (!chat.isLiveRoom && st.friendPick.isBlank()) {
                listOf("ROCK", "PAPER", "SCISSORS").random()
            } else st.friendPick
            var ms = st.myScore
            var fs = st.friendScore
            if (friendPick.isNotBlank() && pick != friendPick) {
                val iWin = (pick == "ROCK" && friendPick == "SCISSORS") ||
                    (pick == "PAPER" && friendPick == "ROCK") ||
                    (pick == "SCISSORS" && friendPick == "PAPER")
                if (iWin) { ms++; won = true } else fs++
            }
            m.copy(rpsState = st.copy(myPick = pick, friendPick = friendPick, myScore = ms, friendScore = fs))
        }
        if (won) {
            recordGameWin(chat.id, 18)
            triggerVibeOverlay(VibeType.CONFETTI)
        }
    }

    fun nextRpsRound(msgId: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { m ->
            val st = m.rpsState ?: return@updateMessage m
            m.copy(rpsState = st.copy(myPick = "", friendPick = "", round = st.round + 1))
        }
    }

    fun launchDecisionWheel(title: String, options: List<String>) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "🎡 $title",
            kind = MessageKind.GAME_DECISION_WHEEL,
            decisionWheelState = DecisionWheelState(title = title, options = options)
        )
        addAndPersist(chat.id, msg, xpGain = 14, isGame = true)
    }

    fun spinDecisionWheel(msgId: String, winnerIdx: Int, winnerLabel: String) {
        val chatId = _uiState.value.activeChatId ?: return
        updateMessage(chatId, msgId) { m ->
            val st = m.decisionWheelState ?: return@updateMessage m
            m.copy(
                decisionWheelState = st.copy(selectedIndex = winnerIdx, spinCount = st.spinCount + 1),
                text = "🎡 ${st.title} → $winnerLabel"
            )
        }
        awardXp(chatId, 8)
        triggerVibeOverlay(VibeType.CONFETTI)
    }

    fun launchEmojiGuessDuel(clue: String, answer: String) {
        val chat = _uiState.value.activeChat ?: return
        val msg = ChatMessage(
            id = newId(),
            sender = MessageSender.ME,
            senderName = myDisplayNameFor(chat),
            text = "🎭 Guess: $clue",
            kind = MessageKind.GAME_EMOJI_GUESS,
            emojiGuessState = EmojiGuessState(clue = clue, answer = answer)
        )
        addAndPersist(chat.id, msg, xpGain = 12, isGame = true)
    }

    fun submitEmojiGuess(msgId: String, guess: String) {
        val chatId = _uiState.value.activeChatId ?: return
        var solvedNow = false
        updateMessage(chatId, msgId) { m ->
            val st = m.emojiGuessState ?: return@updateMessage m
            if (st.solved) return@updateMessage m
            val correct = guess.trim().equals(st.answer.trim(), ignoreCase = true)
            if (correct) solvedNow = true
            m.copy(
                emojiGuessState = st.copy(
                    lastGuess = guess.trim(),
                    solved = correct,
                    attempts = st.attempts + 1
                )
            )
        }
        if (solvedNow) {
            recordGameWin(chatId, 25)
            triggerVibeOverlay(VibeType.FIREWORKS)
        }
    }

    private fun recordGameWin(chatId: String, xpPoints: Int) {
        _uiState.update { state ->
            state.copy(chats = state.chats.map { c ->
                if (c.id == chatId) c.copy(stats = c.stats.copy(xp = c.stats.xp + xpPoints, gamesWon = c.stats.gamesWon + 1)) else c
            })
        }
        persistAll()
    }

    fun setTheme(themeId: FunThemeId) = updateSettings { it.copy(themeId = themeId) }
    fun setWallpaper(wallpaperId: WallpaperId) = updateSettings { it.copy(wallpaperId = wallpaperId) }
    fun setBubbleStyle(style: BubbleStyle) = updateSettings { it.copy(bubbleStyle = style) }
    fun setDefaultPersona(persona: AiPersona) = updateSettings { it.copy(defaultPersona = persona) }
    fun setAiProvider(provider: AiProvider) {
        updateSettings { it.copy(aiProvider = provider) }
        showBanner("AI Provider switched to ${provider.label}")
    }
    fun setOfflineOnlyAi(offlineOnly: Boolean) = updateSettings { it.copy(offlineOnlyAi = offlineOnly) }
    fun setGeminiModelId(modelId: String) {
        val clean = AiWingmanClient.sanitizeModelId(modelId)
        updateSettings { it.copy(geminiModelId = clean) }
        showBanner("Gemini model set to $clean")
    }
    fun setGeminiApiKey(key: String) {
        updateSettings { it.copy(geminiApiKey = key.trim()) }
        showBanner(if (key.isBlank()) "Gemini API key cleared." else "Gemini API key saved locally.")
    }
    fun setGroqModelId(modelId: String) {
        val clean = AiWingmanClient.sanitizeGroqModelId(modelId)
        updateSettings { it.copy(groqModelId = clean) }
        showBanner("Groq model set to $clean")
    }
    fun setGroqApiKey(key: String) {
        updateSettings { it.copy(groqApiKey = key.trim()) }
        showBanner(if (key.isBlank()) "Groq API key cleared." else "Groq API key saved locally.")
    }
    fun setSoundEnabled(enabled: Boolean) = updateSettings { it.copy(soundEnabled = enabled) }

    fun setDefaultFirebaseUrl(url: String) {
        val clean = url.trim()
        if (clean.isNotEmpty()) {
            val res = FirebaseRestSync.sanitizeAndValidateBaseUrl(clean)
            if (res.isFailure) {
                showBanner(res.exceptionOrNull()?.message ?: "Invalid Firebase URL")
                return
            }
            updateSettings { it.copy(roomConfig = it.roomConfig.copy(databaseUrl = res.getOrThrow())) }
            showBanner("Custom Firebase RTDB URL saved.")
        } else {
            updateSettings { it.copy(roomConfig = it.roomConfig.copy(databaseUrl = AppConfig.DEFAULT_FIREBASE_RTDB_URL)) }
            showBanner("Reset to default FunChat database URL.")
        }
    }

    fun setMyDisplayName(name: String) {
        val clean = name.trim().take(28).let { if (it.equals("You", ignoreCase = true)) "" else it }
        updateSettings { it.copy(roomConfig = it.roomConfig.copy(displayName = clean)) }
        _uiState.update { state ->
            state.copy(
                chats = state.chats.map { c ->
                    if (c.isLiveRoom) c.copy(roomConfig = c.roomConfig.copy(displayName = clean)) else c
                }
            )
        }
        persistAll()
        val shown = clean.ifBlank { fallbackSelfName() }
        showBanner("Display name saved as $shown")
    }

    fun setAutoClear(option: AutoClearOption) {
        updateSettings { it.copy(autoClear = option) }
        val pruned = _uiState.value.messagesByChat.mapValues { (_, list) ->
            store.pruneExpired(list, option)
        }
        _uiState.update { it.copy(messagesByChat = pruned) }
        persistAll()
    }

    fun setMyMood(mood: MoodStatus) {
        updateSettings { it.copy(myMood = mood) }
        val chat = _uiState.value.activeChat ?: return
        val key = roomKeys[chat.id]
        if (chat.isLiveRoom && key != null) {
            viewModelScope.launch(Dispatchers.IO + safeHandler) {
                FirebaseRestSync.pushPresence(chat.roomConfig, key, deviceTag, mood)
                FirebaseRestSync.pushMood(chat.roomConfig, key, deviceTag, mood)
            }
        }
    }

    fun wipeAllLocalData() {
        syncJob?.cancel()
        roomKeys.clear()
        roomEtags.clear()
        envelopeFingerprintsByChat.clear()
        friendTypingLastSeenMsByChat.clear()
        dryStreaksByChat.clear()
        viewModelScope.launch(safeHandler) {
            store.wipeAll()
            val now = System.currentTimeMillis()
            val solo = store.defaultSoloAiThread(now)
            val emptyMap = mapOf(solo.id to FunPacks.soloAiSeedMessages())
            val freshId = RoomCrypto.generateFunChatId()
            val freshSettings = AppSettings(myFunChatId = freshId)
            store.saveAllChatsAndMessages(listOf(solo), emptyMap)
            store.saveSettings(freshSettings)
            _uiState.update {
                FunChatUiState(
                    chats = listOf(solo),
                    messagesByChat = emptyMap,
                    activeChatId = null,
                    settings = freshSettings,
                    isLoaded = true,
                    statusBanner = "All chats & local data wiped (new ID: $freshId)."
                )
            }
        }
    }

    private fun startMultiRoomSyncLoop() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch(Dispatchers.IO + safeHandler) {
            var backoffMs = 1_000L
            while (isActive && appInForeground) {
                var anyError = false
                var anyChanged = false
                val nowLoop = System.currentTimeMillis()
                val activeChatOpen = _uiState.value.activeChat?.isLiveRoom == true

                // 1) Lightweight Inbox poll (every ~3.5s so 1s chat loop stays super light)
                val myId = _uiState.value.settings.myFunChatId
                if (myId.isNotBlank() && (!activeChatOpen || nowLoop - lastInboxPollMs >= 3_500L)) {
                    lastInboxPollMs = nowLoop
                    val inboxRes = FirebaseRestSync.pullInbox(
                        databaseUrl = AppConfig.DEFAULT_FIREBASE_RTDB_URL,
                        myFunChatId = myId,
                        lastEtag = inboxEtag
                    )
                    if (inboxRes.isSuccess) {
                        val inbox = inboxRes.getOrThrow()
                        inboxEtag = inbox.etag
                        if (!inbox.notModified && inbox.pings.isNotEmpty()) {
                            val myName = sanitizeRealName(_uiState.value.settings.roomConfig.displayName, fallback = fallbackSelfName())
                            var discoveredAny = false
                            for (ping in inbox.pings) {
                                val alreadyExists = _uiState.value.chats.any { it.roomConfig.roomId == ping.roomId }
                                if (!alreadyExists) {
                                    val pairKey = RoomCrypto.derivePairKey(myId, ping.senderId)
                                    val canonicalSecret = RoomCrypto.derivePairCanonicalSecret(myId, ping.senderId)
                                    val threadId = "pair_${ping.roomId}"
                                    val cfg = LiveRoomConfig(
                                        enabled = true,
                                        databaseUrl = AppConfig.DEFAULT_FIREBASE_RTDB_URL,
                                        roomId = ping.roomId,
                                        passphrase = canonicalSecret,
                                        displayName = myName,
                                        friendId = ping.senderId
                                    )
                                    val newThread = ChatThread(
                                        id = threadId,
                                        name = ping.senderName,
                                        avatarEmoji = ping.avatarEmoji.ifBlank { ping.senderName.firstOrNull()?.uppercase() ?: "💬" },
                                        avatarColorIndex = ping.avatarColorIndex,
                                        type = ChatType.PRIVATE_ROOM,
                                        roomConfig = cfg,
                                        stats = UserStats(xp = 15, streakDays = 1),
                                        lastActivityAt = ping.ts
                                    )
                                    roomKeys[threadId] = pairKey
                                    _uiState.update { st ->
                                        if (st.chats.any { it.roomConfig.roomId == ping.roomId }) st
                                        else st.copy(
                                            chats = st.chats + newThread,
                                            messagesByChat = st.messagesByChat + (threadId to emptyList())
                                        )
                                    }
                                    discoveredAny = true
                                }
                            }
                            if (discoveredAny) anyChanged = true
                        }
                    } else {
                        anyError = true
                    }
                }

                // 2) Poll active encrypted rooms (prioritizing open chat fast, with envelope dedup cache)
                val liveChats = _uiState.value.chats.filter { it.isLiveRoom }
                for (chat in liveChats) {
                    val key = roomKeys[chat.id] ?: deriveRoomKeyOrNull(chat.roomConfig)?.also { roomKeys[chat.id] = it } ?: continue
                    val prevEtag = roomEtags[chat.id]
                    val prevFingerprints = envelopeFingerprintsByChat[chat.id].orEmpty()
                    val result = FirebaseRestSync.pullRoom(
                        config = chat.roomConfig,
                        key = key,
                        myDeviceTag = deviceTag,
                        lastEtag = prevEtag,
                        myFunChatIdTag = myId,
                        cachedFingerprints = prevFingerprints,
                        myRealName = myDisplayNameFor(chat),
                        friendFallbackName = sanitizeRealName(chat.name, fallback = "Friend")
                    )
                    if (result.isSuccess) {
                        val pulled = result.getOrThrow()
                        roomEtags[chat.id] = pulled.etag
                        if (pulled.notModified) {
                            // Auto-expire stuck typing even when Firebase replies 304 Not Modified
                            val lastTyping = friendTypingLastSeenMsByChat[chat.id] ?: 0L
                            val expiredTyping = lastTyping > 0L && (System.currentTimeMillis() - lastTyping > 4_000L)
                            _uiState.update { st ->
                                st.copy(
                                    syncOnlineByChat = st.syncOnlineByChat + (chat.id to true),
                                    friendTypingChatIds = if (expiredTyping) st.friendTypingChatIds - chat.id else st.friendTypingChatIds
                                )
                            }
                            continue
                        }
                        envelopeFingerprintsByChat[chat.id] = pulled.envelopeFingerprints
                        if (pulled.friendTyping) {
                            friendTypingLastSeenMsByChat[chat.id] = System.currentTimeMillis()
                        } else {
                            friendTypingLastSeenMsByChat.remove(chat.id)
                        }
                        if (pulled.messages.isNotEmpty() || pulled.statusUpdates.isNotEmpty()) anyChanged = true
                        // Detect incoming Nudge & Vibe Bomb events immediately (persisted once per nudge ID)
                        val newestNudge = pulled.messages.lastOrNull {
                            it.kind == MessageKind.NUDGE &&
                                it.sender == MessageSender.FRIEND &&
                                it.id !in seenNudgeIds &&
                                it.id != lastHandledNudgeId
                        }
                        if (newestNudge != null) {
                            seenNudgeIds.add(newestNudge.id)
                            FunChatStore.markNudgeTriggered(getApplication(), newestNudge.id)
                            val nudgerName = sanitizeRealName(newestNudge.senderName, fallback = sanitizeRealName(chat.name, fallback = "Friend"))
                            _uiState.update {
                                it.copy(
                                    pendingNudgeEventId = newestNudge.id,
                                    nudgeBannerText = "$nudgerName nudged you! 👋"
                                )
                            }
                        }
                        val newestVibe = pulled.messages.lastOrNull {
                            it.kind == MessageKind.VIBE_BOMB && it.sender == MessageSender.FRIEND && it.id !in seenVibeIds && it.vibeType != null
                        }
                        if (newestVibe?.vibeType != null) {
                            seenVibeIds.add(newestVibe.id)
                            triggerVibeOverlay(newestVibe.vibeType)
                        }
                        val isChatCurrentlyOpen = _uiState.value.activeChatId == chat.id && appInForeground
                        val toAckDelivered = mutableListOf<String>()
                        val toAckRead = mutableListOf<String>()
                        _uiState.update { state ->
                            val existingList = state.messagesByChat[chat.id].orEmpty()
                            val mergedBase = if (pulled.messages.isEmpty()) existingList else mergeMessages(existingList, pulled.messages)
                            val merged = if (pulled.statusUpdates.isEmpty()) {
                                mergedBase
                            } else {
                                mergedBase.map { msg ->
                                    val remoteStatus = pulled.statusUpdates[msg.id]
                                    if (remoteStatus != null && remoteStatus.rank > msg.deliveryStatus.rank) {
                                        msg.copy(deliveryStatus = remoteStatus)
                                    } else msg
                                }
                            }
                            merged.forEach { msg ->
                                if (msg.sender == MessageSender.FRIEND) {
                                    if (isChatCurrentlyOpen && msg.deliveryStatus.rank < DeliveryStatus.READ.rank) {
                                        toAckRead.add(msg.id)
                                    } else if (msg.deliveryStatus.rank < DeliveryStatus.DELIVERED.rank) {
                                        toAckDelivered.add(msg.id)
                                    }
                                }
                            }
                            val finalMerged = if (toAckRead.isEmpty() && toAckDelivered.isEmpty()) {
                                merged
                            } else {
                                val readSet = toAckRead.toHashSet()
                                val delivSet = toAckDelivered.toHashSet()
                                merged.map { msg ->
                                    when {
                                        msg.id in readSet -> msg.copy(deliveryStatus = DeliveryStatus.READ)
                                        msg.id in delivSet -> msg.copy(deliveryStatus = DeliveryStatus.DELIVERED)
                                        else -> msg
                                    }
                                }
                            }
                            val newItems = finalMerged.size - existingList.size
                            val unreadBump = if (state.activeChatId != chat.id && newItems > 0 && !chat.isMuted) newItems else 0
                            val lastTs = finalMerged.lastOrNull()?.timestamp ?: chat.lastActivityAt
                            val nextFriendTyping = if (pulled.friendTyping) {
                                state.friendTypingChatIds + chat.id
                            } else {
                                state.friendTypingChatIds - chat.id
                            }
                            state.copy(
                                chats = state.chats.map { c ->
                                    if (c.id == chat.id) c.copy(
                                        mood = pulled.friendMood ?: c.mood,
                                        unreadCount = c.unreadCount + unreadBump,
                                        lastActivityAt = maxOf(c.lastActivityAt, lastTs)
                                    ) else c
                                },
                                messagesByChat = state.messagesByChat + (chat.id to finalMerged),
                                friendTypingChatIds = nextFriendTyping,
                                remoteVibeNotesByChat = state.remoteVibeNotesByChat + (
                                    chat.id to pulled.vibeNotes.map { rv ->
                                        VibeNoteEntry(
                                            id = "${chat.id}_${rv.peerId}",
                                            ownerName = rv.name,
                                            avatarEmoji = chat.avatarEmoji,
                                            note = rv.note,
                                            isMine = false,
                                            chatId = chat.id,
                                            updatedAt = rv.ts
                                        )
                                    }
                                ),
                                syncOnlineByChat = state.syncOnlineByChat + (chat.id to true),
                                syncStatusByChat = state.syncStatusByChat + (
                                    chat.id to if (pulled.decryptFailures > 0) "Sync Key Mismatch" else "E2E Encrypted"
                                )
                            )
                        }
                        if (toAckDelivered.isNotEmpty() || toAckRead.isNotEmpty()) {
                            val roomCfg = chat.roomConfig
                            viewModelScope.launch(Dispatchers.IO + safeHandler) {
                                toAckDelivered.forEach { msgId ->
                                    FirebaseRestSync.updateMessageStatus(roomCfg, msgId, DeliveryStatus.DELIVERED)
                                }
                                toAckRead.forEach { msgId ->
                                    FirebaseRestSync.updateMessageStatus(roomCfg, msgId, DeliveryStatus.READ)
                                }
                            }
                        }
                    } else {
                        anyError = true
                        _uiState.update { state ->
                            state.copy(
                                syncOnlineByChat = state.syncOnlineByChat + (chat.id to false),
                                syncStatusByChat = state.syncStatusByChat + (chat.id to "Offline — retrying")
                            )
                        }
                    }
                }
                if (anyChanged) persistAll()
                val baseInterval = if (_uiState.value.activeChat?.isLiveRoom == true) 700L else 2_500L
                backoffMs = if (anyError) (backoffMs * 2).coerceAtMost(12_000L) else baseInterval
                withTimeoutOrNull(backoffMs) { syncWakeSignal.receive() }
            }
        }
    }

    private fun markIncomingMessagesRead(chatId: String) {
        val chat = _uiState.value.chats.firstOrNull { it.id == chatId } ?: return
        if (!chat.isLiveRoom) return
        val idsToMark = _uiState.value.messagesByChat[chatId].orEmpty()
            .filter { it.sender == MessageSender.FRIEND && it.deliveryStatus.rank < DeliveryStatus.READ.rank }
            .map { it.id }
        if (idsToMark.isEmpty()) return
        val idSet = idsToMark.toHashSet()
        _uiState.update { state ->
            val updated = state.messagesByChat[chatId].orEmpty().map { m ->
                if (m.id in idSet) m.copy(deliveryStatus = DeliveryStatus.READ) else m
            }
            state.copy(messagesByChat = state.messagesByChat + (chatId to updated))
        }
        persistAll()
        viewModelScope.launch(Dispatchers.IO + safeHandler) {
            idsToMark.forEach { msgId ->
                FirebaseRestSync.updateMessageStatus(chat.roomConfig, msgId, DeliveryStatus.READ)
            }
        }
    }

    private fun mergeMessages(local: List<ChatMessage>, remote: List<ChatMessage>): List<ChatMessage> {
        if (remote.isEmpty()) return local
        val map = LinkedHashMap<String, ChatMessage>()
        local.forEach { map[it.id] = it }
        remote.forEach { r ->
            val existing = map[r.id]
            map[r.id] = if (existing != null) {
                // Keep local tap timestamp stable and advance tick status monotonically
                val burned = existing.viewOnceBurned || r.viewOnceBurned
                val mergedStatus = if (r.deliveryStatus.rank >= existing.deliveryStatus.rank) {
                    r.deliveryStatus
                } else {
                    existing.deliveryStatus
                }
                r.copy(
                    timestamp = existing.timestamp,
                    isPinned = existing.isPinned || r.isPinned,
                    scratchRevealed = existing.scratchRevealed || r.scratchRevealed,
                    spoilerRevealed = existing.spoilerRevealed || r.spoilerRevealed,
                    viewOnceBurned = burned,
                    viewOnceOpenedAt = if (existing.viewOnceOpenedAt > 0L) existing.viewOnceOpenedAt else r.viewOnceOpenedAt,
                    text = if (burned) "🔥 Secret vanished" else r.text,
                    deliveryStatus = mergedStatus,
                    giftState = when {
                        existing.giftState != null && r.giftState != null ->
                            r.giftState.copy(opened = existing.giftState.opened || r.giftState.opened)
                        else -> r.giftState
                    }
                )
            } else r
        }
        return map.values.sortedWith(compareBy<ChatMessage> { it.timestamp }.thenBy { it.id })
    }

    private fun addAndPersist(chatId: String, msg: ChatMessage, xpGain: Int = 0, isMessage: Boolean = false, isGame: Boolean = false) {
        val chat = _uiState.value.chats.firstOrNull { it.id == chatId }
        // Push BOTH user messages AND locally-triggered @AI replies to shared Live Rooms
        val shouldPush = chat?.isLiveRoom == true && (msg.sender == MessageSender.ME || msg.sender == MessageSender.AI)
        val initialStatus = if (shouldPush) DeliveryStatus.SENDING else DeliveryStatus.SENT
        val stampedMsg = when {
            msg.sender == MessageSender.AI || msg.kind == MessageKind.AI_REPLY || msg.senderId == "funchat_ai" ->
                msg.copy(
                    senderId = "funchat_ai",
                    senderName = "@AI",
                    deliveryStatus = initialStatus
                )
            msg.sender == MessageSender.ME -> {
                val safeName = if (chat != null) sanitizeRealName(msg.senderName, fallback = myDisplayNameFor(chat))
                else sanitizeRealName(msg.senderName, fallback = fallbackSelfName())
                msg.copy(
                    senderId = msg.senderId.ifBlank { myRealId() },
                    senderName = safeName,
                    deliveryStatus = initialStatus
                )
            }
            else -> msg.copy(deliveryStatus = initialStatus)
        }
        // Instant optimistic insert on caller frame (never waits for AES-GCM or network)
        _uiState.update { state ->
            val nextMsgs = (state.messagesByChat[chatId].orEmpty() + stampedMsg)
                .sortedWith(compareBy<ChatMessage> { it.timestamp }.thenBy { it.id })
            val nextChats = state.chats.map { c ->
                if (c.id == chatId) {
                    val bumpUnread = if (state.activeChatId != chatId && stampedMsg.sender == MessageSender.FRIEND && !c.isMuted) 1 else 0
                    c.copy(
                        stats = bumpStats(c.stats, xpGain, isMessage, isGame),
                        lastActivityAt = maxOf(c.lastActivityAt, stampedMsg.timestamp),
                        unreadCount = c.unreadCount + bumpUnread
                    )
                } else c
            }
            state.copy(
                chats = nextChats,
                messagesByChat = state.messagesByChat + (chatId to nextMsgs)
            )
        }
        persistAll()
        if (shouldPush) {
            viewModelScope.launch(Dispatchers.IO + safeHandler) {
                val ok = pushIfLive(chatId, stampedMsg)
                val finalStatus = if (ok) DeliveryStatus.SENT else DeliveryStatus.QUEUED
                _uiState.update { state ->
                    val updatedList = state.messagesByChat[chatId].orEmpty().map { item ->
                        if (item.id == stampedMsg.id) item.copy(deliveryStatus = finalStatus) else item
                    }
                    state.copy(messagesByChat = state.messagesByChat + (chatId to updatedList))
                }
                persistAll()
            }
        }
    }

    private fun updateMessage(chatId: String, msgId: String, transform: (ChatMessage) -> ChatMessage) {
        var updatedMsg: ChatMessage? = null
        _uiState.update { state ->
            val list = state.messagesByChat[chatId].orEmpty().map {
                if (it.id == msgId) {
                    val u = transform(it)
                    updatedMsg = u
                    u
                } else it
            }
            state.copy(messagesByChat = state.messagesByChat + (chatId to list))
        }
        persistAll()
        updatedMsg?.let { u -> viewModelScope.launch(Dispatchers.IO + safeHandler) { pushIfLive(chatId, u) } }
    }

    private suspend fun pushIfLive(chatId: String, msg: ChatMessage): Boolean {
        val chat = _uiState.value.chats.firstOrNull { it.id == chatId } ?: return true
        // STRICT PRIVACY: Solo @AI and Demo Bot NEVER push to Firebase!
        if (!chat.isLiveRoom || msg.sender == MessageSender.SYSTEM) return true
        val effectiveCfg = if (chat.roomConfig.databaseUrl.isBlank()) {
            chat.roomConfig.copy(databaseUrl = AppConfig.DEFAULT_FIREBASE_RTDB_URL)
        } else {
            chat.roomConfig
        }
        val key = roomKeys[chatId] ?: deriveRoomKeyOrNull(effectiveCfg)?.also { roomKeys[chatId] = it } ?: return false
        val pushRes = FirebaseRestSync.pushMessage(
            config = effectiveCfg,
            key = key,
            message = msg,
            senderTag = deviceTag,
            myFunChatId = myRealId()
        )
        if (pushRes.isFailure) {
            showBanner("Message queued — check internet connection.")
            return false
        }
        // Trigger immediate background poll right after sending a message/nudge/vibe
        syncWakeSignal.trySend(Unit)
        // Ping recipient's lightweight inbox asynchronously so send never waits for inbox write
        val targetFriendId = effectiveCfg.friendId
        val myId = _uiState.value.settings.myFunChatId
        if (targetFriendId.isNotBlank() && myId.isNotBlank()) {
            val myName = myDisplayNameFor(chat)
            viewModelScope.launch(Dispatchers.IO + safeHandler) {
                FirebaseRestSync.pushInboxPing(
                    databaseUrl = effectiveCfg.databaseUrl,
                    targetFriendId = targetFriendId,
                    ping = FirebaseRestSync.InboxPing(
                        senderId = myId,
                        senderName = myName,
                        avatarEmoji = myName.firstOrNull()?.uppercase() ?: "💬",
                        avatarColorIndex = chat.avatarColorIndex,
                        roomId = effectiveCfg.roomId,
                        ts = msg.timestamp,
                        previewText = "New encrypted message"
                    )
                )
            }
        }
        return true
    }

    private fun persistAll() {
        val state = _uiState.value
        viewModelScope.launch(safeHandler) {
            store.saveAllChatsAndMessages(state.chats, state.messagesByChat)
        }
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch(safeHandler) { store.saveSettings(next) }
    }

    private fun awardXp(chatId: String, points: Int) {
        _uiState.update { state ->
            state.copy(
                chats = state.chats.map { c ->
                    if (c.id == chatId) c.copy(stats = bumpStats(c.stats, points, false, false)) else c
                }
            )
        }
        persistAll()
    }

    private fun bumpStats(stats: UserStats, xpGain: Int, isMsg: Boolean, isGame: Boolean): UserStats {
        val today = System.currentTimeMillis() / (24L * 60L * 60L * 1000L)
        val streak = when {
            stats.lastActiveDay == 0L -> stats.streakDays.coerceAtLeast(1)
            stats.lastActiveDay == today -> stats.streakDays
            stats.lastActiveDay == today - 1L -> stats.streakDays + 1
            else -> 1
        }
        return stats.copy(
            xp = stats.xp + xpGain,
            streakDays = streak,
            lastActiveDay = today,
            messagesSent = stats.messagesSent + if (isMsg) 1 else 0,
            gamesPlayed = stats.gamesPlayed + if (isGame) 1 else 0
        )
    }

    private fun triggerDemoBotReply(chatId: String, userText: String) {
        viewModelScope.launch(safeHandler) {
            _uiState.update { it.copy(typingChatIds = it.typingChatIds + chatId) }
            delay(Random.nextLong(650L, 1250L))
            val reply = ChatMessage(
                id = newId(),
                sender = MessageSender.FRIEND,
                senderName = "Zoya Bot",
                text = FunPacks.pickBotResponse(userText)
            )
            _uiState.update { it.copy(typingChatIds = it.typingChatIds - chatId) }
            addAndPersist(chatId, reply)
        }
    }

    private fun myRealId(): String =
        _uiState.value.settings.myFunChatId.ifBlank { deviceTag }

    private fun fallbackSelfName(): String {
        val id = myRealId()
        return if (id.isNotBlank()) "User ${id.takeLast(4).uppercase()}" else "Member"
    }

    private fun sanitizeRealName(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isBlank() || trimmed.equals("You", ignoreCase = true) || trimmed.equals("Encrypted Peer", ignoreCase = true)) {
            fallback
        } else {
            trimmed
        }
    }

    private fun myDisplayNameFor(chat: ChatThread): String =
        sanitizeRealName(
            chat.roomConfig.displayName,
            fallback = sanitizeRealName(_uiState.value.settings.roomConfig.displayName, fallback = fallbackSelfName())
        )

    private fun deriveRoomKeyOrNull(config: LiveRoomConfig): SecretKeySpec? {
        if (!config.enabled || config.roomId.isBlank()) return null
        if (config.passphrase.startsWith("funchat-e2e:")) {
            return runCatching { RoomCrypto.derivePairKeyFromCanonical(config.passphrase) }.getOrNull()
        }
        val myId = _uiState.value.settings.myFunChatId
        if (config.friendId.isNotBlank() && myId.isNotBlank()) {
            return runCatching { RoomCrypto.derivePairKey(myId, config.friendId) }.getOrNull()
        }
        if (config.passphrase.length < 4) return null
        return runCatching { RoomCrypto.deriveKey(config.passphrase, config.roomId) }.getOrNull()
    }

    private fun checkTttWinner(board: String): String {
        val wins = listOf(
            intArrayOf(0, 1, 2), intArrayOf(3, 4, 5), intArrayOf(6, 7, 8),
            intArrayOf(0, 3, 6), intArrayOf(1, 4, 7), intArrayOf(2, 5, 8),
            intArrayOf(0, 4, 8), intArrayOf(2, 4, 6)
        )
        for (w in wins) {
            val a = board[w[0]]; val b = board[w[1]]; val c = board[w[2]]
            if (a != ' ' && a == b && b == c) return a.toString()
        }
        return if (board.none { it == ' ' }) "DRAW" else ""
    }

    private fun showBanner(msg: String) = _uiState.update { it.copy(statusBanner = msg) }
    private fun newId(): String = "m_" + UUID.randomUUID().toString().replace("-", "").take(12)

    override fun onCleared() {
        syncJob?.cancel()
        VoiceChangerEngine.releaseAll()
        cleanupVoiceTempDirs()
        super.onCleared()
    }

    companion object {
        private val AI_MENTION_REGEX = Regex("(?i)(?:^|(?<![\\w.]))@ai\\b")
    }
}
