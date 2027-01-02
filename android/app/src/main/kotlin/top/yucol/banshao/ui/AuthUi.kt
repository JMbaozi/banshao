package top.yucol.banshao.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import top.yucol.banshao.designsystem.BanshaoColors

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

    Box(
        Modifier
            .fillMaxSize()
            .background(BanshaoColors.Field)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BanshaoMark(Modifier.size(70.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text = "半勺",
                        color = BanshaoColors.Ink,
                        style = MaterialTheme.typography.displaySmall
                    )
                    Text(
                        text = "生活没有标准配方",
                        modifier = Modifier.padding(top = 2.dp),
                        color = BanshaoColors.Mute,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            Spacer(Modifier.size(28.dp))
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = BanshaoColors.Plastic,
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
                        modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
                        color = BanshaoColors.Mute,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (registering) {
                        OutlinedTextField(
                            value = nickname,
                            onValueChange = { nickname = it.take(24) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("怎么称呼你") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = popFieldColors()
                        )
                        Spacer(Modifier.size(10.dp))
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
                        shape = RoundedCornerShape(18.dp),
                        colors = popFieldColors()
                    )
                    Spacer(Modifier.size(10.dp))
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
                        shape = RoundedCornerShape(18.dp),
                        colors = popFieldColors()
                    )
                    if (errorMessage != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clickable(onClick = onClearError),
                            color = BanshaoColors.Bubble,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = errorMessage,
                                modifier = Modifier.padding(12.dp),
                                color = BanshaoColors.Ink,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    PrimaryAction(
                        label = when {
                            busy -> "请稍候…"
                            registering -> "创建账号"
                            else -> "登录"
                        },
                        onClick = {
                            if (registering) onRegister(email, password, nickname)
                            else onLogin(email, password)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                        enabled = !busy && email.isNotBlank() && password.isNotBlank() &&
                            (!registering || nickname.isNotBlank())
                    )
                    Text(
                        text = if (registering) "已经有账号？直接登录" else "还没有账号？先开一间厨房",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable(enabled = !busy) {
                                registering = !registering
                                onClearError()
                            }
                            .padding(top = 18.dp, bottom = 4.dp),
                        color = BanshaoColors.Ink,
                        fontWeight = FontWeight.Bold,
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

    Box(
        Modifier
            .fillMaxSize()
            .background(BanshaoColors.Field)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BanshaoMark(Modifier.size(46.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "最后一小步",
                    color = BanshaoColors.Mute,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Text(
                text = "$nickname，把菜单放进两个人的空间",
                modifier = Modifier.padding(top = 16.dp),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "一个人也能先用，另一个席位可以留给 TA。",
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                color = BanshaoColors.Mute
            )
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = BanshaoColors.Plastic,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChoicePill("新建厨房", selected = !joining, onClick = {
                            joining = false
                            onClearError()
                        })
                        ChoicePill("用邀请加入", selected = joining, onClick = {
                            joining = true
                            onClearError()
                        })
                    }
                    Spacer(Modifier.size(18.dp))
                    if (joining) {
                        OutlinedTextField(
                            value = invite,
                            onValueChange = { invite = it.take(500) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("邀请码或邀请链接") },
                            minLines = 2,
                            shape = RoundedCornerShape(18.dp),
                            colors = popFieldColors()
                        )
                    } else {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it.take(30) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("我们的空间叫什么") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = popFieldColors()
                        )
                    }
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .clickable(onClick = onClearError),
                            color = BanshaoColors.SecondHand,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    PrimaryAction(
                        label = if (busy) "请稍候…" else if (joining) "加入这间厨房" else "开火，开始记菜",
                        onClick = { if (joining) onJoin(invite) else onCreate(name) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                        enabled = !busy && if (joining) invite.isNotBlank() else name.isNotBlank()
                    )
                }
            }
        }
    }
}

@Composable
private fun popFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = BanshaoColors.Ink,
    unfocusedTextColor = BanshaoColors.Ink,
    focusedContainerColor = BanshaoColors.Field,
    unfocusedContainerColor = BanshaoColors.Field,
    focusedBorderColor = BanshaoColors.Ink,
    unfocusedBorderColor = BanshaoColors.Line,
    focusedLabelColor = BanshaoColors.Ink,
    unfocusedLabelColor = BanshaoColors.Mute,
    cursorColor = BanshaoColors.SecondHand
)
