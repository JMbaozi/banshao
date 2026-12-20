package top.yucol.banshao.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import top.yucol.banshao.designsystem.BanshaoColors

@Composable
fun BanshaoPaperBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(BanshaoColors.Paper)
        drawCircle(
            color = BanshaoColors.TerracottaSoft.copy(alpha = 0.85f),
            radius = size.width * 0.55f,
            center = Offset(size.width * 0.98f, size.height * 0.15f)
        )
        drawCircle(
            color = BanshaoColors.Yolk.copy(alpha = 0.2f),
            radius = size.width * 0.36f,
            center = Offset(size.width * 0.08f, size.height * 0.54f)
        )
        drawCircle(
            color = BanshaoColors.Herb.copy(alpha = 0.12f),
            radius = size.width * 0.42f,
            center = Offset(size.width * 0.86f, size.height * 0.87f)
        )
        drawCircle(
            color = BanshaoColors.Terracotta.copy(alpha = 0.08f),
            radius = size.width * 0.38f,
            center = Offset(size.width * 0.84f, size.height * 0.73f),
            style = Stroke(width = 28.dp.toPx())
        )
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = BanshaoColors.Ink.copy(alpha = 0.025f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += 28.dp.toPx()
        }
    }
}
