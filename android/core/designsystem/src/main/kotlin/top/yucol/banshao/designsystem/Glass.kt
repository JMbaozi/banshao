package top.yucol.banshao.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

@Immutable
enum class GlassMode {
    Full,
    Reduced,
    Solid
}

@Immutable
enum class GlassFinish {
    Frosted,
    Liquid
}

val LocalGlassMode = staticCompositionLocalOf { GlassMode.Full }

@Composable
fun ProvideBanshaoGlass(mode: GlassMode, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalGlassMode provides mode, content = content)
}

/**
 * Brand-owned glass surface. Feature code never imports Backdrop directly.
 */
@Composable
fun GlassSurface(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    mode: GlassMode = LocalGlassMode.current,
    finish: GlassFinish = GlassFinish.Frosted,
    cornerRadius: Dp = 24.dp,
    tint: Color = BanshaoColors.Surface,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val surfaceModifier = when (mode) {
        GlassMode.Full -> {
            val liquid = finish == GlassFinish.Liquid
            modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    if (!liquid) {
                        blur(5.dp.toPx())
                    }
                    lens(
                        if (liquid) 12.dp.toPx() else 14.dp.toPx(),
                        if (liquid) 22.dp.toPx() else 28.dp.toPx()
                    )
                },
                onDrawSurface = {
                    if (liquid) {
                        drawRect(tint.copy(alpha = 0.30f))
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.08f))
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx())
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.86f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    } else {
                        drawRect(tint.copy(alpha = 0.48f))
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.08f))
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx())
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.72f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            )
        }

        GlassMode.Reduced -> modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(2.dp.toPx())
            },
            onDrawSurface = {
                drawRect(tint.copy(alpha = 0.78f))
                drawRoundRect(
                    color = BanshaoColors.Line.copy(alpha = 0.9f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        )

        GlassMode.Solid -> modifier
    }

    if (mode == GlassMode.Solid) {
        androidx.compose.material3.Surface(
            modifier = modifier,
            shape = shape,
            color = tint,
            tonalElevation = 0.dp,
            shadowElevation = 8.dp
        ) {
            Box(content = content)
        }
    } else {
        Box(modifier = surfaceModifier, content = content)
    }
}
