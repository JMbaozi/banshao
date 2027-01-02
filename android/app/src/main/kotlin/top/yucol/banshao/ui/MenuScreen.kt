package top.yucol.banshao.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import top.yucol.banshao.data.EquipmentOptions
import top.yucol.banshao.designsystem.BanshaoColors

@Composable
fun MenuScreen(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    val filters = state.menuFilters
    var query by rememberSaveable { mutableStateOf(filters.query) }
    var showFilters by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(query) {
        delay(450)
        if (query != state.menuFilters.query) viewModel.setMenuQuery(query)
    }

    val views = listOf(
        "all" to "全部",
        "signature" to "招牌",
        "experiment" to "实验中",
        "remake" to "待复刻",
        "failed" to "翻车博物馆"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 112.dp)
    ) {
        ScreenHeader(
            eyebrow = if (filters.status == "failed") "翻车也算配方" else "两个人的私房菜单",
            title = if (filters.status == "failed") "翻车博物馆" else "我们的菜单",
            subtitle = if (filters.status == "failed") {
                "把原因记下来，下次少走一勺弯路。失败是版本的结果，不是这道菜的结局。"
            } else {
                "不是菜谱仓库。这里只留下你们真正做过、改过、想再做一次的味道。"
            },
            actions = {
                SecondaryAction("记一笔", { viewModel.navigate(AppTab.Create) })
            }
        )
        Spacer(Modifier.height(18.dp))
        PaperCard(Modifier.fillMaxWidth(), padding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                views.forEach { (value, label) ->
                    ChoicePill(label, filters.status == value, onClick = {
                        viewModel.setMenuStatus(value)
                    })
                }
            }
            if (filters.status != "failed") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(60) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    placeholder = { Text("搜菜名、标签、来源或食材…") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "筛选与排序",
                        color = BanshaoColors.Ink,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { showFilters = !showFilters }
                            .padding(6.dp)
                    )
                    Text(
                        if (filters.equipment != null || filters.maxMinutes != null || filters.sort != "recent") {
                            "已启用筛选 · 点此调整"
                        } else {
                            "设备 · 耗时 · 排序"
                        },
                        color = BanshaoColors.InkMuted,
                        fontSize = 12.sp
                    )
                }
                if (showFilters) {
                    FilterSection(
                        filters = filters,
                        onEquipment = viewModel::setMenuEquipment,
                        onMinutes = viewModel::setMenuMaxMinutes,
                        onSort = viewModel::setMenuSort
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        if (state.menuLoading) {
            LoadingPanel("正在把菜单端上来…")
        } else if (filters.status == "failed") {
            Text(
                "共留下 ${state.menuTotal} 个翻车版本",
                color = BanshaoColors.InkMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            if (state.failedVersions.isEmpty()) {
                EmptyPaper("博物馆还是空的", "这不是坏事。如果哪一版翻了车，也请把它留下来。")
            } else {
                state.failedVersions.forEach { item ->
                    PaperCard(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        onClick = { viewModel.openDish(item.dishId, item.id) },
                        color = BanshaoColors.Bubble,
                        padding = 0.dp
                    ) {
                        RemoteImage(
                            item.coverUrl,
                            viewModel,
                            Modifier.fillMaxWidth().height(160.dp)
                        )
                        Column(Modifier.padding(16.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(item.dishName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "v${item.versionNo} · 翻车",
                                    color = BanshaoColors.Ink,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Text(
                                "复盘：${item.resultNote ?: "还没写原因，下次做之前补一句。"}",
                                modifier = Modifier.padding(top = 10.dp),
                                color = BanshaoColors.Ink,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                item.changeSummary,
                                modifier = Modifier.padding(top = 7.dp),
                                color = BanshaoColors.Ink.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            TastingStrip(item.tastings)
                        }
                    }
                }
            }
        } else if (state.dishes.isEmpty()) {
            EmptyPaper(
                title = if (filters.query.isNotBlank() || filters.equipment != null || filters.maxMinutes != null) {
                    "筛选有点严格"
                } else {
                    "菜单还是空的"
                },
                description = if (filters.query.isNotBlank() || filters.equipment != null || filters.maxMinutes != null) {
                    "放宽设备或时间试试，也可以换一个关键词。"
                } else {
                    "先做一道，哪怕只是微波炉蛋糕。记下第一版，这里就有你们的味道了。"
                },
                actionLabel = "记一笔",
                onAction = { viewModel.navigate(AppTab.Create) }
            )
        } else {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        state.menuTotal.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        color = BanshaoColors.Ink
                    )
                    Text(
                        " 道菜",
                        modifier = Modifier.padding(bottom = 6.dp),
                        color = BanshaoColors.Mute,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    "评分始终分开显示",
                    modifier = Modifier.padding(bottom = 6.dp),
                    color = BanshaoColors.Mute,
                    fontSize = 12.sp
                )
            }
            state.dishes.forEach { dish ->
                DishListCard(dish, viewModel) { viewModel.openDish(dish.id) }
                Spacer(Modifier.height(10.dp))
            }
        }

        if (!state.menuLoading && state.dishes.size < state.menuTotal) {
            SecondaryAction(
                if (state.menuLoadingMore) "正在端下一批…" else "再端几道上来",
                onClick = viewModel::loadMoreMenu,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                enabled = !state.menuLoadingMore
            )
        }
    }
}

@Composable
private fun FilterSection(
    filters: MenuFilters,
    onEquipment: (String?) -> Unit,
    onMinutes: (Int?) -> Unit,
    onSort: (String) -> Unit
) {
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("设备", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        ChoiceRow(
            options = EquipmentOptions,
            selected = filters.equipment,
            onSelected = onEquipment,
            includeAll = true,
            allLabel = "什么设备都行"
        )
        Text("最大耗时", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf<Pair<Int?, String>>(
                null to "不限耗时",
                15 to "15 分钟内",
                30 to "30 分钟内",
                60 to "1 小时内",
                120 to "2 小时内"
            ).forEach { (value, label) ->
                ChoicePill(label, filters.maxMinutes == value, onClick = { onMinutes(value) })
            }
        }
        Text("排序", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        ChoiceRow(
            options = listOf(
                "recent" to "最近更新",
                "rating" to "评分最高",
                "most_cooked" to "做得最多",
                "name" to "按菜名"
            ),
            selected = filters.sort,
            onSelected = { onSort(it ?: "recent") }
        )
    }
}
