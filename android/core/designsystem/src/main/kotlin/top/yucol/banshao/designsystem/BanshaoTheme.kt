package top.yucol.banshao.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BanshaoColors {
    val Paper = Color(0xFFFAF6EE)
    val Surface = Color(0xFFFFFDF8)
    val SurfaceMuted = Color(0xFFF3EBDD)
    val Ink = Color(0xFF2A2118)
    val InkMuted = Color(0xFF7D6F60)
    val Line = Color(0xFFE8DDCE)
    val Terracotta = Color(0xFFB44325)
    val TerracottaDark = Color(0xFF9D351D)
    val TerracottaSoft = Color(0xFFFCE7DD)
    val Yolk = Color(0xFFE4AE4B)
    val Herb = Color(0xFF587448)
    val Berry = Color(0xFFAD5263)
    val Danger = Color(0xFFBF4032)
}

private val BanshaoColorScheme = lightColorScheme(
    primary = BanshaoColors.Terracotta,
    onPrimary = Color.White,
    primaryContainer = BanshaoColors.TerracottaSoft,
    onPrimaryContainer = BanshaoColors.TerracottaDark,
    secondary = BanshaoColors.Herb,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8F0E2),
    background = BanshaoColors.Paper,
    onBackground = BanshaoColors.Ink,
    surface = BanshaoColors.Surface,
    onSurface = BanshaoColors.Ink,
    surfaceVariant = BanshaoColors.SurfaceMuted,
    onSurfaceVariant = BanshaoColors.InkMuted,
    outline = Color(0xFF8F8172),
    outlineVariant = BanshaoColors.Line,
    error = BanshaoColors.Danger,
    onError = Color.White
)

private val DisplaySerif = FontFamily.Serif

private val BanshaoTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = DisplaySerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplaySerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    titleLarge = TextStyle(
        fontFamily = DisplaySerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 29.sp
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 23.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun BanshaoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BanshaoColorScheme,
        typography = BanshaoTypography,
        content = content
    )
}
