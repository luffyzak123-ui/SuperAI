package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppThemePalette
import com.example.data.TextScale
import com.example.data.ThemeMode

@Immutable
data class SuperAiPalette(
    val id: AppThemePalette,
    val isDark: Boolean,
    val accent: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val userBubbleText: Color,
    val auraTop: Color,
    val auraMiddle: Color,
    val auraBottom: Color,
    val swatchColors: List<Color>,
    val chipTint: Color
) {
    val accentBrush: Brush
        get() = Brush.linearGradient(listOf(accent, accentSecondary, accentTertiary))

    val userBubbleBrush: Brush
        get() = Brush.linearGradient(listOf(userBubbleStart, userBubbleEnd))
}

val LocalSuperAiPalette = staticCompositionLocalOf {
    buildSuperAiPalette(AppThemePalette.AURORA, isDark = true)
}

fun buildSuperAiPalette(palette: AppThemePalette, isDark: Boolean): SuperAiPalette = when (palette) {
    AppThemePalette.AURORA -> SuperAiPalette(
        id = palette,
        isDark = isDark,
        accent = if (isDark) AuroraTeal else Color(0xFF00A88F),
        accentSecondary = if (isDark) AuroraCyan else Color(0xFF0284C7),
        accentTertiary = if (isDark) AuroraIndigo else Color(0xFF4F46E5),
        userBubbleStart = if (isDark) Color(0xFF0F766E) else Color(0xFF009D89),
        userBubbleEnd = if (isDark) Color(0xFF2563EB) else Color(0xFF0284C7),
        userBubbleText = Color.White,
        auraTop = if (isDark) Color(0xFF00D4AA).copy(alpha = 0.24f) else Color(0xFF00D4AA).copy(alpha = 0.16f),
        auraMiddle = if (isDark) Color(0xFF0EA5E9).copy(alpha = 0.18f) else Color(0xFF38BDF8).copy(alpha = 0.14f),
        auraBottom = if (isDark) Color(0xFF6366F1).copy(alpha = 0.22f) else Color(0xFF818CF8).copy(alpha = 0.14f),
        swatchColors = listOf(AuroraTeal, AuroraCyan, AuroraIndigo),
        chipTint = if (isDark) AuroraTeal.copy(alpha = 0.16f) else Color(0xFF00A88F).copy(alpha = 0.12f)
    )
    AppThemePalette.SUNSET -> SuperAiPalette(
        id = palette,
        isDark = isDark,
        accent = if (isDark) SunsetCoral else Color(0xFFE11D48),
        accentSecondary = if (isDark) SunsetAmber else Color(0xFFEA580C),
        accentTertiary = if (isDark) SunsetRose else Color(0xFFDB2777),
        userBubbleStart = if (isDark) Color(0xFFBE123C) else Color(0xFFE11D48),
        userBubbleEnd = if (isDark) Color(0xFFEA580C) else Color(0xFFF97316),
        userBubbleText = Color.White,
        auraTop = if (isDark) SunsetCoral.copy(alpha = 0.26f) else SunsetCoral.copy(alpha = 0.17f),
        auraMiddle = if (isDark) SunsetAmber.copy(alpha = 0.18f) else SunsetAmber.copy(alpha = 0.13f),
        auraBottom = if (isDark) SunsetRose.copy(alpha = 0.22f) else SunsetRose.copy(alpha = 0.13f),
        swatchColors = listOf(SunsetCoral, SunsetAmber, SunsetRose),
        chipTint = if (isDark) SunsetCoral.copy(alpha = 0.17f) else Color(0xFFE11D48).copy(alpha = 0.11f)
    )
    AppThemePalette.EMERALD -> SuperAiPalette(
        id = palette,
        isDark = isDark,
        accent = if (isDark) CedarEmerald else Color(0xFF059669),
        accentSecondary = if (isDark) CedarMint else Color(0xFF0D9488),
        accentTertiary = if (isDark) CedarGold else Color(0xFFCA8A04),
        userBubbleStart = if (isDark) Color(0xFF047857) else Color(0xFF059669),
        userBubbleEnd = if (isDark) Color(0xFF0F766E) else Color(0xFF0D9488),
        userBubbleText = Color.White,
        auraTop = if (isDark) CedarEmerald.copy(alpha = 0.24f) else CedarEmerald.copy(alpha = 0.16f),
        auraMiddle = if (isDark) CedarMint.copy(alpha = 0.18f) else CedarMint.copy(alpha = 0.13f),
        auraBottom = if (isDark) CedarGold.copy(alpha = 0.18f) else CedarGold.copy(alpha = 0.12f),
        swatchColors = listOf(CedarEmerald, CedarMint, CedarGold),
        chipTint = if (isDark) CedarEmerald.copy(alpha = 0.16f) else Color(0xFF059669).copy(alpha = 0.11f)
    )
    AppThemePalette.VIOLET -> SuperAiPalette(
        id = palette,
        isDark = isDark,
        accent = if (isDark) CosmicViolet else Color(0xFF7C3AED),
        accentSecondary = if (isDark) CosmicFuchsia else Color(0xFFC026D3),
        accentTertiary = if (isDark) CosmicSky else Color(0xFF0284C7),
        userBubbleStart = if (isDark) Color(0xFF6D28D9) else Color(0xFF7C3AED),
        userBubbleEnd = if (isDark) Color(0xFFA21CAF) else Color(0xFFC026D3),
        userBubbleText = Color.White,
        auraTop = if (isDark) CosmicViolet.copy(alpha = 0.28f) else CosmicViolet.copy(alpha = 0.16f),
        auraMiddle = if (isDark) CosmicFuchsia.copy(alpha = 0.20f) else CosmicFuchsia.copy(alpha = 0.13f),
        auraBottom = if (isDark) CosmicSky.copy(alpha = 0.20f) else CosmicSky.copy(alpha = 0.13f),
        swatchColors = listOf(CosmicViolet, CosmicFuchsia, CosmicSky),
        chipTint = if (isDark) CosmicViolet.copy(alpha = 0.18f) else Color(0xFF7C3AED).copy(alpha = 0.11f)
    )
    AppThemePalette.ROSE -> SuperAiPalette(
        id = palette,
        isDark = isDark,
        accent = if (isDark) BlossomRose else Color(0xFFE11D48),
        accentSecondary = if (isDark) BlossomPeach else Color(0xFFEA580C),
        accentTertiary = if (isDark) BlossomGold else Color(0xFFD97706),
        userBubbleStart = if (isDark) Color(0xFFBE123C) else Color(0xFFF43F5E),
        userBubbleEnd = if (isDark) Color(0xFFC2410C) else Color(0xFFFB923C),
        userBubbleText = Color.White,
        auraTop = if (isDark) BlossomRose.copy(alpha = 0.25f) else BlossomRose.copy(alpha = 0.15f),
        auraMiddle = if (isDark) BlossomPeach.copy(alpha = 0.20f) else BlossomPeach.copy(alpha = 0.14f),
        auraBottom = if (isDark) BlossomGold.copy(alpha = 0.16f) else BlossomGold.copy(alpha = 0.12f),
        swatchColors = listOf(BlossomRose, BlossomPeach, BlossomGold),
        chipTint = if (isDark) BlossomRose.copy(alpha = 0.17f) else Color(0xFFE11D48).copy(alpha = 0.10f)
    )
    AppThemePalette.MINIMAL -> SuperAiPalette(
        id = palette,
        isDark = isDark,
        accent = if (isDark) Color(0xFFE2E8F0) else MinimalCharcoal,
        accentSecondary = if (isDark) Color(0xFF94A3B8) else MinimalSlate,
        accentTertiary = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155),
        userBubbleStart = if (isDark) Color(0xFF2D3340) else Color(0xFF18181B),
        userBubbleEnd = if (isDark) Color(0xFF3B4252) else Color(0xFF334155),
        userBubbleText = Color.White,
        auraTop = if (isDark) Color(0xFF64748B).copy(alpha = 0.14f) else Color(0xFF94A3B8).copy(alpha = 0.10f),
        auraMiddle = Color.Transparent,
        auraBottom = if (isDark) Color(0xFF334155).copy(alpha = 0.16f) else Color(0xFFCBD5E1).copy(alpha = 0.12f),
        swatchColors = listOf(MinimalCharcoal, MinimalSlate, Color(0xFFCBD5E1)),
        chipTint = if (isDark) Color(0xFF334155).copy(alpha = 0.35f) else Color(0xFFE2E8F0).copy(alpha = 0.7f)
    )
}

private fun createLightColorScheme(p: SuperAiPalette) = lightColorScheme(
    primary = p.accent,
    onPrimary = if (p.id == AppThemePalette.MINIMAL) Color.White else Color.White,
    primaryContainer = p.chipTint,
    onPrimaryContainer = LightOnBackground,
    secondary = p.accentSecondary,
    onSecondary = Color.White,
    secondaryContainer = lerp(LightSurfaceContainer, p.accentSecondary, 0.08f),
    onSecondaryContainer = LightOnBackground,
    tertiary = p.accentTertiary,
    onTertiary = Color.White,
    background = lerp(LightBackground, p.accent, 0.018f),
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = lerp(LightSurfaceContainer, p.accent, 0.03f),
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = lerp(LightSurfaceContainerLow, p.accent, 0.025f),
    surfaceContainer = lerp(LightSurfaceContainer, p.accent, 0.045f),
    surfaceContainerHigh = lerp(LightSurfaceContainerHigh, p.accent, 0.06f),
    surfaceContainerHighest = lerp(LightSurfaceContainerHighest, p.accent, 0.08f),
    outline = lerp(LightOutline, p.accent, 0.10f),
    outlineVariant = lerp(LightOutlineVariant, p.accent, 0.08f),
    error = AccentErrorLight,
    onError = Color.White
)

private fun createDarkColorScheme(p: SuperAiPalette) = darkColorScheme(
    primary = p.accent,
    onPrimary = if (p.id == AppThemePalette.MINIMAL) Color(0xFF0E1117) else Color(0xFF091016),
    primaryContainer = p.chipTint,
    onPrimaryContainer = DarkOnBackground,
    secondary = p.accentSecondary,
    onSecondary = Color(0xFF091016),
    secondaryContainer = lerp(DarkSurfaceContainer, p.accentSecondary, 0.12f),
    onSecondaryContainer = DarkOnBackground,
    tertiary = p.accentTertiary,
    onTertiary = Color(0xFF091016),
    background = lerp(DarkBackground, p.accent, 0.025f),
    onBackground = DarkOnBackground,
    surface = lerp(DarkSurface, p.accent, 0.02f),
    onSurface = DarkOnBackground,
    surfaceVariant = lerp(DarkSurfaceContainer, p.accent, 0.045f),
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = lerp(DarkSurfaceContainerLow, p.accent, 0.015f),
    surfaceContainerLow = lerp(DarkSurfaceContainerLow, p.accent, 0.03f),
    surfaceContainer = lerp(DarkSurfaceContainer, p.accent, 0.055f),
    surfaceContainerHigh = lerp(DarkSurfaceContainerHigh, p.accent, 0.075f),
    surfaceContainerHighest = lerp(DarkSurfaceContainerHighest, p.accent, 0.095f),
    outline = lerp(DarkOutline, p.accent, 0.14f),
    outlineVariant = lerp(DarkOutlineVariant, p.accent, 0.10f),
    error = AccentErrorDark,
    onError = Color(0xFF1A0707)
)

val SuperAiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SuperAiTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePalette: AppThemePalette = AppThemePalette.AURORA,
    textScale: TextScale = TextScale.DEFAULT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val palette = buildSuperAiPalette(themePalette, darkTheme)
    val colorScheme = if (darkTheme) createDarkColorScheme(palette) else createLightColorScheme(palette)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalSuperAiPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = createSuperAiTypography(textScale.factor),
            shapes = SuperAiShapes,
            content = content
        )
    }
}
