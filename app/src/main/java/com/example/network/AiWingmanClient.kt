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
 * Opt-in dual-engine @AI Wingman client (2026 active Gemini models).
 * - Defaults to `gemini-3.5-flash-lite` (editable in Settings).
 * - Strictly sends ONLY the single explicit user prompt (never chat history).
 * - Passes API key safely via `x-goog-api-key` header.
 * - Always falls back seamlessly to built-in FunPacks.kt offline library on error or quota limit.
 */
object AiWingmanClient {
    const val DEFAULT_MODEL_ID = "gemini-3.5-flash-lite"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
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
        modelId: String = DEFAULT_MODEL_ID
    ): AiResponse = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanPrompt = prompt.trim().take(400)
        if (!offlineOnly && cleanKey.isNotEmpty() && cleanPrompt.isNotEmpty()) {
            val live = callGemini(cleanPrompt, persona, cleanKey, sanitizeModelId(modelId))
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
        modelId: String = DEFAULT_MODEL_ID
    ): Pair<List<GhostwriterOption>, Boolean> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        val cleanSource = sourceMessage.trim().take(300)
        if (!offlineOnly && cleanKey.isNotEmpty() && cleanSource.isNotEmpty()) {
            val raw = callGemini(
                prompt = "Return strictly 3 short one-line reply ideas to this chat message: \"$cleanSource\". " +
                    "Format as 3 lines starting with FUNNY:, CUTE:, and SAVAGE:. Mix English or light Roman Urdu playfully.",
                persona = AiPersona.GHOSTWRITER,
                apiKey = cleanKey,
                modelId = sanitizeModelId(modelId)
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
                "Give a witty, lighthearted 1-line playful roast (never mean or hateful) reacting to this message: \"$snippet\"."
            } else {
                "Give a super sweet, enthusiastic 1-line hype compliment reacting to this message: \"$snippet\"."
            }
            val live = callGemini(
                prompt = instruction,
                persona = if (isRoast) AiPersona.ROASTER else AiPersona.COACH,
                apiKey = cleanKey,
                modelId = sanitizeModelId(modelId)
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

    private fun callGemini(
        prompt: String,
        persona: AiPersona,
        apiKey: String,
        modelId: String
    ): String? {
        return runCatching {
            val system = when (persona) {
                AiPersona.ROASTER -> "You are FunChat's playful Comedy Roaster. Give a witty, lighthearted 1-2 sentence roast in English or light Roman Urdu. Never be mean or hateful."
                AiPersona.SHAYAR -> "You are FunChat's Roman Urdu Shayar. Reply with one warm, charming 2-line Roman Urdu shayari coupon with an emoji."
                AiPersona.COACH -> "You are FunChat's sweet Bestie & Couple Coach. Reply with one supportive, fun question or warm tip (1-2 sentences)."
                AiPersona.GHOSTWRITER -> "You are FunChat's playful Reply Ghostwriter. Keep answers crisp and one line per tone."
            }
            val bodyJson = JSONObject().apply {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", system)))
                })
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.9)
                    put("maxOutputTokens", 140)
                })
            }
            val safeModel = sanitizeModelId(modelId)
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent"
            val request = Request.Builder()
                .url(url)
                .header("x-goog-api-key", apiKey)
                .post(bodyJson.toString().toRequestBody(jsonType))
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val raw = response.body?.string() ?: return null
                val json = JSONObject(raw)
                val candidates = json.optJSONArray("candidates") ?: return null
                val first = candidates.optJSONObject(0) ?: return null
                val parts = first.optJSONObject("content")?.optJSONArray("parts") ?: return null
                parts.optJSONObject(0)?.optString("text", null)
            }
        }.getOrNull()
    }
}
