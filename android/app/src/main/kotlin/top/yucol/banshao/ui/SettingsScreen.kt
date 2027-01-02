package top.yucol.banshao.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yucol.banshao.BuildConfig
import top.yucol.banshao.data.SpaceDetailDto
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.update.UpdatePhase
import top.yucol.banshao.update.formatUpdateSize

@Composable
fun SettingsScreen(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    var tab by rememberSaveable { mutableStateOf("space") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 112.dp)
    ) {
        ScreenHeader(
            eyebrow = "我们",
            title = if (tab == "space") "空间与成员" else "关于我的这一半",
            subtitle = if (tab == "space") {
                "一份菜单，两个席位。这里管理你们共同的小厨房。"
            } else {
                "管理显示给对方的称呼、邮箱和登录密码。"
            }
        )
        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            color = BanshaoColors.Plastic
        ) {
            Row(Modifier.padding(4.dp)) {
                SettingsTab("空间与成员", tab == "space", Modifier.weight(1f)) {
                    tab = "space"
                    viewModel.loadSpace()
                }
                SettingsTab("账号设置", tab == "account", Modifier.weight(1f)) {
                    tab = "account"
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (tab == "space") {
            SpaceSettingsContent(state, viewModel)
        } else {
            AccountSettingsContent(state, viewModel)
        }
    }
}

@Composable
private fun SettingsTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) BanshaoColors.Ink else BanshaoColors.Plastic
    ) {
        Text(
            label,
            modifier = Modifier.padding(vertical = 10.dp),
            color = if (selected) BanshaoColors.Field else BanshaoColors.Ink,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun AppUpdateCard(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    val update = state.update
    val available = update.update
    PaperCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("应用更新", style = MaterialTheme.typography.titleLarge)
                Text(
                    "当前版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                    modifier = Modifier.padding(top = 3.dp),
                    color = BanshaoColors.InkMuted,
                    fontSize = 12.sp
                )
            }
            if (available != null) {
                Text(
                    "v${available.versionName}",
                    color = BanshaoColors.Terracotta,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (!update.enabled) {
            Text(
                "当前是开发或预览构建，不检查正式版本更新。",
                modifier = Modifier.padding(top = 10.dp),
                color = BanshaoColors.InkMuted,
                fontSize = 13.sp
            )
            return@PaperCard
        }

        when (update.phase) {
            UpdatePhase.Checking -> {
                Text(
                    "正在向更新服务确认版本…",
                    modifier = Modifier.padding(top = 10.dp),
                    color = BanshaoColors.InkMuted,
                    fontSize = 13.sp
                )
                SecondaryAction(
                    "正在检查",
                    {},
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    enabled = false
                )
            }
            UpdatePhase.Downloading -> {
                val version = available?.versionName ?: ""
                LinearProgressIndicator(
                    progress = { update.progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    color = BanshaoColors.Terracotta,
                    trackColor = BanshaoColors.SurfaceMuted
                )
                Text(
                    "正在下载 v$version：${(update.progress * 100).toInt()}%",
                    modifier = Modifier.padding(top = 8.dp),
                    color = BanshaoColors.InkMuted,
                    fontSize = 13.sp
                )
                SecondaryAction(
                    "取消下载",
                    viewModel::cancelUpdateDownload,
                    Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
            UpdatePhase.AwaitingConfirmation -> {
                Text(
                    available?.let { "v${it.versionName} 已下载并校验，请在系统安装界面确认覆盖安装。" }
                        ?: "请在系统安装界面确认覆盖安装。",
                    modifier = Modifier.padding(top = 10.dp),
                    color = BanshaoColors.Herb,
                    fontSize = 13.sp
                )
                PrimaryAction(
                    "重新打开安装",
                    viewModel::startUpdate,
                    Modifier.fillMaxWidth().padding(top = 10.dp)
                )
            }
            UpdatePhase.Available -> {
                if (available != null) {
                    Text(
                        "新版本 ${available.versionName} 已准备好，安装包 ${formatUpdateSize(available.sizeBytes)}。" +
                            if (available.mandatory) " 这个版本需要更新后才能继续使用。" else "",
                        modifier = Modifier.padding(top = 10.dp),
                        color = BanshaoColors.InkMuted,
                        fontSize = 13.sp
                    )
                    update.message?.let { message ->
                        Text(
                            message,
                            modifier = Modifier.padding(top = 8.dp),
                            color = if (update.permissionRequired) BanshaoColors.Terracotta else BanshaoColors.Danger,
                            fontSize = 13.sp
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PrimaryAction(
                            if (update.permissionRequired) "继续安装" else "下载并更新",
                            viewModel::startUpdate,
                            Modifier.weight(1f)
                        )
                        SecondaryAction(
                            "更新说明",
                            viewModel::showUpdateDialog,
                            Modifier.weight(1f)
                        )
                    }
                } else {
                    SecondaryAction(
                        "检查更新",
                        viewModel::checkForUpdates,
                        Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                }
            }
            UpdatePhase.Idle -> {
                Text(
                    "启动时会自动检查，也可以随时手动确认。",
                    modifier = Modifier.padding(top = 10.dp),
                    color = BanshaoColors.InkMuted,
                    fontSize = 13.sp
                )
                SecondaryAction(
                    "检查更新",
                    viewModel::checkForUpdates,
                    Modifier.fillMaxWidth().padding(top = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SpaceSettingsContent(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    val detail = state.spaceDetail?.takeIf { it.id == state.activeSpace?.id }
    var newSpaceName by rememberSaveable { mutableStateOf("") }
    var inviteInput by rememberSaveable { mutableStateOf("") }
    var deleteDialog by remember { mutableStateOf(false) }
    var leaveDialog by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var renameValue by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current

    if (detail == null) {
        if (state.spaceLoading) {
            LoadingPanel("正在打开这间厨房…")
        } else {
            EmptyPaper("空间信息暂时打不开", "稍后下拉刷新，或切换一次页面再试。")
        }
    } else {
        val isOwner = detail.ownerId == state.user?.id
        SpaceInformationCard(detail, isOwner, renameOpen, renameValue, {
            renameOpen = !renameOpen
            renameValue = detail.name
        }, { renameValue = it.take(30) }, {
            viewModel.renameSpace(renameValue)
            renameOpen = false
        }, state.busy)

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("这间厨房的成员", style = MaterialTheme.typography.titleLarge)
                Text("${detail.memberCount} / 2", color = BanshaoColors.InkMuted, fontWeight = FontWeight.Bold)
            }
            detail.members.forEach { member ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .background(BanshaoColors.SurfaceMuted, RoundedCornerShape(16.dp))
                        .padding(13.dp)
                ) {
                    Text(
                        member.nickname + if (member.userId == state.user?.id) "（我）" else "",
                        fontWeight = FontWeight.Bold
                    )
                    Text(member.email, color = BanshaoColors.InkMuted, fontSize = 12.sp)
                    Text(
                        if (member.role == "owner") "厨房创建者" else "一起做饭的人",
                        color = BanshaoColors.Mute,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
            if (detail.memberCount < 2) {
                Text(
                    "另一个席位还空着",
                    modifier = Modifier.padding(top = 12.dp),
                    color = BanshaoColors.InkMuted
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Text("邀请另一位饭搭子", style = MaterialTheme.typography.titleLarge)
            when {
                detail.memberCount >= 2 -> Text(
                    "两个席位都坐满了。想换人时，需要现有成员先离开，或由创建者删除空间。",
                    modifier = Modifier.padding(top = 8.dp),
                    color = BanshaoColors.InkMuted
                )
                !isOwner -> Text(
                    "只有空间创建者可以生成邀请。让 TA 来「我们」里点一下就好。",
                    modifier = Modifier.padding(top = 8.dp),
                    color = BanshaoColors.InkMuted
                )
                else -> {
                    Text(
                        "邀请七天内有效、只能使用一次。重新生成后，旧链接会立刻失效。",
                        modifier = Modifier.padding(top = 8.dp),
                        color = BanshaoColors.InkMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val invite = state.invite
                    if (invite == null) {
                        PrimaryAction(
                            if (state.busy) "正在生成…" else "生成一次性邀请",
                            viewModel::createInvite,
                            Modifier.fillMaxWidth().padding(top = 12.dp),
                            enabled = !state.busy
                        )
                    } else {
                        Text(
                            invite.inviteUrl,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .background(BanshaoColors.SurfaceMuted, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            fontSize = 12.sp
                        )
                        Text(
                            "有效期至 ${displayDate(invite.expiresAt, includeTime = true)}。关闭后不会再次显示明文。",
                            modifier = Modifier.padding(top = 6.dp),
                            color = BanshaoColors.InkMuted,
                            fontSize = 11.sp
                        )
                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PrimaryAction(
                                "复制邀请链接",
                                {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("半勺邀请", invite.inviteUrl))
                                },
                                Modifier.weight(1f)
                            )
                            SecondaryAction("关闭", viewModel::clearInvite, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Text(
                if (isOwner) "删除这间厨房" else "离开这间厨房",
                style = MaterialTheme.typography.titleLarge,
                color = BanshaoColors.Danger
            )
            Text(
                if (isOwner) {
                    "会永久删除空间里的菜品、版本、试吃、烹饪记录和图片，无法恢复。"
                } else {
                    "离开后，你在这个空间里的试吃评分会被删除；你创建的菜品和版本会留下。"
                },
                modifier = Modifier.padding(top = 7.dp),
                color = BanshaoColors.InkMuted,
                style = MaterialTheme.typography.bodyMedium
            )
            SecondaryAction(
                if (isOwner) "删除空间" else "离开空间",
                { if (isOwner) deleteDialog = true else leaveDialog = true },
                Modifier.padding(top = 10.dp)
            )
        }
    }

    Spacer(Modifier.height(18.dp))
    PaperCard(Modifier.fillMaxWidth()) {
        Text("再开一间或加入别人", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = newSpaceName,
            onValueChange = { newSpaceName = it.take(30) },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            label = { Text("新空间名字") },
            placeholder = { Text("例如：周末小灶") },
            singleLine = true,
            shape = RoundedCornerShape(18.dp)
        )
        SecondaryAction(
            "创建并进入",
            {
                viewModel.createSpace(newSpaceName)
                newSpaceName = ""
            },
            Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = newSpaceName.isNotBlank() && !state.busy
        )
        OutlinedTextField(
            value = inviteInput,
            onValueChange = { inviteInput = it.take(500) },
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            label = { Text("邀请码或邀请链接") },
            placeholder = { Text("粘贴对方发来的链接") },
            minLines = 2,
            shape = RoundedCornerShape(18.dp)
        )
        SecondaryAction(
            "接受邀请并加入",
            {
                viewModel.acceptInvite(inviteInput)
                inviteInput = ""
            },
            Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = inviteInput.isNotBlank() && !state.busy
        )
    }

    if (deleteDialog && detail != null) {
        DeleteSpaceDialog(detail, { deleteDialog = false }, { name ->
            deleteDialog = false
            viewModel.deleteSpace(name)
        })
    }
    if (leaveDialog) {
        AlertDialog(
            onDismissRequest = { leaveDialog = false },
            title = { Text("离开这间厨房？") },
            text = { Text("你的试吃评分会被删除，菜品和版本会留给另一位成员。之后需要新的邀请才能再次加入。") },
            confirmButton = {
                TextButton(onClick = {
                    leaveDialog = false
                    viewModel.leaveSpace()
                }) { Text("确认离开", color = BanshaoColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { leaveDialog = false }) { Text("再想想") } }
        )
    }
}

@Composable
private fun SpaceInformationCard(
    detail: SpaceDetailDto,
    isOwner: Boolean,
    renameOpen: Boolean,
    renameValue: String,
    onToggleRename: () -> Unit,
    onRenameChange: (String) -> Unit,
    onRenameSave: () -> Unit,
    busy: Boolean
) {
    PaperCard(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("在我们的菜单上", color = BanshaoColors.Mute, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(detail.name, style = MaterialTheme.typography.headlineMedium)
                Text("创建于 ${displayDate(detail.createdAt)}", color = BanshaoColors.InkMuted, fontSize = 12.sp)
            }
            if (isOwner) {
                SecondaryAction(if (renameOpen) "取消" else "改名", onToggleRename)
            }
        }
        if (renameOpen) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = onRenameChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp)
                )
                PrimaryAction(
                    "保存",
                    onRenameSave,
                    enabled = renameValue.isNotBlank() && !busy
                )
            }
        }
    }
}

@Composable
private fun DeleteSpaceDialog(
    detail: SpaceDetailDto,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var confirmName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("真的要删除吗？") },
        text = {
            Column {
                Text("「${detail.name}」里的所有内容都会永久消失，包括图片与两位成员的记录。")
                OutlinedTextField(
                    value = confirmName,
                    onValueChange = { confirmName = it.take(30) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    label = { Text("输入「${detail.name}」确认") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(confirmName) },
                enabled = confirmName == detail.name
            ) { Text("永久删除", color = BanshaoColors.Danger) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

@Composable
private fun AccountSettingsContent(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    var nickname by rememberSaveable { mutableStateOf(state.user?.nickname.orEmpty()) }
    var currentPassword by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var passwordError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.user?.nickname) {
        if (state.user?.nickname != null) nickname = state.user.nickname
    }

    PaperCard(Modifier.fillMaxWidth(), color = BanshaoColors.Lemon) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("这一半", color = BanshaoColors.Ink.copy(alpha = 0.65f), fontSize = 12.sp)
                Text(state.user?.nickname.orEmpty(), style = MaterialTheme.typography.headlineMedium)
                Text(
                    state.user?.email.orEmpty(),
                    modifier = Modifier.padding(top = 2.dp),
                    color = BanshaoColors.Ink.copy(alpha = 0.68f)
                )
                SecondaryAction(
                    if (state.busy) "正在退出…" else "退出当前账号",
                    viewModel::logout,
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    enabled = !state.busy
                )
            }
            PopWatch(
                modifier = Modifier
                    .padding(start = 10.dp)
                    .width(82.dp)
                    .height(146.dp),
                strapColor = BanshaoColors.Sky,
                caseColor = BanshaoColors.Bubble,
                dialColor = BanshaoColors.Field,
                handAngle = 28f
            )
        }
    }
    Spacer(Modifier.height(14.dp))
    PaperCard(Modifier.fillMaxWidth()) {
        Text("昵称", style = MaterialTheme.typography.titleLarge)
        Text(
            "对方在菜单和评分里看到的称呼",
            color = BanshaoColors.InkMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 3.dp)
        )
        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it.take(24) },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            singleLine = true,
            shape = RoundedCornerShape(18.dp)
        )
        SecondaryAction(
            "保存昵称",
            { viewModel.updateNickname(nickname) },
            Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = nickname.isNotBlank() && nickname.trim() != state.user?.nickname && !state.busy
        )
    }
    Spacer(Modifier.height(14.dp))
    PaperCard(Modifier.fillMaxWidth()) {
        Text("修改密码", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = currentPassword,
            onValueChange = { currentPassword = it.take(128) },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            label = { Text("当前密码") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(18.dp)
        )
        OutlinedTextField(
            value = newPassword,
            onValueChange = { newPassword = it.take(128); passwordError = null },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            label = { Text("新密码（至少 8 位）") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(18.dp)
        )
        passwordError?.let {
            Text(it, color = BanshaoColors.Danger, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        Text(
            "修改后，其他设备上的会话会退出；这台设备会保持登录。",
            modifier = Modifier.padding(top = 8.dp),
            color = BanshaoColors.InkMuted,
            fontSize = 12.sp
        )
        SecondaryAction(
            "更新密码",
            {
                if (newPassword.length < 8) {
                    passwordError = "新密码至少 8 位，不用复杂符号也可以。"
                } else {
                    viewModel.changePassword(currentPassword, newPassword)
                    currentPassword = ""
                    newPassword = ""
                }
            },
            Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = currentPassword.isNotBlank() && newPassword.isNotBlank() && !state.busy
        )
    }
    Spacer(Modifier.height(14.dp))
    AppUpdateCard(state, viewModel)
}
