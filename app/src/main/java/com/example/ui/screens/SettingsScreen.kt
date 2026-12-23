package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.AppConfig
import com.example.BuildConfig
import com.example.R
import com.example.network.AppUpdateInfo
import com.example.network.AppUpdateManager
import com.example.network.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.model.AiProvider
import com.example.model.AppSettings
import com.example.model.AutoClearOption
import com.example.model.LiveRoomConfig
import com.example.model.ScrollSmoothnessMode
import com.example.ui.theme.LocalFunPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    activeRoomConfig: LiveRoomConfig,
    syncStatus: String,
    onOpenConnectSheet: () -> Unit,
    onDisconnectRoom: () -> Unit,
    onDeleteFirebaseRoom: () -> Unit,
    onSaveDefaultFirebaseUrl: (String) -> Unit,
    onSaveDisplayName: (String) -> Unit = {},
    onSelectAiProvider: (AiProvider) -> Unit = {},
    onOfflineOnlyChanged: (Boolean) -> Unit,
    onSaveGeminiKey: (String) -> Unit,
    onSaveGeminiModelId: (String) -> Unit = {},
    onSaveGroqKey: (String) -> Unit = {},
    onSaveGroqModelId: (String) -> Unit = {},
    onSoundEnabledChanged: (Boolean) -> Unit,
    onAutoClearChanged: (AutoClearOption) -> Unit,
    onSelectScrollSmoothness: (ScrollSmoothnessMode) -> Unit = {},
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onExportBackup: suspend (String) -> Result<String> = { Result.failure(IllegalStateException("Backup unavailable")) },
    onRestoreBackup: suspend (String, String) -> Result<Unit> = { _, _ -> Result.failure(IllegalStateException("Restore unavailable")) },
    onWipeAllData: () -> Unit,
    onUpdateAvailable: (AppUpdateInfo) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalFunPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var apiKeyDraft by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var modelIdDraft by remember(settings.geminiModelId) { mutableStateOf(settings.geminiModelId) }
    var groqKeyDraft by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var groqModelDraft by remember(settings.groqModelId) { mutableStateOf(settings.groqModelId) }
    var displayNameDraft by remember(settings.roomConfig.displayName) {
        mutableStateOf(settings.roomConfig.displayName.trim().takeUnless { it.equals("You", ignoreCase = true) }.orEmpty())
    }
    var copiedFunChatId by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinDraft by remember { mutableStateOf("") }
    var showWipeConfirm by remember { mutableStateOf(false) }
    var showDeleteRoomConfirm by remember { mutableStateOf(false) }

    // Encrypted .funchat backup/restore state
    var showExportDialog by remember { mutableStateOf(false) }
    var exportPasswordDraft by remember { mutableStateOf("") }
    var pendingExportPassword by remember { mutableStateOf("") }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restorePasswordDraft by remember { mutableStateOf("") }
    var pendingRestoreEnvelope by remember { mutableStateOf<String?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var backupIsError by remember { mutableStateOf(false) }

    // Manual update check state
    val upToDateMsg = stringResource(R.string.update_up_to_date)
    val checkFailedMsg = stringResource(R.string.update_check_failed)
    var checkingUpdates by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var updateStatusIsError by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val pw = pendingExportPassword
        pendingExportPassword = ""
        if (uri == null || pw.isBlank()) return@rememberLauncherForActivityResult
        scope.launch {
            backupBusy = true
            backupStatus = null
            val payloadResult = onExportBackup(pw)
            payloadResult.fold(
                onSuccess = { envelope ->
                    val writeRes = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                out.write(envelope.toByteArray(Charsets.UTF_8))
                            } ?: error("Could not open destination file.")
                        }
                    }
                    if (writeRes.isSuccess) {
                        backupIsError = false
                        backupStatus = "Encrypted backup (.funchat) saved successfully."
                    } else {
                        backupIsError = true
                        backupStatus = writeRes.exceptionOrNull()?.message ?: "Could not save backup file."
                    }
                },
                onFailure = { err ->
                    backupIsError = true
                    backupStatus = err.message ?: "Encryption failed."
                }
            )
            backupBusy = false
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val readRes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("Could not read selected file.")
                }
            }
            readRes.fold(
                onSuccess = { text ->
                    pendingRestoreEnvelope = text
                    restorePasswordDraft = ""
                    showRestoreDialog = true
                },
                onFailure = { err ->
                    backupIsError = true
                    backupStatus = err.message ?: "Could not open backup file."
                }
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("⚙️ Settings & Privacy Shield", style = MaterialTheme.typography.headlineSmall)
        }

        // Your FunChat ID & Live Rooms Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, palette.accentGlow.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.PhonelinkSetup, contentDescription = null, tint = palette.accentGlow)
                        Text("Your FunChat ID & Live Rooms", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SHARE WITH FRIENDS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = settings.myFunChatId.ifBlank { "Generating..." },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace
                                    ),
                                    color = palette.colorScheme.onPrimaryContainer
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("FunChat ID", settings.myFunChatId))
                                    copiedFunChatId = true
                                },
                                modifier = Modifier.testTag("settings_copy_my_id_btn")
                            ) {
                                Icon(
                                    if (copiedFunChatId) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy FunChat ID",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (copiedFunChatId) "Copied" else "Copy ID")
                            }
                        }
                    }

                    Text(
                        text = "Friends simply enter your FunChat ID in + New Chat to message you — incoming chats appear automatically with end-to-end AES-256-GCM encryption. Solo @AI always stays local.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = displayNameDraft,
                            onValueChange = { displayNameDraft = it.take(28) },
                            label = { Text("Your Display Name") },
                            placeholder = { Text("Your real name (e.g. Danish)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("settings_display_name_input")
                        )
                        Button(
                            onClick = { onSaveDisplayName(displayNameDraft) },
                            modifier = Modifier.testTag("settings_save_display_name_btn")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        // AI Wingman Engine Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                val isGemini = settings.aiProvider == AiProvider.GEMINI
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.sparkColor)
                        Text(
                            "@AI powered by ${if (isGemini) "Gemini" else "Groq"}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        "When you mention or reply to @AI, the last 15–20 messages are sent securely to ${if (isGemini) "Gemini" else "Groq"} for sharp, context-aware replies.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("AI Provider", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isGemini,
                            onClick = { onSelectAiProvider(AiProvider.GEMINI) },
                            label = { Text("✨ Gemini (Default)") },
                            modifier = Modifier.testTag("provider_chip_gemini")
                        )
                        FilterChip(
                            selected = !isGemini,
                            onClick = { onSelectAiProvider(AiProvider.GROQ) },
                            label = { Text("⚡ Groq") },
                            modifier = Modifier.testTag("provider_chip_groq")
                        )
                    }


                    if (!isGemini) {
                        OutlinedTextField(
                            value = groqKeyDraft,
                            onValueChange = { groqKeyDraft = it },
                            label = { Text("Groq API Key") },
                            placeholder = { Text("gsk_...") },
                            supportingText = if (settings.groqApiKey.isBlank()) {
                                { Text("Required when Groq is selected (api.groq.com)") }
                            } else {
                                { Text("Saved locally — using api.groq.com with Bearer token") }
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                autoCorrectEnabled = false
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("groq_api_key_input")
                        )
                        OutlinedTextField(
                            value = groqModelDraft,
                            onValueChange = { groqModelDraft = it },
                            label = { Text("Groq Model ID") },
                            placeholder = { Text("qwen/qwen3.8-27b") },
                            supportingText = { Text("Tap a preset below or type any Groq model ID") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                autoCorrectEnabled = false
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("groq_model_id_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            com.example.network.AiWingmanClient.GROQ_MODEL_PRESETS.forEach { (modelId, label) ->
                                val isSelected = groqModelDraft.trim() == modelId
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        groqModelDraft = modelId
                                        onSaveGroqModelId(modelId)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("groq_preset_${modelId.replace('/', '_').replace('-', '_').replace('.', '_')}")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onSaveGroqKey(groqKeyDraft) },
                                modifier = Modifier.weight(1f).testTag("save_groq_key_button")
                            ) {
                                Text("Save Key")
                            }
                            OutlinedButton(
                                onClick = { onSaveGroqModelId(groqModelDraft) },
                                modifier = Modifier.weight(1f).testTag("save_groq_model_button")
                            ) {
                                Text("Save Model")
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            label = { Text("Gemini API Key") },
                            placeholder = { Text("AIza...") },
                            supportingText = if (settings.geminiApiKey.isBlank()) {
                                { Text("Required for @AI replies (generativelanguage.googleapis.com)") }
                            } else {
                                { Text("Saved locally — using generativelanguage.googleapis.com") }
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                autoCorrectEnabled = false
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("gemini_api_key_input")
                        )
                        OutlinedTextField(
                            value = modelIdDraft,
                            onValueChange = { modelIdDraft = it },
                            label = { Text("Gemini Model ID") },
                            placeholder = { Text("gemini-3.5-flash-lite") },
                            supportingText = { Text("Default: gemini-3.5-flash-lite — tap a preset below or type any model ID") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                autoCorrectEnabled = false
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("gemini_model_id_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            com.example.network.AiWingmanClient.GEMINI_MODEL_PRESETS.forEach { (modelId, label) ->
                                val isSelected = modelIdDraft.trim() == modelId
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        modelIdDraft = modelId
                                        onSaveGeminiModelId(modelId)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("gemini_preset_${modelId.replace('/', '_').replace('-', '_').replace('.', '_')}")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onSaveGeminiKey(apiKeyDraft) },
                                modifier = Modifier.weight(1f).testTag("save_gemini_key_button")
                            ) {
                                Text("Save Key")
                            }
                            OutlinedButton(
                                onClick = { onSaveGeminiModelId(modelIdDraft) },
                                modifier = Modifier.weight(1f).testTag("save_gemini_model_button")
                            ) {
                                Text("Save Model")
                            }
                        }
                    }
                }
            }
        }

        // Sound & Local Privacy Controls
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Local Privacy & Sound", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null)
                            Text("Synthesized Sound Effects", style = MaterialTheme.typography.labelLarge)
                        }
                        Switch(checked = settings.soundEnabled, onCheckedChange = onSoundEnabledChanged)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null)
                                Text("4-Digit App Lock PIN", style = MaterialTheme.typography.labelLarge)
                            }
                            Text(
                                if (settings.pinEnabled) "Active (stored as salted SHA-256 hash)" else "Disabled",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { pinDraft = ""; showPinDialog = true }) {
                                Text(if (settings.pinEnabled) "Change" else "Set PIN")
                            }
                            if (settings.pinEnabled) {
                                TextButton(onClick = onDisablePin) { Text("Off") }
                            }
                        }
                    }

                    Text("Auto-Clear Local Messages", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AutoClearOption.entries.forEach { opt ->
                            FilterChip(
                                selected = settings.autoClear == opt,
                                onClick = { onAutoClearChanged(opt) },
                                label = { Text(opt.label) }
                            )
                        }
                    }

                    Text("Scroll Smoothness Mode", style = MaterialTheme.typography.labelLarge)
                    Text(
                        settings.scrollSmoothness.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ScrollSmoothnessMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.scrollSmoothness == mode,
                                onClick = { onSelectScrollSmoothness(mode) },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("scroll_smoothness_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Encrypted Backup & Restore (.funchat) Card (zero-permission SAF)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, palette.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, tint = palette.colorScheme.primary)
                        Text("Encrypted Backup & Restore", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        "Export all chats, Memory Wall stars, and preferences into a password-protected AES-256-GCM .funchat file (no storage permission needed).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                exportPasswordDraft = ""
                                backupStatus = null
                                showExportDialog = true
                            },
                            enabled = !backupBusy,
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  Export")
                        }
                        OutlinedButton(
                            onClick = {
                                backupStatus = null
                                restoreLauncher.launch(arrayOf("*/*"))
                            },
                            enabled = !backupBusy,
                            modifier = Modifier.weight(1f).testTag("restore_backup_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("  Restore")
                        }
                    }
                    if (backupBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Processing encrypted backup...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (!backupStatus.isNullOrBlank()) {
                        Text(
                            text = backupStatus!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (backupIsError) MaterialTheme.colorScheme.error else palette.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Danger Zone
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Data Cleanup", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.error)
                    if (activeRoomConfig.enabled) {
                        OutlinedButton(
                            onClick = { showDeleteRoomConfirm = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete Active Room from Firebase")
                        }
                    }
                    Button(
                        onClick = { showWipeConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("wipe_data_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(Modifier.height(0.dp))
                        Text("  Wipe All Chats & Local Data")
                    }
                }
            }
        }

        // App Version & Self-Update Footer
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = stringResource(
                                    R.string.app_version_format,
                                    BuildConfig.VERSION_NAME,
                                    BuildConfig.VERSION_CODE
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("settings_version_text")
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = {
                                if (checkingUpdates) return@OutlinedButton
                                checkingUpdates = true
                                updateStatusText = null
                                scope.launch {
                                    when (val res = AppUpdateManager.checkForUpdateResult(BuildConfig.VERSION_CODE)) {
                                        is UpdateCheckResult.UpdateAvailable -> {
                                            updateStatusText = null
                                            onUpdateAvailable(res.info)
                                        }

                                        is UpdateCheckResult.UpToDate -> {
                                            updateStatusIsError = false
                                            updateStatusText = upToDateMsg
                                        }

                                        is UpdateCheckResult.Failed -> {
                                            updateStatusIsError = true
                                            updateStatusText = checkFailedMsg
                                        }
                                    }
                                    checkingUpdates = false
                                }
                            },
                            enabled = !checkingUpdates,
                            modifier = Modifier.testTag("check_for_updates_button")
                        ) {
                            if (checkingUpdates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.checking_for_updates))
                            } else {
                                Icon(
                                    Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.check_for_updates))
                            }
                        }
                    }

                    if (!updateStatusText.isNullOrBlank()) {
                        Text(
                            text = updateStatusText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateStatusIsError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                palette.colorScheme.primary
                            }
                        )
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit App Lock PIN") },
            text = {
                OutlinedTextField(
                    value = pinDraft,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinDraft = it },
                    label = { Text("Enter 4 digits") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetPin(pinDraft)
                        showPinDialog = false
                    },
                    enabled = pinDraft.length == 4
                ) { Text("Save PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Wipe All Local Data?") },
            text = { Text("This clears all local chats, memories, PIN lock, theme preferences, and saved room settings on this phone.") },
            confirmButton = {
                Button(
                    onClick = { onWipeAllData(); showWipeConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Wipe Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteRoomConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteRoomConfirm = false },
            title = { Text("Delete Firebase Room Node?") },
            text = { Text("This removes /rooms/${activeRoomConfig.roomId} from your Firebase Realtime Database.") },
            confirmButton = {
                Button(
                    onClick = { onDeleteFirebaseRoom(); showDeleteRoomConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Room") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRoomConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Protect Backup (.funchat)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Choose a strong password to encrypt your chats with AES-256-GCM. You'll need it to restore.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = exportPasswordDraft,
                        onValueChange = { exportPasswordDraft = it },
                        label = { Text("Backup Password (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("export_backup_password")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingExportPassword = exportPasswordDraft
                        showExportDialog = false
                        exportLauncher.launch("funchat_backup.funchat")
                    },
                    enabled = exportPasswordDraft.length >= 4
                ) { Text("Choose File") }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = {
                showRestoreDialog = false
                pendingRestoreEnvelope = null
            },
            title = { Text("Unlock Backup File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the password used when this .funchat backup was created.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = restorePasswordDraft,
                        onValueChange = { restorePasswordDraft = it },
                        label = { Text("Backup Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("restore_backup_password")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val env = pendingRestoreEnvelope ?: return@Button
                        val pw = restorePasswordDraft
                        showRestoreDialog = false
                        pendingRestoreEnvelope = null
                        scope.launch {
                            backupBusy = true
                            backupStatus = null
                            val res = onRestoreBackup(env, pw)
                            res.fold(
                                onSuccess = {
                                    backupIsError = false
                                    backupStatus = "Backup restored! Your chats & memories are back."
                                },
                                onFailure = { err ->
                                    backupIsError = true
                                    backupStatus = err.message ?: "Incorrect password or corrupted .funchat file."
                                }
                            )
                            backupBusy = false
                        }
                    },
                    enabled = restorePasswordDraft.isNotEmpty()
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRestoreDialog = false
                    pendingRestoreEnvelope = null
                }) { Text("Cancel") }
            }
        )
    }
}
