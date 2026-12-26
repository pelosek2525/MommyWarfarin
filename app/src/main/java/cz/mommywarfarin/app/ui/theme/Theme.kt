package cz.mommywarfarin.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppColors {
    val Background = Color(0xFFF8F6F1)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceWarm = Color(0xFFF0EDE5)
    val Primary = Color(0xFF146C5E)
    val PrimaryDark = Color(0xFF0E4F45)
    val PrimarySoft = Color(0xFFE0F0EC)
    val OnSurface = Color(0xFF1A1F1E)
    val OnSurfaceMuted = Color(0xFF56605E)
    val Outline = Color(0xFFDCE2DF)

    val SafeGreen = Color(0xFF2E7D32)
    val SafeGreenBg = Color(0xFFE7F4E8)
    val WarningAmber = Color(0xFFBF6A02)
    val WarningAmberBg = Color(0xFFFFF2DF)
    val DangerRed = Color(0xFFC62828)
    val DangerRedBg = Color(0xFFFDEAEA)
    val InfoBlue = Color(0xFF1565C0)
    val InfoBlueBg = Color(0xFFE6F0FA)

    val PinkTablet = Color(0xFFE91E63)
    val BlueTablet = Color(0xFF1976D2)
}

private val LightColors = lightColorScheme(
    primary = AppColors.Primary,
    onPrimary = Color.White,
    primaryContainer = AppColors.PrimarySoft,
    onPrimaryContainer = AppColors.PrimaryDark,
    secondary = AppColors.SafeGreen,
    onSecondary = Color.White,
    background = AppColors.Background,
    onBackground = AppColors.OnSurface,
    surface = AppColors.Surface,
    onSurface = AppColors.OnSurface,
    surfaceVariant = AppColors.SurfaceWarm,
    onSurfaceVariant = AppColors.OnSurfaceMuted,
    outline = AppColors.Outline,
    error = AppColors.DangerRed,
    onError = Color.White
)

private fun buildTypography(large: Boolean): Typography {
    val bump = if (large) 2 else 0
    return Typography(
        headlineLarge = TextStyle(
            fontSize = (28 + bump).sp,
            lineHeight = (34 + bump).sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.OnSurface
        ),
        headlineMedium = TextStyle(
            fontSize = (24 + bump).sp,
            lineHeight = (30 + bump).sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.OnSurface
        ),
        titleLarge = TextStyle(
            fontSize = (21 + bump).sp,
            lineHeight = (27 + bump).sp,
            fontWeight = FontWeight.Bold,
            color = AppColors.OnSurface
        ),
        titleMedium = TextStyle(
            fontSize = (18 + bump).sp,
            lineHeight = (24 + bump).sp,
            fontWeight = FontWeight.SemiBold,
            color = AppColors.OnSurface
        ),
        bodyLarge = TextStyle(
            fontSize = (17 + bump).sp,
            lineHeight = (24 + bump).sp,
            fontWeight = FontWeight.Normal,
            color = AppColors.OnSurface
        ),
        bodyMedium = TextStyle(
            fontSize = (15 + bump).sp,
            lineHeight = (21 + bump).sp,
            fontWeight = FontWeight.Normal,
            color = AppColors.OnSurfaceMuted
        ),
        labelLarge = TextStyle(
            fontSize = (16 + bump).sp,
            lineHeight = (20 + bump).sp,
            fontWeight = FontWeight.Bold
        ),
        labelMedium = TextStyle(
            fontSize = (13 + (if (large) 1 else 0)).sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium
        )
    )
}

@Composable
fun MujWarfarinTheme(
    extraLargeFont: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = buildTypography(extraLargeFont),
        content = content
    )
}
