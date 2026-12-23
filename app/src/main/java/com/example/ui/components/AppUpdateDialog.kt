package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.network.AppUpdateInfo
import com.example.network.AppUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

private sealed interface UpdateDialogPhase {
    data object Ready : UpdateDialogPhase
    data class Downloading(val progress: Float?) : UpdateDialogPhase
    data class AwaitingInstallPermission(val apkFile: File) : UpdateDialogPhase
    data class Error(val message: String) : UpdateDialogPhase
}

@Composable
fun AppUpdateDialog(
    updateInfo: AppUpdateInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val installFailedMsg = stringResource(R.string.update_install_failed)
    val permissionOpenFailedMsg = stringResource(R.string.update_permission_open_failed)
    val downloadFailedMsg = stringResource(R.string.update_download_failed)
    var phase by remember(updateInfo.versionCode) { mutableStateOf<UpdateDialogPhase>(UpdateDialogPhase.Ready) }
    var downloadJob by remember(updateInfo.versionCode) { mutableStateOf<Job?>(null) }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val current = phase
        if (current is UpdateDialogPhase.AwaitingInstallPermission) {
            if (AppUpdateManager.canRequestPackageInstalls(context)) {
                val launched = AppUpdateManager.launchApkInstaller(context, current.apkFile)
                if (launched) {
                    onDismiss()
                } else {
                    phase = UpdateDialogPhase.Error(installFailedMsg)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { downloadJob?.cancel() }
    }

    fun startInstallOrRequestPermission(apkFile: File) {
        if (AppUpdateManager.canRequestPackageInstalls(context)) {
            val launched = AppUpdateManager.launchApkInstaller(context, apkFile)
            if (launched) {
                onDismiss()
            } else {
                phase = UpdateDialogPhase.Error(installFailedMsg)
            }
        } else {
            phase = UpdateDialogPhase.AwaitingInstallPermission(apkFile)
            runCatching {
                unknownSourcesLauncher.launch(AppUpdateManager.buildUnknownSourcesSettingsIntent(context))
            }.onFailure {
                phase = UpdateDialogPhase.Error(permissionOpenFailedMsg)
            }
        }
    }

    fun startDownload() {
        downloadJob?.cancel()
        phase = UpdateDialogPhase.Downloading(progress = 0f)
        downloadJob = scope.launch {
            try {
                val result = AppUpdateManager.downloadApk(
                    context = context,
                    apkUrl = updateInfo.apkUrl,
                    onProgress = { fraction ->
                        phase = UpdateDialogPhase.Downloading(progress = fraction)
                    }
                )
                result.fold(
                    onSuccess = { apkFile -> startInstallOrRequestPermission(apkFile) },
                    onFailure = { err ->
                        phase = UpdateDialogPhase.Error(err.message ?: downloadFailedMsg)
                    }
                )
            } catch (_: CancellationException) {
                // User dismissed dialog while downloading.
            }
        }
    }

    val isDownloading = phase is UpdateDialogPhase.Downloading

    AlertDialog(
        onDismissRequest = {
            downloadJob?.cancel()
            onDismiss()
        },
        title = {
            Text(
                text = stringResource(R.string.update_available_title, updateInfo.versionName),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = updateInfo.changelog,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                when (val current = phase) {
                    is UpdateDialogPhase.Ready -> Unit
                    is UpdateDialogPhase.Downloading -> {
                        val p = current.progress
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (p != null) {
                                LinearProgressIndicator(
                                    progress = { p },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("update_progress_bar")
                                )
                                Text(
                                    text = stringResource(R.string.update_downloading_percent, (p * 100f).toInt()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .testTag("update_progress_bar")
                                )
                                Text(
                                    text = stringResource(R.string.update_downloading),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    is UpdateDialogPhase.AwaitingInstallPermission -> {
                        Text(
                            text = stringResource(R.string.update_allow_install_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is UpdateDialogPhase.Error -> {
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (val current = phase) {
                is UpdateDialogPhase.Ready -> {
                    Button(
                        onClick = { startDownload() },
                        modifier = Modifier.testTag("update_now_button")
                    ) {
                        Text(stringResource(R.string.update_now))
                    }
                }

                is UpdateDialogPhase.Downloading -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.testTag("update_now_button")
                    ) {
                        Text(stringResource(R.string.update_downloading_short))
                    }
                }

                is UpdateDialogPhase.AwaitingInstallPermission -> {
                    Button(
                        onClick = { startInstallOrRequestPermission(current.apkFile) },
                        modifier = Modifier.testTag("update_install_button")
                    ) {
                        Text(stringResource(R.string.update_install_now))
                    }
                }

                is UpdateDialogPhase.Error -> {
                    Button(
                        onClick = { startDownload() },
                        modifier = Modifier.testTag("update_retry_button")
                    ) {
                        Text(stringResource(R.string.update_retry))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    downloadJob?.cancel()
                    onDismiss()
                },
                modifier = Modifier.testTag("update_later_button")
            ) {
                Text(if (isDownloading) stringResource(R.string.update_cancel) else stringResource(R.string.update_later))
            }
        }
    )
}
