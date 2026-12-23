package com.example.network

import com.example.AppConfig
import com.example.model.ChatMessage
import com.example.model.DeliveryStatus
import com.example.model.LiveRoomConfig
import com.example.model.MessageJsonCodec
import com.example.model.MessageKind
import com.example.model.MessageSender
import com.example.model.MoodStatus
import com.example.security.RoomCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.crypto.spec.SecretKeySpec

/**
 * Lightweight Firebase Realtime Database REST API sync engine.
 * Encrypts all message payloads, moods, doodles, and game state client-side using
 * AES-256-GCM before transmission.
 */
object FirebaseRestSync {
    const val DEFAULT_DATABASE_URL: String = AppConfig.DEFAULT_FIREBASE_RTDB_URL

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    const val STRICT_RTDB_RULES_SNIPPET: String = """{
  "rules": {
    ".read": false,
    ".write": false,
    "rooms": {
      "${'$'}roomId": {
        ".read": "${'$'}roomId.matches(/^[A-Za-z0-9]{8,24}$/)",
        ".write": "${'$'}roomId.matches(/^[A-Za-z0-9]{8,24}$/)",
        "messages": {
          "${'$'}msgId": {
            ".validate": "newData.hasChildren(['iv', 'ct', 'ts']) && newData.child('ct').isString()"
          }
        },
        "moods": {
          "${'$'}peer": {
            ".validate": "newData.hasChildren(['iv', 'ct', 'ts'])"
          }
        },
        "vibes": {
          "${'$'}peer": {
            ".validate": "newData.hasChildren(['iv', 'ct', 'ts'])"
          }
        }
      }
    }
  }
}"""

    fun sanitizeAndValidateBaseUrl(rawUrl: String): Result<String> = runCatching {
        val trimmed = rawUrl.trim().trimEnd('/')
        require(trimmed.startsWith("https://")) { "Database URL must start with https://" }
        val uri = URI(trimmed)
        val host = uri.host?.lowercase() ?: error("Invalid host")
        val isFirebaseHost = host.endsWith(".firebaseio.com") || host.endsWith(".firebasedatabase.app")
        require(isFirebaseHost) { "Use your *.firebaseio.com or *.firebasedatabase.app URL" }
        "https://$host"
    }

    fun isValidRoomId(roomId: String): Boolean {
        return roomId.trim().matches(Regex("^[A-Za-z0-9]{8,24}$"))
    }

    /**
     * Generates a 20-character lexicographically sortable Firebase Push ID
     * equivalent to FirebaseDatabase push().key, strictly monotonic across concurrent calls.
     */
    fun generatePushKey(nowMs: Long = System.currentTimeMillis()): String =
        RoomCrypto.generateFirebasePushKey(nowMs)

    /**
     * Encrypts and writes a message using Firebase RTDB ServerValue.TIMESTAMP ({".sv":"timestamp"}).
     * Returns the authoritative server timestamp echoed back by Firebase.
     */
    suspend fun pushMessage(
        config: LiveRoomConfig,
        key: SecretKeySpec,
        message: ChatMessage,
        senderTag: String = "",
        myFunChatId: String = ""
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val isAiMsg = message.sender == MessageSender.AI ||
                message.kind == MessageKind.AI_REPLY ||
                message.senderId == "funchat_ai"
            val effectiveSenderId = message.senderId.ifBlank { myFunChatId.ifBlank { senderTag } }
            val fallbackName = config.displayName.trim()
                .takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
                ?: if (effectiveSenderId.isNotBlank()) "User ${effectiveSenderId.takeLast(4).uppercase()}" else "Member"
            val safeSenderName = message.senderName.trim()
                .takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
                ?: fallbackName
            val pushKey = message.firebaseKey.ifBlank { message.id }
            val jsonObj = MessageJsonCodec.encodeMessage(message).apply {
                put("fbKey", pushKey)
                if (message.clientSeq > 0L) put("seq", message.clientSeq)
                if (isAiMsg) {
                    put("senderId", "funchat_ai")
                    put("senderName", "@AI")
                    put("isAi", true)
                } else {
                    if (effectiveSenderId.isNotBlank()) put("senderId", effectiveSenderId)
                    put("senderName", safeSenderName)
                    if (senderTag.isNotBlank()) put("_peer", senderTag)
                }
            }
            val enc = RoomCrypto.encrypt(jsonObj.toString(), key)
            val serverTsPlaceholder = JSONObject().put(".sv", "timestamp")
            val envelope = JSONObject().apply {
                put("iv", enc.ivB64)
                put("ct", enc.ctB64)
                put("ts", serverTsPlaceholder)
                put("status", DeliveryStatus.SENT.wireValue)
                if (message.clientSeq > 0L) put("seq", message.clientSeq)
            }
            val url = "$base/rooms/${config.roomId.trim()}/messages/$pushKey.json"
            val req = Request.Builder()
                .url(url)
                .put(envelope.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                val rawBody = res.body?.string().orEmpty()
                if (!res.isSuccessful) error("Sync HTTP ${res.code}")
                val serverTs = runCatching {
                    JSONObject(rawBody).optLong("ts", 0L)
                }.getOrDefault(0L)
                if (serverTs > 0L) serverTs else message.effectiveTimestamp
            }
        }
    }

    /** Patches only the plaintext status field (sent -> delivered -> read) on a message node. */
    suspend fun updateMessageStatus(
        config: LiveRoomConfig,
        messageId: String,
        status: DeliveryStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl.ifBlank { DEFAULT_DATABASE_URL }).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val safeMsgId = messageId.trim()
            require(safeMsgId.isNotEmpty() && !safeMsgId.contains("/")) { "Invalid Message ID" }
            val patchBody = JSONObject().apply {
                put("status", status.wireValue)
            }
            val url = "$base/rooms/${config.roomId.trim()}/messages/$safeMsgId.json"
            val req = Request.Builder()
                .url(url)
                .patch(patchBody.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Status HTTP ${res.code}")
            }
        }
    }

    suspend fun pushMood(
        config: LiveRoomConfig,
        key: SecretKeySpec,
        peerId: String,
        mood: MoodStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val safePeer = peerId.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "peer" }
            val enc = RoomCrypto.encrypt(mood.name, key)
            val envelope = JSONObject().apply {
                put("iv", enc.ivB64)
                put("ct", enc.ctB64)
                put("ts", System.currentTimeMillis())
            }
            val url = "$base/rooms/${config.roomId.trim()}/moods/$safePeer.json"
            val req = Request.Builder()
                .url(url)
                .put(envelope.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Mood HTTP ${res.code}")
            }
        }
    }

    suspend fun pushVibeNote(
        config: LiveRoomConfig,
        key: SecretKeySpec,
        peerId: String,
        displayName: String,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val safePeer = peerId.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "peer" }
            val payload = JSONObject().apply {
                put("name", displayName.take(28))
                put("note", note.take(90))
            }.toString()
            val enc = RoomCrypto.encrypt(payload, key)
            val envelope = JSONObject().apply {
                put("iv", enc.ivB64)
                put("ct", enc.ctB64)
                put("ts", System.currentTimeMillis())
            }
            val url = "$base/rooms/${config.roomId.trim()}/vibes/$safePeer.json"
            val req = Request.Builder()
                .url(url)
                .put(envelope.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Vibe HTTP ${res.code}")
            }
        }
    }

    suspend fun pushTyping(
        config: LiveRoomConfig,
        key: SecretKeySpec,
        peerId: String,
        isTyping: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val safePeer = peerId.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "peer" }
            val payload = JSONObject().apply {
                put("typing", isTyping)
                put("ts", System.currentTimeMillis())
            }.toString()
            val enc = RoomCrypto.encrypt(payload, key)
            val envelope = JSONObject().apply {
                put("iv", enc.ivB64)
                put("ct", enc.ctB64)
                put("ts", System.currentTimeMillis())
            }
            val url = "$base/rooms/${config.roomId.trim()}/typing/$safePeer.json"
            val req = Request.Builder()
                .url(url)
                .put(envelope.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Typing HTTP ${res.code}")
            }
        }
    }

    /** Immediately removes typing node via HTTP DELETE so typing never lingers. */
    suspend fun clearTyping(
        config: LiveRoomConfig,
        peerId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl.ifBlank { DEFAULT_DATABASE_URL }).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val safePeer = peerId.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "peer" }
            val url = "$base/rooms/${config.roomId.trim()}/typing/$safePeer.json"
            val req = Request.Builder().url(url).delete().build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful && res.code != 404) error("ClearTyping HTTP ${res.code}")
            }
        }
    }

    suspend fun pushPresence(
        config: LiveRoomConfig,
        key: SecretKeySpec,
        peerId: String,
        mood: MoodStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val safePeer = peerId.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "peer" }
            val enc = RoomCrypto.encrypt(mood.name, key)
            val envelope = JSONObject().apply {
                put("iv", enc.ivB64)
                put("ct", enc.ctB64)
                put("ts", System.currentTimeMillis())
            }
            val url = "$base/rooms/${config.roomId.trim()}/presence/$safePeer.json"
            val req = Request.Builder()
                .url(url)
                .put(envelope.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Presence HTTP ${res.code}")
            }
        }
    }

    data class RemoteVibeNote(val peerId: String, val name: String, val note: String, val ts: Long)

    data class PullResult(
        val messages: List<ChatMessage>,
        val friendMood: MoodStatus?,
        val vibeNotes: List<RemoteVibeNote> = emptyList(),
        val decryptFailures: Int = 0,
        val friendTyping: Boolean = false,
        val notModified: Boolean = false,
        val etag: String? = null,
        val envelopeFingerprints: Map<String, String> = emptyMap(),
        val statusUpdates: Map<String, DeliveryStatus> = emptyMap(),
        val serverTimestampUpdates: Map<String, Long> = emptyMap()
    )

    suspend fun pullRoom(
        config: LiveRoomConfig,
        key: SecretKeySpec,
        myDeviceTag: String,
        lastEtag: String? = null,
        myFunChatIdTag: String = "",
        cachedFingerprints: Map<String, String> = emptyMap(),
        myRealName: String = "",
        friendFallbackName: String = "Friend"
    ): Result<PullResult> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl.ifBlank { DEFAULT_DATABASE_URL }).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val safeMyFunChatId = myFunChatIdTag.replace(Regex("[^A-Za-z0-9_-]"), "")
            val cleanMyName = myRealName.trim()
                .takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
                ?: config.displayName.trim().takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
                ?: if (myFunChatIdTag.isNotBlank()) "User ${myFunChatIdTag.takeLast(4).uppercase()}" else "Member"
            val cleanFriendName = friendFallbackName.trim()
                .takeUnless { it.isBlank() || it.equals("You", ignoreCase = true) }
                ?: "Friend"
            fun isSelfPeer(peer: String): Boolean {
                val p = peer.trim()
                if (p.isBlank()) return false
                val normP = p.replace(Regex("[^A-Za-z0-9_-]"), "")
                return p == myDeviceTag ||
                    (myFunChatIdTag.isNotBlank() && p.equals(myFunChatIdTag, ignoreCase = true)) ||
                    (safeMyFunChatId.isNotBlank() && normP.equals(safeMyFunChatId, ignoreCase = true))
            }

            val url = "$base/rooms/${config.roomId.trim()}.json"
            val reqBuilder = Request.Builder()
                .url(url)
                .header("X-Firebase-ETag", "true")
                .get()
            if (!lastEtag.isNullOrBlank()) {
                reqBuilder.header("If-None-Match", lastEtag)
            }
            client.newCall(reqBuilder.build()).execute().use { res ->
                if (res.code == 304) {
                    return@use PullResult(
                        messages = emptyList(),
                        friendMood = null,
                        notModified = true,
                        etag = lastEtag,
                        envelopeFingerprints = cachedFingerprints
                    )
                }
                if (!res.isSuccessful) error("Room HTTP ${res.code}")
                val nextEtag = res.header("ETag")
                val raw = res.body?.string() ?: "null"
                if (raw == "null" || raw.isBlank()) {
                    return@use PullResult(emptyList(), null, emptyList(), 0, false, false, nextEtag, emptyMap())
                }
                val root = JSONObject(raw)
                val messages = mutableListOf<ChatMessage>()
                val statusUpdates = LinkedHashMap<String, DeliveryStatus>()
                val serverTsUpdates = LinkedHashMap<String, Long>()
                val nextFingerprints = LinkedHashMap<String, String>(cachedFingerprints.size + 8)
                var failures = 0
                root.optJSONObject("messages")?.let { msgsObj ->
                    val keys = msgsObj.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val env = msgsObj.optJSONObject(id) ?: continue
                        val iv = env.optString("iv", "")
                        val ct = env.optString("ct", "")
                        val envTs = env.optLong("ts", 0L)
                        val ts = if (envTs > 0L) envTs else System.currentTimeMillis()
                        val envSeq = env.optLong("seq", 0L)
                        if (iv.isBlank() || ct.isBlank()) continue
                        val envStatus = DeliveryStatus.fromWire(env.optString("status", ""))
                            ?: DeliveryStatus.SENT
                        statusUpdates[id] = envStatus
                        if (envTs > 0L) serverTsUpdates[id] = envTs
                        val fp = "$envTs:${ct.hashCode()}:${ct.length}"
                        nextFingerprints[id] = fp
                        // Skip AES-256-GCM re-decryption for already-cached unchanged message envelopes;
                        // statusUpdates & serverTsUpdates above still carry tick & server timestamp transitions!
                        if (cachedFingerprints[id] == fp) continue
                        val dec = RoomCrypto.decrypt(iv, ct, key)
                        if (dec.isSuccess) {
                            val decJson = JSONObject(dec.getOrThrow())
                            val peerTag = decJson.optString("_peer", "")
                            val senderIdField = decJson.optString("senderId", "")
                            val isAiPayload = decJson.optBoolean("isAi", false) ||
                                senderIdField == "funchat_ai" ||
                                senderIdField == "ai_assistant"
                            val decoded = MessageJsonCodec.decodeMessage(decJson)
                            if (decoded != null) {
                                    val normalized = if (isAiPayload || decoded.sender == MessageSender.AI || decoded.kind == MessageKind.AI_REPLY) {
                                    decoded.copy(
                                        sender = MessageSender.AI,
                                        kind = MessageKind.AI_REPLY,
                                        senderId = "funchat_ai",
                                        senderName = "@AI",
                                        timestamp = ts,
                                        serverTimestamp = if (envTs > 0L) envTs else decoded.serverTimestamp,
                                        firebaseKey = id,
                                        clientSeq = if (envSeq > 0L) envSeq else decoded.clientSeq,
                                        timestampPending = false,
                                        sendFailed = false,
                                        deliveryStatus = envStatus
                                    )
                                } else {
                                    val isFromOther = when {
                                        senderIdField.isNotBlank() -> !isSelfPeer(senderIdField)
                                        peerTag.isNotBlank() -> !isSelfPeer(peerTag)
                                        else -> !decoded.senderName.equals(cleanMyName, ignoreCase = true)
                                    }
                                    val effectiveSenderId = when {
                                        senderIdField.isNotBlank() -> senderIdField
                                        peerTag.isNotBlank() -> peerTag
                                        !isFromOther -> myFunChatIdTag.ifBlank { myDeviceTag }
                                        else -> config.friendId
                                    }
                                    val rawName = decoded.senderName.trim()
                                    val isGeneric = rawName.isBlank() ||
                                        rawName.equals("You", ignoreCase = true) ||
                                        rawName.equals("Encrypted Peer", ignoreCase = true)
                                    val resolvedName = if (isFromOther) {
                                        if (isGeneric || rawName.equals("Friend", ignoreCase = true)) cleanFriendName else rawName
                                    } else {
                                        if (isGeneric) cleanMyName else rawName
                                    }
                                    decoded.copy(
                                        sender = if (isFromOther) MessageSender.FRIEND else MessageSender.ME,
                                        senderId = effectiveSenderId,
                                        senderName = resolvedName,
                                        timestamp = ts,
                                        serverTimestamp = if (envTs > 0L) envTs else decoded.serverTimestamp,
                                        firebaseKey = id,
                                        clientSeq = if (envSeq > 0L) envSeq else decoded.clientSeq,
                                        timestampPending = false,
                                        sendFailed = false,
                                        deliveryStatus = envStatus
                                    )
                                }
                                messages.add(normalized)
                            }
                        } else {
                            failures++
                            messages.add(
                                ChatMessage(
                                    id = id,
                                    sender = MessageSender.FRIEND,
                                    senderName = "Encrypted Peer",
                                    text = "Couldn't decrypt — check Room Secret Passphrase.",
                                    timestamp = ts,
                                    decryptError = true
                                )
                            )
                        }
                    }
                }
                var peerMood: MoodStatus? = null
                val moodNode = root.optJSONObject("presence") ?: root.optJSONObject("moods")
                moodNode?.let { moodsObj ->
                    val keys = moodsObj.keys()
                    while (keys.hasNext()) {
                        val peer = keys.next()
                        if (isSelfPeer(peer)) continue
                        val env = moodsObj.optJSONObject(peer) ?: continue
                        val dec = RoomCrypto.decrypt(env.optString("iv"), env.optString("ct"), key)
                        if (dec.isSuccess) {
                            peerMood = runCatching { MoodStatus.valueOf(dec.getOrThrow()) }.getOrNull()
                        }
                    }
                }
                var peerTyping = false
                val now = System.currentTimeMillis()
                root.optJSONObject("typing")?.let { typingObj ->
                    val keys = typingObj.keys()
                    while (keys.hasNext()) {
                        val peer = keys.next()
                        if (isSelfPeer(peer)) continue
                        val env = typingObj.optJSONObject(peer) ?: continue
                        val envTs = env.optLong("ts", 0L)
                        if (envTs <= 0L || now - envTs > 4_000L) continue
                        val dec = RoomCrypto.decrypt(env.optString("iv"), env.optString("ct"), key)
                        if (dec.isSuccess) {
                            runCatching {
                                val jo = JSONObject(dec.getOrThrow())
                                val innerTs = jo.optLong("ts", 0L)
                                if (jo.optBoolean("typing", false) && innerTs > 0L && now - innerTs <= 4_000L) {
                                    peerTyping = true
                                }
                            }
                        }
                    }
                }
                val remoteVibes = mutableListOf<RemoteVibeNote>()
                root.optJSONObject("vibes")?.let { vibesObj ->
                    val keys = vibesObj.keys()
                    while (keys.hasNext()) {
                        val peer = keys.next()
                        if (isSelfPeer(peer)) continue
                        val env = vibesObj.optJSONObject(peer) ?: continue
                        val dec = RoomCrypto.decrypt(env.optString("iv"), env.optString("ct"), key)
                        if (dec.isSuccess) {
                            runCatching {
                                val vo = JSONObject(dec.getOrThrow())
                                val note = vo.optString("note", "").trim()
                                if (note.isNotEmpty()) {
                                    remoteVibes.add(
                                        RemoteVibeNote(
                                            peerId = peer,
                                            name = vo.optString("name", "Friend"),
                                            note = note,
                                            ts = env.optLong("ts", System.currentTimeMillis())
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                PullResult(
                    messages = messages.sortedWith(
                        compareBy<ChatMessage> { it.effectiveTimestamp }
                            .thenBy { it.firebaseKey.ifBlank { it.id } }
                            .thenBy { it.clientSeq }
                    ),
                    friendMood = peerMood,
                    vibeNotes = remoteVibes,
                    decryptFailures = failures,
                    friendTyping = peerTyping,
                    notModified = false,
                    etag = nextEtag,
                    envelopeFingerprints = nextFingerprints,
                    statusUpdates = statusUpdates,
                    serverTimestampUpdates = serverTsUpdates
                )
            }
        }
    }

    data class InboxPing(
        val senderId: String,
        val senderName: String,
        val avatarEmoji: String,
        val avatarColorIndex: Int,
        val roomId: String,
        val ts: Long,
        val previewText: String = ""
    )

    data class InboxPullResult(
        val pings: List<InboxPing>,
        val notModified: Boolean = false,
        val etag: String? = null
    )

    /**
     * Posts a tiny AES-256-GCM encrypted inbox ping inside rooms/inbox{TARGET}/messages/{SENDER}
     * so the recipient's phone automatically discovers the new chat without manually adding IDs back.
     * Matches existing STRICT_RTDB_RULES_SNIPPET with zero Firebase rule changes.
     */
    suspend fun pushInboxPing(
        databaseUrl: String,
        targetFriendId: String,
        ping: InboxPing
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(databaseUrl.ifBlank { DEFAULT_DATABASE_URL }).getOrThrow()
            val normalizedTarget = RoomCrypto.normalizeFunChatId(targetFriendId) ?: error("Invalid target FunChat ID")
            val inboxRoomId = RoomCrypto.deriveInboxRoomId(normalizedTarget)
            require(isValidRoomId(inboxRoomId)) { "Invalid Inbox Room ID" }
            val safeSenderKey = (RoomCrypto.normalizeFunChatId(ping.senderId) ?: ping.senderId)
                .replace(Regex("[^A-Za-z0-9]"), "")
                .take(20)
                .ifBlank { "peer" }
            val payload = JSONObject().apply {
                put("senderId", ping.senderId)
                put("senderName", ping.senderName.take(32).ifBlank { "Friend" })
                put("avatarEmoji", ping.avatarEmoji.take(4).ifBlank { "💬" })
                put("avatarColorIndex", ping.avatarColorIndex)
                put("roomId", ping.roomId)
                put("ts", ping.ts)
                put("preview", ping.previewText.take(60))
            }.toString()
            val enc = RoomCrypto.encrypt(payload, RoomCrypto.deriveInboxKey(normalizedTarget))
            val envelope = JSONObject().apply {
                put("iv", enc.ivB64)
                put("ct", enc.ctB64)
                put("ts", ping.ts)
            }
            val url = "$base/rooms/$inboxRoomId/messages/$safeSenderKey.json"
            val req = Request.Builder()
                .url(url)
                .put(envelope.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Inbox HTTP ${res.code}")
            }
        }
    }

    /**
     * Polls rooms/inbox{MYID}/messages.json with ETag conditional GET (HTTP 304 when idle)
     * to auto-discover incoming Friend ID chats cheaply and securely.
     */
    suspend fun pullInbox(
        databaseUrl: String,
        myFunChatId: String,
        lastEtag: String? = null
    ): Result<InboxPullResult> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(databaseUrl.ifBlank { DEFAULT_DATABASE_URL }).getOrThrow()
            val normalizedMine = RoomCrypto.normalizeFunChatId(myFunChatId) ?: return@runCatching InboxPullResult(emptyList())
            val inboxRoomId = RoomCrypto.deriveInboxRoomId(normalizedMine)
            val url = "$base/rooms/$inboxRoomId/messages.json"
            val reqBuilder = Request.Builder()
                .url(url)
                .header("X-Firebase-ETag", "true")
                .get()
            if (!lastEtag.isNullOrBlank()) {
                reqBuilder.header("If-None-Match", lastEtag)
            }
            client.newCall(reqBuilder.build()).execute().use { res ->
                if (res.code == 304) {
                    return@use InboxPullResult(emptyList(), notModified = true, etag = lastEtag)
                }
                if (!res.isSuccessful) error("Inbox HTTP ${res.code}")
                val nextEtag = res.header("ETag")
                val raw = res.body?.string() ?: "null"
                if (raw == "null" || raw.isBlank()) {
                    return@use InboxPullResult(emptyList(), notModified = false, etag = nextEtag)
                }
                val inboxKey = RoomCrypto.deriveInboxKey(normalizedMine)
                val obj = JSONObject(raw)
                val pings = mutableListOf<InboxPing>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val keyId = keys.next()
                    val env = obj.optJSONObject(keyId) ?: continue
                    val iv = env.optString("iv", "")
                    val ct = env.optString("ct", "")
                    if (iv.isBlank() || ct.isBlank()) continue
                    val dec = RoomCrypto.decrypt(iv, ct, inboxKey)
                    if (dec.isSuccess) {
                        runCatching {
                            val jo = JSONObject(dec.getOrThrow())
                            val senderId = RoomCrypto.normalizeFunChatId(jo.optString("senderId", "")) ?: return@runCatching
                            if (senderId == normalizedMine) return@runCatching
                            val roomId = jo.optString("roomId", "")
                            if (!isValidRoomId(roomId)) return@runCatching
                            // Re-verify deterministic roomId matches sender + recipient so pings can't spoof another room
                            if (roomId != RoomCrypto.derivePairRoomId(normalizedMine, senderId)) return@runCatching
                            pings.add(
                                InboxPing(
                                    senderId = senderId,
                                    senderName = jo.optString("senderName", "Friend").ifBlank { "Friend" },
                                    avatarEmoji = jo.optString("avatarEmoji", "💬").ifBlank { "💬" },
                                    avatarColorIndex = jo.optInt("avatarColorIndex", 1),
                                    roomId = roomId,
                                    ts = jo.optLong("ts", System.currentTimeMillis()),
                                    previewText = jo.optString("preview", "")
                                )
                            )
                        }
                    }
                }
                InboxPullResult(pings = pings.sortedByDescending { it.ts }, notModified = false, etag = nextEtag)
            }
        }
    }

    suspend fun deleteRoom(config: LiveRoomConfig): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = sanitizeAndValidateBaseUrl(config.databaseUrl).getOrThrow()
            require(isValidRoomId(config.roomId)) { "Invalid Room ID" }
            val url = "$base/rooms/${config.roomId.trim()}.json"
            val req = Request.Builder().url(url).delete().build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Delete HTTP ${res.code}")
            }
        }
    }
}
