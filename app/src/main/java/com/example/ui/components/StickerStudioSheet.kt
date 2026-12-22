package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.utils.StickerManager
import kotlinx.coroutines.launch

private val stickerGradients = listOf(
    Color(0xFFFF5E7E) to Color(0xFFFF9F1C),
    Color(0xFF7B61FF) to Color(0xFF00E5FF),
    Color(0xFF10B981) to Color(0xFF059669),
    Color(0xFFEC4899) to Color(0xFF8B5CF6),
    Color(0xFF0F172A) to Color(0xFF334155),
    Color(0xFFF59E0B) to Color(0xFFEF4444)
)

private val memeEmojis = listOf("😂", "🔥", "☕", "💀", "👑", "🥰", "🍿", "🤯", "😎", "🎉", "🥺", "💸")

private val memeTextColors = listOf(
    Color.White,
    Color(0xFFFFEB3B),
    Color(0xFF4FFFB0),
    Color(0xFFFF5E7E),
    Color(0xFF111111)
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun StickerStudioSheet(
    onSendSticker: (base64Webp: String, caption: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var savedStickers by remember { mutableStateOf<List<StickerManager.SavedSticker>>(emptyList()) }
    var usePhoto by remember { mutableStateOf(false) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var gradIdx by remember { mutableIntStateOf(0) }
    var selectedEmoji by remember { mutableStateOf(memeEmojis.first()) }
    var topText by remember { mutableStateOf("") }
    var bottomText by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }
    var outlineEnabled by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        savedStickers = StickerManager.loadSavedStickers(context)
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            usePhoto = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Sticker & Meme Studio", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                "Compressed 512×512 WebP (<140 KB) — ultra-light on 4GB/64GB phones.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // My Stickers tray
            if (savedStickers.isNotEmpty()) {
                Text(
                    "My Stickers (tap to send • hold to delete)",
                    style = MaterialTheme.typography.labelLarge
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(savedStickers, key = { it.id }) { stk ->
                        SavedStickerThumb(
                            sticker = stk,
                            onClick = {
                                scope.launch {
                                    val b64 = StickerManager.loadStickerBase64(context, stk)
                                    if (!b64.isNullOrBlank()) {
                                        onSendSticker(b64, stk.caption)
                                        onDismiss()
                                    }
                                }
                            },
                            onLongClick = {
                                scope.launch {
                                    StickerManager.deleteSticker(context, stk.id)
                                    savedStickers = StickerManager.loadSavedStickers(context)
                                    statusNote = "Removed sticker."
                                }
                            }
                        )
                    }
                }
            }

            // Source switcher
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !usePhoto,
                    onClick = { usePhoto = false },
                    label = { Text("🎨 Gradient Canvas") }
                )
                FilterChip(
                    selected = usePhoto,
                    onClick = {
                        if (pickedUri == null) {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } else {
                            usePhoto = true
                        }
                    },
                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (pickedUri == null) "Pick Photo" else "My Photo") }
                )
            }

            // Live preview square
            val textColor = memeTextColors[colorIdx % memeTextColors.size]
            val grad = stickerGradients[gradIdx % stickerGradients.size]
            Box(
                modifier = Modifier
                    .size(176.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(grad.first, grad.second)))
                    .border(2.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            ) {
                if (usePhoto && pickedUri != null) {
                    AsyncImage(
                        model = pickedUri,
                        contentDescription = "Meme preview photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = selectedEmoji,
                        fontSize = 66.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                if (topText.isNotBlank()) {
                    Text(
                        text = topText.uppercase(),
                        color = textColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(if (outlineEnabled) Color.Black.copy(alpha = 0.35f) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (bottomText.isNotBlank()) {
                    Text(
                        text = bottomText.uppercase(),
                        color = textColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(if (outlineEnabled) Color.Black.copy(alpha = 0.35f) else Color.Transparent)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (!usePhoto) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    stickerGradients.forEachIndexed { idx, pair ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                                .border(
                                    if (gradIdx == idx) 3.dp else 1.dp,
                                    if (gradIdx == idx) Color.White else Color.Gray,
                                    CircleShape
                                )
                                .clickable { gradIdx = idx }
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    memeEmojis.forEach { e ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedEmoji == e) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedEmoji = e }
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text(e, fontSize = 20.sp) }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Choose Different Photo")
                }
            }

            OutlinedTextField(
                value = topText,
                onValueChange = { if (it.length <= 32) topText = it },
                label = { Text("Top Meme Text (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sticker_top_text")
            )
            OutlinedTextField(
                value = bottomText,
                onValueChange = { if (it.length <= 32) bottomText = it },
                label = { Text("Bottom Meme Text (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sticker_bottom_text")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Color:", style = MaterialTheme.typography.labelMedium)
                    memeTextColors.forEachIndexed { idx, col ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (colorIdx == idx) 3.dp else 1.dp, if (colorIdx == idx) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
                                .clickable { colorIdx = idx }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Outline", style = MaterialTheme.typography.labelMedium)
                    Switch(checked = outlineEnabled, onCheckedChange = { outlineEnabled = it })
                }
            }

            statusNote?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }

            Button(
                onClick = {
                    if (saving) return@Button
                    saving = true
                    scope.launch {
                        val result = if (usePhoto && pickedUri != null) {
                            StickerManager.createMemeStickerFromUri(
                                context = context,
                                uri = pickedUri!!,
                                topText = topText,
                                bottomText = bottomText,
                                textColorHex = textColor.toArgb(),
                                outlineEnabled = outlineEnabled
                            )
                        } else {
                            StickerManager.createMemeStickerFromGradient(
                                context = context,
                                gradientStartHex = grad.first.toArgb(),
                                gradientEndHex = grad.second.toArgb(),
                                centerEmoji = selectedEmoji,
                                topText = topText,
                                bottomText = bottomText,
                                textColorHex = textColor.toArgb(),
                                outlineEnabled = outlineEnabled
                            )
                        }
                        saving = false
                        if (result.isSuccess) {
                            val (saved, b64) = result.getOrThrow()
                            onSendSticker(b64, saved.caption)
                            onDismiss()
                        } else {
                            statusNote = result.exceptionOrNull()?.message ?: "Could not create sticker."
                        }
                    }
                },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth().testTag("save_send_sticker_button")
            ) {
                if (saving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Save to Tray & Send Sticker")
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SavedStickerThumb(
    sticker: StickerManager.SavedSticker,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    var bmp by remember(sticker.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(sticker.id) {
        bmp = StickerManager.decodeCachedBitmapFromFile(context, sticker)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            val loaded = bmp
            if (loaded != null && !loaded.isRecycled) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = sticker.caption.ifBlank { "Saved sticker" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
            }
        }
    }
}
