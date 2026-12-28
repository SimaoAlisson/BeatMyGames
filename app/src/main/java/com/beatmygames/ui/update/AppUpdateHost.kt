package com.beatmygames.ui.update

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.beatmygames.R
import com.beatmygames.data.cloud.AppUpdate
import com.beatmygames.data.cloud.AppUpdater
import com.beatmygames.ui.theme.ShelfColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AppUpdateHost(updater: AppUpdater) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingInstall by remember { mutableStateOf(false) }
    val apkFile = remember { File(context.cacheDir, "updates/BeatMyGames.apk") }

    fun installApk() {
        if (!apkFile.exists()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            pendingInstall = true
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        pendingInstall = false
        context.startActivity(intent)
    }

    LaunchedEffect(Unit) {
        update = withContext(Dispatchers.IO) { runCatching { updater.check() }.getOrNull() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (pendingInstall && apkFile.exists()) installApk()
    }

    val available = update ?: return
    AlertDialog(
        onDismissRequest = { if (!downloading) update = null },
        containerColor = ShelfColors.inkRaised,
        titleContentColor = ShelfColors.parchment,
        textContentColor = ShelfColors.mist,
        shape = RoundedCornerShape(12.dp),
        title = { Text(stringResource(R.string.update_title)) },
        text = {
            Column {
                Text(
                    error ?: if (downloading) {
                        stringResource(R.string.update_downloading, progress)
                    } else {
                        val notes = available.notes.takeIf { it.isNotBlank() }
                        val body = stringResource(R.string.update_body, available.versionName)
                        if (notes == null) body else "$body\n\n$notes"
                    }
                )
                if (downloading) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = ShelfColors.xbox,
                        trackColor = ShelfColors.blade
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !downloading,
                onClick = {
                    downloading = true
                    error = null
                    progress = 0
                    scope.launch {
                        val result = runCatching {
                            withContext(Dispatchers.IO) {
                                updater.download(available, apkFile) { value ->
                                    scope.launch { progress = value }
                                }
                            }
                        }
                        downloading = false
                        result.onSuccess { installApk() }
                            .onFailure { error = context.getString(R.string.update_failed) }
                    }
                }
            ) {
                Text(stringResource(R.string.update_now), color = ShelfColors.xbox)
            }
        },
        dismissButton = {
            TextButton(enabled = !downloading, onClick = { update = null }) {
                Text(stringResource(R.string.update_later), color = ShelfColors.parchment)
            }
        }
    )
}
