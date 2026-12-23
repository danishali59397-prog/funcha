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
 * Groq-powered @AI Assistant & Wingman client (no offline mock fallbacks).
 * - Endpoint: https://api.groq.com/openai/v1/chat/completions
 * - Default model: openai/gpt-oss-120b (editable in Settings, supports '/', '-', '.', numbers).
 * - Sends the last 10-15 decrypted chat messages with sender names as conversation context.
 */
object AiWingmanClient {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"
    const val DEFAULT_GROQ_MODEL_ID = "openai/gpt-oss-120b"
    const val MISSING_OR_FAILED_MESSAGE = "Groq API key missing or connection failed — check Settings"
    const val MISSING_OR_FAILED_GEMINI_MESSAGE = "Gemini API key missing or connection failed — check Settings"
    private const val GROQ_ENDPOINT_URL = "https://api.groq.com/openai/v1/chat/completions"
    private const val GEMINI_ENDPOINT_BASE = "https://generativelanguage.googleapis.com/v1beta/models"

    fun errorMessageFor(provider: AiProvider): String =
        if (provider == AiProvider.GEMINI) MISSING_OR_FAILED_GEMINI_MESSAGE else MISSING_OR_FAILED_MESSAGE

    private const val META_AI_SYSTEM_PROMPT =
        "You are @AI, a warm, witty, natural, friendly, and engaging AI companion inside FunChat—just like Instagram's friendly Meta AI. " +
            "Automatically match the user's language (Roman Urdu, Urdu, or English) and vibe: funny when joking, genuinely helpful when asked for advice, " +
            "poetic when asked for shayari, and supportive when chatting casually. " +
            "Keep replies short, natural, and conversational with tasteful emojis—never robotic or essay-style. " +
            "Reference the recent chat naturally when helpful. " +
            "Output ONLY your final plain-text reply: never include <think> tags, reasoning notes, meta-commentary, or markdown formatting like **bold**, headings, or backticks."

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    data class AiResponse(val text: String, val sentToLiveApi: Boolean, val isError: Boolean = false)

    data class ContextMessage(val senderName: String, val text: String, val isAi: Boolean)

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
        persona: AiPersona,
        apiKey: String,
        offlineOnly: Boolean = false,
        modelId: String = DEFAULT_GROQ_MODEL_ID,
        recentContext: List<String> = emptyList(),
        contextMessages: List<ContextMessage> = emptyList(),
        modeHint: String = "",
        provider: AiProvider = AiProvider.GROQ,
        quotedContext: String = ""
    ): AiResponse = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanPrompt = prompt.trim().take(800)
        val cleanQuoted = quotedContext.trim().take(500)
        val errorMsg = errorMessageFor(provider)
        if (cleanKey.isEmpty()) {
            return@withContext AiResponse(
                text = errorMsg,
                sentToLiveApi = false,
                isError = true
            )
        }
        val composedPrompt = buildString {
            if (cleanQuoted.isNotBlank()) {
                append("The user is specifically replying to this earlier message from you (@AI): \"")
                append(cleanQuoted)
                append("\". Address it directly and naturally.\n\n")
            }
            append(cleanPrompt.ifEmpty { "Hey @AI, jump into the chat!" })
        }
        val sysPrompt = buildSystemPrompt(persona, modeHint)
        val live = callProvider(
            provider = provider,
            systemPrompt = sysPrompt,
            contextMessages = contextMessages,
            legacyContext = recentContext,
            latestUserPrompt = composedPrompt,
            apiKey = cleanKey,
            modelId = modelId,
            maxTokens = 700
        )
        if (!live.isNullOrBlank()) {
            AiResponse(text = live.trim(), sentToLiveApi = true, isError = false)
        } else {
            AiResponse(text = errorMsg, sentToLiveApi = false, isError = true)
        }
    }

    suspend fun generateGhostwriter(
        sourceMessage: String,
        apiKey: String,
        offlineOnly: Boolean = false,
        modelId: String = DEFAULT_GROQ_MODEL_ID,
        recentContext: List<String> = emptyList(),
        contextMessages: List<ContextMessage> = emptyList(),
        provider: AiProvider = AiProvider.GROQ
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
        )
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
        modelId: String = DEFAULT_GROQ_MODEL_ID,
        contextMessages: List<ContextMessage> = emptyList(),
        provider: AiProvider = AiProvider.GROQ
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
        )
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
        modelId: String = DEFAULT_GROQ_MODEL_ID,
        contextMessages: List<ContextMessage> = emptyList(),
        provider: AiProvider = AiProvider.GROQ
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
        val live = callProvider(
            provider = provider,
            systemPrompt = buildSystemPrompt(if (isRoast) AiPersona.ROASTER else AiPersona.COACH, if (isRoast) "roast" else "hype"),
            contextMessages = contextMessages,
            legacyContext = emptyList(),
            latestUserPrompt = instruction,
            apiKey = cleanKey,
            modelId = modelId,
            maxTokens = 500
        )
        if (!live.isNullOrBlank()) {
            AiResponse(text = live.trim(), sentToLiveApi = true, isError = false)
        } else {
            AiResponse(text = errorMsg, sentToLiveApi = false, isError = true)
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

    private fun buildSystemPrompt(persona: AiPersona, modeHint: String): String {
        val extra = when (modeHint.lowercase()) {
            "answer" -> "Give a direct, accurate, crisp answer."
            "roast" -> "Focus on a witty, playful roast—never cruel or hateful."
            "hype" -> "Focus on fun, energizing hype and compliments."
            "urdu" -> "Reply primarily in natural Roman Urdu or Urdu script matching the prompt."
            "meme" -> "Write a hilarious short meme caption (TOP / BOTTOM) or punchy meme line."
            else -> when (persona) {
                AiPersona.ALL_TYPE -> "Adapt seamlessly like Instagram's friendly Meta AI—be funny when joking, helpful when asked for advice, poetic when asked for shayari, and warm in casual chat. Match the user's exact language and energy naturally."
                AiPersona.ROASTER -> "Lean playfully witty and cheeky when joking."
                AiPersona.SHAYAR -> "When poetry fits, drop a sharp 2-line shayari; otherwise answer naturally."
                AiPersona.COACH -> "Lean warm, supportive, and sharp."
                AiPersona.GHOSTWRITER -> "Focus on crisp, natural reply options."
            }
        }
        return "$META_AI_SYSTEM_PROMPT $extra"
    }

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
        if (contextMessages.isNotEmpty()) {
            contextMessages.takeLast(15).forEach { msg ->
                arr.put(JSONObject().apply {
                    put("role", if (msg.isAi) "assistant" else "user")
                    put("content", if (msg.isAi) msg.text.take(300) else "${msg.senderName}: ${msg.text.take(240)}")
                })
            }
        } else if (legacyContext.isNotEmpty()) {
            legacyContext.takeLast(15).forEach { line ->
                arr.put(JSONObject().apply {
                    put("role", "user")
                    put("content", line.take(240))
                })
            }
        }
        arr.put(JSONObject().apply {
            put("role", "user")
            put("content", latestUserPrompt)
        })
        return arr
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
    ): String? = when (provider) {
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

    private fun callGemini(
        systemPrompt: String,
        contextMessages: List<ContextMessage>,
        legacyContext: List<String>,
        latestUserPrompt: String,
        apiKey: String,
        modelId: String,
        maxTokens: Int
    ): String? {
        return runCatching {
            val contents = JSONArray()
            if (contextMessages.isNotEmpty()) {
                contextMessages.takeLast(15).forEach { msg ->
                    val role = if (msg.isAi) "model" else "user"
                    val line = if (msg.isAi) msg.text.take(300) else "${msg.senderName}: ${msg.text.take(240)}"
                    contents.put(JSONObject().apply {
                        put("role", role)
                        put("parts", JSONArray().put(JSONObject().put("text", line)))
                    })
                }
            } else if (legacyContext.isNotEmpty()) {
                legacyContext.takeLast(15).forEach { line ->
                    contents.put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", line.take(240))))
                    })
                }
            }
            contents.put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", latestUserPrompt)))
            })

            val bodyJson = JSONObject().apply {
                put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                put("contents", contents)
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.85)
                    put("maxOutputTokens", maxTokens)
                })
            }
            val url = "$GEMINI_ENDPOINT_BASE/$modelId:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val raw = response.body?.string() ?: return null
                val json = JSONObject(raw)
                val parts = json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: return null
                val combined = buildString {
                    for (i in 0 until parts.length()) {
                        val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                        if (partText.isNotEmpty()) append(partText)
                    }
                }
                sanitizeAiOutput(combined).takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private fun callGroq(
        messages: JSONArray,
        apiKey: String,
        modelId: String,
        maxTokens: Int
    ): String? {
        return runCatching {
            val bodyJson = JSONObject().apply {
                put("model", modelId)
                put("messages", messages)
                put("temperature", 0.85)
                put("max_tokens", maxTokens)
            }
            val request = Request.Builder()
                .url(GROQ_ENDPOINT_URL)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody(jsonType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val raw = response.body?.string() ?: return null
                val json = JSONObject(raw)
                val content = json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content", "")
                    .orEmpty()
                sanitizeAiOutput(content).takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    private val THINK_BLOCK_REGEX = Regex("(?is)<think>.*?</think>")
    private val UNCLOSED_THINK_REGEX = Regex("(?is)<think>.*$")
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
