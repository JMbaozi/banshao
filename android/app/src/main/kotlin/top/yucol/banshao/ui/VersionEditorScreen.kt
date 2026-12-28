package top.yucol.banshao.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import top.yucol.banshao.data.EquipmentOptions
import top.yucol.banshao.data.MediaAssetDto
import top.yucol.banshao.data.TastingInputDto
import top.yucol.banshao.data.VersionPayload
import top.yucol.banshao.designsystem.BanshaoColors

@Composable
fun DishCreateScreen(state: BanshaoUiState, viewModel: BanshaoViewModel) {
    val userId = state.user?.id.orEmpty()
    val spaceId = state.activeSpace?.id.orEmpty()
    val draftKey = "dish-create:$spaceId:$userId"
    val initial = remember(draftKey) {
        viewModel.loadDraft(draftKey) ?: VersionPayload(
            changeSummary = "",
            outcome = "partial"
        )
    }
    val form = remember(draftKey) { VersionFormState(initial) }
    var withVersion by rememberSaveable { mutableStateOf(true) }
    var dishName by rememberSaveable { mutableStateOf("") }
    var tagsText by rememberSaveable { mutableStateOf("") }
    var dishStatus by rememberSaveable { mutableStateOf("experiment") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var wouldRepeat by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var tastingNote by rememberSaveable { mutableStateOf("") }

    val tasting = if (score > 0) {
        TastingInputDto(score, wouldRepeat, tastingNote.trim().takeIf { it.isNotEmpty() })
    } else {
        null
    }

    LaunchedEffect(form.toPayload(tasting), state.busy, withVersion) {
        if (withVersion && !state.busy) {
            delay(650)
            viewModel.saveDraft(draftKey, form.toPayload(tasting))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 112.dp)
    ) {
        ScreenHeader(
            eyebrow = "30 秒记一笔",
            title = "把这一次的味道留下来",
            subtitle = "不用写成标准菜谱。只填菜名和「这次改了什么」也能保存，其余内容之后随时能补。"
        )
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (withVersion) BanshaoColors.TerracottaSoft else BanshaoColors.SurfaceMuted,
                modifier = Modifier.weight(1f).clickable { withVersion = true }
            ) {
                Text(
                    "记下做过的一版",
                    modifier = Modifier.padding(vertical = 15.dp),
                    color = if (withVersion) BanshaoColors.TerracottaDark else BanshaoColors.InkMuted,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (!withVersion) BanshaoColors.TerracottaSoft else BanshaoColors.SurfaceMuted,
                modifier = Modifier.weight(1f).clickable { withVersion = false }
            ) {
                Text(
                    "先放待复刻",
                    modifier = Modifier.padding(vertical = 15.dp),
                    color = if (!withVersion) BanshaoColors.TerracottaDark else BanshaoColors.InkMuted,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        PaperCard(Modifier.fillMaxWidth()) {
            Text("先给它一个名字", style = MaterialTheme.typography.titleLarge)
            FormField(
                value = dishName,
                onValueChange = { dishName = it.take(60) },
                label = "菜名 *",
                placeholder = "例如：微波炉巧克力蛋糕",
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            )
            FormField(
                value = tagsText,
                onValueChange = { tagsText = it.take(200) },
                label = "标签",
                placeholder = "微波炉，甜品，低糖（用逗号分开）",
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
            if (withVersion) {
                Text("这道菜现在处于", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoicePill("还在实验中", dishStatus == "experiment", { dishStatus = "experiment" })
                    ChoicePill(
                        "已经是招牌",
                        dishStatus == "signature",
                        { dishStatus = "signature" },
                        enabled = form.outcome == "success" || form.outcome == "partial"
                    )
                }
            }
        }

        if (withVersion) {
            VersionFormFields(form, state, viewModel)

            Spacer(Modifier.height(16.dp))
            PaperCard(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("先给我的这一口打分", style = MaterialTheme.typography.titleLarge)
                    Text("可以跳过", color = BanshaoColors.InkMuted, fontSize = 12.sp)
                }
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Stars(score, { score = it })
                    if (score > 0) {
                        Text(
                            listOf("", "翻车", "将就", "还能吃", "不错", "招牌")[score],
                            modifier = Modifier.padding(start = 10.dp),
                            color = Color(0xFF8A4F0F),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (score > 0) {
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChoicePill("还愿意做", wouldRepeat == true, { wouldRepeat = true })
                        ChoicePill("先不要了", wouldRepeat == false, { wouldRepeat = false })
                    }
                    FormField(
                        value = tastingNote,
                        onValueChange = { tastingNote = it.take(500) },
                        label = "试吃备注（可不填）",
                        placeholder = "哪里刚好，哪里还差一点？",
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        minLines = 3
                    )
                }
            }
        } else {
            Spacer(Modifier.height(16.dp))
            EmptyPaper(
                "先记下想复刻的样子",
                "待复刻的菜可以没有版本。等真正做过一次，再从详情页记下 v1。"
            )
        }

        validationError?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 14.dp),
                color = BanshaoColors.Danger,
                fontWeight = FontWeight.SemiBold
            )
        }
        PrimaryAction(
            label = when {
                state.busy -> "正在保存…"
                withVersion -> "存进我们的菜单"
                else -> "放进待复刻"
            },
            onClick = {
                validationError = when {
                    dishName.isBlank() -> "先给这道菜起个名字。"
                    withVersion -> form.validationError()
                    else -> null
                }
                if (validationError == null) {
                    val tags = tagsText.split(Regex("[,，]"))
                        .map(String::trim)
                        .filter(String::isNotEmpty)
                        .distinct()
                        .take(10)
                    val finalStatus = if (!withVersion) {
                        "remake"
                    } else if (dishStatus == "signature" && form.outcome in setOf("success", "partial")) {
                        "signature"
                    } else {
                        "experiment"
                    }
                    viewModel.createDish(
                        name = dishName,
                        status = finalStatus,
                        tags = tags,
                        versionPayload = if (withVersion) form.toPayload(tasting) else null,
                        draftKey = draftKey
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            enabled = !state.busy && !state.uploading
        )
    }
}

@Composable
fun VersionEditorScreen(
    route: AppRoute.VersionEditor,
    state: BanshaoUiState,
    viewModel: BanshaoViewModel
) {
    val detail = state.dish?.takeIf { it.id == route.dishId }
    val source = detail?.selectedVersion
    val requestedId = route.versionId ?: route.baseVersionId
    val ready = detail != null && !state.dishLoading && (requestedId == null || source?.id == requestedId)

    if (!ready) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 24.dp)) {
            ScreenHeader(onBack = { viewModel.back() }, title = "版本编辑")
            LoadingPanel("正在把旧版本抄下来…")
        }
        return
    }

    val editing = route.versionId != null
    val draftKey = "version:${route.dishId}:${route.versionId ?: route.baseVersionId ?: "new"}:${state.user?.id.orEmpty()}"
    val initial = remember(draftKey) {
        val saved = viewModel.loadDraft(draftKey)
        saved ?: source?.toPayload()?.let { payload ->
            if (editing) payload else payload.copy(versionTitle = null)
        } ?: VersionPayload(changeSummary = "")
    }
    val form = remember(draftKey) { VersionFormState(initial) }
    var setAsCurrent by rememberSaveable(draftKey) { mutableStateOf(form.outcome != "failed") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(form.outcome, form.toPayload(), state.busy) {
        if (!state.busy) {
            delay(650)
            viewModel.saveDraft(draftKey, form.toPayload())
        }
    }

    val nextNumber = when {
        editing -> source?.versionNo ?: 1
        route.baseVersionId != null -> (source?.versionNo ?: 0) + 1
        else -> (detail?.versions?.maxOfOrNull { it.versionNo } ?: 0) + 1
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 112.dp)
    ) {
        ScreenHeader(
            title = "${detail!!.name} · v$nextNumber",
            eyebrow = if (editing) "编辑 v$nextNumber" else if (route.baseVersionId != null) "基于前一版改良" else "从第一版开始",
            subtitle = when {
                editing -> "修整这一版的配方，旧内容不会影响其他版本。"
                route.baseVersionId != null -> "配方已经替你抄好了。只改这次真正调整的部分，旧版本会完整保留。"
                else -> "不用一次写全。先把这次改了什么和结果记下来，就已经很有用。"
            },
            onBack = { viewModel.back() }
        )
        VersionFormFields(form, state, viewModel)

        if (!editing) {
            Spacer(Modifier.height(16.dp))
            PaperCard(Modifier.fillMaxWidth(), color = Color(0xFFFFF8E8)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { setAsCurrent = !setAsCurrent }
                ) {
                    Text(if (setAsCurrent) "☑" else "☐", fontSize = 24.sp, color = BanshaoColors.Terracotta)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("保存后把这版设为当前版本", fontWeight = FontWeight.Bold)
                        Text(
                            "原来的当前版本仍然留在时间线里。",
                            color = BanshaoColors.InkMuted,
                            fontSize = 12.sp
                        )
                    }
                }
                if (form.outcome == "failed" && setAsCurrent) {
                    Text(
                        "这版是翻车结果，不会进入今晚推荐；如果原来是招牌，会自动回到实验中。",
                        modifier = Modifier.padding(top = 10.dp),
                        color = BanshaoColors.Berry,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        validationError?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 14.dp),
                color = BanshaoColors.Danger,
                fontWeight = FontWeight.SemiBold
            )
        }
        PrimaryAction(
            label = when {
                state.busy -> "正在保存…"
                editing -> "保存这次修改"
                setAsCurrent -> "存下这一版并设为当前"
                else -> "存下这一版（不设为当前）"
            },
            onClick = {
                validationError = form.validationError()
                if (validationError == null) {
                    val payload = form.toPayload()
                    if (editing) {
                        viewModel.updateVersion(
                            dishId = route.dishId,
                            versionId = route.versionId!!,
                            payload = payload,
                            revision = source!!.revision,
                            draftKey = draftKey
                        )
                    } else {
                        viewModel.createVersion(
                            dishId = route.dishId,
                            payload = payload,
                            basedOnVersionId = route.baseVersionId,
                            setAsCurrent = setAsCurrent,
                            draftKey = draftKey
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            enabled = !state.busy && !state.uploading
        )
    }
}

@Composable
fun VersionFormFields(
    form: VersionFormState,
    state: BanshaoUiState,
    viewModel: BanshaoViewModel
) {
    var uploadHint by remember { mutableStateOf<String?>(null) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        val remaining = 6 - form.media.size
        if (uris.size > remaining) {
            uploadHint = "一个版本最多放 6 张照片，多出来的已经忽略。"
        } else {
            uploadHint = null
        }
        viewModel.uploadImages(uris.take(remaining.coerceAtLeast(0))) { asset ->
            if (form.media.none { it.id == asset.id } && form.media.size < 6) form.media.add(asset)
        }
    }

    Spacer(Modifier.height(16.dp))
    PaperCard(Modifier.fillMaxWidth()) {
        SectionNumber("01", "先记下最重要的")
        FormField(
            value = form.changeSummary,
            onValueChange = { form.changeSummary = it.take(300) },
            label = "这次改了什么 *",
            placeholder = "例如：糖从 40g 减到 30g，微波炉改成 700W 3 分钟。",
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            minLines = 4
        )
        Text("这次的结果", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "untested" to "还没试",
                "success" to "成功",
                "partial" to "还行",
                "failed" to "翻车"
            ).forEach { (value, label) ->
                ChoicePill(label, form.outcome == value, { form.outcome = value })
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FormField(
                value = form.resultNote,
                onValueChange = { form.resultNote = it.take(1000) },
                label = "结果说明",
                placeholder = "哪里刚好，哪里还差一点？",
                modifier = Modifier.weight(1f),
                minLines = 3
            )
            FormField(
                value = form.nextChange,
                onValueChange = { form.nextChange = it.take(500) },
                label = "下次想怎么改",
                placeholder = "下次可以少 30 秒…",
                modifier = Modifier.weight(1f),
                minLines = 3
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    PaperCard(Modifier.fillMaxWidth()) {
        SectionNumber("02", "照片、时间和设备")
        if (form.media.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                form.media.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { asset ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(96.dp)
                                    .background(BanshaoColors.SurfaceMuted, RoundedCornerShape(16.dp))
                            ) {
                                RemoteImage(
                                    path = asset.thumbUrl.ifBlank { "/api/v1/media/${asset.id}?variant=thumb" },
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .clickable { form.media.remove(asset) },
                                    shape = CircleShape,
                                    color = BanshaoColors.Ink.copy(alpha = 0.75f)
                                ) {
                                    Text(
                                        "×",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        SecondaryAction(
            label = if (state.uploading) "照片上传中…" else "＋ 加照片（${form.media.size}/6）",
            onClick = { photoPicker.launch("image/*") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.uploading && form.media.size < 6
        )
        Text(
            "最多 6 张，单张不超过 10MB。支持 JPG、PNG、WebP，上传后由服务端压缩。",
            modifier = Modifier.padding(top = 6.dp),
            color = BanshaoColors.InkMuted,
            fontSize = 12.sp
        )
        uploadHint?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 4.dp),
                color = BanshaoColors.Danger,
                fontSize = 12.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FormField(
                value = form.timeMinutes,
                onValueChange = { value -> form.timeMinutes = value.filter(Char::isDigit).take(4) },
                label = "大概多少分钟",
                placeholder = "15",
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Number
            )
            FormField(
                value = form.servings,
                onValueChange = { value -> form.servings = value.filter(Char::isDigit).take(2) },
                label = "做几人份",
                placeholder = "2",
                modifier = Modifier.weight(1f),
                keyboardType = KeyboardType.Number
            )
        }
        FormField(
            value = form.versionTitle,
            onValueChange = { form.versionTitle = it.take(60) },
            label = "给这版起个名字",
            placeholder = "例如：减糖版",
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        )
        Text("用了哪些设备", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EquipmentOptions.forEach { (value, label) ->
                ChoicePill(label, value in form.equipment, { form.toggleEquipment(value) })
            }
        }
        form.equipment.forEach { equipment ->
            FormField(
                value = form.equipmentParams[equipment].orEmpty(),
                onValueChange = { form.equipmentParams[equipment] = it.take(300) },
                label = "${top.yucol.banshao.data.equipmentLabel(equipment)}参数（可选）",
                placeholder = "例如：700W，3 分钟，中途搅拌",
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    PaperCard(Modifier.fillMaxWidth()) {
        SectionNumber("03", "食材与步骤")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("食材", fontWeight = FontWeight.Bold)
            ChoicePill("＋ 加一项", false, {
                if (form.ingredients.size < 40) form.ingredients.add(IngredientForm())
            })
        }
        if (form.ingredients.isEmpty()) {
            FormHint("先不用急着写全，关键的那半勺最值得记。")
        }
        form.ingredients.forEachIndexed { index, item ->
            PaperCard(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                color = BanshaoColors.SurfaceMuted,
                padding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("食材 ${index + 1}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "删除",
                        color = BanshaoColors.Danger,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable { form.ingredients.removeAt(index) }.padding(5.dp)
                    )
                }
                FormField(
                    item.name,
                    { form.updateIngredient(index) { copy(name = it.take(60)) } },
                    "食材名 *",
                    "例如：低筋面粉",
                    Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormField(
                        item.amount,
                        { form.updateIngredient(index) { copy(amount = it.take(30)) } },
                        "用量",
                        "30",
                        Modifier.weight(1f)
                    )
                    FormField(
                        item.unit,
                        { form.updateIngredient(index) { copy(unit = it.take(20)) } },
                        "单位",
                        "g",
                        Modifier.weight(1f)
                    )
                }
                FormField(
                    item.note,
                    { form.updateIngredient(index) { copy(note = it.take(120)) } },
                    "备注（可选）",
                    "过筛、切丁…",
                    Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("步骤", fontWeight = FontWeight.Bold)
            ChoicePill("＋ 加一步", false, {
                if (form.steps.size < 50) form.steps.add(StepForm())
            })
        }
        if (form.steps.isEmpty()) {
            FormHint("简短的步骤也很有用。下次照着做，少凭感觉。")
        }
        form.steps.forEachIndexed { index, item ->
            PaperCard(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                color = BanshaoColors.SurfaceMuted,
                padding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("STEP ${index + 1}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ChoicePill("↑", false, { form.moveStep(index, -1) }, enabled = index > 0)
                        ChoicePill("↓", false, { form.moveStep(index, 1) }, enabled = index < form.steps.lastIndex)
                        ChoicePill("删", false, { form.steps.removeAt(index) })
                    }
                }
                FormField(
                    item.text,
                    { form.updateStep(index) { copy(text = it.take(1000)) } },
                    "这一步做什么？*",
                    "例如：搅拌均匀后高火 3 分钟。",
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    minLines = 3
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormField(
                        item.durationMinutes,
                        { value ->
                            form.updateStep(index) { copy(durationMinutes = value.filter(Char::isDigit).take(4)) }
                        },
                        "用时（分钟）",
                        "0",
                        Modifier.weight(0.42f),
                        keyboardType = KeyboardType.Number
                    )
                    FormField(
                        item.tip,
                        { form.updateStep(index) { copy(tip = it.take(300)) } },
                        "小提示（可选）",
                        "中途搅拌…",
                        Modifier.weight(0.58f)
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(16.dp))
    PaperCard(Modifier.fillMaxWidth()) {
        SectionNumber("04", "它从哪里来")
        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChoicePill("自己琢磨的自创", form.sourceType == "original", { form.sourceType = "original" })
            ChoicePill("照着教程改的", form.sourceType == "adapted", { form.sourceType = "adapted" })
        }
        FormField(
            form.sourceName,
            { form.sourceName = it.take(80) },
            "来源叫什么",
            "博主名、教程名（可选）",
            Modifier.fillMaxWidth().padding(top = 10.dp)
        )
        FormField(
            form.sourceUrl,
            { form.sourceUrl = it.take(500) },
            "原链接",
            "https://…（可选）",
            Modifier.fillMaxWidth().padding(top = 10.dp),
            keyboardType = KeyboardType.Uri
        )
    }
}

@Composable
private fun SectionNumber(number: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = BanshaoColors.TerracottaSoft) {
            Text(
                number,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                color = BanshaoColors.Terracotta,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.width(9.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = minLines == 1,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun FormHint(text: String) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        color = BanshaoColors.InkMuted,
        fontSize = 12.sp
    )
}
