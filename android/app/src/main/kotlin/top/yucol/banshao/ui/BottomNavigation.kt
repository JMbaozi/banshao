package top.yucol.banshao.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yucol.banshao.designsystem.BanshaoColors

private enum class NavGlyph {
    Home,
    Menu,
    Create,
    Us
}

private data class NavDestination(
    val label: String,
    val glyph: NavGlyph,
    val tab: AppTab
)

private val destinations = listOf(
    NavDestination("首页", NavGlyph.Home, AppTab.Home),
    NavDestination("菜单", NavGlyph.Menu, AppTab.Menu),
    NavDestination("记一笔", NavGlyph.Create, AppTab.Create),
    NavDestination("我们", NavGlyph.Us, AppTab.Settings)
)

@Composable
internal fun BanshaoBottomBar(
    selectedTab: AppTab?,
    onNavigate: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BanshaoColors.Field)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(BanshaoColors.Line)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(62.dp)
                .padding(horizontal = 10.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { item ->
                val selected = selectedTab == item.tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onNavigate(item.tab) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(46.dp)
                            .height(28.dp)
                            .background(
                                if (selected) BanshaoColors.Ink else Color.Transparent,
                                RoundedCornerShape(50)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        NavGlyph(
                            glyph = item.glyph,
                            color = if (selected) BanshaoColors.Field else BanshaoColors.Ink,
                            selected = selected,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        color = if (selected) BanshaoColors.Ink else BanshaoColors.Mute,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun NavGlyph(
    glyph: NavGlyph,
    color: Color,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        fun point(x: Float, y: Float) = Offset(x * unit, y * unit)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            drawLine(
                color = color,
                start = point(x1, y1),
                end = point(x2, y2),
                strokeWidth = (if (selected) 2.05f else 1.8f) * unit,
                cap = StrokeCap.Round
            )
        }
        val stroke = Stroke(
            width = (if (selected) 2.05f else 1.8f) * unit,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (glyph) {
            NavGlyph.Home -> {
                val house = Path().apply {
                    moveTo(3.2f * unit, 10.7f * unit)
                    lineTo(12f * unit, 3.8f * unit)
                    lineTo(20.8f * unit, 10.7f * unit)
                    moveTo(5.6f * unit, 9.2f * unit)
                    lineTo(5.6f * unit, 18.8f * unit)
                    lineTo(18.4f * unit, 18.8f * unit)
                    lineTo(18.4f * unit, 9.2f * unit)
                    moveTo(9.6f * unit, 18.8f * unit)
                    lineTo(9.6f * unit, 14.2f * unit)
                    lineTo(14.4f * unit, 14.2f * unit)
                    lineTo(14.4f * unit, 18.8f * unit)
                }
                drawPath(house, color, style = stroke)
            }

            NavGlyph.Menu -> {
                drawRoundRect(
                    color = color,
                    topLeft = point(4.5f, 3.5f),
                    size = Size(15f * unit, 17f * unit),
                    cornerRadius = CornerRadius(3.2f * unit, 3.2f * unit),
                    style = stroke
                )
                line(9f, 3.7f, 9f, 20.3f)
                line(12.1f, 8.2f, 16.2f, 8.2f)
                line(12.1f, 11.8f, 16.2f, 11.8f)
                line(12.1f, 15.4f, 14.8f, 15.4f)
            }

            NavGlyph.Create -> {
                line(12f, 5.5f, 12f, 18.5f)
                line(5.5f, 12f, 18.5f, 12f)
            }

            NavGlyph.Us -> {
                drawCircle(
                    color = color,
                    radius = 2.2f * unit,
                    center = point(16.1f, 8.1f),
                    style = stroke
                )
                val backPerson = Path().apply {
                    moveTo(12.6f * unit, 18.9f * unit)
                    cubicTo(
                        12.9f * unit, 15.7f * unit,
                        14.3f * unit, 13.8f * unit,
                        16.3f * unit, 13.8f * unit
                    )
                    cubicTo(
                        18.5f * unit, 13.8f * unit,
                        19.9f * unit, 15.7f * unit,
                        20.2f * unit, 18.9f * unit
                    )
                }
                drawPath(backPerson, color, style = stroke)
                drawCircle(
                    color = color,
                    radius = 2.55f * unit,
                    center = point(8.5f, 9f),
                    style = stroke
                )
                val frontPerson = Path().apply {
                    moveTo(3.3f * unit, 19.2f * unit)
                    cubicTo(
                        3.7f * unit, 15.5f * unit,
                        5.6f * unit, 13.6f * unit,
                        8.5f * unit, 13.6f * unit
                    )
                    cubicTo(
                        11.4f * unit, 13.6f * unit,
                        13.3f * unit, 15.5f * unit,
                        13.7f * unit, 19.2f * unit
                    )
                }
                drawPath(frontPerson, color, style = stroke)
            }
        }
    }
}
