package top.yucol.banshao.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yucol.banshao.BuildConfig
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.update.UpdatePhase
import top.yucol.banshao.update.UpdateUiState
import top.yucol.banshao.update.formatUpdateSize

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onDismiss: () -> Unit,
    onStart: () -> Unit,
    onCancelDownload: () -> Unit
) {
    val available = state.update
    if (!state.dialogVisible || available == null) return
    val downloading = state.phase == UpdatePhase.Downloading
    val awaitingConfirmation = state.phase == UpdatePhase.AwaitingConfirmation
    val mandatory = available.mandatory

    AlertDialog(
        onDismissRequest = {
            if (!downloading && !mandatory) onDismiss()
        },
        title = {
            Text(
                when {
                    mandatory -> "需要更新后才能继续"
                    else -> "发现新版本 ${available.versionName}"
                }
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "当前 ${BuildConfig.VERSION_NAME} → ${available.versionName}",
                    color = BanshaoColors.InkMuted,
                    fontSize = 13.sp
                )
                if (available.releaseNotes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    available.releaseNotes.forEach { note ->
                        Text(
                            "· $note",
                            modifier = Modifier.padding(bottom = 5.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "安装包 ${formatUpdateSize(available.sizeBytes)} · 覆盖安装不会清除菜单和草稿",
                    color = BanshaoColors.InkMuted,
                    fontSize = 12.sp
                )
                when (state.phase) {
                    UpdatePhase.Downloading -> {
                        Spacer(Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = BanshaoColors.Terracotta,
                            trackColor = BanshaoColors.SurfaceMuted
                        )
                        Text(
                            "正在下载 ${(state.progress * 100).toInt()}%",
                            modifier = Modifier.padding(top = 8.dp),
                            color = BanshaoColors.InkMuted,
                            fontSize = 12.sp
                        )
                    }
                    UpdatePhase.AwaitingConfirmation -> {
                        Text(
                            "更新包已校验并交给系统。请在安装界面确认覆盖安装。",
                            modifier = Modifier.padding(top = 12.dp),
                            color = BanshaoColors.Herb,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    else -> Unit
                }
                state.message?.let { message ->
                    Text(
                        message,
                        modifier = Modifier.padding(top = 12.dp),
                        color = if (state.permissionRequired) BanshaoColors.Terracotta else BanshaoColors.Danger,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            when (state.phase) {
                UpdatePhase.Downloading -> Unit
                UpdatePhase.AwaitingConfirmation -> {
                    TextButton(onClick = onStart) { Text("重新打开安装") }
                }
                else -> {
                    TextButton(onClick = onStart) {
                        Text(
                            if (state.permissionRequired) "继续安装" else "下载并更新",
                            color = BanshaoColors.Terracotta,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        dismissButton = {
            when {
                downloading -> TextButton(onClick = onCancelDownload) {
                    Text("取消下载", color = BanshaoColors.InkMuted)
                }
                !mandatory -> TextButton(onClick = onDismiss) {
                    Text(if (awaitingConfirmation) "稍后安装" else "稍后提醒", color = BanshaoColors.InkMuted)
                }
            }
        },
        containerColor = BanshaoColors.Paper
    )
}
