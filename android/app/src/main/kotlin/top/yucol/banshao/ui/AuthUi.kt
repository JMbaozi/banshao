package top.yucol.banshao.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.designsystem.GlassMode
import top.yucol.banshao.designsystem.GlassSurface

@Composable
fun AuthScreen(
    busy: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String) -> Unit
) {
    var registering by rememberSaveable { mutableStateOf(false) }
    var nickname by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val backdrop = rememberLayerBackdrop()

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            BanshaoPaperBackdrop(Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "半勺",
                color = BanshaoColors.Terracotta,
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                text = "生活没有标准配方",
                modifier = Modifier.padding(top = 2.dp),
                color = BanshaoColors.InkMuted,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(28.dp))
            GlassSurface(
                backdrop = backdrop,
                mode = GlassMode.Full,
                cornerRadius = 30.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text(
                        text = if (registering) "开一间两个人的厨房" else "回到我们的厨房",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BanshaoColors.Ink
                    )
                    Text(
                        text = if (registering) "先记下一道菜，就是开始。" else "登录后继续记录下一勺调整。",
                        modifier = Modifier.padding(top = 5.dp, bottom = 18.dp),
                        color = BanshaoColors.InkMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (registering) {
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { nickname = it.take(24) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("怎么称呼你") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim().take(320) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("邮箱") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(128) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (registering) "密码（至少 8 位）" else "密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!busy) {
                                    if (registering) onRegister(email, password, nickname)
                                    else onLogin(email, password)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (errorMessage != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clickable(onClick = onClearError),
                            color = ColorTokens.ErrorSoft,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                modifier = Modifier.padding(12.dp),
                                color = BanshaoColors.Danger,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (registering) onRegister(email, password, nickname)
                            else onLogin(email, password)
                        },
                        enabled = !busy && email.isNotBlank() && password.isNotBlank() &&
                            (!registering || nickname.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                            .height(52.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BanshaoColors.Terracotta
                        )
                    ) {
                        Text(
                            text = when {
                                busy -> "请稍候…"
                                registering -> "创建账号"
                                else -> "登录"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (registering) "已经有账号？直接登录" else "还没有账号？先开一间厨房",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable(enabled = !busy) {
                                registering = !registering
                                onClearError()
                            }
                            .padding(top = 18.dp, bottom = 4.dp),
                        color = BanshaoColors.TerracottaDark,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    nickname: String,
    busy: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onCreate: (String) -> Unit,
    onJoin: (String) -> Unit
) {
    var joining by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("我们的厨房") }
    var invite by rememberSaveable { mutableStateOf("") }
    val backdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            BanshaoPaperBackdrop(Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("最后一小步", color = BanshaoColors.Terracotta, fontWeight = FontWeight.Bold)
            Text(
                text = "$nickname，把菜单放进两个人的空间",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "一个人也能先用，另一个席位可以留给 TA。",
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                color = BanshaoColors.InkMuted
            )
            GlassSurface(
                backdrop = backdrop,
                mode = GlassMode.Full,
                cornerRadius = 28.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ModePill("新建厨房", selected = !joining) {
                            joining = false
                            onClearError()
                        }
                        ModePill("用邀请加入", selected = joining) {
                            joining = true
                            onClearError()
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    if (joining) {
                        OutlinedTextField(
                            value = invite,
                            onValueChange = { invite = it.take(500) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("邀请码或邀请链接") },
                            minLines = 2,
                            shape = RoundedCornerShape(14.dp)
                        )
                    } else {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(30) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("我们的空间叫什么") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .clickable(onClick = onClearError),
                            color = BanshaoColors.Danger
                        )
                    }
                    Button(
                        onClick = { if (joining) onJoin(invite) else onCreate(name) },
                        enabled = !busy && if (joining) invite.isNotBlank() else name.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp)
                            .height(52.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BanshaoColors.Terracotta
                        )
                    ) {
                        Text(
                            if (busy) "请稍候…" else if (joining) "加入这间厨房" else "开火，开始记菜",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) BanshaoColors.Terracotta else BanshaoColors.Surface,
        modifier = Modifier.clickable(enabled = !selected, onClick = onClick)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            color = if (selected) androidx.compose.ui.graphics.Color.White else BanshaoColors.Ink,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private object ColorTokens {
    val ErrorSoft = androidx.compose.ui.graphics.Color(0xFFFFF1EE)
}
