package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.MessageKind
import com.example.ui.PinnedMemoryEntry
import com.example.ui.components.BreakingNewsCardContent
import com.example.ui.components.DoodleReplayCard
import com.example.ui.theme.LocalFunPalette

private enum class MemoryFilter(val label: String) {
    ALL("All"),
    SHAYARI("AI & Shayari"),
    DOODLES("Doodles"),
    NEWS("News")
}

@Composable
fun MemoryWallScreen(
    entries: List<PinnedMemoryEntry>,
    onUnpin: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFunPalette.current
    var filter by remember { mutableStateOf(MemoryFilter.ALL) }

    val filtered = remember(entries, filter) {
        entries.filter { entry ->
            val msg = entry.message
            when (filter) {
                MemoryFilter.ALL -> true
                MemoryFilter.SHAYARI -> msg.kind == MessageKind.AI_REPLY || msg.kind == MessageKind.TEXT
                MemoryFilter.DOODLES -> msg.kind == MessageKind.DOODLE
                MemoryFilter.NEWS -> msg.kind == MessageKind.BREAKING_NEWS
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("⭐ Memory Wall", style = MaterialTheme.typography.headlineSmall)
        Text(
            "All starred shayari, doodles, breaking news & moments across every chat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MemoryFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = palette.sparkColor,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("No memories pinned here yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap any message in any chat and hit ⭐ to save it to the Memory Wall.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { "${it.chatId}_${it.message.id}" }) { entry ->
                    val msg = entry.message
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, palette.sparkColor.copy(alpha = 0.45f)),
                        tonalElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        msg.senderName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.sparkColor
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            entry.chatName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { onUnpin(entry.chatId, msg.id) }) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = "Remove from memory wall",
                                        tint = palette.sparkColor
                                    )
                                }
                            }
                            when (msg.kind) {
                                MessageKind.DOODLE -> DoodleReplayCard(
                                    strokes = msg.doodleStrokes,
                                    caption = msg.text,
                                    fgColor = MaterialTheme.colorScheme.onSurface
                                )
                                MessageKind.BREAKING_NEWS -> msg.newsState?.let {
                                    BreakingNewsCardContent(it)
                                } ?: Text(msg.text)
                                else -> Text(
                                    msg.text,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                        }
                    }
                }
            }
        }
    }
}
