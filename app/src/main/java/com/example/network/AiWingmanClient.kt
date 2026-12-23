package com.example.network

import com.example.model.AiPersona
import com.example.model.AiProvider
import com.example.model.GhostwriterOption
import kotlinx.coroutines.Dispatchers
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
 * - Sends the last 10 decrypted chat messages with sender labels as conversation context.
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
        "You are @AI in a 2-person chat between two DIFFERENT humans. " +
            "Before replying, silently think through 4 checks:\n" +
            "1. Who is speaking to @AI RIGHT NOW (`NOW SPEAKING TO @AI`)?\n" +
            "2. If replying to a quoted message, who actually wrote that quoted message?\n" +
            "3. What is the real topic and emotional tone of the recent chat (joking, teasing, sarcasm, venting, or serious)?\n" +
            "4. Who do Roman Urdu pronouns like 'ye', 'wo', 'iska', 'uska', 'sahi bol rahi/raha' refer to?\n" +
            "Only after understanding all 4, give a sharp, natural, context-accurate reply in Roman Urdu (matching the user's language/script). " +
            "Address the current speaker directly and refer to the other person by name or in third person; NEVER assume the new speaker holds the previous speaker's opinion. " +
            "Think like Instagram's Meta AI—smart, observant, playful when joking, thoughtful and honest when serious. " +
            "Keep replies concise (1–3 crisp sentences unless asked for detail), with zero weird filler or poetry."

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
            contextMessages.isNotEmpty() -> contextMessages.takeLast(20).joinToString("\n") { msg ->
                val label = formatSpeakerLabel(msg, currentUserId, cleanSpeaker, cleanFriend)
                val body = msg.text.replace("\n", " ").trim().take(260)
                "[$label]: $body"
            }
            legacyContext.isNotEmpty() -> legacyContext.takeLast(20).joinToString("\n") { line ->
                line.replace("\n", " ").trim().take(240)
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

    data class AiResponse(val text: String, val sentToLiveApi: Boolean, val isError: Boolean = false)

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
        quotedSenderId: String = ""
    ): AiResponse = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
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
        if (cleanKey.isEmpty()) {
            return@withContext AiResponse(
                text = errorMsg,
                sentToLiveApi = false,
                isError = true
            )
        }
        val userQuestion = cleanPrompt.ifEmpty { "Hey @AI, jump into the chat!" }
        val transcript = formatHistoryTranscript(
            contextMessages = contextMessages,
            legacyContext = recentContext,
            friendName = cleanFriend,
            currentUserId = currentUserId,
            currentSpeakerName = cleanSpeaker
        )
        val quotedLine = if (cleanQuoted.isNotBlank()) {
            "Replying to / quoted message (written by $cleanQuotedAuthor): \"$cleanQuoted\"\n"
        } else {
            ""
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
            $cleanSpeaker says: "$userQuestion"
        """.trimIndent()
        val sysPrompt = buildMetaAiSystemPrompt()
        val res = callProvider(
            provider = provider,
            systemPrompt = sysPrompt,
            contextMessages = emptyList(),
            legacyContext = emptyList(),
            latestUserPrompt = composedPrompt,
            apiKey = cleanKey,
            modelId = modelId,
            maxTokens = 700
        )
        if (!res.text.isNullOrBlank()) {
            AiResponse(text = res.text.trim(), sentToLiveApi = true, isError = false)
        } else {
            AiResponse(text = res.errorDetail ?: errorMsg, sentToLiveApi = false, isError = true)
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

    private data class ProviderResult(val text: String?, val errorDetail: String? = null)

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

    private fun callProvider(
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

    private fun callGemini(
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

            val tryThinking = supportsThinkingConfig(modelId)
            var (ok, code, raw) = executeAttempt(includeThinking = tryThinking)
            if (!ok && tryThinking && code == 400) {
                val errLower = raw.lowercase()
                if (errLower.contains("thinking") || errLower.contains("generationconfig") || errLower.contains("unknown name")) {
                    val fallback = executeAttempt(includeThinking = false)
                    ok = fallback.first
                    code = fallback.second
                    raw = fallback.third
                }
            }
            if (!ok) {
                return ProviderResult(null, extractShortHttpError("Gemini", code, raw))
            }
            val json = JSONObject(raw)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?: return ProviderResult(null, "Gemini returned an empty response")
            val combined = buildString {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    if (part.optBoolean("thought", false)) continue
                    val partText = part.optString("text", "")
                    if (partText.isNotEmpty()) append(partText)
                }
            }
            val clean = sanitizeAiOutput(combined)
            if (clean.isNotBlank()) ProviderResult(clean) else ProviderResult(null, "Gemini returned an empty response")
        } catch (e: Exception) {
            ProviderResult(null, "Gemini connection error: ${e.message?.take(80) ?: "unknown"}")
        }
    }

    private fun callGroq(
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
            val request = Request.Builder()
                .url(GROQ_ENDPOINT_URL)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonType))
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return ProviderResult(null, extractShortHttpError("Groq", response.code, raw))
                }
                val json = JSONObject(raw)
                val content = json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content", "")
                    .orEmpty()
                val clean = sanitizeAiOutput(content)
                if (clean.isNotBlank()) ProviderResult(clean) else ProviderResult(null, "Groq returned an empty response")
            }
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

    private fun sanitizeAiOutput(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw
        text = THINK_BLOCK_REGEX.replace(text, "")
        text = UNCLOSED_THINK_REGEX.replace(text, "")
        text = REASONING_BLOCK_REGEX.replace(text, "")
        text = UNCLOSED_REASONING_REGEX.replace(text, "")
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
        text = MULTI_BLANK_LINES_REGEX.replace(text, "\n\n")
        return text.trim()
    }
}
