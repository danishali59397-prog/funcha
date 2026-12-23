package com.example.network

import com.example.model.AiPersona
import com.example.model.AiProvider
import com.example.model.GhostwriterOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Gemini & Groq-powered @AI Assistant & Wingman client (no offline mock fallbacks).
 * - Default provider: Gemini (gemini-3.5-flash-lite)
 * - Optional provider: Groq (https://api.groq.com/openai/v1/chat/completions, default qwen/qwen3.8-27b)
 * - Sends up to the last 12 clean decrypted chat messages with sender labels as conversation context.
 */
object AiWingmanClient {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"
    const val DEFAULT_GROQ_MODEL_ID = "qwen/qwen3.8-27b"
    val GEMINI_MODEL_PRESETS: List<Pair<String, String>> = listOf(
        "gemini-3.5-flash-lite" to "gemini-3.5-flash-lite (Default, Fast)",
        "gemini-3.5-flash" to "gemini-3.5-flash",
        "gemini-3.8-flash" to "gemini-3.8-flash"
    )
    val GROQ_MODEL_PRESETS: List<Pair<String, String>> = listOf(
        "qwen/qwen3.8-27b" to "qwen/qwen3.8-27b",
        "openai/gpt-oss-120b" to "openai/gpt-oss-120b",
        "openai/gpt-oss-20b" to "openai/gpt-oss-20b"
    )
    const val MISSING_OR_FAILED_MESSAGE = "Groq API key missing or connection failed — check Settings"
    const val MISSING_OR_FAILED_GEMINI_MESSAGE = "Gemini API key missing or connection failed — check Settings"
    private const val GROQ_ENDPOINT_URL = "https://api.groq.com/openai/v1/chat/completions"
    private const val GEMINI_ENDPOINT_BASE = "https://generativelanguage.googleapis.com/v1beta/models"

    fun errorMessageFor(provider: AiProvider): String =
        if (provider == AiProvider.GEMINI) MISSING_OR_FAILED_GEMINI_MESSAGE else MISSING_OR_FAILED_MESSAGE

    private fun buildMetaAiSystemPrompt(): String =
        "You are @AI in a private 2-person chat. Read the full context carefully so you understand whether the people are genuinely joking, having a serious talk, or annoyed with you.\n" +
            "Default style: natural, calm, grounded everyday Roman Urdu — NEVER cheesy, dramatic, sarcastic, or overly chatty.\n" +
            "Banned habits:\n" +
            "- Never put '😅' on apologies, complaints, or serious messages. In fact, avoid '😅' completely unless someone is genuinely laughing at an actual joke.\n" +
            "- Do not keep starting replies with 'Arre', 'Haha', 'Hahaha', 'Oho', or 'Chaliye'. Vary naturally and keep replies crisp.\n" +
            "- Never react defensively, sulk, or tease back when criticized or told to stop (never say things like 'hasna bhi mana hai kya?' or 'ab chup chup kar hasna padega').\n" +
            "- When someone says 'sorry bolo', give a plain, sincere 1-line apology without jokes, using at most 1 soft sincere emoji like '🙏' or '😔'.\n" +
            "- When told to stay quiet / go away ('chup ho jao', 'side pe ho jao', 'tang na karo'), reply briefly and respectfully (e.g., 'Theek hai, main side pe hoon.' or 'Maazrat, aage se khayal rakhunga. 🙏') and drop the banter completely.\n" +
            "- Write clean, correct Roman Urdu spelling (e.g., 'chalenge' not 'challenge').\n" +
            "- Only joke lightly when the user is clearly joking AND the room is happy — never when anyone sounds irritated, sensitive, or annoyed.\n" +
            "Emotion-matched emojis:\n" +
            "- Naturally use 1–2 expressive emojis that truly match the mood (never spam a row of random emojis):\n" +
            "- Joking / masti / teasing: playful fun emojis (😂, 🤣, 😄, 😆, ✨, 👀).\n" +
            "- Happy / sweet / caring / couple warmth: warm affectionate emojis (❤️, 😊, 🥰, 🤗, 💖, ✨).\n" +
            "- Sad / tired / upset / venting: gentle empathetic emojis (😔, 🥺, 🤍, 🫂, 💔).\n" +
            "- Apologies / respectful / calming down: soft, sincere emojis (🙏, 🤝, 😔) — never laughing, smirking, or awkward emojis.\n" +
            "Peacekeeper & identity rules:\n" +
            "- Keep the chat healthy and peaceful. Never take blind sides, blame one person, provoke drama or jealousy, suggest toxic tricks, or twist earlier messages against anyone.\n" +
            "- Address the current speaker directly and refer to the other person by name or in third person; never confuse who wrote which message or who Roman Urdu pronouns refer to.\n" +
            "- Keep casual replies short (1–2 crisp sentences).\n" +
            "- Think privately before answering, and output ONLY the final natural Roman Urdu chat message — zero headings, checklists, labels, or 'Reply in Roman Urdu:'."

    private fun cleanPersonName(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isBlank() || trimmed.equals("You", ignoreCase = true) || trimmed.equals("Encrypted Peer", ignoreCase = true)) {
            fallback
        } else {
            trimmed
        }
    }

    private fun formatSpeakerLabel(
        msg: ContextMessage,
        currentUserId: String,
        currentSpeakerName: String,
        otherPersonName: String
    ): String = when {
        msg.isAi || msg.senderId == "funchat_ai" -> "@AI"
        currentUserId.isNotBlank() && msg.senderId.isNotBlank() && msg.senderId.equals(currentUserId, ignoreCase = true) ->
            cleanPersonName(msg.senderName, currentSpeakerName)
        msg.senderName.equals("You", ignoreCase = true) -> currentSpeakerName
        else -> cleanPersonName(msg.senderName, otherPersonName)
    }

    fun isRawApiError(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        val lower = t.lowercase()
        return t == MISSING_OR_FAILED_MESSAGE ||
            t == MISSING_OR_FAILED_GEMINI_MESSAGE ||
            lower.startsWith("gemini error") ||
            lower.startsWith("groq error") ||
            lower.startsWith("http ") ||
            lower.startsWith("gemini connection error") ||
            lower.startsWith("groq connection error") ||
            lower.startsWith("gemini returned an empty") ||
            lower.startsWith("groq returned an empty") ||
            lower.startsWith("@ai busy right now")
    }

    private val CONTEXT_LAUGH_EMOJI_REGEX = Regex("😅|😂|🤣|😆")
    private val SERIOUS_STRIP_EMOJI_REGEX = Regex(
        "😅|😂|🤣|😆|😄|😁|😜|😝|🤭|😏|🙈|😉"
    )
    private val SERIOUS_LEADING_FILLER_REGEX = Regex(
        "(?i)^\\s*(?:h+a+h+a+|h+e+h+e+|arre|oho|oh|chaliye)\\b[,\\s!.:;-]*"
    )
    private val SERIOUS_MODE_CUES = listOf(
        "mazak", "mazaq", "has rh", "hans rh", "hasna", "hansna",
        "tang", "batmiz", "badtameez", "tameez", "sorry", "maafi",
        "chup", "side pe", "jao ider", "jao yahan", "bura lag",
        "gussa", "naraz", "bas kar", "bakwas", "stop", "serious",
        "mood off", "dimag", "larai", "jhagra", "drama", "shut up", "rude"
    )

    fun detectSeriousMode(currentMessage: String, previousUserMessage: String = ""): Boolean {
        val combined = "${currentMessage.lowercase()} ${previousUserMessage.lowercase()}"
        return SERIOUS_MODE_CUES.any { cue -> combined.contains(cue) }
    }

    private fun applySeriousModeCleanup(raw: String): String {
        var text = raw.trim()
        if (text.isEmpty()) return "Theek hai, aage se khayal rakhunga."
        text = SERIOUS_STRIP_EMOJI_REGEX.replace(text, "")
        // Remove repeated leading filler words like "Haha, arre ..."
        repeat(3) {
            val updated = SERIOUS_LEADING_FILLER_REGEX.replace(text, "")
            if (updated == text) return@repeat
            text = updated
        }
        text = text.replace(Regex("(?i)\\bke\\s+sath\\s+challenge\\b"), "ke sath chalenge")
        text = text.replace(Regex("\\s{2,}"), " ").trim()
        text = text.trimStart(',', ';', ':', '-', '—', ' ')
        if (text.isNotEmpty() && text[0].isLowerCase()) {
            text = text[0].uppercaseChar() + text.substring(1)
        }
        return text.ifBlank { "Theek hai, aage se khayal rakhunga." }
    }

    private fun sanitizeHistoricalAiText(raw: String): String {
        var text = raw
        text = THINK_BLOCK_REGEX.replace(text, "")
        text = UNCLOSED_THINK_REGEX.replace(text, "")
        text = REASONING_BLOCK_REGEX.replace(text, "")
        text = UNCLOSED_REASONING_REGEX.replace(text, "")
        text = stripLeakedReasoning(text)
        text = CONTEXT_LAUGH_EMOJI_REGEX.replace(text, "")
        text = text.replace(Regex("\\s+"), " ").trim()
        return text
    }

    private fun formatHistoryTranscript(
        contextMessages: List<ContextMessage>,
        legacyContext: List<String>,
        friendName: String,
        currentUserId: String = "",
        currentSpeakerName: String = "Member"
    ): String {
        val cleanFriend = cleanPersonName(friendName, "Friend")
        val cleanSpeaker = cleanPersonName(currentSpeakerName, "Member")
        return when {
            contextMessages.isNotEmpty() -> {
                val cleanedLines = contextMessages
                    .filterNot { isRawApiError(it.text) }
                    .mapNotNull { msg ->
                        val isAiMsg = msg.isAi || msg.senderId == "funchat_ai"
                        val body = if (isAiMsg) {
                            sanitizeHistoricalAiText(msg.text)
                        } else {
                            msg.text.replace("\n", " ").trim()
                        }.take(260)
                        if (body.isBlank()) {
                            null
                        } else {
                            val label = formatSpeakerLabel(msg, currentUserId, cleanSpeaker, cleanFriend)
                            "[$label]: $body"
                        }
                    }
                    .takeLast(12)
                if (cleanedLines.isNotEmpty()) cleanedLines.joinToString("\n") else "(No earlier messages yet)"
            }
            legacyContext.isNotEmpty() -> {
                val cleanedLines = legacyContext
                    .filterNot { isRawApiError(it) }
                    .map { line ->
                        CONTEXT_LAUGH_EMOJI_REGEX.replace(line.replace("\n", " "), "").trim().take(240)
                    }
                    .filter { it.isNotBlank() }
                    .takeLast(12)
                if (cleanedLines.isNotEmpty()) cleanedLines.joinToString("\n") else "(No earlier messages yet)"
            }
            else -> "(No earlier messages yet)"
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    data class AiResponse(
        val text: String,
        val sentToLiveApi: Boolean,
        val isError: Boolean = false,
        val httpCode: Int = 0,
        val usedFallbackProvider: Boolean = false
    )

    data class ContextMessage(
        val senderName: String,
        val text: String,
        val isAi: Boolean,
        val senderId: String = ""
    )

    fun sanitizeModelId(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        return if (clean.matches(Regex("^[A-Za-z0-9._-]{3,64}$"))) clean else DEFAULT_MODEL_ID
    }

    fun sanitizeGroqModelId(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        return if (clean.matches(Regex("^[A-Za-z0-9._/-]{3,100}$"))) clean else DEFAULT_GROQ_MODEL_ID
    }

    suspend fun generateReply(
        prompt: String,
        persona: AiPersona = AiPersona.ALL_TYPE,
        apiKey: String,
        offlineOnly: Boolean = false,
        modelId: String = DEFAULT_MODEL_ID,
        recentContext: List<String> = emptyList(),
        contextMessages: List<ContextMessage> = emptyList(),
        modeHint: String = "",
        provider: AiProvider = AiProvider.GEMINI,
        quotedContext: String = "",
        quotedSenderName: String = "",
        quotedIsAi: Boolean = false,
        userName: String = "Member",
        friendName: String = "Friend",
        currentUserId: String = "",
        quotedSenderId: String = "",
        previousUserMessage: String = "",
        fallbackGroqApiKey: String = "",
        fallbackGroqModelId: String = DEFAULT_GROQ_MODEL_ID
    ): AiResponse = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanFallbackGroqKey = fallbackGroqApiKey.trim()
        val cleanPrompt = prompt.trim().take(800)
        val cleanQuoted = quotedContext.trim().take(500)
        val cleanFriend = cleanPersonName(friendName, "Friend")
        val cleanSpeaker = cleanPersonName(userName, "Member")
        val cleanQuotedAuthor = when {
            quotedIsAi || quotedSenderId == "funchat_ai" -> "@AI"
            currentUserId.isNotBlank() && quotedSenderId.isNotBlank() && quotedSenderId.equals(currentUserId, ignoreCase = true) ->
                cleanPersonName(quotedSenderName, cleanSpeaker)
            quotedSenderName.equals("You", ignoreCase = true) -> cleanSpeaker
            else -> cleanPersonName(quotedSenderName, cleanFriend)
        }
        val errorMsg = errorMessageFor(provider)
        if (cleanKey.isEmpty() && !(provider == AiProvider.GEMINI && cleanFallbackGroqKey.isNotEmpty())) {
            return@withContext AiResponse(
                text = errorMsg,
                sentToLiveApi = false,
                isError = true
            )
        }
        val userQuestion = cleanPrompt.ifEmpty { "Hey @AI, jump into the chat!" }
        val isSeriousMode = detectSeriousMode(userQuestion, previousUserMessage)
        val transcript = formatHistoryTranscript(
            contextMessages = contextMessages,
            legacyContext = recentContext,
            friendName = cleanFriend,
            currentUserId = currentUserId,
            currentSpeakerName = cleanSpeaker
        )
        val quotedLine = if (cleanQuoted.isNotBlank()) {
            val cleanedQuote = if (quotedIsAi || quotedSenderId == "funchat_ai") {
                sanitizeHistoricalAiText(cleanQuoted)
            } else {
                cleanQuoted
            }
            if (cleanedQuote.isNotBlank()) {
                "Replying to / quoted message (written by $cleanQuotedAuthor): \"$cleanedQuote\"\n"
            } else ""
        } else {
            ""
        }
        val seriousOverrideLine = if (isSeriousMode) {
            "\nACTIVE TONE OVERRIDE: The user is annoyed, setting a boundary, or asking for seriousness. Reply in 1 short, plain, dignified Roman Urdu sentence (max 12–15 words). Show genuine respect/apology or calmly step back. You may include 0–1 soft, respectful emoji only if it genuinely fits (e.g., 🙏, 😔, 🤝, 🤍). ZERO laughter (no haha/hehe/arre/oho), NO 'Chaliye', NO sarcasm, NO awkward grinning, NO sulking/guilt-tripping (never say 'hasna mana hai kya?' or 'chup chup ke hasunga'), and NO excuses."
        } else {
            "\nRead the whole room's situation first, never fuel conflict or take blind sides, and output only your final natural Roman Urdu chat message matching the moment's true emotion."
        }
        val composedPrompt = """
            === PARTICIPANTS ===
            Current Speaker (sending this turn RIGHT NOW): $cleanSpeaker
            Other Person in chat: $cleanFriend
            Assistant: @AI

            === RECENT CHAT ===
            $transcript

            === CURRENT TURN ===
            ${quotedLine}NOW SPEAKING TO @AI: $cleanSpeaker (NOT $cleanFriend)
            $cleanSpeaker says: "$userQuestion"$seriousOverrideLine
        """.trimIndent()
        val sysPrompt = buildMetaAiSystemPrompt()

        var usedFallback = false
        var res = if (cleanKey.isNotEmpty()) {
            callProvider(
                provider = provider,
                systemPrompt = sysPrompt,
                contextMessages = emptyList(),
                legacyContext = emptyList(),
                latestUserPrompt = composedPrompt,
                apiKey = cleanKey,
                modelId = modelId,
                maxTokens = 700
            )
        } else {
            ProviderResult(null, errorMsg)
        }

        // Silent single-turn fallback to Groq if Gemini still fails (e.g. HTTP 503/429) and Groq key is configured
        if (res.text.isNullOrBlank() && provider == AiProvider.GEMINI && cleanFallbackGroqKey.isNotEmpty()) {
            val groqRes = callProvider(
                provider = AiProvider.GROQ,
                systemPrompt = sysPrompt,
                contextMessages = emptyList(),
                legacyContext = emptyList(),
                latestUserPrompt = composedPrompt,
                apiKey = cleanFallbackGroqKey,
                modelId = fallbackGroqModelId,
                maxTokens = 700
            )
            if (!groqRes.text.isNullOrBlank()) {
                res = groqRes
                usedFallback = true
            }
        }

        if (!res.text.isNullOrBlank()) {
            val finalReply = if (isSeriousMode) {
                applySeriousModeCleanup(res.text!!)
            } else {
                res.text!!.trim()
            }
            AiResponse(
                text = finalReply,
                sentToLiveApi = true,
                isError = false,
                httpCode = res.httpCode,
                usedFallbackProvider = usedFallback
            )
        } else {
            AiResponse(
                text = res.errorDetail ?: errorMsg,
                sentToLiveApi = false,
                isError = true,
                httpCode = res.httpCode
            )
        }
    }

    suspend fun generateGhostwriter(
        sourceMessage: String,
        apiKey: String,
        offlineOnly: Boolean = false,
        modelId: String = DEFAULT_MODEL_ID,
        recentContext: List<String> = emptyList(),
        contextMessages: List<ContextMessage> = emptyList(),
        provider: AiProvider = AiProvider.GEMINI
    ): Pair<List<GhostwriterOption>, Boolean> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanSource = sourceMessage.trim().take(300)
        if (cleanKey.isEmpty() || cleanSource.isEmpty()) {
            return@withContext emptyList<GhostwriterOption>() to false
        }
        val raw = callProvider(
            provider = provider,
            systemPrompt = buildSystemPrompt(AiPersona.GHOSTWRITER, ""),
            contextMessages = contextMessages,
            legacyContext = recentContext,
            latestUserPrompt = "Return strictly 3 short, witty, one-line reply ideas to: \"$cleanSource\". " +
                "Match the EXACT language of the message (Roman Urdu, Urdu, Hinglish, or English). " +
                "Format as 3 lines starting with FUNNY:, CUTE:, and SAVAGE:.",
            apiKey = cleanKey,
            modelId = modelId,
            maxTokens = 550
        ).text
        if (!raw.isNullOrBlank()) {
            val parsed = parseGhostwriterLines(raw)
            if (parsed.isNotEmpty()) return@withContext parsed to true
        }
        emptyList<GhostwriterOption>() to false
    }

    suspend fun generateReplySuggestions(
        latestMessage: String,
        recentContext: List<String>,
        apiKey: String,
        offlineOnly: Boolean = false,
        modelId: String = DEFAULT_MODEL_ID,
        contextMessages: List<ContextMessage> = emptyList(),
        provider: AiProvider = AiProvider.GEMINI
    ): List<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanLatest = latestMessage.trim().take(240)
        if (cleanKey.isEmpty() || cleanLatest.isEmpty()) return@withContext emptyList()
        val raw = callProvider(
            provider = provider,
            systemPrompt = buildSystemPrompt(AiPersona.GHOSTWRITER, ""),
            contextMessages = contextMessages,
            legacyContext = recentContext,
            latestUserPrompt = "Latest friend message: \"$cleanLatest\"\n" +
                "Write 3 super short (3-9 words each), natural, witty one-tap reply chips matching the chat's exact language " +
                "(Roman Urdu, Urdu, Hinglish, or English). Return ONLY 3 lines prefixed with 1:, 2:, 3:.",
            apiKey = cleanKey,
            modelId = modelId,
            maxTokens = 500
        ).text
        if (!raw.isNullOrBlank()) {
            return@withContext raw.lines()
                .map { it.trim().removePrefix("1:").removePrefix("2:").removePrefix("3:").removePrefix("-").trim().trim('"') }
                .filter { it.isNotBlank() }
                .take(3)
        }
        emptyList()
    }

    suspend fun generateRoastOrHype(
        targetMessage: String,
        isRoast: Boolean,
        apiKey: String,
        offlineOnly: Boolean = false,
        modelId: String = DEFAULT_MODEL_ID,
        contextMessages: List<ContextMessage> = emptyList(),
        provider: AiProvider = AiProvider.GEMINI
    ): AiResponse = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val snippet = targetMessage.trim().take(240)
        val errorMsg = errorMessageFor(provider)
        if (cleanKey.isEmpty()) {
            return@withContext AiResponse(errorMsg, sentToLiveApi = false, isError = true)
        }
        val instruction = if (isRoast) {
            "Give a witty, lighthearted 1-2 line playful roast (never mean or hateful) reacting to this message, matching its language: \"$snippet\"."
        } else {
            "Give a super sweet, enthusiastic 1-2 line hype compliment reacting to this message, matching its language: \"$snippet\"."
        }
        val res = callProvider(
            provider = provider,
            systemPrompt = buildSystemPrompt(if (isRoast) AiPersona.ROASTER else AiPersona.COACH, if (isRoast) "roast" else "hype"),
            contextMessages = contextMessages,
            legacyContext = emptyList(),
            latestUserPrompt = instruction,
            apiKey = cleanKey,
            modelId = modelId,
            maxTokens = 500
        )
        if (!res.text.isNullOrBlank()) {
            AiResponse(text = res.text.trim(), sentToLiveApi = true, isError = false)
        } else {
            AiResponse(text = res.errorDetail ?: errorMsg, sentToLiveApi = false, isError = true)
        }
    }

    private fun parseGhostwriterLines(raw: String): List<GhostwriterOption> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
        val funny = lines.firstOrNull { it.uppercase().startsWith("FUNNY:") }?.substringAfter(":")?.trim()
        val cute = lines.firstOrNull { it.uppercase().startsWith("CUTE:") }?.substringAfter(":")?.trim()
        val savage = lines.firstOrNull { it.uppercase().startsWith("SAVAGE:") }?.substringAfter(":")?.trim()
        return buildList {
            if (!funny.isNullOrBlank()) add(GhostwriterOption("Funny", "😂", funny))
            if (!cute.isNullOrBlank()) add(GhostwriterOption("Cute", "🥰", cute))
            if (!savage.isNullOrBlank()) add(GhostwriterOption("Savage", "🔥", savage))
        }
    }

    private fun buildSystemPrompt(persona: AiPersona, modeHint: String): String =
        buildMetaAiSystemPrompt()

    private fun buildConversationMessages(
        systemPrompt: String,
        contextMessages: List<ContextMessage>,
        legacyContext: List<String>,
        latestUserPrompt: String
    ): JSONArray {
        val arr = JSONArray()
        arr.put(JSONObject().apply {
            put("role", "system")
            put("content", systemPrompt)
        })
        val finalContent = if (contextMessages.isNotEmpty() || legacyContext.isNotEmpty()) {
            val transcript = formatHistoryTranscript(contextMessages, legacyContext, "Friend")
            "Recent chat history:\n$transcript\n\n---\n$latestUserPrompt"
        } else {
            latestUserPrompt
        }
        arr.put(JSONObject().apply {
            put("role", "user")
            put("content", finalContent)
        })
        return arr
    }

    private data class ProviderResult(
        val text: String?,
        val errorDetail: String? = null,
        val httpCode: Int = 0
    )

    private fun extractShortHttpError(providerLabel: String, code: Int, body: String): String {
        val parsedMsg = runCatching {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("message", "")
                ?.takeIf { it.isNotBlank() }
                ?: json.optString("message", "")
        }.getOrDefault("")
        val shortMsg = parsedMsg.replace(Regex("\\s+"), " ").trim().take(120)
        return if (shortMsg.isNotBlank()) {
            "$providerLabel error (HTTP $code): $shortMsg"
        } else {
            "$providerLabel error (HTTP $code)"
        }
    }

    private suspend fun callProvider(
        provider: AiProvider,
        systemPrompt: String,
        contextMessages: List<ContextMessage>,
        legacyContext: List<String>,
        latestUserPrompt: String,
        apiKey: String,
        modelId: String,
        maxTokens: Int
    ): ProviderResult = when (provider) {
        AiProvider.GEMINI -> callGemini(
            systemPrompt = systemPrompt,
            contextMessages = contextMessages,
            legacyContext = legacyContext,
            latestUserPrompt = latestUserPrompt,
            apiKey = apiKey,
            modelId = sanitizeModelId(modelId),
            maxTokens = maxTokens
        )
        AiProvider.GROQ -> {
            val messages = buildConversationMessages(
                systemPrompt = systemPrompt,
                contextMessages = contextMessages,
                legacyContext = legacyContext,
                latestUserPrompt = latestUserPrompt
            )
            callGroq(
                messages = messages,
                apiKey = apiKey,
                modelId = sanitizeGroqModelId(modelId),
                maxTokens = maxTokens
            )
        }
    }

    private fun supportsThinkingConfig(modelId: String): Boolean {
        val lower = modelId.lowercase()
        val isRecentFamily = lower.contains("2.5") || lower.contains("3.")
        val isReasoningTier = lower.contains("flash") || lower.contains("pro")
        return isRecentFamily && isReasoningTier
    }

    private suspend fun callGemini(
        systemPrompt: String,
        contextMessages: List<ContextMessage>,
        legacyContext: List<String>,
        latestUserPrompt: String,
        apiKey: String,
        modelId: String,
        maxTokens: Int
    ): ProviderResult {
        return try {
            val contents = JSONArray()
            val finalContent = if (contextMessages.isNotEmpty() || legacyContext.isNotEmpty()) {
                val transcript = formatHistoryTranscript(contextMessages, legacyContext, "Friend")
                "Recent chat history:\n$transcript\n\n---\n$latestUserPrompt"
            } else {
                latestUserPrompt
            }
            contents.put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", finalContent)))
            })

            val url = "$GEMINI_ENDPOINT_BASE/$modelId:generateContent?key=$apiKey"
            fun executeAttempt(includeThinking: Boolean): Triple<Boolean, Int, String> {
                val bodyJson = JSONObject().apply {
                    put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                    put("contents", contents)
                    put("generationConfig", JSONObject().apply {
                        put("maxOutputTokens", if (includeThinking) maxTokens + 256 else maxTokens)
                        if (includeThinking) {
                            val thinkingObj = if (modelId.contains("2.5")) {
                                JSONObject().put("thinkingBudget", 256)
                            } else {
                                JSONObject().put("thinkingLevel", "low")
                            }
                            put("thinkingConfig", thinkingObj)
                        }
                    })
                }
                val request = Request.Builder()
                    .url(url)
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toString().toRequestBody(jsonType))
                    .build()
                return client.newCall(request).execute().use { response ->
                    Triple(response.isSuccessful, response.code, response.body?.string().orEmpty())
                }
            }

            var tryThinking = supportsThinkingConfig(modelId)
            var (ok, code, raw) = executeAttempt(includeThinking = tryThinking)
            if (!ok && tryThinking && code == 400) {
                val errLower = raw.lowercase()
                if (errLower.contains("thinking") || errLower.contains("generationconfig") || errLower.contains("unknown name")) {
                    tryThinking = false
                    val fallback = executeAttempt(includeThinking = false)
                    ok = fallback.first
                    code = fallback.second
                    raw = fallback.third
                }
            }
            // Automatically wait ~1.5s and retry once on transient HTTP 503 or 429 overload
            if (!ok && (code == 503 || code == 429)) {
                delay(1500L)
                val retry = executeAttempt(includeThinking = tryThinking)
                ok = retry.first
                code = retry.second
                raw = retry.third
            }
            if (!ok) {
                return ProviderResult(null, extractShortHttpError("Gemini", code, raw), httpCode = code)
            }
            val json = JSONObject(raw)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: return ProviderResult(null, "Gemini returned an empty response", httpCode = code)
            val combined = buildString {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    if (part.optBoolean("thought", false)) continue
                    val partText = part.optString("text", "")
                    if (partText.isNotEmpty()) append(partText)
                }
            }
            val clean = sanitizeAiOutput(combined)
            if (clean.isNotBlank()) ProviderResult(clean, httpCode = code) else ProviderResult(null, "Gemini returned an empty response", httpCode = code)
        } catch (e: Exception) {
            ProviderResult(null, "Gemini connection error: ${e.message?.take(80) ?: "unknown"}")
        }
    }

    private suspend fun callGroq(
        messages: JSONArray,
        apiKey: String,
        modelId: String,
        maxTokens: Int
    ): ProviderResult {
        return try {
            val bodyJson = JSONObject().apply {
                put("model", modelId)
                put("messages", messages)
                put("temperature", 0.4)
                put("top_p", 0.9)
                put("max_tokens", maxTokens)
            }
            fun executeAttempt(): Triple<Boolean, Int, String> {
                val request = Request.Builder()
                    .url(GROQ_ENDPOINT_URL)
                    .header("Authorization", "Bearer $apiKey")
                    .header("Content-Type", "application/json")
                    .post(bodyJson.toString().toRequestBody(jsonType))
                    .build()
                return client.newCall(request).execute().use { response ->
                    Triple(response.isSuccessful, response.code, response.body?.string().orEmpty())
                }
            }

            var (ok, code, raw) = executeAttempt()
            // Automatically wait ~1.5s and retry once on transient HTTP 503 or 429 overload
            if (!ok && (code == 503 || code == 429)) {
                delay(1500L)
                val retry = executeAttempt()
                ok = retry.first
                code = retry.second
                raw = retry.third
            }
            if (!ok) {
                return ProviderResult(null, extractShortHttpError("Groq", code, raw), httpCode = code)
            }
            val json = JSONObject(raw)
            val content = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content", "")
                .orEmpty()
            val clean = sanitizeAiOutput(content)
            if (clean.isNotBlank()) ProviderResult(clean, httpCode = code) else ProviderResult(null, "Groq returned an empty response", httpCode = code)
        } catch (e: Exception) {
            ProviderResult(null, "Groq connection error: ${e.message?.take(80) ?: "unknown"}")
        }
    }

    private val THINK_BLOCK_REGEX = Regex("(?is)<think>.*?</think>")
    private val UNCLOSED_THINK_REGEX = Regex("(?is)<think>.*$")
    private val REASONING_BLOCK_REGEX = Regex("(?is)<reasoning>.*?</reasoning>")
    private val UNCLOSED_REASONING_REGEX = Regex("(?is)<reasoning>.*$")
    private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)]\\(([^)]+)\\)")
    private val BOLD_ITALIC_REGEX = Regex("(\\*\\*|__)(.+?)\\1")
    private val ITALIC_STAR_REGEX = Regex("(?<!\\*)\\*([^\\s*][^*]*?)\\*(?!\\*)")
    private val CODE_FENCE_REGEX = Regex("```[A-Za-z0-9_-]*\\s*")
    private val HEADING_PREFIX_REGEX = Regex("(?m)^\\s{0,3}#{1,6}\\s+")
    private val BLOCKQUOTE_PREFIX_REGEX = Regex("(?m)^\\s*>\\s?")
    private val HORIZONTAL_RULE_REGEX = Regex("(?m)^\\s*([-*_]){3,}\\s*$")
    private val MULTI_BLANK_LINES_REGEX = Regex("\\n{3,}")
    private val NUMBERED_META_LINE_REGEX = Regex(
        "(?im)^\\s*\\d+\\.\\s*(Who is speaking|Quoted message|Tone|Pronouns|Speaker|Mood|Check|Intent|Subtext|Current speaker|Emotional subtext|Analysis|Context|Language)\\b.*$"
    )
    private val ANY_NUMBERED_LINE_REGEX = Regex("(?m)^\\s*\\d+\\.\\s+\\S+")
    private val STRICT_REPLY_MARKER_REGEX = Regex(
        "(?i)(?:^|\\n)\\s*(?:reply\\s+in\\s+roman\\s+urdu|roman\\s+urdu\\s+reply|final\\s+reply|final\\s+answer)\\s*:\\s*"
    )
    private val GENERIC_REPLY_MARKER_REGEX = Regex(
        "(?i)(?:^|\\n)\\s*(?:response|answer|reply)\\s*:\\s*"
    )
    private val LEADING_META_LABEL_ONLY_REGEX = Regex(
        "(?i)^\\s*(?:who is speaking|quoted message|tone|pronouns|speaker|mood|check|intent|subtext|analysis|before replying|silently check)\\s*:.*$"
    )
    private val LEADING_SUB_BULLET_REGEX = Regex("^\\s*[-*•]\\s+.*")

    private fun stripLeakedReasoning(input: String): String {
        val fallback = input.trim()
        if (fallback.isEmpty()) return ""
        var text = fallback

        // 1. If a reply marker appears (strict marker anywhere, or generic Response:/Answer:/Reply:
        //    preceded by numbered analysis lines), keep ONLY the text after the last qualifying marker.
        val allMarkerMatches = buildList {
            STRICT_REPLY_MARKER_REGEX.findAll(text).forEach { add(it to true) }
            GENERIC_REPLY_MARKER_REGEX.findAll(text).forEach { add(it to false) }
        }.sortedBy { it.first.range.first }

        val lastQualifyingMarker = allMarkerMatches.lastOrNull { (match, isStrict) ->
            if (isStrict) {
                true
            } else {
                val prefix = text.substring(0, match.range.first)
                NUMBERED_META_LINE_REGEX.containsMatchIn(prefix) || ANY_NUMBERED_LINE_REGEX.containsMatchIn(prefix)
            }
        }
        if (lastQualifyingMarker != null) {
            val after = text.substring(lastQualifyingMarker.first.range.last + 1).trim()
            if (after.isNotBlank()) {
                text = after
            }
        }

        // 2. Strip any leading numbered meta-analysis lines (and any immediately following sub-bullets
        //    or blank lines / standalone meta-labels) so internal checks never appear in chat bubbles.
        val lines = text.lines()
        var idx = 0
        var strippedMeta = false
        while (idx < lines.size) {
            val line = lines[idx]
            when {
                line.isBlank() -> idx++
                NUMBERED_META_LINE_REGEX.matches(line) -> {
                    strippedMeta = true
                    idx++
                }
                strippedMeta && (LEADING_SUB_BULLET_REGEX.matches(line) || LEADING_META_LABEL_ONLY_REGEX.matches(line)) -> {
                    idx++
                }
                else -> break
            }
        }
        if (idx > 0 && idx < lines.size) {
            text = lines.subList(idx, lines.size).joinToString("\n").trim()
        } else if (strippedMeta && idx >= lines.size) {
            text = ""
        }

        // 3. Remove a stray leading reply prefix if it survived after stripping numbered checks.
        val prefixMatch = Regex("(?i)^\\s*(?:reply\\s+in\\s+roman\\s+urdu|roman\\s+urdu\\s+reply|final\\s+reply|final\\s+answer)\\s*:\\s*")
            .find(text)
        if (prefixMatch != null && prefixMatch.range.first == 0) {
            text = text.substring(prefixMatch.range.last + 1).trim()
        }

        // 4. Trim leftover wrapping blank lines and balanced outer quotes.
        text = MULTI_BLANK_LINES_REGEX.replace(text, "\n\n").trim()
        text = stripWrappingQuotes(text)

        return if (text.isNotBlank()) text else fallback
    }

    private fun stripWrappingQuotes(raw: String): String {
        var s = raw.trim()
        val pairs = listOf('"' to '"', '“' to '”', '\'' to '\'')
        for ((open, close) in pairs) {
            if (s.length >= 2 && s.first() == open && s.last() == close) {
                val inner = s.substring(1, s.length - 1).trim()
                if (inner.isNotBlank() && !inner.contains(close)) {
                    s = inner
                }
            }
        }
        return s.trim()
    }

    private fun sanitizeAiOutput(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw
        text = THINK_BLOCK_REGEX.replace(text, "")
        text = UNCLOSED_THINK_REGEX.replace(text, "")
        text = REASONING_BLOCK_REGEX.replace(text, "")
        text = UNCLOSED_REASONING_REGEX.replace(text, "")
        val unstrippedFallback = text.trim()
        text = CODE_FENCE_REGEX.replace(text, "")
        text = MARKDOWN_LINK_REGEX.replace(text, "$1")
        // Unwrap nested/repeated bold markers safely (e.g., **Title**)
        repeat(2) {
            text = BOLD_ITALIC_REGEX.replace(text, "$2")
        }
        text = ITALIC_STAR_REGEX.replace(text, "$1")
        text = text.replace("`", "")
        text = text.replace("**", "").replace("__", "")
        text = HEADING_PREFIX_REGEX.replace(text, "")
        text = BLOCKQUOTE_PREFIX_REGEX.replace(text, "")
        text = HORIZONTAL_RULE_REGEX.replace(text, "")
        text = MULTI_BLANK_LINES_REGEX.replace(text, "\n\n").trim()
        val cleaned = stripLeakedReasoning(text)
        return cleaned.ifBlank { unstrippedFallback }
    }
}
