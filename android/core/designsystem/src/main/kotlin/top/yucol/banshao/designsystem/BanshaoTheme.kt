package top.yucol.banshao.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object BanshaoColors {
    val Field = Color(0xFFFFFFFF)
    val Plastic = Color(0xFFF2F2EE)
    val Ink = Color(0xFF111111)
    val Mute = Color(0xFF8E8E89)
    val Line = Color(0xFFE7E7E1)
    val SecondHand = Color(0xFFE8231C)
    val SecondHandDark = Color(0xFFB9160F)
    val Lemon = Color(0xFFFFE14D)
    val Bubble = Color(0xFFFF9EC7)
    val Sky = Color(0xFF8FD3FF)
    val Mint = Color(0xFF7FE0B8)
    val Tangerine = Color(0xFFFF9A3D)
    val Lilac = Color(0xFFB9A6FF)
    val PopColors = listOf(Lemon, Bubble, Sky, Mint, Tangerine, Lilac)

    val Paper = Field
    val Surface = Field
    val SurfaceMuted = Plastic
    val InkMuted = Mute
    val Terracotta = SecondHand
    val TerracottaDark = SecondHandDark
    val TerracottaSoft = Lemon
    val Yolk = Tangerine
    val Herb = Color(0xFF1F7A5A)
    val Berry = Color(0xFFBE3B70)
    val Danger = SecondHand
}

fun popColor(index: Int): Color =
    BanshaoColors.PopColors[Math.floorMod(index, BanshaoColors.PopColors.size)]

private val BanshaoColorScheme = lightColorScheme(
    primary = BanshaoColors.Ink,
    onPrimary = Color.White,
    primaryContainer = BanshaoColors.Plastic,
    onPrimaryContainer = BanshaoColors.Ink,
    secondary = BanshaoColors.SecondHand,
    onSecondary = Color.White,
    secondaryContainer = BanshaoColors.Lemon,
    onSecondaryContainer = BanshaoColors.Ink,
    tertiary = BanshaoColors.Sky,
    onTertiary = BanshaoColors.Ink,
    background = BanshaoColors.Field,
    onBackground = BanshaoColors.Ink,
    surface = BanshaoColors.Field,
    onSurface = BanshaoColors.Ink,
    surfaceVariant = BanshaoColors.Plastic,
    onSurfaceVariant = BanshaoColors.Mute,
    outline = BanshaoColors.Line,
    outlineVariant = BanshaoColors.Line,
    error = BanshaoColors.SecondHand,
    onError = Color.White
)

private val RoundedSans = FontFamily.SansSerif

private val BanshaoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = RoundedSans,
        fontWeight = FontWeight.Black,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1.5).sp
    ),
    displaySmall = TextStyle(
        fontFamily = RoundedSans,
        fontWeight = FontWeight.Black,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-1).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = RoundedSans,
        fontWeight = FontWeight.Black,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    titleLarge = TextStyle(
        fontFamily = RoundedSans,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = RoundedSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(fontFamily = RoundedSans, fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = RoundedSans, fontSize = 14.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(
        fontFamily = RoundedSans,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
    ),
    labelMedium = TextStyle(
        fontFamily = RoundedSans,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.3.sp
    )
)

private val BanshaoShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BanshaoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BanshaoColorScheme,
        typography = BanshaoTypography,
        shapes = BanshaoShapes,
        content = content
    )
}
