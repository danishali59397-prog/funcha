package com.example.utils

import com.example.model.ChatThread

/**
 * Neat 1-tap shareable Room Invite formatter & crash-safe smart parser.
 */
object InviteCodec {

    data class ParsedInvite(
        val roomId: String,
        val passphrase: String,
        val isGroup: Boolean = false,
        val databaseUrl: String = ""
    )

    fun formatInvite(thread: ChatThread): String = buildString {
        appendLine("FunChat Invite")
        appendLine("Type: ${if (thread.isGroup) "Group" else "1-on-1"}")
        appendLine("Room ID: ${thread.roomConfig.roomId}")
        appendLine("Passphrase: ${thread.roomConfig.passphrase}")
        if (thread.roomConfig.databaseUrl.isNotBlank()) {
            append("URL: ${thread.roomConfig.databaseUrl}")
        }
    }.trim()

    fun parseInvite(rawText: String?): ParsedInvite? {
        if (rawText.isNullOrBlank()) return null
        return runCatching {
            val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
            var roomId = ""
            var passphrase = ""
            var isGroup = false
            var url = ""

            for (line in lines) {
                when {
                    line.startsWith("Room ID:", ignoreCase = true) ->
                        roomId = line.substringAfter(":").trim()
                    line.startsWith("Passphrase:", ignoreCase = true) ->
                        passphrase = line.substringAfter(":").trim()
                    line.startsWith("Type:", ignoreCase = true) ->
                        isGroup = line.substringAfter(":").contains("group", ignoreCase = true)
                    line.startsWith("URL:", ignoreCase = true) ->
                        url = line.substringAfter(":").trim()
                    line.startsWith("https://", ignoreCase = true) && url.isBlank() ->
                        url = line
                }
            }
            if (roomId.isBlank() && passphrase.isBlank()) {
                // Graceful fallback if someone pasted just "ROOMID PASS"
                val tokens = rawText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                if (tokens.size >= 2 && tokens[0].matches(Regex("^[A-Za-z0-9]{8,24}$"))) {
                    roomId = tokens[0]
                    passphrase = tokens[1]
                }
            }
            if (roomId.isBlank() || passphrase.length < 4) null
            else ParsedInvite(roomId = roomId, passphrase = passphrase, isGroup = isGroup, databaseUrl = url)
        }.getOrNull()
    }
}
