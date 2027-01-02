package top.yucol.banshao.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yucol.banshao.data.CookLogDto
import top.yucol.banshao.data.DishDto
import top.yucol.banshao.data.TastingDto
import top.yucol.banshao.data.TastingInputDto
import top.yucol.banshao.data.VersionDto
import top.yucol.banshao.data.equipmentLabel
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.designsystem.popColor

@Composable
fun DishDetailScreen(
    route: AppRoute.DishDetail,
    state: BanshaoUiState,
    viewModel: BanshaoViewModel
) {
    val dish = state.dish?.takeIf { it.id == route.dishId }
    val waitingForVersion = route.versionId != null && dish?.selectedVersion?.id != route.versionId
    if ((dish == null || waitingForVersion) && state.dishLoading) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 18.dp)) {
            ScreenHeader(title = "菜品详情", onBack = { viewModel.back() })
            LoadingPanel("正在翻开这道菜的配方…")
        }
        return
    }
    if (dish == null) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 18.dp)) {
            ScreenHeader(title = "这道菜暂时打不开", onBack = { viewModel.back() })
            EmptyPaper("没有找到内容", "它可能不在这间厨房里，或者已经被删除。")
        }
        return
    }

    val selected = dish.selectedVersion
    var archiveDialog by remember { mutableStateOf(false) }
    var cookNote by remember(selected?.id) { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 14.dp, bottom = 112.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            ScreenHeader(
                title = dish.name,
                eyebrow = "我们的版本菜",
                onBack = { viewModel.back() }
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (dish.status == "archived") {
                    SecondaryAction("恢复到实验菜单", { viewModel.archiveDish(dish.id, false) }, enabled = !state.busy)
                } else {
                    SecondaryAction("归档", { archiveDialog = true }, enabled = !state.busy)
                    if (selected != null) {
                        SecondaryAction(
                            "编辑 v${selected.versionNo}",
                            { viewModel.openVersionEditor(dish.id, versionId = selected.id) },
                            enabled = !state.busy
                        )
                    }
                    SecondaryAction(
                        if (selected == null) "记下第一版" else "基于这版改良",
                        { viewModel.openVersionEditor(dish.id, baseVersionId = selected?.id) },
                        enabled = !state.busy
                    )
                }
            }
        }

        if (dish.status == "archived") {
            PaperCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp),
                color = BanshaoColors.Plastic,
                padding = 14.dp
            ) {
                Text("这道菜现在收在归档里，不参与普通菜单和今晚推荐。", color = BanshaoColors.Mute)
            }
        }

        PaperCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 14.dp),
            color = BanshaoColors.Sky,
            padding = 18.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(dish.status)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${dish.versions.size} 个版本",
                            color = BanshaoColors.Ink.copy(alpha = 0.68f),
                            fontSize = 12.sp
                        )
                        if (dish.cookCount > 0) {
                            Text(
                                " · 做过 ${dish.cookCount} 次",
                                color = BanshaoColors.Ink.copy(alpha = 0.68f),
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (dish.tags.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            dish.tags.forEach { tag ->
                                Text("#$tag", color = BanshaoColors.Ink.copy(alpha = 0.62f), fontSize = 12.sp)
                            }
                        }
                    }
                    if (dish.currentVersion != null) {
                        Text(
                            "当前是 v${dish.currentVersion.versionNo} · ${top.yucol.banshao.data.statusLabel(dish.currentVersion.outcome)}",
                            modifier = Modifier.padding(top = 12.dp),
                            fontWeight = FontWeight.Black,
                            color = BanshaoColors.Ink
                        )
                        Text(
                            dish.currentVersion.changeSummary,
                            modifier = Modifier.padding(top = 4.dp),
                            color = BanshaoColors.Ink.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            "这道菜还在脑子里，先记下想复刻的样子。",
                            modifier = Modifier.padding(top = 12.dp),
                            color = BanshaoColors.Ink.copy(alpha = 0.7f)
                        )
                    }
                }
                PopWatch(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .width(86.dp)
                        .height(148.dp),
                    strapColor = BanshaoColors.Bubble,
                    caseColor = BanshaoColors.Lemon,
                    dialColor = BanshaoColors.Field,
                    handAngle = -42f,
                    dialText = dish.currentVersion?.versionNo?.let { "v$it" },
                    dialCaption = dish.currentVersion?.let { "当前" }
                )
            }
        }

        if (selected == null) {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp)) {
                EmptyPaper(
                    "还没有版本记录",
                    "准备好以后，从第一版开始。哪怕只是把糖减了半勺，也值得留下。",
                    "记下第一版",
                    { viewModel.openVersionEditor(dish.id, baseVersionId = null) }
                )
            }
        } else {
            if (dish.versions.isNotEmpty()) {
                Column(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp)) {
                    SectionHeader("版本时间线")
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dish.versions.forEach { version ->
                            val current = version.id == dish.currentVersion?.id
                            ChoicePill(
                                buildString {
                                    append("v${version.versionNo}")
                                    if (current) append(" · 当前")
                                    append(" · ${top.yucol.banshao.data.statusLabel(version.outcome)}")
                                },
                                selected = version.id == selected.id,
                                onClick = { viewModel.openDish(dish.id, version.id) }
                            )
                        }
                    }
                    if (selected.id != dish.currentVersion?.id && dish.status != "archived") {
                        PaperCard(
                            Modifier.fillMaxWidth().padding(top = 12.dp),
                            color = BanshaoColors.Lemon,
                            padding = 14.dp
                        ) {
                            Text("正在翻看历史版本 v${selected.versionNo}，当前版本没有被改动。")
                            SecondaryAction(
                                "把这版设为当前",
                                { viewModel.setCurrentVersion(dish.id, selected.id) },
                                modifier = Modifier.padding(top = 8.dp),
                                enabled = !state.busy
                            )
                        }
                    }
                }
            }

            VersionContent(selected, dish, state, viewModel)

            if (dish.status != "archived") {
                Column(Modifier.padding(horizontal = 20.dp).padding(top = 18.dp)) {
                    PaperCard(Modifier.fillMaxWidth()) {
                        Text("这一版，今天做了？", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "会记下是谁做、什么时候做，以及实际用的 v${selected.versionNo}。",
                            modifier = Modifier.padding(top = 4.dp),
                            color = BanshaoColors.InkMuted,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = cookNote,
                            onValueChange = { cookNote = it.take(500) },
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            placeholder = { Text("这次的小备注（可不填）") },
                            minLines = 2,
                            shape = RoundedCornerShape(18.dp)
                        )
                        PrimaryAction(
                            if (state.busy) "正在记录…" else "我做好了",
                            {
                                viewModel.logCook(dish.id, selected.id, cookNote)
                                cookNote = ""
                            },
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            enabled = !state.busy
                        )
                    }
                }
            }

            if (dish.cookLogs.isNotEmpty()) {
                Column(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp)) {
                    SectionHeader("最近开火")
                    PaperCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                        dish.cookLogs.forEach { log ->
                            CookLogRow(log)
                        }
                    }
                }
            }
        }
    }

    if (archiveDialog) {
        AlertDialog(
            onDismissRequest = { archiveDialog = false },
            title = { Text("把这道菜收进归档？") },
            text = { Text("归档后不出现在普通菜单和今晚推荐里，所有版本与试吃都会保留，之后可以恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    archiveDialog = false
                    viewModel.archiveDish(dish.id, true)
                }) { Text("收进归档", color = BanshaoColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { archiveDialog = false }) { Text("先不归档") }
            }
        )
    }
}

@Composable
private fun VersionContent(
    version: VersionDto,
    dish: DishDto,
    state: BanshaoUiState,
    viewModel: BanshaoViewModel
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PaperCard(Modifier.fillMaxWidth(), padding = 0.dp) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "v${version.versionNo}",
                        color = BanshaoColors.Field,
                        modifier = Modifier
                            .background(BanshaoColors.Ink, RoundedCornerShape(50))
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        fontWeight = FontWeight.Bold
                    )
                    if (!version.versionTitle.isNullOrBlank()) {
                        Text(
                            version.versionTitle,
                            modifier = Modifier.padding(start = 8.dp),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    StatusBadge(version.outcome)
                }
                Text(
                    "这一次改了什么",
                    modifier = Modifier.padding(top = 16.dp),
                    color = BanshaoColors.Mute,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    version.changeSummary,
                    modifier = Modifier.padding(top = 5.dp),
                    style = MaterialTheme.typography.titleLarge
                )
                version.resultNote?.let {
                    Text(
                        "这次的结果\n$it",
                        modifier = Modifier.padding(top = 12.dp),
                        color = BanshaoColors.Ink,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                version.nextChange?.let {
                    Text(
                        "下次想改\n$it",
                        modifier = Modifier.padding(top = 10.dp),
                        color = BanshaoColors.Ink.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    version.timeMinutes?.let { Text("${it} 分钟", color = BanshaoColors.InkMuted, fontSize = 12.sp) }
                    version.servings?.let { Text("${it} 人份", color = BanshaoColors.InkMuted, fontSize = 12.sp) }
                    version.equipment.forEach {
                        Text(equipmentLabel(it), color = BanshaoColors.InkMuted, fontSize = 12.sp)
                    }
                    version.sourceName?.let {
                        Text(
                            "${if (version.sourceType == "adapted") "改编自" else "来源"}：$it",
                            modifier = version.sourceUrl?.let { url ->
                                Modifier.clickable {
                                    try {
                                        uriHandler.openUri(url)
                                    } catch (_: Throwable) {
                                    }
                                }
                            } ?: Modifier,
                            color = BanshaoColors.Ink,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            version.media.forEach { media ->
                RemoteImage(
                    media.url.ifBlank { "/api/v1/media/${media.id}?variant=full" },
                    viewModel,
                    Modifier
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
            }
        }

        if (version.ingredients.isNotEmpty() || version.equipmentParams.isNotEmpty()) {
            PaperCard(Modifier.fillMaxWidth()) {
                Text("食材与设备", style = MaterialTheme.typography.titleLarge)
                version.ingredients.forEach { ingredient ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            ingredient.name + ingredient.note?.let { "（$it）" }.orEmpty(),
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            listOfNotNull(ingredient.amount, ingredient.unit).joinToString(" ").ifBlank { "适量" },
                            color = BanshaoColors.Ink,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                version.equipmentParams.forEach { param ->
                    Text(
                        "${equipmentLabel(param.equipment)}：${param.setting}",
                        modifier = Modifier.padding(top = 10.dp),
                        color = BanshaoColors.InkMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (version.steps.isNotEmpty()) {
            PaperCard(Modifier.fillMaxWidth()) {
                Text("步骤", style = MaterialTheme.typography.titleLarge)
                version.steps.forEachIndexed { index, step ->
                    Row(Modifier.padding(top = 13.dp)) {
                        Surface(shape = CircleShape, color = popColor(index)) {
                            Text(
                                "${index + 1}",
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                color = BanshaoColors.Ink,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(Modifier.padding(start = 10.dp).weight(1f)) {
                            Text(step.text, style = MaterialTheme.typography.bodyLarge)
                            step.durationMin?.let {
                                Text("约 $it 分钟", color = BanshaoColors.InkMuted, fontSize = 12.sp)
                            }
                            step.tip?.let {
                                Text(
                                    "小提示：$it",
                                    modifier = Modifier.padding(top = 4.dp),
                                    color = BanshaoColors.Mute,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        PaperCard(Modifier.fillMaxWidth()) {
            Text("两个人的试吃", style = MaterialTheme.typography.titleLarge)
            if (version.tastings.isEmpty()) {
                Text(
                    "还没人试吃。第一口的感觉最诚实，先记下来吧。",
                    modifier = Modifier.padding(top = 8.dp),
                    color = BanshaoColors.InkMuted
                )
            }
            version.tastings.forEach { tasting ->
                TastingCard(tasting)
            }
            if (dish.status != "archived") {
                Spacer(Modifier.height(12.dp))
                TastingEditor(version, dish, state, viewModel)
            }
        }
    }
}

@Composable
private fun TastingCard(tasting: TastingDto) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .background(BanshaoColors.SurfaceMuted, RoundedCornerShape(16.dp))
            .padding(13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                tasting.nickname + if (tasting.isMe) "（我）" else "",
                fontWeight = FontWeight.Bold
            )
            Text("${tasting.score} ★", color = BanshaoColors.Ink, fontWeight = FontWeight.Black)
        }
        Text(
            tasting.note ?: "没写备注，分数就是态度。",
            modifier = Modifier.padding(top = 6.dp),
            color = BanshaoColors.InkMuted,
            style = MaterialTheme.typography.bodyMedium
        )
        tasting.wouldRepeat?.let {
            Text(
                if (it) "还愿意再做" else "暂时不想重做",
                modifier = Modifier.padding(top = 4.dp),
                color = if (it) BanshaoColors.Herb else BanshaoColors.Berry,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun TastingEditor(
    version: VersionDto,
    dish: DishDto,
    state: BanshaoUiState,
    viewModel: BanshaoViewModel
) {
    val own = version.tastings.firstOrNull { it.isMe }
    val editorKey = "${version.id}:${own?.updatedAt.orEmpty()}:${own?.score ?: 0}"
    var score by remember(editorKey) { mutableIntStateOf(own?.score ?: 0) }
    var repeat by remember(editorKey) { mutableStateOf(own?.wouldRepeat) }
    var note by remember(editorKey) { mutableStateOf(own?.note.orEmpty()) }
    var error by remember(editorKey) { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .background(BanshaoColors.Plastic, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Text("我这一票", fontWeight = FontWeight.Bold)
        Text("只代表你，不替对方平均", color = BanshaoColors.InkMuted, fontSize = 12.sp)
        Row(
            modifier = Modifier.padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("这一版几分？", color = BanshaoColors.InkMuted)
            Spacer(Modifier.width(6.dp))
            Stars(score, {
                score = it
                error = null
            }, size = 23)
        }
        Row(
            modifier = Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChoicePill("还愿意做", repeat == true, { repeat = true })
            ChoicePill("先不要了", repeat == false, { repeat = false })
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(500) },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            placeholder = { Text("哪里刚好，哪里还差一点？（可不填）") },
            minLines = 2,
            shape = RoundedCornerShape(18.dp)
        )
        error?.let {
            Text(it, color = BanshaoColors.Danger, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
        PrimaryAction(
            if (state.busy) "正在保存…" else if (own == null) "记下评分" else "更新评分",
            {
                if (score == 0) {
                    error = "先选一个分数，再说愿不愿意再做。"
                } else {
                    viewModel.saveTasting(
                        dish.id,
                        version.id,
                        TastingInputDto(score, repeat, note.trim().takeIf { it.isNotEmpty() })
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = !state.busy
        )
    }
}

@Composable
private fun CookLogRow(log: CookLogDto) {
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(
            "${displayDate(log.cookedAt, includeTime = true)} · ${log.cookedBy.nickname} · v${log.versionNo}",
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        log.note?.takeIf { it.isNotBlank() }?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 3.dp),
                color = BanshaoColors.InkMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
