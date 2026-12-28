package top.yucol.banshao.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yucol.banshao.data.CountsDto
import top.yucol.banshao.data.DishDto
import top.yucol.banshao.designsystem.BanshaoColors

@Composable
fun HomeScreen(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    val overview = state.overview
    var spaceMenuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 112.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("半勺", style = MaterialTheme.typography.headlineMedium, color = BanshaoColors.Terracotta)
                Text("生活没有标准配方", color = BanshaoColors.InkMuted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                SecondaryAction(
                    label = "${state.activeSpace?.name ?: "我们的厨房"}  ▾",
                    onClick = { spaceMenuOpen = true }
                )
                Text(
                    if (state.overviewLoading) "正在刷新…" else "刷新首页",
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable(enabled = !state.overviewLoading, onClick = viewModel::refresh)
                        .padding(4.dp),
                    color = BanshaoColors.Terracotta,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                DropdownMenu(expanded = spaceMenuOpen, onDismissRequest = { spaceMenuOpen = false }) {
                    state.spaces.forEach { space ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (space.id == state.activeSpace?.id) "✓ ${space.name}" else space.name,
                                    fontWeight = if (space.id == state.activeSpace?.id) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                spaceMenuOpen = false
                                viewModel.switchSpace(space.id)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("管理和加入空间…", color = BanshaoColors.Terracotta) },
                        onClick = {
                            spaceMenuOpen = false
                            viewModel.navigate(AppTab.Settings)
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Text(
            "${state.user?.nickname.orEmpty()}，今晚想吃点什么？",
            style = MaterialTheme.typography.headlineMedium,
            color = BanshaoColors.Ink
        )
        Text(
            "菜单不是收藏夹，是帮你们决定下一顿的小纸条。",
            modifier = Modifier.padding(top = 7.dp),
            color = BanshaoColors.InkMuted
        )

        if (overview != null && overview.space.memberCount < 2) {
            PaperCard(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                color = Color(0xFFFFF6E2),
                padding = 15.dp
            ) {
                Text("另一个席位还空着", fontWeight = FontWeight.Bold, color = Color(0xFF7A541D))
                Text(
                    "发一枚邀请，让 TA 也来改半勺糖。",
                    modifier = Modifier.padding(top = 3.dp),
                    color = BanshaoColors.InkMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "去邀请  →",
                    color = BanshaoColors.Terracotta,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .then(Modifier)
                        .clickableNoIndication { viewModel.navigate(AppTab.Settings) }
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        PaperCard(
            modifier = Modifier.fillMaxWidth(),
            color = BanshaoColors.Terracotta,
            onClick = viewModel::openTonight
        ) {
            Text("今 晚 决 策", color = BanshaoColors.Yolk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(
                "让菜单替你们\n做个决定。",
                modifier = Modifier.padding(top = 14.dp),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                "按设备和时间筛一筛，从当前版本里端出今晚这一道。",
                modifier = Modifier.padding(top = 8.dp),
                color = Color.White.copy(alpha = 0.84f),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "帮我们选一道  →",
                modifier = Modifier.padding(top = 18.dp),
                color = Color(0xFFFFF3D8),
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(20.dp))
        CountsPanel(overview?.counts ?: CountsDto())

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickLink(
                title = "记一笔",
                note = "留下这半勺调整",
                modifier = Modifier.weight(1f),
                onClick = { viewModel.navigate(AppTab.Create) }
            )
            QuickLink(
                title = "待复刻",
                note = "${overview?.wantToRemake?.size ?: 0} 道惦记着",
                modifier = Modifier.weight(1f),
                onClick = {
                    viewModel.setMenuStatus("remake")
                    viewModel.navigate(AppTab.Menu)
                    viewModel.setMenuStatus("remake")
                }
            )
        }

        Spacer(Modifier.height(28.dp))
        SectionHeader(
            title = "正在实验",
            trailing = "${overview?.recentExperiments?.size ?: 0} 道  ›",
            onTrailing = {
                viewModel.navigate(AppTab.Menu)
                viewModel.setMenuStatus("experiment")
            }
        )
        if (state.overviewLoading && overview == null) {
            LoadingPanel("正在翻首页…")
        } else if (overview?.recentExperiments.isNullOrEmpty()) {
            EmptyPaper(
                "还没有正在调整的菜",
                "先记下第一版，哪怕只是把糖减了半勺。",
                "记一笔",
                { viewModel.navigate(AppTab.Create) }
            )
        } else {
            overview.recentExperiments.forEach { dish ->
                DishListCard(dish, viewModel) { viewModel.openDish(dish.id) }
                Spacer(Modifier.height(10.dp))
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader("最近做过", "完整菜单  ›", { viewModel.navigate(AppTab.Menu) })
        if (overview?.recentCookLogs.isNullOrEmpty()) {
            EmptyPaper("还没开火记录", "做好一道菜后，点一下「我做好了」。")
        } else {
            PaperCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                overview.recentCookLogs.take(6).forEach { log ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickableNoIndication { viewModel.openDish(log.dishId) }
                            .padding(horizontal = 10.dp, vertical = 11.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(log.dishName, fontWeight = FontWeight.Bold)
                            Text(
                                "v${log.versionNo}",
                                fontFamily = FontFamily.Monospace,
                                color = BanshaoColors.InkMuted
                            )
                        }
                        Text(
                            "${log.cookedBy.nickname} 做的 · ${displayDate(log.cookedAt, includeTime = true)}",
                            modifier = Modifier.padding(top = 3.dp),
                            color = BanshaoColors.InkMuted,
                            fontSize = 12.sp
                        )
                        log.note?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                it,
                                modifier = Modifier.padding(top = 4.dp),
                                color = BanshaoColors.InkMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = "待复刻清单",
            trailing = "${overview?.wantToRemake?.size ?: 0} 道  ›",
            onTrailing = {
                viewModel.navigate(AppTab.Menu)
                viewModel.setMenuStatus("remake")
            }
        )
        val remakes: List<DishDto> = overview?.wantToRemake.orEmpty()
        if (remakes.isEmpty()) {
            PaperCard(Modifier.fillMaxWidth(), color = BanshaoColors.SurfaceMuted) {
                Text("还没有惦记的新点子。遇到嘴馋的菜，可以先放这里。", color = BanshaoColors.InkMuted)
            }
        } else {
            remakes.take(4).forEach { dish ->
                DishListCard(dish, viewModel) { viewModel.openDish(dish.id) }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CountsPanel(counts: CountsDto) {
    PaperCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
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
        Text(value.toString(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 24.sp)
        Text(label, color = BanshaoColors.InkMuted, fontSize = 11.sp)
    }
}

@Composable
private fun QuickLink(title: String, note: String, modifier: Modifier, onClick: () -> Unit) {
    PaperCard(modifier = modifier, onClick = onClick, padding = 14.dp) {
        Text(title, fontWeight = FontWeight.Bold)
        Text(note, color = BanshaoColors.InkMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

private fun Modifier.clickableNoIndication(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))
