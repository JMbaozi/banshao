package top.yucol.banshao.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import top.yucol.banshao.data.TastingDto
import top.yucol.banshao.designsystem.BanshaoColors
import top.yucol.banshao.designsystem.popColor

@Composable
fun ScreenHeader(
    title: String,
    eyebrow: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(Modifier.fillMaxWidth()) {
        if (onBack != null) {
            Surface(
                shape = CircleShape,
                color = BanshaoColors.Plastic,
                modifier = Modifier.clickable(onClick = onBack)
            ) {
                Text(
                    "‹",
                    color = BanshaoColors.Ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        if (eyebrow != null) {
            Text(
                eyebrow,
                color = BanshaoColors.Mute,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 0.6.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = if (eyebrow == null) 0.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = BanshaoColors.Ink,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                modifier = Modifier.padding(top = 7.dp),
                color = BanshaoColors.InkMuted,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = BanshaoColors.Surface,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickableModifier = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    Surface(
        modifier = modifier.then(clickableModifier),
        shape = RoundedCornerShape(26.dp),
        color = color,
        border = if (color == BanshaoColors.Field) BorderStroke(1.dp, BanshaoColors.Line) else null
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun SectionHeader(title: String, trailing: String? = null, onTrailing: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = BanshaoColors.Ink)
        if (trailing != null) {
            Text(
                trailing,
                color = BanshaoColors.Ink,
                fontWeight = FontWeight.Bold,
                modifier = (if (onTrailing == null) Modifier else Modifier.clickable(onClick = onTrailing))
                    .padding(6.dp)
            )
        }
    }
}

@Composable
fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = when {
            !enabled -> BanshaoColors.SurfaceMuted.copy(alpha = 0.55f)
            selected -> BanshaoColors.Ink
            else -> BanshaoColors.Plastic
        },
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            color = when {
                !enabled -> BanshaoColors.InkMuted.copy(alpha = 0.55f)
                selected -> Color.White
                else -> BanshaoColors.Ink
            },
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

@Composable
fun ChoiceRow(
    options: List<Pair<String, String>>,
    selected: String?,
    onSelected: (String?) -> Unit,
    includeAll: Boolean = false,
    allLabel: String = "不限"
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (includeAll) {
            ChoicePill(allLabel, selected == null, onClick = { onSelected(null) })
        }
        options.forEach { (value, label) ->
            ChoicePill(label, selected == value, onClick = { onSelected(value) })
        }
    }
}

@Composable
fun PrimaryAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = BanshaoColors.Ink,
            contentColor = Color.White,
            disabledContainerColor = BanshaoColors.Line,
            disabledContentColor = BanshaoColors.Mute
        )
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun SecondaryAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = BanshaoColors.Plastic,
            contentColor = BanshaoColors.Ink,
            disabledContainerColor = BanshaoColors.Plastic.copy(alpha = 0.6f),
            disabledContentColor = BanshaoColors.Mute
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp
        )
    ) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun LoadingPanel(label: String = "正在翻菜单…") {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = BanshaoColors.Terracotta, modifier = Modifier.size(30.dp))
        Text(
            label,
            modifier = Modifier.padding(top = 12.dp),
            color = BanshaoColors.InkMuted
        )
    }
}

@Composable
fun EmptyPaper(title: String, description: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    PaperCard(modifier = Modifier.fillMaxWidth(), color = BanshaoColors.SurfaceMuted) {
        Text(title, fontWeight = FontWeight.Bold, color = BanshaoColors.Ink)
        Text(
            description,
            modifier = Modifier.padding(top = 5.dp),
            color = BanshaoColors.InkMuted,
            style = MaterialTheme.typography.bodyMedium
        )
        if (actionLabel != null && onAction != null) {
            SecondaryAction(
                actionLabel,
                onAction,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
            )
        }
    }
}

@Composable
fun StatusBadge(status: String) {
    val background = when (status) {
        "signature", "success" -> BanshaoColors.Mint
        "failed" -> BanshaoColors.Bubble
        "partial" -> BanshaoColors.Lemon
        "archived" -> BanshaoColors.Plastic
        else -> BanshaoColors.Lilac
    }
    Surface(shape = RoundedCornerShape(50), color = background) {
        Text(
            top.yucol.banshao.data.statusLabel(status),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = if (status == "archived") BanshaoColors.Mute else BanshaoColors.Ink,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@Composable
fun Stars(value: Int, onChange: ((Int) -> Unit)? = null, size: Int = 26) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        (1..5).forEach { star ->
            Text(
                "★",
                color = if (star <= value) BanshaoColors.Ink else BanshaoColors.Line,
                fontSize = size.sp,
                modifier = if (onChange == null) Modifier else Modifier.clickable { onChange(star) }.padding(3.dp)
            )
        }
    }
}

@Composable
fun TastingStrip(tastings: List<TastingDto>) {
    if (tastings.isEmpty()) {
        Text("还没人试吃", color = BanshaoColors.InkMuted, fontSize = 12.sp)
        return
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tastings.forEachIndexed { index, tasting ->
            Surface(shape = RoundedCornerShape(50), color = popColor(index + 1)) {
                Text(
                    "${tasting.nickname} · ${tasting.score}★",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    color = BanshaoColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun RemoteImage(
    path: String?,
    viewModel: BanshaoViewModel,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: String = "半",
    backgroundColor: Color = BanshaoColors.Plastic
) {
    var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = if (path.isNullOrBlank()) null else viewModel.bitmap(path)
    }
    Box(
        modifier = modifier.background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "菜品照片",
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                placeholder,
                color = BanshaoColors.Ink,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp
            )
        }
    }
}

@Composable
fun DishListCard(
    dish: top.yucol.banshao.data.DishDto,
    viewModel: BanshaoViewModel,
    onClick: () -> Unit
) {
    val caseColor = popColor(dish.name.hashCode())
    PaperCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(caseColor),
                contentAlignment = Alignment.Center
            ) {
                RemoteImage(
                    path = dish.coverUrl,
                    viewModel = viewModel,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(BanshaoColors.Field),
                    backgroundColor = BanshaoColors.Field
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dish.name,
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    dish.currentVersion?.let {
                        Text(
                            "v${it.versionNo}",
                            color = BanshaoColors.Ink,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }
                Text(
                    dish.currentVersion?.changeSummary ?: "等第一次开火",
                    modifier = Modifier.padding(top = 3.dp, bottom = 5.dp),
                    color = BanshaoColors.InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(dish.status)
                    Spacer(Modifier.width(8.dp))
                    TastingStrip(dish.currentVersion?.tastings.orEmpty())
                }
            }
        }
    }
}

fun parseDate(value: String): OffsetDateTime? =
    runCatching { OffsetDateTime.parse(value) }.getOrNull()

fun displayDate(value: String?, includeTime: Boolean = false): String {
    if (value.isNullOrBlank()) return "时间未知"
    val parsed = parseDate(value) ?: return value.take(10)
    val local = parsed.atZoneSameInstant(ZoneId.systemDefault())
    return local.format(if (includeTime) DateTimeFormatter.ofPattern("M月d日 HH:mm") else DateTimeFormatter.ofPattern("yyyy年M月d日"))
}
