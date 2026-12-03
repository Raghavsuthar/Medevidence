package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ClinicalLightScheme = lightColorScheme(
    primary = ClinicalTealPrimary,
    onPrimary = ClinicalTealOnPrimary,
    primaryContainer = ClinicalTealContainer,
    onPrimaryContainer = ClinicalTealOnContainer,
    secondary = ClinicalSageSecondary,
    onSecondary = ClinicalSageOnSecondary,
    secondaryContainer = ClinicalSageContainer,
    onSecondaryContainer = ClinicalSageOnContainer,
    tertiary = ClinicalAmberTertiary,
    onTertiary = ClinicalAmberOnTertiary,
    tertiaryContainer = ClinicalAmberContainer,
    onTertiaryContainer = ClinicalAmberOnContainer,
    background = OffWhiteBackground,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantMist,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceWhite,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = OutlineSubtle,
    outlineVariant = OutlineVariantSoft,
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val ClinicalDarkScheme = darkColorScheme(
    primary = ClinicalTealDark,
    onPrimary = ClinicalTealOnDark,
    primaryContainer = ClinicalTealContainerDark,
    onPrimaryContainer = ClinicalTealOnContainerDark,
    secondary = ClinicalSageDark,
    onSecondary = ClinicalSageOnDark,
    secondaryContainer = ClinicalSageContainerDark,
    onSecondaryContainer = ClinicalSageOnContainerDark,
    tertiary = ClinicalAmberDark,
    onTertiary = ClinicalAmberOnDark,
    tertiaryContainer = ClinicalAmberContainerDark,
    onTertiaryContainer = ClinicalAmberOnContainerDark,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceHigh,
    error = ErrorRedDark,
    onError = Color(0xFF601410),
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

val ClinicalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

data class EvidenceBadgePalette(
    val guidelineBg: Color,
    val guidelineFg: Color,
    val metaBg: Color,
    val metaFg: Color,
    val rctBg: Color,
    val rctFg: Color,
    val obsBg: Color,
    val obsFg: Color,
    val preprintBg: Color,
    val preprintFg: Color,
    val labelBg: Color,
    val labelFg: Color
)

private val LightBadgePalette = EvidenceBadgePalette(
    guidelineBg = BadgeGuidelineBgLight,
    guidelineFg = BadgeGuidelineFgLight,
    metaBg = BadgeMetaBgLight,
    metaFg = BadgeMetaFgLight,
    rctBg = BadgeRctBgLight,
    rctFg = BadgeRctFgLight,
    obsBg = BadgeObsBgLight,
    obsFg = BadgeObsFgLight,
    preprintBg = BadgePreprintBgLight,
    preprintFg = BadgePreprintFgLight,
    labelBg = BadgeLabelBgLight,
    labelFg = BadgeLabelFgLight
)

private val DarkBadgePalette = EvidenceBadgePalette(
    guidelineBg = BadgeGuidelineBgDark,
    guidelineFg = BadgeGuidelineFgDark,
    metaBg = BadgeMetaBgDark,
    metaFg = BadgeMetaFgDark,
    rctBg = BadgeRctBgDark,
    rctFg = BadgeRctFgDark,
    obsBg = BadgeObsBgDark,
    obsFg = BadgeObsFgDark,
    preprintBg = BadgePreprintBgDark,
    preprintFg = BadgePreprintFgDark,
    labelBg = BadgeLabelBgDark,
    labelFg = BadgeLabelFgDark
)

data class ClinicalTileTone(
    val bg: Color,
    val fg: Color,
    val accent: Color,
    val border: Color
)

data class ClinicalTilePalette(
    val teal: ClinicalTileTone,
    val emerald: ClinicalTileTone,
    val cobalt: ClinicalTileTone,
    val amber: ClinicalTileTone,
    val indigo: ClinicalTileTone,
    val coral: ClinicalTileTone
)

private val LightTilePalette = ClinicalTilePalette(
    teal = ClinicalTileTone(TileTealBgLight, TileTealFgLight, TileTealAccentLight, TileTealBorderLight),
    emerald = ClinicalTileTone(TileEmeraldBgLight, TileEmeraldFgLight, TileEmeraldAccentLight, TileEmeraldBorderLight),
    cobalt = ClinicalTileTone(TileCobaltBgLight, TileCobaltFgLight, TileCobaltAccentLight, TileCobaltBorderLight),
    amber = ClinicalTileTone(TileAmberBgLight, TileAmberFgLight, TileAmberAccentLight, TileAmberBorderLight),
    indigo = ClinicalTileTone(TileIndigoBgLight, TileIndigoFgLight, TileIndigoAccentLight, TileIndigoBorderLight),
    coral = ClinicalTileTone(TileCoralBgLight, TileCoralFgLight, TileCoralAccentLight, TileCoralBorderLight)
)

private val DarkTilePalette = ClinicalTilePalette(
    teal = ClinicalTileTone(TileTealBgDark, TileTealFgDark, TileTealAccentDark, TileTealBorderDark),
    emerald = ClinicalTileTone(TileEmeraldBgDark, TileEmeraldFgDark, TileEmeraldAccentDark, TileEmeraldBorderDark),
    cobalt = ClinicalTileTone(TileCobaltBgDark, TileCobaltFgDark, TileCobaltAccentDark, TileCobaltBorderDark),
    amber = ClinicalTileTone(TileAmberBgDark, TileAmberFgDark, TileAmberAccentDark, TileAmberBorderDark),
    indigo = ClinicalTileTone(TileIndigoBgDark, TileIndigoFgDark, TileIndigoAccentDark, TileIndigoBorderDark),
    coral = ClinicalTileTone(TileCoralBgDark, TileCoralFgDark, TileCoralAccentDark, TileCoralBorderDark)
)

val LocalEvidenceBadges = staticCompositionLocalOf { LightBadgePalette }
val LocalClinicalTiles = staticCompositionLocalOf { LightTilePalette }

enum class ThemePreference(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun EvidenceIndiaTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) ClinicalDarkScheme else ClinicalLightScheme
    val badges = if (useDarkTheme) DarkBadgePalette else LightBadgePalette
    val tiles = if (useDarkTheme) DarkTilePalette else LightTilePalette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDarkTheme
            insetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    CompositionLocalProvider(
        LocalEvidenceBadges provides badges,
        LocalClinicalTiles provides tiles
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ClinicalTypography,
            shapes = ClinicalShapes,
            content = content
        )
    }
}
