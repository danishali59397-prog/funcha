package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FunPacks
import com.example.model.DedicationState
import com.example.model.GiftState
import com.example.model.VibeNoteEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftCouponSheet(
    onSendGift: (GiftState) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🎁 Surprise Gift Box & Coupons", style = MaterialTheme.typography.titleLarge)
            Text(
                "Tap a ready-made voucher or wrap your own secret note!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FunPacks.giftCoupons.forEach { coupon ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    onClick = { onSendGift(coupon); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(13.dp)) {
                        Text(coupon.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(coupon.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Or wrap a custom surprise:", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Gift Title") },
                placeholder = { Text("Secret Surprise Note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Inside Message / Voucher") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSendGift(GiftState(title = title.trim(), message = message.trim(), voucherCode = "GIFT-VIP"))
                    onDismiss()
                },
                enabled = title.isNotBlank() && message.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("send_gift_button")
            ) {
                Text("Wrap & Send Gift Box")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DedicationSheet(
    onSendDedication: (DedicationState) -> Unit,
    onDismiss: () -> Unit
) {
    val moods = listOf("🎵", "🎬", "❤️", "🌙", "☕", "🔥")
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("🎵") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🎵 Song / Movie Dedication", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                moods.forEach { m ->
                    FilterChip(
                        selected = m == emoji,
                        onClick = { emoji = m },
                        label = { Text(m, fontSize = 18.sp) }
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Song or Movie Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("dedication_title_input")
            )
            OutlinedTextField(
                value = artist,
                onValueChange = { artist = it },
                label = { Text("Artist / Director (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Short note (why this reminds you)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSendDedication(DedicationState(title.trim(), artist.trim(), emoji, note.trim()))
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("send_dedication_button")
            ) {
                Text("Post Dedication Card")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistSheet(
    onSendChecklist: (String, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("Weekend Plan") }
    var i1 by remember { mutableStateOf("") }
    var i2 by remember { mutableStateOf("") }
    var i3 by remember { mutableStateOf("") }
    var i4 by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("☑️ Shared Live Checklist", style = MaterialTheme.typography.titleLarge)
            Text(
                "Tap items live inside chat to check/uncheck together!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Checklist Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = i1, onValueChange = { i1 = it }, label = { Text("Item 1 *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = i2, onValueChange = { i2 = it }, label = { Text("Item 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = i3, onValueChange = { i3 = it }, label = { Text("Item 3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = i4, onValueChange = { i4 = it }, label = { Text("Item 4") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val items = listOf(i1, i2, i3, i4).map { it.trim() }.filter { it.isNotEmpty() }
            Button(
                onClick = { onSendChecklist(title, items); onDismiss() },
                enabled = title.isNotBlank() && items.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().testTag("send_checklist_button")
            ) {
                Text("Post Checklist")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TruthDareDeckSheet(
    onPostCard: (category: String, prompt: String) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf("TRUTH") }
    val deck = remember(category) { FunPacks.deckForCategory(category) }
    var cardIndex by remember(category) { mutableIntStateOf(0) }
    val currentPrompt = deck[cardIndex % deck.size]

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("🃏 Truth, Dare & Rapid-Fire Deck", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("TRUTH" to "🤫 Truth", "DARE" to "🔥 Dare", "RAPID" to "⚡ Rapid").forEach { (key, label) ->
                    FilterChip(
                        selected = category == key,
                        onClick = { category = key },
                        label = { Text(label) }
                    )
                }
            }

            AnimatedContent(
                targetState = Triple(category, cardIndex % deck.size, currentPrompt),
                transitionSpec = {
                    (slideInHorizontally { it / 2 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 2 } + fadeOut())
                },
                label = "deck_flip"
            ) { (shownCategory, shownIdx, shownPrompt) ->
                val accent = when (shownCategory) {
                    "TRUTH" -> Color(0xFF4CC9F0)
                    "DARE" -> Color(0xFFFF5E7E)
                    else -> Color(0xFFFFC857)
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF14182E),
                    border = BorderStroke(2.dp, accent),
                    onClick = { cardIndex++ },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "CARD #${shownIdx + 1} OF ${deck.size} • TAP TO DRAW NEXT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Text(
                            text = shownPrompt,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 24.sp),
                            color = Color.White
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { cardIndex = (cardIndex + (1..deck.size - 1).random()) % deck.size },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Shuffle")
                }
                Button(
                    onClick = {
                        onPostCard(category, currentPrompt)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f).testTag("post_deck_card_btn")
                ) {
                    Text("Post to Chat")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VibeNoteEditSheet(
    currentNote: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(currentNote) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("✨ Your Mini Vibe Note", style = MaterialTheme.typography.titleLarge)
            Text(
                "Shows playfully at the top of Chats Home (encrypted in Live Rooms — zero online/lastSeen).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 72) draft = it },
                label = { Text("What's your vibe?") },
                supportingText = { Text("${draft.length}/72") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("vibe_note_input")
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FunPacks.vibeNotePresets.forEach { preset ->
                    FilterChip(
                        selected = draft == preset,
                        onClick = { draft = preset },
                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Button(
                onClick = { onSave(draft); onDismiss() },
                modifier = Modifier.fillMaxWidth().testTag("save_vibe_note_btn")
            ) {
                Text("Post Vibe Note")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendVibeNoteSheet(
    entry: VibeNoteEntry,
    onReact: (String) -> Unit,
    onReplyInChat: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("${entry.avatarEmoji} ${entry.ownerName}'s Vibe", style = MaterialTheme.typography.titleLarge)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "\"${entry.note}\"",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("❤️", "😂", "🔥", "☕", "🥰").forEach { emo ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onReact(emo); onDismiss() }
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Text(emo, fontSize = 22.sp)
                        }
                    }
                }
            }
            if (entry.chatId != null) {
                Button(
                    onClick = { onReplyInChat(); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reply in ${entry.ownerName}'s Chat")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
