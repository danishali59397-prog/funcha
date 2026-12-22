package com.example.network

import com.example.data.FunPacks
import com.example.model.AiPersona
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
 * Fast, all-rounder @AI Assistant & Wingman client:
 * - Defaults to `gemini-3.5-flash-lite` (editable in Settings) with automatic 1-time fallback
 *   to `gemini-2.5-flash` if the saved model ID returns HTTP 404.
 * - Matches user's exact language (Roman Urdu, Urdu, English, Hinglish).
 * - Uses up to the last 8 decrypted messages as lightweight context.
 * - Generates 3 witty one-tap Reply Suggestions matching the chat's language.
 * - Seamlessly falls back to upgraded offline FunPacks on error, offline mode, or missing key.
 */
object AiWingmanClient {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"
    private const val FALLBACK_MODEL_ID = "gemini-2.5-flash"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    data class AiResponse(val text: String, val sentToLiveApi: Boolean)

    fun sanitizeModelId(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        return if (clean.matches(Regex("^[A-Za-z0-9._-]{3,64}$"))) clean else DEFAULT_MODEL_ID
    }

    suspend fun generateReply(
        prompt: String,
        persona: AiPersona,
        apiKey: String,
        offlineOnly: Boolean,
        modelId: String = DEFAULT_MODEL_ID,
        recentContext: List<String> = emptyList(),
        modeHint: String = ""
    ): AiResponse = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanPrompt = prompt.trim().take(600)
        if (!offlineOnly && cleanKey.isNotEmpty() && cleanPrompt.isNotEmpty()) {
            val ctxBlock = if (recentContext.isNotEmpty()) {
                "Recent chat context (oldest to newest):\n" +
                    recentContext.takeLast(8).joinToString("\n") { it.take(120) } +
                    "\n\nUser request: $cleanPrompt"
            } else {
                cleanPrompt
            }
            val live = callGeminiWithFallback(
                prompt = ctxBlock,
                persona = persona,
                apiKey = cleanKey,
                modelId = sanitizeModelId(modelId),
                modeHint = modeHint,
                maxTokens = 320
            )
            if (!live.isNullOrBlank()) {
                return@withContext AiResponse(text = live.trim(), sentToLiveApi = true)
            }
        }
        AiResponse(
            text = FunPacks.pickOfflineReply(persona, cleanPrompt),
            sentToLiveApi = false
        )
    }

    suspend fun generateGhostwriter(
        sourceMessage: String,
        apiKey: String,
        offlineOnly: Boolean,
        modelId: String = DEFAULT_MODEL_ID,
        recentContext: List<String> = emptyList()
    ): Pair<List<GhostwriterOption>, Boolean> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanSource = sourceMessage.trim().take(300)
        if (!offlineOnly && cleanKey.isNotEmpty() && cleanSource.isNotEmpty()) {
            val ctx = if (recentContext.isNotEmpty()) {
                "Chat vibe:\n${recentContext.takeLast(6).joinToString("\n") { it.take(100) }}\n\n"
            } else ""
            val raw = callGeminiWithFallback(
                prompt = ctx +
                    "Return strictly 3 short, witty, one-line reply ideas to: \"$cleanSource\". " +
                    "Match the EXACT language of the message (Roman Urdu, Urdu script, Hinglish, or English). " +
                    "Format as 3 lines starting with FUNNY:, CUTE:, and SAVAGE:.",
                persona = AiPersona.GHOSTWRITER,
                apiKey = cleanKey,
                modelId = sanitizeModelId(modelId),
                maxTokens = 160
            )
            if (!raw.isNullOrBlank()) {
                val parsed = parseGhostwriterLines(raw)
                if (parsed.size == 3) {
                    return@withContext parsed to true
                }
            }
        }
        FunPacks.ghostwriterOptions(cleanSource) to false
    }

    suspend fun generateReplySuggestions(
        latestMessage: String,
        recentContext: List<String>,
        apiKey: String,
        offlineOnly: Boolean,
        modelId: String = DEFAULT_MODEL_ID
    ): List<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanLatest = latestMessage.trim().take(240)
        if (!offlineOnly && cleanKey.isNotEmpty() && cleanLatest.isNotEmpty()) {
            val ctx = recentContext.takeLast(8).joinToString("\n") { it.take(100) }
            val raw = callGeminiWithFallback(
                prompt = "Recent chat:\n$ctx\n\nLatest friend message: \"$cleanLatest\"\n" +
                    "Write 3 super short (3-9 words each), natural, witty one-tap reply chips matching the chat's exact language " +
                    "(Roman Urdu, Urdu, Hinglish, or English). Return ONLY 3 lines prefixed with 1:, 2:, 3:.",
                persona = AiPersona.GHOSTWRITER,
                apiKey = cleanKey,
                modelId = sanitizeModelId(modelId),
                maxTokens = 120
            )
            if (!raw.isNullOrBlank()) {
                val chips = raw.lines()
                    .map { it.trim().removePrefix("1:").removePrefix("2:").removePrefix("3:").removePrefix("-").trim().trim('"') }
                    .filter { it.isNotBlank() }
                    .take(3)
                if (chips.size >= 2) return@withContext chips
            }
        }
        FunPacks.suggestRepliesOffline(cleanLatest)
    }

    suspend fun generateRoastOrHype(
        targetMessage: String,
        isRoast: Boolean,
        apiKey: String,
        offlineOnly: Boolean,
        modelId: String = DEFAULT_MODEL_ID
    ): AiResponse = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val snippet = targetMessage.trim().take(220)
        if (!offlineOnly && cleanKey.isNotEmpty() && snippet.isNotEmpty()) {
            val instruction = if (isRoast) {
                "Give a witty, lighthearted 1-line playful roast (never mean or hateful) reacting to this message, matching its language: \"$snippet\"."
            } else {
                "Give a super sweet, enthusiastic 1-line hype compliment reacting to this message, matching its language: \"$snippet\"."
            }
            val live = callGeminiWithFallback(
                prompt = instruction,
                persona = if (isRoast) AiPersona.ROASTER else AiPersona.COACH,
                apiKey = cleanKey,
                modelId = sanitizeModelId(modelId),
                maxTokens = 120
            )
            if (!live.isNullOrBlank()) {
                return@withContext AiResponse(text = live.trim(), sentToLiveApi = true)
            }
        }
        val offlineText = if (isRoast) {
            FunPacks.roasts.random()
        } else {
            listOf(
                "OH YESSS! Absolute legend energy right there! 🔥👑",
                "Frame this message and hang it in the Louvre honestly! ✨💖",
                "Main character vibes at 1000% — keep shining! 🌟🙌",
                "Best message in the entire chat today, zero debate! 🫶🎉",
                "Chai + applause for this masterpiece! ☕👏"
            ).random()
        }
        AiResponse(text = offlineText, sentToLiveApi = false)
    }

    private fun parseGhostwriterLines(raw: String): List<GhostwriterOption> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
        val funny = lines.firstOrNull { it.uppercase().startsWith("FUNNY:") }?.substringAfter(":")?.trim()
        val cute = lines.firstOrNull { it.uppercase().startsWith("CUTE:") }?.substringAfter(":")?.trim()
        val savage = lines.firstOrNull { it.uppercase().startsWith("SAVAGE:") }?.substringAfter(":")?.trim()
        return if (funny != null && cute != null && savage != null) {
            listOf(
                GhostwriterOption("Funny", "😂", funny),
                GhostwriterOption("Cute", "🥰", cute),
                GhostwriterOption("Savage", "🔥", savage)
            )
        } else {
            emptyList()
        }
    }

    private fun callGeminiWithFallback(
        prompt: String,
        persona: AiPersona,
        apiKey: String,
        modelId: String,
        modeHint: String = "",
        maxTokens: Int = 260
    ): String? {
        val safeModel = sanitizeModelId(modelId)
        val first = callGeminiOnce(prompt, persona, apiKey, safeModel, modeHint, maxTokens)
        if (first.text != null) return first.text
        if (first.httpCode == 404 && safeModel != FALLBACK_MODEL_ID) {
            return callGeminiOnce(prompt, persona, apiKey, FALLBACK_MODEL_ID, modeHint, maxTokens).text
        }
        return null
    }

    private data class CallResult(val text: String?, val httpCode: Int)

    private fun callGeminiOnce(
        prompt: String,
        persona: AiPersona,
        apiKey: String,
        modelId: String,
        modeHint: String,
        maxTokens: Int
    ): CallResult {
        return runCatching {
            val baseRule = "Always match the user's exact language automatically (Roman Urdu, Urdu script, Hinglish, or English). " +
                "Be fast, sharp, accurate, and friendly. You can answer general knowledge, coding/study help, advice, translation, jokes, shayari, roasts, or chat replies."
            val personaLine = when (modeHint.lowercase()) {
                "answer" -> "Focus on a direct, clear, accurate answer (concise 1-5 sentences or short steps)."
                "roast" -> "Deliver a witty, playful 1-2 line roast — lighthearted, never mean or hateful."
                "hype" -> "Deliver warm, energizing hype & compliments (1-2 lines)."
                "urdu" -> "Reply naturally in poetic or conversational Urdu / Roman Urdu matching the prompt."
                "meme" -> "Write a hilarious short meme caption (TOP: ... / BOTTOM: ...) or punchy meme line."
                else -> when (persona) {
                    AiPersona.ROASTER -> "You are FunChat's smart all-rounder & playful Comedy Roaster. Answer questions accurately, and when asked to roast keep it witty and lighthearted."
                    AiPersona.SHAYAR -> "You are FunChat's Roman Urdu Shayar & helpful companion. For poetry/moods write charming 2-line shayari; for factual questions answer directly."
                    AiPersona.COACH -> "You are FunChat's warm Bestie Coach & smart sidekick. Give supportive, helpful, concise answers."
                    AiPersona.GHOSTWRITER -> "You are FunChat's witty Reply Ghostwriter. Keep answers crisp and natural."
                }
            }
            val bodyJson = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", "$personaLine $baseRule")))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.85)
                    put("maxOutputTokens", maxTokens)
                })
            }
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
            val request = Request.Builder()
                .url(url)
                .header("x-goog-api-key", apiKey)
                .post(bodyJson.toString().toRequestBody(jsonType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return CallResult(null, response.code)
                val raw = response.body?.string() ?: return CallResult(null, response.code)
                val json = JSONObject(raw)
                val text = json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text", "")
                    ?.takeIf { it.isNotBlank() }
                CallResult(text, response.code)
            }
        }.getOrDefault(CallResult(null, -1))
    }
}
