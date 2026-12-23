package com.example.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class MessageSender { ME, FRIEND, AI, SYSTEM }

enum class MessageEffect(val label: String, val emoji: String) {
    NORMAL("Normal", "💬"),
    SLAM("Slam", "💥"),
    WHISPER("Whisper", "🤫"),
    TYPEWRITER("Drama", "⌨️"),
    SCRATCH("Scratch", "🎁"),
    SPOILER("Spoiler", "🌫️"),
    VIEW_ONCE("View-Once", "🔥"),
    TIME_CAPSULE("Capsule", "⏳")
}

enum class MessageKind {
    TEXT,
    VIBE_BOMB,
    SOUND,
    DOODLE,
    GAME_WHEEL,
    GAME_TTT,
    GAME_LIKELY,
    GAME_QUIZ,
    GAME_TRUTHS,
    BREAKING_NEWS,
    AI_REPLY,
    PHOTO,
    VOICE_NOTE,
    LIVE_POLL,
    GIFT_BOX,
    DEDICATION,
    CHECKLIST,
    TRUTH_DARE_CARD,
    STICKER,
    GAME_RPS,
    GAME_DECISION_WHEEL,
    GAME_EMOJI_GUESS,
    NUDGE
}

enum class DeliveryStatus(val wireValue: String, val rank: Int) {
    QUEUED("queued", 0),
    SENDING("sending", 1),
    SENT("sent", 2),
    DELIVERED("delivered", 3),
    READ("read", 4);

    companion object {
        fun fromWire(raw: String?): DeliveryStatus? = when (raw?.trim()?.lowercase()) {
            "sending" -> SENDING
            "sent" -> SENT
            "delivered" -> DELIVERED
            "read" -> READ
            "queued" -> QUEUED
            else -> null
        }
    }
}

enum class VoicePreset(
    val label: String,
    val emoji: String,
    val pitch: Float,
    val speed: Float,
    val tremor: Boolean = false
) {
    NORMAL("Normal", "🎙️", 1.0f, 1.0f),
    GIRL("Girl", "🌸", 1.32f, 1.02f),
    WOMAN("Woman", "💁", 1.18f, 1.0f),
    OLD_MAN("Old Man", "👴", 0.82f, 0.90f, tremor = true),
    OLD_WOMAN("Old Woman", "👵", 1.12f, 0.92f, tremor = true),
    CHIPMUNK("Chipmunk", "🐿️", 1.60f, 1.18f),
    DEEP_BASS("Deep Bass", "🎸", 0.70f, 0.96f)
}

enum class VibeType(val label: String, val emoji: String, val accentHex: Long) {
    HEARTS("Hearts", "❤️", 0xFFFF4D6D),
    CONFETTI("Confetti", "🎉", 0xFFFFB830),
    FIRE("Fire", "🔥", 0xFFFF6B2C),
    FIREWORKS("Fireworks", "🎆", 0xFFFFB703),
    CHAI_STEAM("Chai Steam", "☕", 0xFFD9A066),
    MONEY_RAIN("Money Rain", "💸", 0xFF4CAF50),
    RAIN("Rain", "🌧️", 0xFF56CCF2),
    LAUGH("Tears", "😂", 0xFFFFD166),
    CROWN("Crown", "👑", 0xFFF4C430)
}

enum class SoundEffectType(val label: String, val emoji: String, val subtitle: String, val durationMs: Int) {
    BADUM_TSS("Badum-Tss", "🥁", "Classic punchline", 950),
    CRICKETS("Crickets", "🦗", "Awkward silence", 1400),
    SAD_TROMBONE("Sad Trombone", "🎺", "Womp womp...", 1500),
    BASS_DROP("Bass Drop", "💣", "Dramatic boom", 1100),
    BOING("Cartoon Boing", "🌀", "Springy bounce", 700),
    VICTORY("Victory Fanfare", "🏆", "Level up chime", 1200),
    SPARKLE("Magic Sparkle", "✨", "Fairy shimmer", 950),
    LASER("Laser Pew", "🔫", "Retro zap", 550)
}

enum class AiPersona(val label: String, val emoji: String, val hint: String) {
    ALL_TYPE("All Type", "🌟", "Friendly Instagram-style AI for everything"),
    ROASTER("Roaster", "😂", "Playful comedy roasts"),
    SHAYAR("Shayar", "❤️", "Roman Urdu shayari"),
    COACH("Bestie Coach", "🥰", "Warm couple & friend vibes"),
    GHOSTWRITER("Ghostwriter", "✍️", "3 reply options")
}

enum class MoodStatus(val label: String, val emoji: String) {
    NEED_CHAI("Chai", "☕"),
    GAMING("Gaming", "🎮"),
    FREE("Free", "🔥"),
    VIBING("Vibing", "🎧"),
    SLEEPY("Sleepy", "😴"),
    DRAMA("Drama Mood", "🍿"),
    HUNGRY("Hungry", "🍕"),
    HYPER("Hyper", "⚡"),
    MISSING_U("Missing U", "🥺")
}

enum class ChatPetType(val label: String, val emoji: String) {
    CHAI_CUP("Chai Cup", "☕"),
    CAT("Mochi Cat", "🐱"),
    DRAGON("Baby Dragon", "🐉")
}

enum class FunThemeId(val title: String, val subtitle: String, val isDark: Boolean) {
    AMOLED_OBSIDIAN("AMOLED Obsidian Black", "Pure pitch-black, neon purple & emerald", true),
    MIDNIGHT_AURORA("Midnight Aurora", "Deep indigo & mint glow", true),
    SUNSET_LOFI("Sunset Lo-Fi", "Warm peach & twilight plum", true),
    DESI_CHAI("Desi Chai Warm", "Cardamom cream & terracotta", false),
    CYBER_ARCADE("Cyber Arcade", "Electric cyan & neon magenta", true),
    COTTON_CANDY("Cotton Candy", "Cloud lavender & strawberry", false)
}

enum class WallpaperId(val title: String, val subtitle: String) {
    OBSIDIAN_MINIMAL("Obsidian Minimal", "Pure black with ultra-faint geometric stars & dots"),
    AURORA_MIST("Aurora Mist", "Deep dark emerald & violet ambient glow"),
    MIDNIGHT_DOODLE("Midnight Doodle", "Subtle translucent chat & sparkle icon pattern"),
    CYBER_GLASS("Cyber Glass", "Sleek dark slate with soft neon edge tint"),
    THEME_DEFAULT("Theme Glow", "Ambient orbs & subtle dots"),
    MOONLIT_MOUNTAIN("Moonlit Mountain Sky", "Crescent moon, stars & ridge silhouettes"),
    FLORAL_BOTANICAL("Floral Dark Botanical", "Delicate vines, leaves & pastel blooms"),
    RAINY_NEON("Rainy Neon Skyline", "Glowing windows & soft rain streaks"),
    COZY_CAFE("Cozy Doodle Café", "Chai cups, hearts, music notes & stars"),
    MIDNIGHT_VELVET("Midnight Velvet", "Deep plum-black velvet glow with silk shimmer"),
    DEEP_OCEAN_GLOW("Deep Ocean Glow", "Abyssal navy with luminous teal haze"),
    MINIMALIST_NEON_GRID("Minimalist Neon Grid", "Dark perspective grid with soft neon horizon"),
    SOFT_STARLIGHT_BLACK("Soft Starlight Black", "Obsidian sky dusted with soft bokeh stars"),
    SMOKED_GLASS_GRADIENT("Smoked Glass Gradient", "Layered charcoal slate with frosted light rays")
}

enum class BubbleStyle(val title: String, val subtitle: String) {
    MODERN_PILL("Modern Pill", "Smooth rounded curves"),
    COMIC_POP("Comic Pop", "Crisp ink border & offset pop"),
    SOFT_CLOUD("Soft Cloud", "Asymmetric pillow tails"),
    NEON_GLASS("Neon Glass", "Translucent luminous rim"),
    FLORAL_CORNER("Floral Corner", "Delicate flower & leaf accent"),
    ORGANIC_CLOUD("Organic Cloud", "Playful sculpted pebble curve"),
    STITCHED_RIBBON("Stitched Ribbon", "Dashed inner trim & sparkle"),
    SLEEK_GLASSMORPHISM("Sleek Glassmorphism", "Frosted layer with specular rim"),
    NEON_OUTLINE_PILL("Neon Outline Pill", "Deep core pill with bright neon edge"),
    MATTE_CHARCOAL_GRADIENT("Matte Charcoal Gradient", "Satin dark tone with crisp hairline"),
    SOFT_ROUNDED_SHADOW("Soft Rounded Shadow", "Plush pill curves with soft drop shadow")
}

enum class AutoClearOption(val label: String, val durationMs: Long?) {
    OFF("Off", null),
    HOURS_24("24 Hours", 24L * 60L * 60L * 1000L),
    DAYS_7("7 Days", 7L * 24L * 60L * 60L * 1000L)
}

enum class ChatType {
    SOLO_AI,
    DEMO_BOT,
    PRIVATE_ROOM,
    GROUP_ROOM
}

@Immutable
data class DoodlePoint(val x: Float, val y: Float, val t: Long)

@Immutable
data class DoodleStroke(
    val colorHex: Long,
    val widthDp: Float,
    val points: List<DoodlePoint>
)

@Immutable
data class WheelState(
    val selectedIndex: Int = -1,
    val resultLabel: String = "",
    val challengeText: String = "",
    val spinCount: Int = 0
)

@Immutable
data class TttState(
    val board: String = "         ",
    val turn: String = "X",
    val winner: String = "",
    val myMark: String = "X"
)

@Immutable
data class LikelyState(
    val prompt: String,
    val myVote: String = "",
    val friendVote: String = ""
)

@Immutable
data class QuizState(
    val currentIndex: Int = 0,
    val myAnswers: List<Int> = emptyList(),
    val friendAnswers: List<Int> = emptyList(),
    val completed: Boolean = false,
    val matchPercent: Int = 0
)

@Immutable
data class TruthsState(
    val statements: List<String>,
    val lieIndex: Int,
    val guessedIndex: Int = -1,
    val authorLabel: String = "Friend"
)

@Immutable
data class NewsState(
    val headline: String,
    val subheadline: String,
    val tag: String = "EXCLUSIVE"
)

@Immutable
data class VoiceNoteState(
    val audioBase64: String,
    val durationMs: Long,
    val preset: VoicePreset = VoicePreset.NORMAL
)

@Immutable
data class PollState(
    val question: String,
    val options: List<String>,
    val votesByOption: Map<Int, Int> = emptyMap(),
    val myVoteIndex: Int = -1
) {
    val totalVotes: Int get() = votesByOption.values.sum()
}

@Immutable
data class GiftState(
    val title: String,
    val message: String,
    val voucherCode: String = "",
    val opened: Boolean = false
)

@Immutable
data class DedicationState(
    val title: String,
    val artist: String,
    val moodEmoji: String = "🎵",
    val note: String = ""
)

@Immutable
data class ChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

@Immutable
data class ChecklistState(
    val title: String,
    val items: List<ChecklistItem>
) {
    val completedCount: Int get() = items.count { it.checked }
}

@Immutable
data class TruthDareCardState(
    val category: String, // "TRUTH", "DARE", "RAPID"
    val prompt: String
)

@Immutable
data class StickerState(
    val base64Webp: String,
    val caption: String = ""
)

@Immutable
data class RpsState(
    val myPick: String = "",      // "ROCK", "PAPER", "SCISSORS"
    val friendPick: String = "",
    val myScore: Int = 0,
    val friendScore: Int = 0,
    val round: Int = 1
)

@Immutable
data class DecisionWheelState(
    val title: String,
    val options: List<String>,
    val selectedIndex: Int = -1,
    val spinCount: Int = 0
)

@Immutable
data class EmojiGuessState(
    val clue: String,
    val answer: String,
    val lastGuess: String = "",
    val solved: Boolean = false,
    val attempts: Int = 0
)

@Immutable
data class VibeNoteEntry(
    val id: String,
    val ownerName: String,
    val avatarEmoji: String,
    val note: String,
    val isMine: Boolean = false,
    val chatId: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
data class ChatMessage(
    val id: String,
    val sender: MessageSender,
    val senderName: String,
    val senderId: String = "",
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val serverTimestamp: Long = 0L,
    val firebaseKey: String = "",
    val clientSeq: Long = 0L,
    val timestampPending: Boolean = false,
    val kind: MessageKind = MessageKind.TEXT,
    val effect: MessageEffect = MessageEffect.NORMAL,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val reactions: Map<String, Int> = emptyMap(),
    val isPinned: Boolean = false,
    val aiPersona: AiPersona? = null,
    val sentToLiveAi: Boolean = false,
    val vibeType: VibeType? = null,
    val soundType: SoundEffectType? = null,
    val doodleStrokes: List<DoodleStroke> = emptyList(),
    val wheelState: WheelState? = null,
    val tttState: TttState? = null,
    val likelyState: LikelyState? = null,
    val quizState: QuizState? = null,
    val truthsState: TruthsState? = null,
    val newsState: NewsState? = null,
    val voiceNote: VoiceNoteState? = null,
    val pollState: PollState? = null,
    val giftState: GiftState? = null,
    val dedicationState: DedicationState? = null,
    val checklistState: ChecklistState? = null,
    val truthDareState: TruthDareCardState? = null,
    val stickerState: StickerState? = null,
    val rpsState: RpsState? = null,
    val decisionWheelState: DecisionWheelState? = null,
    val emojiGuessState: EmojiGuessState? = null,
    val photoUri: String? = null,
    val scratchRevealed: Boolean = false,
    val spoilerRevealed: Boolean = false,
    val viewOnceOpenedAt: Long = 0L,
    val viewOnceBurned: Boolean = false,
    val unlockAtMs: Long = 0L,
    val decryptError: Boolean = false,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.SENT,
    val sendFailed: Boolean = false
) {
    val effectiveTimestamp: Long
        get() = if (serverTimestamp > 0L) serverTimestamp else timestamp
}

@Immutable
sealed interface ChatListEntry {
    val key: String
    val contentType: String

    @Immutable
    data class DateHeader(
        override val key: String,
        val label: String
    ) : ChatListEntry {
        override val contentType: String get() = "dateHeader"
    }

    @Immutable
    data class MessageEntry(
        val message: ChatMessage,
        override val key: String,
        val isFromMe: Boolean,
        val isAi: Boolean,
        val isFirstInGroup: Boolean,
        val isLastInGroup: Boolean,
        val bubbleType: String,
        val formattedTime: String,
        val showDateGap: Boolean = false
    ) : ChatListEntry {
        override val contentType: String get() = bubbleType
    }
}

@Immutable
data class UserStats(
    val xp: Int = 45,
    val streakDays: Int = 3,
    val lastActiveDay: Long = 0L,
    val messagesSent: Int = 0,
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val chatPet: ChatPetType = ChatPetType.CHAI_CUP
) {
    val levelTitle: String
        get() = when {
            xp >= 600 -> "Legends"
            xp >= 350 -> "Ride or Die"
            xp >= 200 -> "Vibe Partners"
            else -> "Chai Buddies"
        }

    val nextThreshold: Int
        get() = when {
            xp >= 600 -> 1000
            xp >= 350 -> 600
            xp >= 200 -> 350
            xp >= 90 -> 200
            else -> 90
        }

    val prevThreshold: Int
        get() = when {
            xp >= 600 -> 600
            xp >= 350 -> 350
            xp >= 200 -> 200
            xp >= 90 -> 90
            else -> 0
        }

    val progressFraction: Float
        get() {
            val span = (nextThreshold - prevThreshold).coerceAtLeast(1)
            return ((xp - prevThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
}

@Immutable
data class LiveRoomConfig(
    val enabled: Boolean = false,
    val databaseUrl: String = "",
    val roomId: String = "",
    val passphrase: String = "",
    val displayName: String = "",
    val friendId: String = ""
)

@Immutable
data class ChatThread(
    val id: String,
    val name: String,
    val avatarEmoji: String = "💬",
    val avatarColorIndex: Int = 0,
    val avatarPhotoPath: String? = null,
    val type: ChatType = ChatType.DEMO_BOT,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val unreadCount: Int = 0,
    val mood: MoodStatus = MoodStatus.NEED_CHAI,
    val roomConfig: LiveRoomConfig = LiveRoomConfig(),
    val stats: UserStats = UserStats(),
    val createdAt: Long = System.currentTimeMillis(),
    val lastActivityAt: Long = System.currentTimeMillis()
) {
    val isLiveRoom: Boolean
        get() = (type == ChatType.PRIVATE_ROOM || type == ChatType.GROUP_ROOM) && roomConfig.enabled

    val isGroup: Boolean
        get() = type == ChatType.GROUP_ROOM
}

enum class AiProvider(val label: String) {
    GEMINI("Gemini"),
    GROQ("Groq")
}

enum class ScrollSmoothnessMode(val label: String, val subtitle: String) {
    AUTO("Auto (Recommended)", "Adapts to display refresh"),
    POWER_SAVER_60("Power Saver 60Hz", "Smoother battery life"),
    HIGH_REFRESH_120("High Refresh 120Hz", "Ultra-fluid scrolling")
}

@Immutable
data class AppSettings(
    val themeId: FunThemeId = FunThemeId.MIDNIGHT_AURORA,
    val wallpaperId: WallpaperId = WallpaperId.THEME_DEFAULT,
    val bubbleStyle: BubbleStyle = BubbleStyle.MODERN_PILL,
    val defaultPersona: AiPersona = AiPersona.ALL_TYPE,
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val offlineOnlyAi: Boolean = false,
    val geminiApiKey: String = "",
    val geminiModelId: String = "gemini-3.5-flash-lite",
    val groqApiKey: String = "",
    val groqModelId: String = "qwen/qwen3.8-27b",
    val autoClear: AutoClearOption = AutoClearOption.OFF,
    val scrollSmoothness: ScrollSmoothnessMode = ScrollSmoothnessMode.AUTO,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val myMood: MoodStatus = MoodStatus.NEED_CHAI,
    val myVibeNote: String = "Chai craving ☕",
    val myFunChatId: String = "",
    val friendMood: MoodStatus = MoodStatus.DRAMA,
    val soundEnabled: Boolean = true,
    val roomConfig: LiveRoomConfig = LiveRoomConfig(databaseUrl = com.example.AppConfig.DEFAULT_FIREBASE_RTDB_URL)
) {
    val activeAiApiKey: String
        get() = if (aiProvider == AiProvider.GROQ) groqApiKey else geminiApiKey

    val activeAiModelId: String
        get() = if (aiProvider == AiProvider.GROQ) groqModelId else geminiModelId
}

@Immutable
data class GhostwriterOption(val tone: String, val emoji: String, val text: String)

object MessageJsonCodec {

    fun encodeDoodle(strokes: List<DoodleStroke>): String {
        val arr = JSONArray()
        strokes.forEach { s ->
            val obj = JSONObject()
            obj.put("c", s.colorHex)
            obj.put("w", s.widthDp.toDouble())
            val pts = JSONArray()
            s.points.forEach { p ->
                val pair = JSONArray()
                pair.put((p.x.coerceIn(0f, 1f) * 1000f).toInt())
                pair.put((p.y.coerceIn(0f, 1f) * 1000f).toInt())
                pair.put(p.t)
                pts.put(pair)
            }
            obj.put("p", pts)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeDoodle(raw: String): List<DoodleStroke> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val color = obj.optLong("c", 0xFFFF5E7E)
                    val width = obj.optDouble("w", 6.0).toFloat()
                    val ptsArr = obj.optJSONArray("p") ?: JSONArray()
                    val points = buildList {
                        for (j in 0 until ptsArr.length()) {
                            val pair = ptsArr.getJSONArray(j)
                            add(
                                DoodlePoint(
                                    x = (pair.optInt(0, 0) / 1000f).coerceIn(0f, 1f),
                                    y = (pair.optInt(1, 0) / 1000f).coerceIn(0f, 1f),
                                    t = pair.optLong(2, j * 16L)
                                )
                            )
                        }
                    }
                    if (points.isNotEmpty()) add(DoodleStroke(color, width, points))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeMessage(msg: ChatMessage): JSONObject = JSONObject().apply {
        put("id", msg.id)
        put("sender", msg.sender.name)
        put("senderName", msg.senderName)
        if (msg.senderId.isNotBlank()) put("senderId", msg.senderId)
        put("text", msg.text)
        put("timestamp", msg.timestamp)
        if (msg.serverTimestamp > 0L) put("serverTs", msg.serverTimestamp)
        if (msg.firebaseKey.isNotBlank()) put("fbKey", msg.firebaseKey)
        if (msg.clientSeq > 0L) put("seq", msg.clientSeq)
        put("kind", msg.kind.name)
        put("effect", msg.effect.name)
        msg.replyToId?.let { put("replyToId", it) }
        msg.replyPreview?.let { put("replyPreview", it) }
        if (msg.reactions.isNotEmpty()) {
            val r = JSONObject()
            msg.reactions.forEach { (k, v) -> r.put(k, v) }
            put("reactions", r)
        }
        put("isPinned", msg.isPinned)
        msg.aiPersona?.let { put("aiPersona", it.name) }
        put("sentToLiveAi", msg.sentToLiveAi)
        msg.vibeType?.let { put("vibeType", it.name) }
        msg.soundType?.let { put("soundType", it.name) }
        if (msg.doodleStrokes.isNotEmpty()) {
            put("doodle", encodeDoodle(msg.doodleStrokes))
        }
        msg.wheelState?.let {
            put("wheel", JSONObject().apply {
                put("idx", it.selectedIndex)
                put("label", it.resultLabel)
                put("challenge", it.challengeText)
                put("spinCount", it.spinCount)
            })
        }
        msg.tttState?.let {
            put("ttt", JSONObject().apply {
                put("board", it.board)
                put("turn", it.turn)
                put("winner", it.winner)
                put("myMark", it.myMark)
            })
        }
        msg.likelyState?.let {
            put("likely", JSONObject().apply {
                put("prompt", it.prompt)
                put("myVote", it.myVote)
                put("friendVote", it.friendVote)
            })
        }
        msg.quizState?.let {
            put("quiz", JSONObject().apply {
                put("idx", it.currentIndex)
                put("myAns", JSONArray(it.myAnswers))
                put("friendAns", JSONArray(it.friendAnswers))
                put("done", it.completed)
                put("pct", it.matchPercent)
            })
        }
        msg.truthsState?.let {
            put("truths", JSONObject().apply {
                put("lines", JSONArray(it.statements))
                put("lie", it.lieIndex)
                put("guess", it.guessedIndex)
                put("author", it.authorLabel)
            })
        }
        msg.newsState?.let {
            put("news", JSONObject().apply {
                put("h", it.headline)
                put("s", it.subheadline)
                put("t", it.tag)
            })
        }
        msg.voiceNote?.let {
            put("voice", JSONObject().apply {
                put("b64", it.audioBase64)
                put("dur", it.durationMs)
                put("preset", it.preset.name)
            })
        }
        msg.pollState?.let {
            put("poll", JSONObject().apply {
                put("q", it.question)
                put("opts", JSONArray(it.options))
                val vObj = JSONObject()
                it.votesByOption.forEach { (k, v) -> vObj.put(k.toString(), v) }
                put("votes", vObj)
                put("my", it.myVoteIndex)
            })
        }
        msg.giftState?.let {
            put("gift", JSONObject().apply {
                put("title", it.title)
                put("msg", it.message)
                put("code", it.voucherCode)
                put("open", it.opened)
            })
        }
        msg.dedicationState?.let {
            put("ded", JSONObject().apply {
                put("t", it.title)
                put("a", it.artist)
                put("e", it.moodEmoji)
                put("n", it.note)
            })
        }
        msg.checklistState?.let { cl ->
            put("list", JSONObject().apply {
                put("t", cl.title)
                val itemsArr = JSONArray()
                cl.items.forEach { item ->
                    itemsArr.put(JSONObject().apply {
                        put("id", item.id)
                        put("txt", item.text)
                        put("chk", item.checked)
                    })
                }
                put("items", itemsArr)
            })
        }
        msg.truthDareState?.let {
            put("td", JSONObject().apply {
                put("c", it.category)
                put("p", it.prompt)
            })
        }
        msg.stickerState?.let {
            put("stk", JSONObject().apply {
                put("b64", it.base64Webp)
                put("cap", it.caption)
            })
        }
        msg.rpsState?.let {
            put("rps", JSONObject().apply {
                put("mp", it.myPick)
                put("fp", it.friendPick)
                put("ms", it.myScore)
                put("fs", it.friendScore)
                put("r", it.round)
            })
        }
        msg.decisionWheelState?.let {
            put("dwh", JSONObject().apply {
                put("t", it.title)
                put("opts", JSONArray(it.options))
                put("idx", it.selectedIndex)
                put("cnt", it.spinCount)
            })
        }
        msg.emojiGuessState?.let {
            put("egu", JSONObject().apply {
                put("c", it.clue)
                put("a", it.answer)
                put("lg", it.lastGuess)
                put("s", it.solved)
                put("att", it.attempts)
            })
        }
        msg.photoUri?.let { put("photoUri", it) }
        put("scratchRevealed", msg.scratchRevealed)
        if (msg.spoilerRevealed) put("spRev", true)
        if (msg.viewOnceOpenedAt > 0L) put("voOpen", msg.viewOnceOpenedAt)
        if (msg.viewOnceBurned) put("voBurn", true)
        if (msg.unlockAtMs > 0L) put("unlockAt", msg.unlockAtMs)
        put("status", msg.deliveryStatus.wireValue)
    }

    fun decodeMessage(obj: JSONObject): ChatMessage? = runCatching {
        val reactions = mutableMapOf<String, Int>()
        obj.optJSONObject("reactions")?.let { rObj ->
            val keys = rObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                reactions[k] = rObj.optInt(k, 1)
            }
        }
        val wheel = obj.optJSONObject("wheel")?.let {
            WheelState(
                selectedIndex = it.optInt("idx", -1),
                resultLabel = it.optString("label", ""),
                challengeText = it.optString("challenge", ""),
                spinCount = it.optInt("spinCount", 0)
            )
        }
        val ttt = obj.optJSONObject("ttt")?.let {
            TttState(
                board = it.optString("board", "         ").padEnd(9, ' ').take(9),
                turn = it.optString("turn", "X"),
                winner = it.optString("winner", ""),
                myMark = it.optString("myMark", "X")
            )
        }
        val likely = obj.optJSONObject("likely")?.let {
            LikelyState(
                prompt = it.optString("prompt", ""),
                myVote = it.optString("myVote", ""),
                friendVote = it.optString("friendVote", "")
            )
        }
        val quiz = obj.optJSONObject("quiz")?.let {
            val myArr = it.optJSONArray("myAns") ?: JSONArray()
            val frArr = it.optJSONArray("friendAns") ?: JSONArray()
            QuizState(
                currentIndex = it.optInt("idx", 0),
                myAnswers = List(myArr.length()) { i -> myArr.optInt(i, 0) },
                friendAnswers = List(frArr.length()) { i -> frArr.optInt(i, 0) },
                completed = it.optBoolean("done", false),
                matchPercent = it.optInt("pct", 0)
            )
        }
        val truths = obj.optJSONObject("truths")?.let {
            val arr = it.optJSONArray("lines") ?: JSONArray()
            TruthsState(
                statements = List(arr.length()) { i -> arr.optString(i, "") },
                lieIndex = it.optInt("lie", 0),
                guessedIndex = it.optInt("guess", -1),
                authorLabel = it.optString("author", "Friend")
            )
        }
        val news = obj.optJSONObject("news")?.let {
            NewsState(
                headline = it.optString("h", ""),
                subheadline = it.optString("s", ""),
                tag = it.optString("t", "EXCLUSIVE")
            )
        }
        val voice = obj.optJSONObject("voice")?.let {
            val b64 = it.optString("b64", "")
            if (b64.isBlank()) null else VoiceNoteState(
                audioBase64 = b64,
                durationMs = it.optLong("dur", 0L),
                preset = runCatching { VoicePreset.valueOf(it.optString("preset", "NORMAL")) }.getOrDefault(VoicePreset.NORMAL)
            )
        }
        val poll = obj.optJSONObject("poll")?.let {
            val optsArr = it.optJSONArray("opts") ?: JSONArray()
            val options = List(optsArr.length()) { i -> optsArr.optString(i, "") }
            val votes = mutableMapOf<Int, Int>()
            it.optJSONObject("votes")?.let { vObj ->
                val keys = vObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    k.toIntOrNull()?.let { idx -> votes[idx] = vObj.optInt(k, 0) }
                }
            }
            PollState(
                question = it.optString("q", ""),
                options = options,
                votesByOption = votes,
                myVoteIndex = it.optInt("my", -1)
            )
        }
        val gift = obj.optJSONObject("gift")?.let {
            GiftState(
                title = it.optString("title", "Surprise Gift"),
                message = it.optString("msg", ""),
                voucherCode = it.optString("code", ""),
                opened = it.optBoolean("open", false)
            )
        }
        val dedication = obj.optJSONObject("ded")?.let {
            DedicationState(
                title = it.optString("t", ""),
                artist = it.optString("a", ""),
                moodEmoji = it.optString("e", "🎵"),
                note = it.optString("n", "")
            )
        }
        val checklist = obj.optJSONObject("list")?.let { lObj ->
            val itemsArr = lObj.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until itemsArr.length()) {
                    val o = itemsArr.optJSONObject(i) ?: continue
                    add(ChecklistItem(o.optString("id", "i_$i"), o.optString("txt", ""), o.optBoolean("chk", false)))
                }
            }
            ChecklistState(title = lObj.optString("t", "Checklist"), items = items)
        }
        val truthDare = obj.optJSONObject("td")?.let {
            TruthDareCardState(
                category = it.optString("c", "TRUTH"),
                prompt = it.optString("p", "")
            )
        }
        val sticker = obj.optJSONObject("stk")?.let {
            val b64 = it.optString("b64", "")
            if (b64.isBlank()) null else StickerState(base64Webp = b64, caption = it.optString("cap", ""))
        }
        val rps = obj.optJSONObject("rps")?.let {
            RpsState(
                myPick = it.optString("mp", ""),
                friendPick = it.optString("fp", ""),
                myScore = it.optInt("ms", 0),
                friendScore = it.optInt("fs", 0),
                round = it.optInt("r", 1)
            )
        }
        val dwh = obj.optJSONObject("dwh")?.let {
            val arr = it.optJSONArray("opts") ?: JSONArray()
            DecisionWheelState(
                title = it.optString("t", "Decision Wheel"),
                options = List(arr.length()) { i -> arr.optString(i, "") }.filter { s -> s.isNotBlank() },
                selectedIndex = it.optInt("idx", -1),
                spinCount = it.optInt("cnt", 0)
            )
        }
        val egu = obj.optJSONObject("egu")?.let {
            EmojiGuessState(
                clue = it.optString("c", ""),
                answer = it.optString("a", ""),
                lastGuess = it.optString("lg", ""),
                solved = it.optBoolean("s", false),
                attempts = it.optInt("att", 0)
            )
        }
        val status = DeliveryStatus.fromWire(obj.optString("status", "")) ?: DeliveryStatus.SENT
        val voBurned = obj.optBoolean("voBurn", false)
        ChatMessage(
            id = obj.getString("id"),
            sender = runCatching { MessageSender.valueOf(obj.optString("sender", "ME")) }.getOrDefault(MessageSender.ME),
            senderName = obj.optString("senderName", "Friend"),
            senderId = obj.optString("senderId", ""),
            text = if (voBurned) "🔥 Secret vanished" else obj.optString("text", ""),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            serverTimestamp = obj.optLong("serverTs", 0L),
            firebaseKey = obj.optString("fbKey", ""),
            clientSeq = obj.optLong("seq", 0L),
            kind = runCatching { MessageKind.valueOf(obj.optString("kind", "TEXT")) }.getOrDefault(MessageKind.TEXT),
            effect = runCatching { MessageEffect.valueOf(obj.optString("effect", "NORMAL")) }.getOrDefault(MessageEffect.NORMAL),
            replyToId = obj.optString("replyToId", "").takeIf { it.isNotBlank() },
            replyPreview = obj.optString("replyPreview", "").takeIf { it.isNotBlank() },
            reactions = reactions,
            isPinned = obj.optBoolean("isPinned", false),
            aiPersona = obj.optString("aiPersona", "").takeIf { it.isNotBlank() }?.let {
                runCatching { AiPersona.valueOf(it) }.getOrNull()
            },
            sentToLiveAi = obj.optBoolean("sentToLiveAi", false),
            vibeType = obj.optString("vibeType", "").takeIf { it.isNotBlank() }?.let {
                runCatching { VibeType.valueOf(it) }.getOrNull()
            },
            soundType = obj.optString("soundType", "").takeIf { it.isNotBlank() }?.let {
                runCatching { SoundEffectType.valueOf(it) }.getOrNull()
            },
            doodleStrokes = obj.optString("doodle", "").takeIf { it.isNotBlank() }?.let(::decodeDoodle) ?: emptyList(),
            wheelState = wheel,
            tttState = ttt,
            likelyState = likely,
            quizState = quiz,
            truthsState = truths,
            newsState = news,
            voiceNote = voice,
            pollState = poll,
            giftState = gift,
            dedicationState = dedication,
            checklistState = checklist,
            truthDareState = truthDare,
            stickerState = sticker,
            rpsState = rps,
            decisionWheelState = dwh,
            emojiGuessState = egu,
            photoUri = obj.optString("photoUri", "").takeIf { it.isNotBlank() },
            scratchRevealed = obj.optBoolean("scratchRevealed", false),
            spoilerRevealed = obj.optBoolean("spRev", false),
            viewOnceOpenedAt = obj.optLong("voOpen", 0L),
            viewOnceBurned = voBurned,
            unlockAtMs = obj.optLong("unlockAt", 0L),
            deliveryStatus = if (status == DeliveryStatus.SENDING) DeliveryStatus.QUEUED else status
        )
    }.getOrNull()

    fun encodeThread(t: ChatThread): JSONObject = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("avatarEmoji", t.avatarEmoji)
        put("avatarColorIndex", t.avatarColorIndex)
        t.avatarPhotoPath?.let { put("avatarPhotoPath", it) }
        put("type", t.type.name)
        put("isPinned", t.isPinned)
        put("isMuted", t.isMuted)
        put("unreadCount", t.unreadCount)
        put("mood", t.mood.name)
        put("createdAt", t.createdAt)
        put("lastActivityAt", t.lastActivityAt)
        put("room", JSONObject().apply {
            put("enabled", t.roomConfig.enabled)
            put("dbUrl", t.roomConfig.databaseUrl)
            put("roomId", t.roomConfig.roomId)
            put("pass", t.roomConfig.passphrase)
            put("name", t.roomConfig.displayName)
            put("friendId", t.roomConfig.friendId)
        })
        put("stats", JSONObject().apply {
            put("xp", t.stats.xp)
            put("streak", t.stats.streakDays)
            put("day", t.stats.lastActiveDay)
            put("msgs", t.stats.messagesSent)
            put("games", t.stats.gamesPlayed)
            put("wins", t.stats.gamesWon)
            put("pet", t.stats.chatPet.name)
        })
    }

    fun decodeThread(obj: JSONObject): ChatThread? = runCatching {
        val roomObj = obj.optJSONObject("room")
        val statsObj = obj.optJSONObject("stats")
        ChatThread(
            id = obj.getString("id"),
            name = obj.optString("name", "Chat"),
            avatarEmoji = obj.optString("avatarEmoji", "💬"),
            avatarColorIndex = obj.optInt("avatarColorIndex", 0),
            avatarPhotoPath = obj.optString("avatarPhotoPath", "").takeIf { it.isNotBlank() },
            type = runCatching { ChatType.valueOf(obj.optString("type", "DEMO_BOT")) }.getOrDefault(ChatType.DEMO_BOT),
            isPinned = obj.optBoolean("isPinned", false),
            isMuted = obj.optBoolean("isMuted", false),
            unreadCount = obj.optInt("unreadCount", 0),
            mood = runCatching { MoodStatus.valueOf(obj.optString("mood", "NEED_CHAI")) }.getOrDefault(MoodStatus.NEED_CHAI),
            roomConfig = if (roomObj != null) LiveRoomConfig(
                enabled = roomObj.optBoolean("enabled", false),
                databaseUrl = roomObj.optString("dbUrl", ""),
                roomId = roomObj.optString("roomId", ""),
                passphrase = roomObj.optString("pass", ""),
                displayName = roomObj.optString("name", "").let { if (it.equals("You", ignoreCase = true)) "" else it },
                friendId = roomObj.optString("friendId", "")
            ) else LiveRoomConfig(),
            stats = if (statsObj != null) UserStats(
                xp = statsObj.optInt("xp", 45),
                streakDays = statsObj.optInt("streak", 1),
                lastActiveDay = statsObj.optLong("day", 0L),
                messagesSent = statsObj.optInt("msgs", 0),
                gamesPlayed = statsObj.optInt("games", 0),
                gamesWon = statsObj.optInt("wins", 0),
                chatPet = runCatching { ChatPetType.valueOf(statsObj.optString("pet", "CHAI_CUP")) }.getOrDefault(ChatPetType.CHAI_CUP)
            ) else UserStats(),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            lastActivityAt = obj.optLong("lastActivityAt", System.currentTimeMillis())
        )
    }.getOrNull()
}
