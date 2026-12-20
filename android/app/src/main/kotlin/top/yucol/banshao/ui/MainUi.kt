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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import top.yucol.banshao.BuildConfig
import top.yucol.banshao.data.CountsDto
import top.yucol.banshao.data.DishCardDto
import top.yucol.banshao.data.TonightItemDto
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.designsystem.GlassMode
import top.yucol.banshao.designsystem.GlassSurface

private data class NavDestination(val label: String, val mark: String)

private val destinations = listOf(
    NavDestination("首页", "⌂"),
    NavDestination("菜单", "☰"),
    NavDestination("记一笔", "+"),
    NavDestination("我们", "○")
)

@Composable
fun MainScreen(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showTonight by rememberSaveable { mutableStateOf(false) }
    val backdrop = rememberLayerBackdrop()
    Box(
        Modifier
            .fillMaxSize()
            .background(BanshaoColors.Paper)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            BanshaoPaperBackdrop(Modifier.fillMaxSize())
            when (selectedTab) {
                0 -> HomeTab(
                    state = state,
                    onSwitchSpace = {
                        val spaces = state.spaces
                        val current = spaces.indexOfFirst { it.id == state.activeSpace?.id }
                        if (spaces.size > 1) {
                            viewModel.switchSpace(spaces[(current + 1) % spaces.size].id)
                        }
                    },
                    onOpenTonight = {
                        viewModel.clearTonight()
                        viewModel.loadTonight()
                        showTonight = true
                    }
                )
                1 -> MenuTab(state, viewModel)
                2 -> CreateTab(state, viewModel) { selectedTab = 1 }
                else -> SettingsTab(state, onLogout = viewModel::logout)
            }
        }

        if (state.errorMessage != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .clickable(onClick = viewModel::clearError),
                color = Color(0xFFFFF1EE),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 5.dp
            ) {
                Text(
                    text = state.errorMessage,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = BanshaoColors.Danger,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        GlassSurface(
            backdrop = backdrop,
            mode = GlassMode.Full,
            cornerRadius = 28.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .fillMaxWidth()
                .height(72.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, item ->
                    val selected = selectedTab == index
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = index }
                            .padding(vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (item.mark == "+") 36.dp else 28.dp)
                                .background(
                                    if (selected) BanshaoColors.Terracotta else Color.Transparent,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.mark,
                                color = if (selected) Color.White else BanshaoColors.InkMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (item.mark == "+") 24.sp else 18.sp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = if (selected) BanshaoColors.Terracotta else BanshaoColors.InkMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (showTonight) {
            TonightOverlay(
                state = state,
                backdrop = backdrop,
                onReroll = {
                    state.tonight?.items?.map { it.dish.id }?.let(viewModel::loadTonight)
                },
                onDismiss = {
                    showTonight = false
                    viewModel.clearTonight()
                }
            )
        }
    }
}

@Composable
private fun HomeTab(
    state: BanshaoUiState,
    onSwitchSpace: () -> Unit,
    onOpenTonight: () -> Unit
) {
    val overview = state.overview
    val active = state.activeSpace
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 118.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "半勺",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BanshaoColors.Terracotta
                )
                Text(
                    text = "生活没有标准配方",
                    color = BanshaoColors.InkMuted,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = BanshaoColors.Surface.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                modifier = Modifier.clickable(onClick = onSwitchSpace)
            ) {
                Text(
                    text = "${active?.name ?: "我们的厨房"}  ${if (state.spaces.size > 1) "⇄" else "⌄"}",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "${state.user?.nickname.orEmpty()}，今晚想吃点什么？",
            style = MaterialTheme.typography.headlineMedium,
            color = BanshaoColors.Ink
        )
        Text(
            text = "菜单不是收藏夹，是帮你们决定下一顿的小纸条。",
            modifier = Modifier.padding(top = 7.dp),
            color = BanshaoColors.InkMuted
        )
        Spacer(Modifier.height(22.dp))
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = BanshaoColors.Terracotta,
            shadowElevation = 10.dp,
            modifier = Modifier.clickable(onClick = onOpenTonight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text("今 晚 决 策", color = BanshaoColors.Yolk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "让菜单替你们\n做个决定。",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = "从你们的当前版本里，端出今晚这一道。",
                    modifier = Modifier.padding(top = 8.dp),
                    color = Color.White.copy(alpha = 0.82f)
                )
                Spacer(Modifier.height(20.dp))
                Surface(shape = RoundedCornerShape(50), color = Color(0xFFFFF8E9)) {
                    Text(
                        text = "帮我们选一道  →",
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        color = BanshaoColors.TerracottaDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        CountsPanel(overview?.counts ?: CountsDto())
        Spacer(Modifier.height(26.dp))
        SectionHeading("正在实验", "${overview?.recentExperiments?.size ?: 0} 道")
        if (overview?.recentExperiments.isNullOrEmpty()) {
            PaperMessage("还没有正在实验的菜。先记下一道，哪怕只是微波炉蛋糕。")
        } else {
            overview.recentExperiments.forEach { dish ->
                DishRow(dish)
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionHeading("最近做过", "${overview?.recentCookLogs?.size ?: 0} 次")
        if (overview?.recentCookLogs.isNullOrEmpty()) {
            PaperMessage("还没开火记录。做好一道菜后，点一下「我做好了」。")
        } else {
            overview.recentCookLogs.forEach { log ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = BanshaoColors.Surface,
                    shadowElevation = 1.dp
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            "${log.dishName} · v${log.versionNo}",
                            fontWeight = FontWeight.Bold
                        )
                        log.note?.let {
                            Text(
                                it,
                                modifier = Modifier.padding(top = 3.dp),
                                color = BanshaoColors.InkMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CountsPanel(counts: CountsDto) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = BanshaoColors.Surface,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CountCell(counts.dishes, "道菜")
            CountCell(counts.versions, "个版本")
            CountCell(counts.cookedThisMonth, "次烹饪")
            CountCell(counts.failedVersions, "个翻车")
        }
    }
}

@Composable
private fun CountCell(value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value.toString(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 25.sp
        )
        Text(label, color = BanshaoColors.InkMuted, fontSize = 11.sp)
    }
}

@Composable
private fun SectionHeading(title: String, trailing: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(trailing, color = BanshaoColors.InkMuted, fontSize = 12.sp)
    }
}

@Composable
private fun PaperMessage(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = BanshaoColors.SurfaceMuted
    ) {
        Text(
            text,
            modifier = Modifier.padding(18.dp),
            color = BanshaoColors.InkMuted,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun DishRow(dish: DishCardDto) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = BanshaoColors.Surface,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(BanshaoColors.TerracottaSoft, RoundedCornerShape(17.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("🥣", fontSize = 25.sp)
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(dish.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    dish.currentVersion?.changeSummary ?: "等第一次复刻",
                    modifier = Modifier.padding(top = 3.dp),
                    color = BanshaoColors.InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            dish.currentVersion?.let { version ->
                Surface(shape = RoundedCornerShape(50), color = BanshaoColors.SurfaceMuted) {
                    Text(
                        "v${version.versionNo}",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuTab(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("all") }
    val filtered = state.dishes.filter { dish ->
        (status == "all" || dish.status == status) &&
            (query.isBlank() || dish.name.contains(query, ignoreCase = true) ||
                dish.tags.any { it.contains(query, ignoreCase = true) })
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("我们的菜单", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "不是菜谱仓库，是你们真正做过的味道。",
                    color = BanshaoColors.InkMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                "刷新",
                color = BanshaoColors.Terracotta,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable(onClick = viewModel::refresh)
                    .padding(10.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it.take(60) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("搜菜名、食材或标签") },
            singleLine = true,
            shape = RoundedCornerShape(50)
        )
        Row(
            modifier = Modifier.padding(top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all" to "全部", "signature" to "招牌", "experiment" to "实验中", "remake" to "待复刻")
                .forEach { (value, label) ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (status == value) BanshaoColors.Terracotta else BanshaoColors.Surface,
                        modifier = Modifier.clickable { status = value }
                    ) {
                        Text(
                            label,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            color = if (status == value) Color.White else BanshaoColors.Ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    PaperMessage(
                        if (query.isBlank() && status == "all") "菜单还是空的。先做一道，哪怕只是微波炉蛋糕。"
                        else "筛选有点严格，放宽条件试试。"
                    )
                }
            }
            items(filtered, key = { it.id }) { dish -> DishRow(dish) }
        }
    }
}

@Composable
private fun CreateTab(
    state: BanshaoUiState,
    viewModel: BanshaoViewModel,
    onSaved: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var summary by rememberSaveable { mutableStateOf("") }
    var outcome by rememberSaveable { mutableStateOf("partial") }
    val initialCount = remember { state.dishes.size }
    androidx.compose.runtime.LaunchedEffect(state.dishes.size, state.busy) {
        if (!state.busy && state.errorMessage == null && state.dishes.size > initialCount) {
            name = ""
            summary = ""
            onSaved()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 20.dp, bottom = 118.dp)
    ) {
        Text("30 秒记一笔", color = BanshaoColors.Terracotta, fontWeight = FontWeight.Bold)
        Text(
            "把这一次的味道留下来",
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            "先记菜名、这次改了什么和结果，其余字段之后在 Web 端也能继续补。",
            modifier = Modifier.padding(top = 6.dp, bottom = 20.dp),
            color = BanshaoColors.InkMuted
        )
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = BanshaoColors.Surface,
            shadowElevation = 4.dp
        ) {
            Column(Modifier.padding(20.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("菜名") },
                    placeholder = { Text("例如：微波炉巧克力蛋糕") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("这次改了什么") },
                    placeholder = { Text("糖减到 30g，700W 3 分钟。") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp)
                )
                Text(
                    "这次的结果",
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "untested" to "还没试",
                        "success" to "成功",
                        "partial" to "还行",
                        "failed" to "翻车"
                    ).forEach { (value, label) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (outcome == value) BanshaoColors.Terracotta else BanshaoColors.SurfaceMuted,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { outcome = value }
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(vertical = 11.dp),
                                color = if (outcome == value) Color.White else BanshaoColors.Ink,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Button(
                    onClick = { viewModel.createDish(name, summary, outcome) },
                    enabled = !state.busy && name.isNotBlank() && summary.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BanshaoColors.Terracotta
                    )
                ) {
                    Text(if (state.busy) "正在保存…" else "存进我们的菜单", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(state: BanshaoUiState, onLogout: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 118.dp)
    ) {
        Text("我们", color = BanshaoColors.Terracotta, fontWeight = FontWeight.Bold)
        Text("账号与空间", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(20.dp))
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = BanshaoColors.Surface,
            shadowElevation = 4.dp
        ) {
            Column(Modifier.padding(22.dp)) {
                Text("这一半", color = BanshaoColors.InkMuted, fontSize = 12.sp)
                Text(
                    state.user?.nickname.orEmpty(),
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(state.user?.email.orEmpty(), color = BanshaoColors.InkMuted)
            }
        }
        Spacer(Modifier.height(12.dp))
        state.spaces.forEach { space ->
            val selected = space.id == state.activeSpace?.id
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(20.dp),
                color = if (selected) BanshaoColors.TerracottaSoft else BanshaoColors.Surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(space.name, fontWeight = FontWeight.Bold)
                        Text(
                            "${space.memberCount} 位成员 · ${if (space.role == "owner") "创建者" else "成员"}",
                            color = BanshaoColors.InkMuted,
                            fontSize = 12.sp
                        )
                    }
                    if (selected) {
                        Text("当前", color = BanshaoColors.Terracotta, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onLogout,
            enabled = !state.busy,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = BanshaoColors.Danger
            )
        ) {
            Text(if (state.busy) "正在退出…" else "退出当前账号", fontWeight = FontWeight.Bold)
        }
        Text(
            "版本 ${BuildConfig.VERSION_NAME} · A1/A2 开发切片 · Token 保存在 Android Keystore 加密存储中",
            modifier = Modifier.padding(top = 16.dp),
            color = BanshaoColors.InkMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun TonightOverlay(
    state: BanshaoUiState,
    backdrop: com.kyant.backdrop.Backdrop,
    onReroll: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BanshaoColors.Ink.copy(alpha = 0.3f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        GlassSurface(
            backdrop = backdrop,
            mode = GlassMode.Full,
            cornerRadius = 30.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .navigationBarsPadding()
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("今晚吃什么", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "关闭",
                        color = BanshaoColors.Terracotta,
                        modifier = Modifier
                            .clickable(onClick = onDismiss)
                            .padding(8.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (state.busy && state.tonight == null) {
                    Text("正在翻菜单…", color = BanshaoColors.InkMuted)
                } else if (state.tonight?.items.isNullOrEmpty()) {
                    Text(
                        "筛选有点严格，或者还没有带成功版本的当前菜。先去记一笔吧。",
                        color = BanshaoColors.InkMuted
                    )
                } else {
                    state.tonight?.items?.forEach { item -> TonightItemRow(item) }
                    Button(
                        onClick = onReroll,
                        enabled = !state.busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BanshaoColors.Terracotta
                        )
                    ) {
                        Text("换一批", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TonightItemRow(item: TonightItemDto) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = BanshaoColors.Surface.copy(alpha = 0.88f)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(item.dish.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(
                    "v${item.versionNo}",
                    fontFamily = FontFamily.Monospace,
                    color = BanshaoColors.InkMuted,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                item.reason,
                modifier = Modifier.padding(top = 4.dp),
                color = BanshaoColors.InkMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
