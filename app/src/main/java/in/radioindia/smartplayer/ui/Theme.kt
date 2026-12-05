package `in`.radioindia.smartplayer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Broadcast Studio Receiver design tokens, color schemes, typography and geometry.
 */
object StudioColors {
    // Dark palette
    val StudioCanvas = Color(0xFF0E1116)
    val StudioSurface = Color(0xFF151A22)
    val StudioSurfaceLow = Color(0xFF12171E)
    val StudioSurfaceContainer = Color(0xFF1A212B)
    val StudioSurfaceHigh = Color(0xFF222B38)
    val BroadcastAmber = Color(0xFFF59E0B)
    val SignalTeal = Color(0xFF2DD4BF)
    val StudioCoral = Color(0xFFFB923C)
    val ErrorSignal = Color(0xFFFB7185)

    // Light palette
    val StudioPaper = Color(0xFFF6F7F9)
    val BroadcastCopper = Color(0xFFB45309)
    val SignalTealDeep = Color(0xFF0F766E)
    val StudioCoralDeep = Color(0xFFC2410C)
    val ErrorSignalDeep = Color(0xFFBE123C)
}

val StudioDarkScheme: ColorScheme = darkColorScheme(
    primary = StudioColors.BroadcastAmber,
    onPrimary = Color(0xFF1C1200),
    primaryContainer = Color(0xFF3B2806),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = StudioColors.SignalTeal,
    onSecondary = Color(0xFF002823),
    secondaryContainer = Color(0xFF0F3834),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = StudioColors.StudioCoral,
    onTertiary = Color(0xFF2C1200),
    tertiaryContainer = Color(0xFF4A2105),
    onTertiaryContainer = Color(0xFFFFEDD5),
    error = StudioColors.ErrorSignal,
    onError = Color(0xFF2D0610),
    errorContainer = Color(0xFF4C0D1B),
    onErrorContainer = Color(0xFFFFE4E6),
    background = StudioColors.StudioCanvas,
    onBackground = Color(0xFFF1F5F9),
    surface = StudioColors.StudioSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2633),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF0A0D12),
    surfaceContainerLow = StudioColors.StudioSurfaceLow,
    surfaceContainer = StudioColors.StudioSurfaceContainer,
    surfaceContainerHigh = StudioColors.StudioSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2A3544),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF232D3B)
)

val StudioLightScheme: ColorScheme = lightColorScheme(
    primary = StudioColors.BroadcastCopper,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = StudioColors.SignalTealDeep,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = StudioColors.StudioCoralDeep,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFEDD5),
    onTertiaryContainer = Color(0xFF431407),
    error = StudioColors.ErrorSignalDeep,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519),
    background = StudioColors.StudioPaper,
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F4F8),
    surfaceContainer = Color(0xFFE9EEF4),
    surfaceContainerHigh = Color(0xFFE1E7EF),
    surfaceContainerHighest = Color(0xFFD8E0EA),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFCBD5E1)
)

val StudioTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    )
)

fun TextStyle.withTabularNumerals(): TextStyle = copy(fontFeatureSettings = "tnum")

object StudioSpacing {
    val screenHorizontal: Dp = 16.dp
    val sectionGap: Dp = 20.dp
    val cardPadding: Dp = 16.dp
    val cardPaddingCompact: Dp = 14.dp
    val itemGap: Dp = 12.dp
    val tightGap: Dp = 8.dp
    val minTouchTarget: Dp = 48.dp
}

object StudioRadii {
    val sheet: Dp = 24.dp
    val card: Dp = 16.dp
    val thumbnail: Dp = 12.dp
    val pill: Dp = 10.dp

    val sheetShape = RoundedCornerShape(topStart = sheet, topEnd = sheet)
    val cardShape = RoundedCornerShape(card)
    val thumbnailShape = RoundedCornerShape(thumbnail)
    val pillShape = RoundedCornerShape(pill)
}

@Composable
fun RadioIndiaStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) StudioDarkScheme else StudioLightScheme,
        typography = StudioTypography,
        content = content
    )
}




app/src/main/res/values/styles.xml
 
     
         sans
         #B45309
         @android:color/transparent
         @android:color/transparent
         true
    