package top.yucol.banshao.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yucol.banshao.designsystem.BanshaoColors
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun PopWatch(
    modifier: Modifier = Modifier,
    strapColor: Color = BanshaoColors.Bubble,
    caseColor: Color = BanshaoColors.Lemon,
    dialColor: Color = BanshaoColors.Sky,
    handAngle: Float = -48f,
    dialText: String? = null,
    dialCaption: String? = null
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val strapWidth = width * 0.30f
            val strapLeft = (width - strapWidth) / 2f
            drawRoundRect(
                color = strapColor,
                topLeft = Offset(strapLeft, 0f),
                size = Size(strapWidth, height),
                cornerRadius = CornerRadius(strapWidth / 2f, strapWidth / 2f)
            )
            val holeRadius = strapWidth * 0.105f
            listOf(0.11f, 0.22f, 0.78f, 0.89f).forEach { fraction ->
                drawCircle(
                    color = BanshaoColors.Field.copy(alpha = 0.86f),
                    radius = holeRadius,
                    center = Offset(width / 2f, height * fraction)
                )
            }

            val caseSize = min(width * 0.82f, height * 0.55f)
            val caseTopLeft = Offset((width - caseSize) / 2f, (height - caseSize) / 2f)
            drawRoundRect(
                color = caseColor,
                topLeft = caseTopLeft,
                size = Size(caseSize, caseSize),
                cornerRadius = CornerRadius(caseSize * 0.26f, caseSize * 0.26f)
            )

            val center = Offset(width / 2f, height / 2f)
            val dialRadius = caseSize * 0.36f
            drawCircle(color = dialColor, radius = dialRadius, center = center)

            val tickDistance = dialRadius * 0.80f
            repeat(12) { index ->
                val radians = Math.toRadians((index * 30f - 90f).toDouble())
                val tickRadius = dialRadius * if (index % 3 == 0) 0.075f else 0.042f
                drawCircle(
                    color = BanshaoColors.Ink,
                    radius = tickRadius,
                    center = Offset(
                        center.x + cos(radians).toFloat() * tickDistance,
                        center.y + sin(radians).toFloat() * tickDistance
                    )
                )
            }

            if (dialText == null) {
                val handRadians = Math.toRadians(handAngle.toDouble())
                val handEnd = Offset(
                    center.x + cos(handRadians).toFloat() * dialRadius * 0.58f,
                    center.y + sin(handRadians).toFloat() * dialRadius * 0.58f
                )
                drawLine(
                    color = BanshaoColors.SecondHand,
                    start = center,
                    end = handEnd,
                    strokeWidth = (dialRadius * 0.085f).coerceAtLeast(2.5f),
                    cap = StrokeCap.Round
                )
            } else {
                val accentRadians = Math.toRadians(-60.0)
                drawCircle(
                    color = BanshaoColors.SecondHand,
                    radius = dialRadius * 0.075f,
                    center = Offset(
                        center.x + cos(accentRadians).toFloat() * tickDistance,
                        center.y + sin(accentRadians).toFloat() * tickDistance
                    )
                )
            }
            if (dialText == null) {
                drawCircle(color = BanshaoColors.Ink, radius = dialRadius * 0.065f, center = center)
            }
        }
        if (dialText != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    dialText,
                    color = BanshaoColors.Ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    lineHeight = 18.sp
                )
                if (!dialCaption.isNullOrBlank()) {
                    Text(
                        dialCaption,
                        color = BanshaoColors.Mute,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.sp,
                        lineHeight = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PopMiniCase(
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun BanshaoMark(
    modifier: Modifier = Modifier,
    withBackground: Boolean = true
) {
    Canvas(modifier) {
        val unit = min(size.width, size.height) / 512f
        val origin = Offset(
            (size.width - 512f * unit) / 2f,
            (size.height - 512f * unit) / 2f
        )
        if (withBackground) {
            drawRoundRect(
                color = BanshaoColors.Lemon,
                topLeft = origin,
                size = Size(512f * unit, 512f * unit),
                cornerRadius = CornerRadius(112f * unit, 112f * unit)
            )
        }
        drawLine(
            color = BanshaoColors.Ink,
            start = Offset(origin.x + 270f * unit, origin.y + 270f * unit),
            end = Offset(origin.x + 408f * unit, origin.y + 408f * unit),
            strokeWidth = 46f * unit,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = BanshaoColors.Field,
            radius = 116f * unit,
            center = Offset(origin.x + 194f * unit, origin.y + 194f * unit)
        )
        drawArc(
            color = BanshaoColors.Ink,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(origin.x + 78f * unit, origin.y + 78f * unit),
            size = Size(232f * unit, 232f * unit)
        )
        drawCircle(
            color = BanshaoColors.Ink,
            radius = 116f * unit,
            center = Offset(origin.x + 194f * unit, origin.y + 194f * unit),
            style = Stroke(width = 24f * unit)
        )
        drawCircle(
            color = BanshaoColors.SecondHand,
            radius = 20f * unit,
            center = Offset(origin.x + 254f * unit, origin.y + 214f * unit)
        )
    }
}
