package com.aurawave.music.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.aurawave.music.R
import com.aurawave.music.model.ThemeMode

@OptIn(ExperimentalTextApi::class)
val GoogleSansFontFamily: FontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(
            resId = R.font.google_sans,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400))
        ),
        Font(
            resId = R.font.google_sans,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.google_sans,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.google_sans,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        ),
        Font(
            resId = R.font.google_sans,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(800))
        )
    )
} else {
    FontFamily.SansSerif
}

val MonoMetaStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 10.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 1.2.sp
)

val MonoNumericStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium
)

object FigmaColors {
    // Light tokens from Music.fig
    val LightBg = Color(0xFFFAF3EC)
    val LightTextPrimary = Color(0xFF291C20)
    val LightTextSecondary = Color(0xFF735550)
    val LightEyebrow = Color(0xFF855149)
    val LightAccent = Color(0xFF9B3C2A)
    val LightGradientStart = Color(0xFFB44C37)
    val LightGradientEnd = Color(0xFF953627)
    val LightOnAccent = Color(0xFFFFF6EE)
    val LightSeekTrack = Color(0xFFCFAC9C)
    val LightSeekActive = Color(0xFFAB4836)
    val LightGlassFill = Color(0xD9FFF8F1)
    val LightGlassBorderStart = Color(0xF2FFFFFF)
    val LightGlassBorderEnd = Color(0x61CA9E8D)
    val LightGlassShadow = Color(0x2B783D39)
    val LightCardFill = Color(0x0DB34D37)
    val LightCardStroke = Color(0x2EB34D37)
    val LightTabActiveFill = Color(0x1FB34D37)
    val LightTabActiveStroke = Color(0x1AB34D37)
    val LightCircleBtnFill = Color(0x6BFFFFFF)
    val LightCircleBtnStroke = Color(0xC2DAC1B2)
    val LightDivider = Color(0x2E735550)

    // Dark tokens from Music.fig
    val DarkBg = Color(0xFF191317)
    val DarkTextPrimary = Color(0xFFFFF3EA)
    val DarkTextSecondary = Color(0xFFC9B0A8)
    val DarkEyebrow = Color(0xFFD5A994)
    val DarkAccent = Color(0xFFFF9E77)
    val DarkGradientStart = Color(0xFFFFC098)
    val DarkGradientEnd = Color(0xFFF08D66)
    val DarkOnAccent = Color(0xFF321A17)
    val DarkSeekTrack = Color(0xFF745654)
    val DarkSeekActive = Color(0xFFFF9E77)
    val DarkGlassFill = Color(0xBD34242A)
    val DarkGlassBorderStart = Color(0x66FFE3D2)
    val DarkGlassBorderEnd = Color(0x33B77D7E)
    val DarkGlassShadow = Color(0x5C080407)
    val DarkCardFill = Color(0x0DFFB092)
    val DarkCardStroke = Color(0x2EFFB092)
    val DarkTabActiveFill = Color(0x2BFFB092)
    val DarkTabActiveStroke = Color(0x30FFB092)
    val DarkCircleBtnFill = Color(0x12FFF5EB)
    val DarkCircleBtnStroke = Color(0xC26B4D50)
    val DarkDivider = Color(0x33C9B0A8)
}

private val MusicTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = TextStyle(
        fontFamily = GoogleSansFontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
)

private val LightColors = lightColorScheme(
    primary = FigmaColors.LightAccent,
    onPrimary = FigmaColors.LightOnAccent,
    primaryContainer = FigmaColors.LightTabActiveFill,
    onPrimaryContainer = FigmaColors.LightAccent,
    secondary = FigmaColors.LightEyebrow,
    onSecondary = FigmaColors.LightOnAccent,
    secondaryContainer = Color(0xFFF3E6DA),
    onSecondaryContainer = FigmaColors.LightTextPrimary,
    background = FigmaColors.LightBg,
    onBackground = FigmaColors.LightTextPrimary,
    surface = FigmaColors.LightBg,
    onSurface = FigmaColors.LightTextPrimary,
    surfaceVariant = Color(0xFFEEE2D6),
    onSurfaceVariant = FigmaColors.LightTextSecondary,
    outline = Color(0xFFE0CFC5)
)

private val DarkColors = darkColorScheme(
    primary = FigmaColors.DarkAccent,
    onPrimary = FigmaColors.DarkOnAccent,
    primaryContainer = FigmaColors.DarkTabActiveFill,
    onPrimaryContainer = FigmaColors.DarkAccent,
    secondary = FigmaColors.DarkEyebrow,
    onSecondary = FigmaColors.DarkOnAccent,
    secondaryContainer = Color(0xFF2B1E23),
    onSecondaryContainer = FigmaColors.DarkTextPrimary,
    background = FigmaColors.DarkBg,
    onBackground = FigmaColors.DarkTextPrimary,
    surface = Color(0xFF22191E),
    onSurface = FigmaColors.DarkTextPrimary,
    surfaceVariant = Color(0xFF34242A),
    onSurfaceVariant = FigmaColors.DarkTextSecondary,
    outline = Color(0xFF64504F)
)

@Composable
fun FigmaAmbientBackground(
    modifier: Modifier = Modifier,
    ambientEnabled: Boolean = true,
    accentOverride: Color? = null,
    secondaryOverride: Color? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseBg = if (isDark) FigmaColors.DarkBg else FigmaColors.LightBg
    val targetTopLeftGlow = secondaryOverride?.copy(alpha = if (isDark) 0.34f else 0.24f)
        ?: if (isDark) Color(0x9971333A) else Color(0xA6F6CFB9)
    val targetMidRightGlow = accentOverride?.copy(alpha = if (isDark) 0.34f else 0.25f)
        ?: if (isDark) Color(0x5EBE5B37) else Color(0x8CEF946D)
    val targetBottomGlow = secondaryOverride?.copy(alpha = if (isDark) 0.22f else 0.16f)
        ?: if (isDark) Color(0x8C895067) else Color(0x87CE8C9B)

    val topLeftGlow by animateColorAsState(
        targetValue = targetTopLeftGlow,
        animationSpec = tween(550),
        label = "ambient_top_left"
    )
    val midRightGlow by animateColorAsState(
        targetValue = targetMidRightGlow,
        animationSpec = tween(650),
        label = "ambient_mid_right"
    )
    val bottomGlow by animateColorAsState(
        targetValue = targetBottomGlow,
        animationSpec = tween(550),
        label = "ambient_bottom"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = baseBg)
        if (!ambientEnabled) return@Canvas

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(topLeftGlow, Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.12f),
                radius = size.maxDimension * 0.64f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(midRightGlow, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.34f),
                radius = size.maxDimension * 0.58f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(bottomGlow, Color.Transparent),
                center = Offset(size.width * 0.45f, size.height * 0.88f),
                radius = size.maxDimension * 0.60f
            )
        )
    }
}

/**
 * YouTube-inspired Ambient Light halo that softly bleeds primary and complementary colors
 * outward beyond the album artwork frame and gently breathes during active playback.
 */
@Composable
fun YouTubeAmbientHalo(
    enabled: Boolean,
    isPlaying: Boolean,
    reducedMotion: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    bassEnergy: Float = 0f,
    modifier: Modifier = Modifier
) {
    val visibilityAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0f,
        animationSpec = tween(420),
        label = "yt_ambient_visibility"
    )
    if (visibilityAlpha <= 0.01f) return

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val animPrimary by animateColorAsState(targetValue = primaryColor, animationSpec = tween(750), label = "yt_p")
    val animSecondary by animateColorAsState(targetValue = secondaryColor, animationSpec = tween(750), label = "yt_s")
    val animTertiary by animateColorAsState(targetValue = tertiaryColor, animationSpec = tween(750), label = "yt_t")

    val breathe = if (isPlaying && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "yt_ambient_breathe")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "yt_ambient_phase"
        ).value
    } else {
        0.35f
    }

    val smoothBass by animateFloatAsState(
        targetValue = if (isPlaying && !reducedMotion) bassEnergy.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(160),
        label = "yt_ambient_bass"
    )

    val masterAlpha = visibilityAlpha * (if (isDark) 1f else 0.72f)
    val radiusScale = 1.0f + breathe * 0.06f + smoothBass * 0.07f
    val centerBoost = 0.48f + breathe * 0.08f + smoothBass * 0.08f

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val baseR = size.minDimension * 0.50f * radiusScale

        // Upper-left secondary bloom bleeding past cover corner
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to animSecondary.copy(alpha = (centerBoost * 0.92f * masterAlpha).coerceIn(0f, 1f)),
                0.45f to animSecondary.copy(alpha = (0.26f * masterAlpha).coerceIn(0f, 1f)),
                1.0f to Color.Transparent,
                center = Offset(cx - size.width * (0.11f - breathe * 0.03f), cy - size.height * 0.10f),
                radius = baseR * 0.98f
            ),
            center = Offset(cx - size.width * (0.11f - breathe * 0.03f), cy - size.height * 0.10f),
            radius = baseR * 0.98f
        )

        // Lower-right tertiary bloom bleeding past cover corner
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to animTertiary.copy(alpha = (centerBoost * 0.85f * masterAlpha).coerceIn(0f, 1f)),
                0.48f to animTertiary.copy(alpha = (0.22f * masterAlpha).coerceIn(0f, 1f)),
                1.0f to Color.Transparent,
                center = Offset(cx + size.width * (0.12f - breathe * 0.03f), cy + size.height * 0.11f),
                radius = baseR * 0.96f
            ),
            center = Offset(cx + size.width * (0.12f - breathe * 0.03f), cy + size.height * 0.11f),
            radius = baseR * 0.96f
        )

        // Core lush primary YouTube Ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to animPrimary.copy(alpha = (centerBoost * masterAlpha).coerceIn(0f, 1f)),
                0.46f to animPrimary.copy(alpha = (0.30f * masterAlpha).coerceIn(0f, 1f)),
                0.76f to animPrimary.copy(alpha = (0.10f * masterAlpha).coerceIn(0f, 1f)),
                1.0f to Color.Transparent,
                center = Offset(cx, cy),
                radius = baseR * 1.06f
            ),
            center = Offset(cx, cy),
            radius = baseR * 1.06f
        )
    }
}

@Composable
fun MusicAppTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = themeMode == ThemeMode.DARK
    val colorScheme = if (useDark) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MusicTypography,
        content = content
    )
}
