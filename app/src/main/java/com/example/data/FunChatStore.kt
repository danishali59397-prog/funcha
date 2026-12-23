package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AiPersona
import com.example.model.AiProvider
import com.example.model.AppSettings
import com.example.model.AutoClearOption
import com.example.model.BubbleStyle
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.ChatType
import com.example.model.FunThemeId
import com.example.model.LiveRoomConfig
import com.example.model.MessageJsonCodec
import com.example.model.MoodStatus
import com.example.model.ScrollSmoothnessMode
import com.example.AppConfig
import com.example.model.UserStats
import com.example.security.RoomCrypto
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.funChatDataStore by preferencesDataStore(name = "funchat_prefs")

/**
 * Isolated multi-chat persistence using AndroidX DataStore Preferences.
 * Stores every ChatThread and its message history keyed strictly by chatId.
 */
class FunChatStore(private val context: Context) {

    companion object {
        const val SOLO_AI_CHAT_ID = "chat_solo_ai"
        const val DEMO_ZOYA_CHAT_ID = "chat_demo_zoya"
        private const val LOCK_PREFS_NAME = "funchat_lock_sync"
        private const val KEY_LOCK_ENABLED = "app_lock_enabled"
        private const val IDENTITY_PREFS_NAME = "funchat_identity_sync"
        private const val KEY_STABLE_USER_ID = "stable_user_id"
        private const val KEY_STABLE_DISPLAY_NAME = "stable_display_name"
        private const val NUDGE_PREFS_NAME = "funchat_nudge_prefs"
        private const val KEY_LAST_NUDGE_ID = "last_triggered_nudge_id"
        private const val KEY_SEEN_NUDGE_IDS = "seen_nudge_ids"
        private const val AI_MEMORY_PREFS_NAME = "funchat_ai_memory_prefs"

        fun getAiContextResetTimestamp(context: Context, chatId: String): Long = runCatching {
            if (chatId.isBlank()) return 0L
            context.getSharedPreferences(AI_MEMORY_PREFS_NAME, Context.MODE_PRIVATE)
                .getLong("reset_ts_$chatId", 0L)
        }.getOrDefault(0L)

        fun setAiContextResetTimestamp(context: Context, chatId: String, timestampMs: Long) {
            if (chatId.isBlank()) return
            runCatching {
                context.getSharedPreferences(AI_MEMORY_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong("reset_ts_$chatId", timestampMs)
                    .apply()
            }
        }

        fun clearAllAiContextResetTimestamps(context: Context) {
            runCatching {
                context.getSharedPreferences(AI_MEMORY_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
            }
        }

        /**
         * Synchronously reads the single persisted FunChat user ID before frame 0 so
         * message bubble alignment never collapses to one side on cold launch.
         */
        fun getStableUserIdSync(context: Context): String = runCatching {
            val raw = context.getSharedPreferences(IDENTITY_PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_STABLE_USER_ID, "")
                .orEmpty()
            RoomCrypto.normalizeFunChatId(raw) ?: ""
        }.getOrDefault("")

        fun getOrCreateStableUserIdSync(context: Context): String {
            val existing = getStableUserIdSync(context)
            if (existing.isNotBlank()) return existing
            val created = RoomCrypto.generateFunChatId()
            setMyIdentitySync(context, created, null)
            return created
        }

        fun getMyDisplayNameSync(context: Context): String = runCatching {
            context.getSharedPreferences(IDENTITY_PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_STABLE_DISPLAY_NAME, "")
                .orEmpty()
                .trim()
                .takeUnless { it.equals("You", ignoreCase = true) }
                .orEmpty()
        }.getOrDefault("")

        fun setMyIdentitySync(context: Context, userId: String?, displayName: String?) {
            runCatching {
                val prefs = context.getSharedPreferences(IDENTITY_PREFS_NAME, Context.MODE_PRIVATE)
                val editor = prefs.edit()
                val normId = userId?.let { RoomCrypto.normalizeFunChatId(it) }
                if (!normId.isNullOrBlank()) {
                    editor.putString(KEY_STABLE_USER_ID, normId)
                }
                if (displayName != null) {
                    val clean = displayName.trim().takeUnless { it.equals("You", ignoreCase = true) }.orEmpty()
                    if (clean.isNotBlank()) {
                        editor.putString(KEY_STABLE_DISPLAY_NAME, clean)
                    } else if (displayName.isEmpty()) {
                        editor.remove(KEY_STABLE_DISPLAY_NAME)
                    }
                }
                editor.commit()
            }
        }

        fun clearIdentitySync(context: Context) {
            runCatching {
                context.getSharedPreferences(IDENTITY_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
            }
        }

        fun loadSeenNudgeIds(context: Context): Set<String> = runCatching {
            val prefs = context.getSharedPreferences(NUDGE_PREFS_NAME, Context.MODE_PRIVATE)
            val ids = prefs.getStringSet(KEY_SEEN_NUDGE_IDS, emptySet()).orEmpty().toMutableSet()
            prefs.getString(KEY_LAST_NUDGE_ID, null)?.takeIf { it.isNotBlank() }?.let(ids::add)
            ids
        }.getOrDefault(emptySet())

        fun markNudgeTriggered(context: Context, nudgeId: String) {
            if (nudgeId.isBlank()) return
            runCatching {
                val prefs = context.getSharedPreferences(NUDGE_PREFS_NAME, Context.MODE_PRIVATE)
                val updated = prefs.getStringSet(KEY_SEEN_NUDGE_IDS, emptySet()).orEmpty().toMutableSet()
                updated.add(nudgeId)
                val capped = if (updated.size > 150) updated.toList().takeLast(150).toSet() else updated
                prefs.edit()
                    .putString(KEY_LAST_NUDGE_ID, nudgeId)
                    .putStringSet(KEY_SEEN_NUDGE_IDS, capped)
                    .apply()
            }
        }

        fun isAppLockEnabledSync(context: Context): Boolean = runCatching {
            context.getSharedPreferences(LOCK_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_LOCK_ENABLED, false)
        }.getOrDefault(false)

        fun setAppLockEnabledSync(context: Context, enabled: Boolean) {
            runCatching {
                context.getSharedPreferences(LOCK_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_LOCK_ENABLED, enabled)
                    .commit()
            }
        }
    }

    private object Keys {
        val CHATS = stringPreferencesKey("chats_json")
        val MESSAGES_BY_CHAT = stringPreferencesKey("messages_by_chat_json")
        val LEGACY_MESSAGES = stringPreferencesKey("messages_json")
        val STATS = stringPreferencesKey("stats_json")
        val THEME_ID = stringPreferencesKey("theme_id")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val BUBBLE_STYLE = stringPreferencesKey("bubble_style")
        val DEFAULT_PERSONA = stringPreferencesKey("default_persona")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val OFFLINE_ONLY_AI = booleanPreferencesKey("offline_only_ai")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL_ID = stringPreferencesKey("gemini_model_id")
        val GROQ_API_KEY = stringPreferencesKey("groq_api_key")
        val GROQ_MODEL_ID = stringPreferencesKey("groq_model_id")
        val AUTO_CLEAR = stringPreferencesKey("auto_clear")
        val SCROLL_SMOOTHNESS = stringPreferencesKey("scroll_smoothness")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val MY_MOOD = stringPreferencesKey("my_mood")
        val MY_VIBE_NOTE = stringPreferencesKey("my_vibe_note")
        val MY_FUNCHAT_ID = stringPreferencesKey("my_funchat_id")
        val FRIEND_MOOD = stringPreferencesKey("friend_mood")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val ROOM_ENABLED = booleanPreferencesKey("room_enabled")
        val ROOM_DB_URL = stringPreferencesKey("room_db_url")
        val ROOM_ID = stringPreferencesKey("room_id")
        val ROOM_PASS = stringPreferencesKey("room_pass")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val SEEDED = booleanPreferencesKey("seeded_once")
        val LAST_XP = intPreferencesKey("last_xp")
        val LAST_DAY = longPreferencesKey("last_day")
    }

    data class LoadedSnapshot(
        val chats: List<ChatThread>,
        val messagesByChat: Map<String, List<ChatMessage>>,
        val settings: AppSettings,
        val stats: UserStats
    )

    suspend fun load(): LoadedSnapshot {
        val prefs = context.funChatDataStore.data.first()
        val syncFunChatId = getStableUserIdSync(context).takeIf { it.isNotBlank() }
        val existingFunChatId = prefs[Keys.MY_FUNCHAT_ID]?.let { RoomCrypto.normalizeFunChatId(it) }
        // Never overwrite an already-persisted ID with a newly generated random one
        val resolvedFunChatId = existingFunChatId ?: syncFunChatId ?: RoomCrypto.generateFunChatId()
        val resolvedDisplayName = prefs[Keys.DISPLAY_NAME]?.trim()
            ?.takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
            ?: getMyDisplayNameSync(context)
        val resolvedDbUrl = prefs[Keys.ROOM_DB_URL]?.takeIf { it.isNotBlank() }
            ?: AppConfig.DEFAULT_FIREBASE_RTDB_URL

        val settings = AppSettings(
            themeId = enumOrDefault(prefs[Keys.THEME_ID], FunThemeId.MIDNIGHT_AURORA),
            wallpaperId = enumOrDefault(prefs[Keys.WALLPAPER_ID], com.example.model.WallpaperId.THEME_DEFAULT),
            bubbleStyle = enumOrDefault(prefs[Keys.BUBBLE_STYLE], BubbleStyle.MODERN_PILL),
            defaultPersona = enumOrDefault(prefs[Keys.DEFAULT_PERSONA], AiPersona.ALL_TYPE),
            aiProvider = enumOrDefault(prefs[Keys.AI_PROVIDER], AiProvider.GEMINI),
            offlineOnlyAi = false,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: "",
            geminiModelId = prefs[Keys.GEMINI_MODEL_ID]?.takeIf { it.isNotBlank() } ?: "gemini-3.5-flash-lite",
            groqApiKey = prefs[Keys.GROQ_API_KEY] ?: "",
            groqModelId = prefs[Keys.GROQ_MODEL_ID]?.takeIf { it.isNotBlank() } ?: "qwen/qwen3.8-27b",
            autoClear = enumOrDefault(prefs[Keys.AUTO_CLEAR], AutoClearOption.OFF),
            scrollSmoothness = enumOrDefault(prefs[Keys.SCROLL_SMOOTHNESS], ScrollSmoothnessMode.AUTO),
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            myMood = enumOrDefault(prefs[Keys.MY_MOOD], MoodStatus.NEED_CHAI),
            myVibeNote = prefs[Keys.MY_VIBE_NOTE] ?: "Chai craving ☕",
            myFunChatId = resolvedFunChatId,
            friendMood = enumOrDefault(prefs[Keys.FRIEND_MOOD], MoodStatus.DRAMA),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            roomConfig = LiveRoomConfig(
                enabled = prefs[Keys.ROOM_ENABLED] ?: false,
                databaseUrl = resolvedDbUrl,
                roomId = prefs[Keys.ROOM_ID] ?: "",
                passphrase = prefs[Keys.ROOM_PASS] ?: "",
                displayName = resolvedDisplayName
            )
        )
        setMyIdentitySync(context, resolvedFunChatId, resolvedDisplayName.ifBlank { null })
        if (existingFunChatId == null || prefs[Keys.ROOM_DB_URL].isNullOrBlank()) {
            context.funChatDataStore.edit {
                it[Keys.MY_FUNCHAT_ID] = resolvedFunChatId
                if (it[Keys.ROOM_DB_URL].isNullOrBlank()) {
                    it[Keys.ROOM_DB_URL] = AppConfig.DEFAULT_FIREBASE_RTDB_URL
                }
            }
        }

        val rawStats = prefs[Keys.STATS]
        val stats = rawStats?.let {
            runCatching {
                val o = JSONObject(it)
                UserStats(
                    xp = o.optInt("xp", 45),
                    streakDays = o.optInt("streak", 3),
                    lastActiveDay = o.optLong("day", 0L),
                    messagesSent = o.optInt("msgs", 0),
                    gamesPlayed = o.optInt("games", 0)
                )
            }.getOrNull()
        } ?: UserStats()

        val seeded = prefs[Keys.SEEDED] ?: false
        val savedChats = prefs[Keys.CHATS]?.let(::decodeThreads)
        val savedByChat = prefs[Keys.MESSAGES_BY_CHAT]?.let(::decodeMessagesByChat)

        val now = System.currentTimeMillis()
        val finalChats: MutableList<ChatThread>
        val finalMessages: MutableMap<String, List<ChatMessage>>

        if (savedChats != null && savedByChat != null) {
            finalChats = savedChats.toMutableList()
            finalMessages = savedByChat.toMutableMap()
            // Always guarantee Solo @AI Companion exists
            if (finalChats.none { it.id == SOLO_AI_CHAT_ID }) {
                finalChats.add(0, defaultSoloAiThread(now))
                finalMessages[SOLO_AI_CHAT_ID] = FunPacks.soloAiSeedMessages()
            }
        } else {
            // Fresh launch or migration from single-chat storage
            val migratedDemoMsgs = prefs[Keys.LEGACY_MESSAGES]?.let(::decodeMessages)
                ?: FunPacks.demoSeedMessages()
            val soloMsgs = FunPacks.soloAiSeedMessages()

            finalChats = mutableListOf(
                defaultSoloAiThread(now),
                defaultDemoZoyaThread(now, stats, settings.roomConfig, settings.friendMood)
            )
            finalMessages = mutableMapOf(
                SOLO_AI_CHAT_ID to soloMsgs,
                DEMO_ZOYA_CHAT_ID to migratedDemoMsgs
            )
            // Keep existing unread badge crisp on first launch
            if (!seeded) {
                val idx = finalChats.indexOfFirst { it.id == DEMO_ZOYA_CHAT_ID }
                if (idx >= 0) {
                    finalChats[idx] = finalChats[idx].copy(unreadCount = 1)
                }
            }
        }

        // Apply per-chat auto-clear pruning (never deletes starred Memory Wall items)
        val prunedMap = finalMessages.mapValues { (_, list) ->
            pruneExpired(list, settings.autoClear)
        }

        saveAllChatsAndMessages(finalChats, prunedMap)
        if (!seeded) {
            context.funChatDataStore.edit { it[Keys.SEEDED] = true }
        }

        setAppLockEnabledSync(context, settings.pinEnabled && settings.pinHash.isNotBlank())

        return LoadedSnapshot(
            chats = finalChats,
            messagesByChat = prunedMap,
            settings = settings,
            stats = stats
        )
    }

    fun defaultSoloAiThread(now: Long = System.currentTimeMillis()): ChatThread = ChatThread(
        id = SOLO_AI_CHAT_ID,
        name = "Solo @AI",
        avatarEmoji = "✨",
        type = ChatType.SOLO_AI,
        isPinned = true,
        isMuted = false,
        unreadCount = 0,
        mood = MoodStatus.HYPER,
        stats = UserStats(xp = 25, streakDays = 1),
        createdAt = now - 300_000L,
        lastActivityAt = now - 60_000L
    )

    fun defaultDemoZoyaThread(
        now: Long = System.currentTimeMillis(),
        stats: UserStats = UserStats(),
        roomConfig: LiveRoomConfig = LiveRoomConfig(),
        friendMood: MoodStatus = MoodStatus.DRAMA
    ): ChatThread = ChatThread(
        id = DEMO_ZOYA_CHAT_ID,
        name = if (roomConfig.enabled) "Live Room" else "Zoya / Dost Bot",
        avatarEmoji = if (roomConfig.enabled) "🔒" else "Z",
        type = if (roomConfig.enabled) ChatType.PRIVATE_ROOM else ChatType.DEMO_BOT,
        isPinned = false,
        isMuted = false,
        unreadCount = 0,
        mood = friendMood,
        roomConfig = roomConfig,
        stats = stats,
        createdAt = now - 900_000L,
        lastActivityAt = now - 110_000L
    )

    fun pruneExpired(messages: List<ChatMessage>, option: AutoClearOption): List<ChatMessage> {
        val windowMs = option.durationMs ?: return messages
        val cutoff = System.currentTimeMillis() - windowMs
        return messages.filter { it.timestamp >= cutoff || it.isPinned }
    }

    suspend fun saveAllChatsAndMessages(
        chats: List<ChatThread>,
        messagesByChat: Map<String, List<ChatMessage>>
    ) {
        val chatsArr = JSONArray()
        chats.forEach { chatsArr.put(MessageJsonCodec.encodeThread(it)) }

        val mapObj = JSONObject()
        messagesByChat.forEach { (chatId, list) ->
            val arr = JSONArray()
            list.takeLast(250).forEach { msg ->
                arr.put(MessageJsonCodec.encodeMessage(msg))
            }
            mapObj.put(chatId, arr)
        }

        context.funChatDataStore.edit { prefs ->
            prefs[Keys.CHATS] = chatsArr.toString()
            prefs[Keys.MESSAGES_BY_CHAT] = mapObj.toString()
        }
    }

    suspend fun saveStats(stats: UserStats) {
        val obj = JSONObject().apply {
            put("xp", stats.xp)
            put("streak", stats.streakDays)
            put("day", stats.lastActiveDay)
            put("msgs", stats.messagesSent)
            put("games", stats.gamesPlayed)
        }
        context.funChatDataStore.edit { prefs ->
            prefs[Keys.STATS] = obj.toString()
            prefs[Keys.LAST_XP] = stats.xp
            prefs[Keys.LAST_DAY] = stats.lastActiveDay
        }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.funChatDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = settings.themeId.name
            prefs[Keys.WALLPAPER_ID] = settings.wallpaperId.name
            prefs[Keys.BUBBLE_STYLE] = settings.bubbleStyle.name
            prefs[Keys.DEFAULT_PERSONA] = settings.defaultPersona.name
            prefs[Keys.AI_PROVIDER] = settings.aiProvider.name
            prefs[Keys.OFFLINE_ONLY_AI] = settings.offlineOnlyAi
            prefs[Keys.GEMINI_API_KEY] = settings.geminiApiKey
            prefs[Keys.GEMINI_MODEL_ID] = settings.geminiModelId
            prefs[Keys.GROQ_API_KEY] = settings.groqApiKey
            prefs[Keys.GROQ_MODEL_ID] = settings.groqModelId
            prefs[Keys.AUTO_CLEAR] = settings.autoClear.name
            prefs[Keys.SCROLL_SMOOTHNESS] = settings.scrollSmoothness.name
            prefs[Keys.PIN_ENABLED] = settings.pinEnabled
            prefs[Keys.PIN_HASH] = settings.pinHash
            prefs[Keys.PIN_SALT] = settings.pinSalt
            prefs[Keys.MY_MOOD] = settings.myMood.name
            prefs[Keys.MY_VIBE_NOTE] = settings.myVibeNote
            if (settings.myFunChatId.isNotBlank()) {
                prefs[Keys.MY_FUNCHAT_ID] = settings.myFunChatId
            }
            prefs[Keys.FRIEND_MOOD] = settings.friendMood.name
            prefs[Keys.SOUND_ENABLED] = settings.soundEnabled
            prefs[Keys.ROOM_ENABLED] = settings.roomConfig.enabled
            prefs[Keys.ROOM_DB_URL] = settings.roomConfig.databaseUrl.ifBlank { AppConfig.DEFAULT_FIREBASE_RTDB_URL }
            prefs[Keys.ROOM_ID] = settings.roomConfig.roomId
            prefs[Keys.ROOM_PASS] = settings.roomConfig.passphrase
            prefs[Keys.DISPLAY_NAME] = settings.roomConfig.displayName
        }
        setMyIdentitySync(
            context,
            settings.myFunChatId.takeIf { it.isNotBlank() },
            settings.roomConfig.displayName
        )
        setAppLockEnabledSync(context, settings.pinEnabled && settings.pinHash.isNotBlank())
    }

    suspend fun wipeAll() {
        context.funChatDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.SEEDED] = true
        }
        clearIdentitySync(context)
        setAppLockEnabledSync(context, false)
    }

    fun encodeBackupSnapshot(
        chats: List<ChatThread>,
        messagesByChat: Map<String, List<ChatMessage>>,
        settings: AppSettings
    ): String {
        val chatsArr = JSONArray().apply {
            chats.forEach { put(MessageJsonCodec.encodeThread(it)) }
        }
        val msgsObj = JSONObject()
        messagesByChat.forEach { (chatId, list) ->
            val arr = JSONArray()
            list.takeLast(250).forEach { arr.put(MessageJsonCodec.encodeMessage(it)) }
            msgsObj.put(chatId, arr)
        }
        val settingsObj = JSONObject().apply {
            put("themeId", settings.themeId.name)
            put("wallpaperId", settings.wallpaperId.name)
            put("bubbleStyle", settings.bubbleStyle.name)
            put("defaultPersona", settings.defaultPersona.name)
            put("aiProvider", settings.aiProvider.name)
            put("offlineOnlyAi", settings.offlineOnlyAi)
            put("geminiModelId", settings.geminiModelId)
            put("groqModelId", settings.groqModelId)
            put("autoClear", settings.autoClear.name)
            put("scrollSmoothness", settings.scrollSmoothness.name)
            put("myMood", settings.myMood.name)
            put("myVibeNote", settings.myVibeNote)
            put("myFunChatId", settings.myFunChatId)
            put("soundEnabled", settings.soundEnabled)
            put("dbUrl", settings.roomConfig.databaseUrl.ifBlank { AppConfig.DEFAULT_FIREBASE_RTDB_URL })
            put("displayName", settings.roomConfig.displayName)
        }
        return JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("chats", chatsArr)
            put("messagesByChat", msgsObj)
            put("settings", settingsObj)
        }.toString()
    }

    suspend fun restoreFromBackupJson(
        rawJson: String,
        currentSettings: AppSettings
    ): Result<LoadedSnapshot> = runCatching {
        val root = JSONObject(rawJson)
        val chatsArr = root.getJSONArray("chats")
        val chats = buildList {
            for (i in 0 until chatsArr.length()) {
                MessageJsonCodec.decodeThread(chatsArr.getJSONObject(i))?.let { add(it) }
            }
        }
        require(chats.isNotEmpty()) { "Backup contains no chats." }
        val msgsRoot = root.getJSONObject("messagesByChat")
        val messagesByChat = mutableMapOf<String, List<ChatMessage>>()
        val keys = msgsRoot.keys()
        while (keys.hasNext()) {
            val cid = keys.next()
            val arr = msgsRoot.optJSONArray(cid) ?: continue
            messagesByChat[cid] = buildList {
                for (i in 0 until arr.length()) {
                    MessageJsonCodec.decodeMessage(arr.getJSONObject(i))?.let { add(it) }
                }
            }
        }
        val sObj = root.optJSONObject("settings")
        val restoredSettings = if (sObj != null) {
            currentSettings.copy(
                themeId = enumOrDefault(sObj.optString("themeId"), currentSettings.themeId),
                wallpaperId = enumOrDefault(sObj.optString("wallpaperId"), currentSettings.wallpaperId),
                bubbleStyle = enumOrDefault(sObj.optString("bubbleStyle"), currentSettings.bubbleStyle),
                defaultPersona = enumOrDefault(sObj.optString("defaultPersona"), currentSettings.defaultPersona),
                aiProvider = enumOrDefault(sObj.optString("aiProvider"), currentSettings.aiProvider),
                offlineOnlyAi = false,
                geminiModelId = sObj.optString("geminiModelId", currentSettings.geminiModelId).ifBlank { "gemini-3.5-flash-lite" },
                groqModelId = sObj.optString("groqModelId", currentSettings.groqModelId).ifBlank { "qwen/qwen3.8-27b" },
                autoClear = enumOrDefault(sObj.optString("autoClear"), AutoClearOption.OFF),
                scrollSmoothness = enumOrDefault(sObj.optString("scrollSmoothness"), currentSettings.scrollSmoothness),
                myMood = enumOrDefault(sObj.optString("myMood"), currentSettings.myMood),
                myVibeNote = sObj.optString("myVibeNote", currentSettings.myVibeNote),
                myFunChatId = sObj.optString("myFunChatId", currentSettings.myFunChatId)
                    .let { RoomCrypto.normalizeFunChatId(it) ?: currentSettings.myFunChatId.ifBlank { RoomCrypto.generateFunChatId() } },
                soundEnabled = sObj.optBoolean("soundEnabled", currentSettings.soundEnabled),
                roomConfig = currentSettings.roomConfig.copy(
                    databaseUrl = sObj.optString("dbUrl", currentSettings.roomConfig.databaseUrl)
                        .ifBlank { AppConfig.DEFAULT_FIREBASE_RTDB_URL },
                    displayName = sObj.optString("displayName", currentSettings.roomConfig.displayName)
                        .trim()
                        .takeUnless { it.equals("You", ignoreCase = true) }
                        ?: ""
                )
            )
        } else currentSettings

        val mutableChats = chats.toMutableList()
        if (mutableChats.none { it.id == SOLO_AI_CHAT_ID }) {
            mutableChats.add(0, defaultSoloAiThread())
            messagesByChat[SOLO_AI_CHAT_ID] = FunPacks.soloAiSeedMessages()
        }
        saveAllChatsAndMessages(mutableChats, messagesByChat)
        saveSettings(restoredSettings)
        LoadedSnapshot(
            chats = mutableChats,
            messagesByChat = messagesByChat,
            settings = restoredSettings,
            stats = UserStats()
        )
    }

    private fun decodeThreads(raw: String): List<ChatThread> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val decoded = MessageJsonCodec.decodeThread(arr.getJSONObject(i))
                if (decoded != null) add(decoded)
            }
        }
    }.getOrDefault(emptyList())

    private fun decodeMessagesByChat(raw: String): Map<String, List<ChatMessage>> = runCatching {
        val root = JSONObject(raw)
        val out = mutableMapOf<String, List<ChatMessage>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val chatId = keys.next()
            val arr = root.optJSONArray(chatId) ?: continue
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val decoded = MessageJsonCodec.decodeMessage(arr.getJSONObject(i))
                    if (decoded != null) add(decoded)
                }
            }
            out[chatId] = list
        }
        out
    }.getOrDefault(emptyMap())

    private fun decodeMessages(raw: String): List<ChatMessage> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val decoded = MessageJsonCodec.decodeMessage(arr.getJSONObject(i))
                if (decoded != null) add(decoded)
            }
        }
    }.getOrDefault(emptyList())

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
