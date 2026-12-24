package com.healthtracker.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class AccentPalette(
    val accent: Color,
    val softContainer: Color,
    val onSoftContainer: Color
)

@Immutable
data class HealthSemanticColors(
    val sleep: AccentPalette,
    val bp: AccentPalette,
    val bpDiastolic: Color,
    val water: AccentPalette,
    val activity: AccentPalette,
    val food: AccentPalette,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val sodium: Color,
    val meds: AccentPalette,
    val screen: AccentPalette,
    val danger: Color,
    val dangerContainer: Color,
    val ok: Color
)

private val LightHealthColors = HealthSemanticColors(
    sleep = AccentPalette(
        accent = Color(0xFF4F46E5),
        softContainer = Color(0xFFEEF2FF),
        onSoftContainer = Color(0xFF312E81)
    ),
    bp = AccentPalette(
        accent = Color(0xFFE11D48),
        softContainer = Color(0xFFFFF1F2),
        onSoftContainer = Color(0xFF881337)
    ),
    bpDiastolic = Color(0xFFFB7185),
    water = AccentPalette(
        accent = Color(0xFF0284C7),
        softContainer = Color(0xFFE0F2FE),
        onSoftContainer = Color(0xFF0C4A6E)
    ),
    activity = AccentPalette(
        accent = Color(0xFF059669),
        softContainer = Color(0xFFECFDF5),
        onSoftContainer = Color(0xFF064E3B)
    ),
    food = AccentPalette(
        accent = Color(0xFFD97706),
        softContainer = Color(0xFFFFFBEB),
        onSoftContainer = Color(0xFF78350F)
    ),
    protein = Color(0xFF2563EB),
    carbs = Color(0xFFF59E0B),
    fat = Color(0xFFEC4899),
    sodium = Color(0xFFEA580C),
    meds = AccentPalette(
        accent = Color(0xFF0D9488),
        softContainer = Color(0xFFF0FDFA),
        onSoftContainer = Color(0xFF115E59)
    ),
    screen = AccentPalette(
        accent = Color(0xFF9333EA),
        softContainer = Color(0xFFFAF5FF),
        onSoftContainer = Color(0xFF581C87)
    ),
    danger = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFEE2E2),
    ok = Color(0xFF059669)
)

private val DarkHealthColors = HealthSemanticColors(
    sleep = AccentPalette(
        accent = Color(0xFF818CF8),
        softContainer = Color(0xFF252946),
        onSoftContainer = Color(0xFFDCE0FF)
    ),
    bp = AccentPalette(
        accent = Color(0xFFFB7185),
        softContainer = Color(0xFF3A1E28),
        onSoftContainer = Color(0xFFFFD8DE)
    ),
    bpDiastolic = Color(0xFFFDA4AF),
    water = AccentPalette(
        accent = Color(0xFF38BDF8),
        softContainer = Color(0xFF183044),
        onSoftContainer = Color(0xFFC8ECFF)
    ),
    activity = AccentPalette(
        accent = Color(0xFF34D399),
        softContainer = Color(0xFF16332B),
        onSoftContainer = Color(0xFFBDF7DF)
    ),
    food = AccentPalette(
        accent = Color(0xFFFBBF24),
        softContainer = Color(0xFF362B19),
        onSoftContainer = Color(0xFFFEEAB3)
    ),
    protein = Color(0xFF60A5FA),
    carbs = Color(0xFFFBBF24),
    fat = Color(0xFFF472B6),
    sodium = Color(0xFFFB923C),
    meds = AccentPalette(
        accent = Color(0xFF2DD4BF),
        softContainer = Color(0xFF163332),
        onSoftContainer = Color(0xFFB5F7EE)
    ),
    screen = AccentPalette(
        accent = Color(0xFFC084FC),
        softContainer = Color(0xFF2E2142),
        onSoftContainer = Color(0xFFECDDFE)
    ),
    danger = Color(0xFFF87171),
    dangerContainer = Color(0xFF451A20),
    ok = Color(0xFF34D399)
)

/** Returns dark ink on bright pastel accents and white ink on deep accents. */
fun onAccentColor(background: Color): Color =
    if (background.luminance() > 0.42f) Color(0xFF0F172A) else Color.White

val LocalHealthColors = staticCompositionLocalOf { LightHealthColors }

object HealthTheme {
    val colors: HealthSemanticColors
        @Composable get() = LocalHealthColors.current
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D9488),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = Color(0xFF4F46E5),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEEF2FF),
    onTertiaryContainer = Color(0xFF1E1B4B),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF14181F),
    surface = Color(0xFFF7F8FC),
    onSurface = Color(0xFF14181F),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5F9),
    surfaceContainer = Color(0xFFEAEFF5),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFD7E0EA),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF154E4B),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF16435F),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF818CF8),
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = Color(0xFF2E3168),
    onTertiaryContainer = Color(0xFFEEF2FF),
    background = Color(0xFF12161E),
    onBackground = Color(0xFFE8EDF5),
    surface = Color(0xFF12161E),
    onSurface = Color(0xFFE8EDF5),
    surfaceVariant = Color(0xFF222938),
    onSurfaceVariant = Color(0xFF9DA9BE),
    surfaceContainerLowest = Color(0xFF0D1016),
    surfaceContainerLow = Color(0xFF181E28),
    surfaceContainer = Color(0xFF1E2532),
    surfaceContainerHigh = Color(0xFF252E3E),
    surfaceContainerHighest = Color(0xFF2E394C),
    outline = Color(0xFF6B7A90),
    outlineVariant = Color(0xFF364154)
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun HealthTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    val semanticColors = if (darkTheme) DarkHealthColors else LightHealthColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalHealthColors provides semanticColors,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
