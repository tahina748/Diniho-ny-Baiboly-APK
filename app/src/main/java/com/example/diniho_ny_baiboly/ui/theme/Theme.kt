package com.example.diniho_ny_baiboly.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = HotPink, background = DeepOrange, surface = CardVerseBackground,
    surfaceVariant = CardCommentaryBackground,
    onPrimary = TextOnOrange, onBackground = TextOnCard, onSurface = TextOnCard
)
private val DarkColorScheme = darkColorScheme(
    primary = LightPurple, background = DeepBlue, surface = CardBackgroundDark,
    surfaceVariant = CardCommentaryDark,
    onPrimary = TextOnDarkCard, onBackground = TextOnDarkCard, onSurface = TextOnDarkCard
)
private val OceanColorScheme = darkColorScheme(
    primary = OceanPurple, background = OceanBlue, surface = CardBackgroundOcean,
    surfaceVariant = CardCommentaryOcean,
    onPrimary = TextOnDarkCard, onBackground = TextOnDarkCard, onSurface = TextOnDarkCard
)
private val NatureColorScheme = lightColorScheme(
    primary = NatureYellow, background = NatureGreen, surface = CardBackgroundNature,
    surfaceVariant = CardCommentaryNature,
    onPrimary = TextOnCard, onBackground = TextOnCard, onSurface = TextOnCard
)

// --- FANAMPIANA THEME VAOVAO 4 ---

private val RoyalNightColorScheme = darkColorScheme(
    primary = RoyalAccent, background = RoyalPurpleDark, surface = CardBackgroundRoyal,
    surfaceVariant = CardCommentaryRoyal,
    onPrimary = TextOnDarkCard, onBackground = TextOnDarkCard, onSurface = TextOnDarkCard
)

private val GoldenHourColorScheme = darkColorScheme(
    primary = GoldenAccent, background = GoldenBlack, surface = CardBackgroundGolden,
    surfaceVariant = CardCommentaryGolden,
    onPrimary = TextOnGoldenCard, onBackground = TextOnGoldenCard, onSurface = TextOnGoldenCard
)

private val ForestColorScheme = darkColorScheme(
    primary = ForestAccent, background = ForestGreenDark, surface = CardBackgroundForest,
    surfaceVariant = CardCommentaryForest,
    onPrimary = TextOnDarkCard, onBackground = TextOnDarkCard, onSurface = TextOnDarkCard
)

private val RosePetalColorScheme = lightColorScheme(
    primary = RoseAccent, background = RoseWhite, surface = CardBackgroundRose,
    surfaceVariant = CardCommentaryRose,
    onPrimary = TextOnRoseCard, onBackground = TextOnRoseCard, onSurface = TextOnRoseCard
)


@Composable
fun DINIHO_NY_BAIBOLYTheme(
    themeIndex: Int = 0, // 0-7
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeIndex) {
        1 -> DarkColorScheme
        2 -> OceanColorScheme
        3 -> NatureColorScheme
        4 -> RoyalNightColorScheme
        5 -> GoldenHourColorScheme
        6 -> ForestColorScheme
        7 -> RosePetalColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            WindowCompat.setDecorFitsSystemWindows(window, false)

            val isLight = (themeIndex == 0 || themeIndex == 3 || themeIndex == 7)
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLight
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}