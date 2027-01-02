package top.yucol.banshao.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yucol.banshao.data.EquipmentOptions
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.designsystem.popColor

@Composable
fun TonightScreen(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    var equipment by rememberSaveable { mutableStateOf<String?>(null) }
    var maxMinutes by rememberSaveable { mutableStateOf<Int?>(null) }
    var includeExperiment by rememberSaveable { mutableStateOf(true) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    val excluded = remember { mutableStateListOf<String>() }

    LaunchedEffect(equipment, maxMinutes, includeExperiment) {
        excluded.clear()
        round = 0
        viewModel.loadTonight(equipment, maxMinutes, includeExperiment, emptyList())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 112.dp)
    ) {
        ScreenHeader(
            eyebrow = "今晚决策",
            title = "今晚，就吃这一道？",
            subtitle = "只从你们的当前版本里挑。翻车的先不推荐，最近刚做过的也会往后站一站。",
            onBack = { viewModel.back() }
        )
        Spacer(Modifier.height(16.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Text("今天下厨的条件", fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoicePill("不限设备", equipment == null, { equipment = null })
                EquipmentOptions.forEach { (value, label) ->
                    ChoicePill(label, equipment == value, { equipment = value })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf<Pair<Int?, String>>(
                    null to "多久都行",
                    15 to "15 分钟内",
                    30 to "30 分钟内",
                    60 to "1 小时内"
                ).forEach { (value, label) ->
                    ChoicePill(label, maxMinutes == value, { maxMinutes = value })
                }
            }
            Row(
                modifier = Modifier.padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = includeExperiment,
                    onCheckedChange = { includeExperiment = it }
                )
                Text("也端上还在实验的菜", color = BanshaoColors.InkMuted)
            }
        }

        Spacer(Modifier.height(18.dp))
        if (state.tonightLoading) {
            LoadingPanel("正在翻今晚的菜单…")
        } else if (state.tonight?.items.isNullOrEmpty()) {
            EmptyPaper(
                "筛选有点严格",
                "放宽设备或时间试试。要是还空着，说明还没有带成功版本的当前菜，先去记一笔吧。",
                "放宽条件",
                {
                    equipment = null
                    maxMinutes = null
                    includeExperiment = true
                }
            )
        } else {
            val items = state.tonight!!.items
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (round == 0) "第一轮推荐，今天先吃这些" else "换了一批 · 第 ${round + 1} 轮",
                    color = BanshaoColors.InkMuted,
                    fontSize = 13.sp
                )
                SecondaryAction(
                    "换一批",
                    {
                        items.forEach { excluded.add(it.dish.id) }
                        round += 1
                        viewModel.loadTonight(equipment, maxMinutes, includeExperiment, excluded.distinct())
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            items.forEachIndexed { index, item ->
                if (index == 0) {
                    PaperCard(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        color = BanshaoColors.Lemon,
                        padding = 18.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                StatusBadge(item.dish.status)
                                Text(
                                    "今晚优先考虑",
                                    modifier = Modifier.padding(top = 10.dp),
                                    color = BanshaoColors.Ink.copy(alpha = 0.68f),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    item.dish.name,
                                    modifier = Modifier.padding(top = 3.dp),
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    item.reason,
                                    modifier = Modifier.padding(top = 5.dp),
                                    color = BanshaoColors.Ink.copy(alpha = 0.68f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            PopWatch(
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .width(78.dp)
                                    .height(138.dp),
                                strapColor = BanshaoColors.Sky,
                                caseColor = BanshaoColors.Bubble,
                                dialColor = BanshaoColors.Field,
                                handAngle = -56f
                            )
                        }
                        Text(
                            "v${item.versionNo} · ${top.yucol.banshao.data.statusLabel(item.outcome)}",
                            modifier = Modifier.padding(top = 6.dp),
                            color = BanshaoColors.Ink.copy(alpha = 0.62f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        PrimaryAction(
                            "就它了  →",
                            { viewModel.openDish(item.dish.id, item.versionId) },
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                        )
                    }
                } else {
                    val caseColor = popColor(item.dish.name.hashCode())
                    PaperCard(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        onClick = { viewModel.openDish(item.dish.id, item.versionId) },
                        padding = 14.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PopMiniCase(color = caseColor, modifier = Modifier.size(56.dp)) {
                                RemoteImage(
                                    path = item.dish.coverUrl,
                                    viewModel = viewModel,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(BanshaoColors.Field),
                                    backgroundColor = BanshaoColors.Field
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(
                                    item.dish.name,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "v${item.versionNo} · ${item.reason}",
                                    modifier = Modifier.padding(top = 3.dp),
                                    color = BanshaoColors.Mute,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                "→",
                                modifier = Modifier.padding(start = 8.dp),
                                color = BanshaoColors.Ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp
                            )
                        }
                    }
                }
            }
            Text(
                "选好之后，去菜品详情页点「我做好了」，首页的最近做过会记下这一顿。",
                color = BanshaoColors.InkMuted,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}
