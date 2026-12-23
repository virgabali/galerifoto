package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

@Immutable
data class AppThemeStyle(
    val themeMode: ThemeMode,
    val isDark: Boolean,
    val useNavyTopBar: Boolean,
    val topBarContainerColor: Color,
    val topBarContentColor: Color,
    val topBarSubContentColor: Color,
    val topBarBorderColor: Color,
    val topBarAccentDotColor: Color,
    val photoCellCornerDp: Dp,
    val photoGridSpacingDp: Dp,
    val albumCardCornerDp: Dp,
    val pillCornerDp: Dp,
    val cardBorderWidthDp: Dp,
    val photoBorderWidthDp: Dp,
    val cardOutlineColor: Color,
    val isCartoonAnime: Boolean,
    val comicShadowOffsetDp: Dp,
)

val LocalThemeStyle = staticCompositionLocalOf {
    AppThemeStyle(
        themeMode = ThemeMode.LIGHT,
        isDark = false,
        useNavyTopBar = true,
        topBarContainerColor = SlateNavyTopBar,
        topBarContentColor = Color.White,
        topBarSubContentColor = Color(0xFFD6E2EE),
        topBarBorderColor = AmberGoldPrimary,
        topBarAccentDotColor = AmberGoldPrimary,
        photoCellCornerDp = 6.dp,
        photoGridSpacingDp = 4.dp,
        albumCardCornerDp = 14.dp,
        pillCornerDp = 12.dp,
        cardBorderWidthDp = 1.dp,
        photoBorderWidthDp = 0.dp,
        cardOutlineColor = CreamOutline,
        isCartoonAnime = false,
        comicShadowOffsetDp = 0.dp,
    )
}

private val PrimaryLightColors = lightColorScheme(
    primary = AmberGoldPrimary,
    onPrimary = AmberGoldOnPrimary,
    primaryContainer = Color(0xFFFFE5A8),
    onPrimaryContainer = Color(0xFF312203),
    secondary = SlateNavySecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7F2),
    onSecondaryContainer = SlateNavyDeep,
    tertiary = SlateNavyTopBar,
    onTertiary = Color.White,
    error = CrimsonAccent,
    onError = Color.White,
    background = CreamBackground,
    onBackground = CreamOnSurface,
    surface = CreamSurface,
    onSurface = CreamOnSurface,
    surfaceContainerLow = CreamSurfaceLow,
    surfaceContainer = CreamSurfaceLow,
    surfaceContainerHigh = CreamSurfaceHigh,
    onSurfaceVariant = CreamOnSurfaceVariant,
    outlineVariant = CreamOutline,
)

private val PrimaryDarkColors = darkColorScheme(
    primary = AmberGoldBright,
    onPrimary = AmberGoldOnPrimary,
    primaryContainer = Color(0xFF5D430E),
    onPrimaryContainer = Color(0xFFFFE8B3),
    secondary = Color(0xFF8BB4DC),
    onSecondary = Color(0xFF0E2336),
    secondaryContainer = Color(0xFF28425C),
    onSecondaryContainer = Color(0xFFD9ECFF),
    tertiary = SlateNavyTopBar,
    onTertiary = Color.White,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3D0000),
    background = NavyDarkBackground,
    onBackground = NavyDarkOnSurface,
    surface = NavyDarkSurface,
    onSurface = NavyDarkOnSurface,
    surfaceContainerLow = NavyDarkSurfaceLow,
    surfaceContainer = NavyDarkSurfaceLow,
    surfaceContainerHigh = NavyDarkSurfaceHigh,
    onSurfaceVariant = NavyDarkOnSurfaceVariant,
    outlineVariant = NavyDarkOutline,
)

private val Android17LightColors = lightColorScheme(
    primary = Android17Primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB9F6DC),
    onPrimaryContainer = Color(0xFF002114),
    secondary = Android17Secondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E4FF),
    onSecondaryContainer = Color(0xFF0B1554),
    background = Color(0xFFF2F7F5),
    onBackground = Color(0xFF111B18),
    surface = Color(0xFFFAFCFB),
    onSurface = Color(0xFF111B18),
    surfaceContainerLow = Color(0xFFEAF2EF),
    surfaceContainer = Color(0xFFE2ECE8),
    surfaceContainerHigh = Color(0xFFD6E4DF),
    onSurfaceVariant = Color(0xFF40534C),
    outlineVariant = Color(0xFFB8CBC3),
)

private val Android17DarkColors = darkColorScheme(
    primary = Android17PrimaryDark,
    onPrimary = Color(0xFF002B1B),
    primaryContainer = Color(0xFF005136),
    onPrimaryContainer = Color(0xFFB9F6DC),
    secondary = Android17SecondaryDark,
    onSecondary = Color(0xFF131D68),
    secondaryContainer = Color(0xFF283593),
    onSecondaryContainer = Color(0xFFE0E4FF),
    background = Color(0xFF0D1412),
    onBackground = Color(0xFFE7F2EE),
    surface = Color(0xFF131C19),
    onSurface = Color(0xFFE7F2EE),
    surfaceContainerLow = Color(0xFF182420),
    surfaceContainer = Color(0xFF1E2C27),
    surfaceContainerHigh = Color(0xFF263832),
    onSurfaceVariant = Color(0xFFA9BEB6),
    outlineVariant = Color(0xFF334942),
)

private val IosLightColors = lightColorScheme(
    primary = IosBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF002657),
    secondary = IosTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF5FA),
    onSecondaryContainer = Color(0xFF003640),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEFEFF4),
    surfaceContainerHigh = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF636366),
    outlineVariant = Color(0xFFD1D1D6),
)

private val IosDarkColors = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF003E7E),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = Color(0xFF64D2FF),
    onSecondary = Color(0xFF002B3D),
    secondaryContainer = Color(0xFF004E6B),
    onSecondaryContainer = Color(0xFFCFF2FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF141416),
    onSurface = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF242426),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFAEAEB2),
    outlineVariant = Color(0xFF3A3A3C),
)

private val Anime2dLightColors = lightColorScheme(
    primary = AnimeSakuraPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD6EC),
    onPrimaryContainer = Color(0xFF42001D),
    secondary = AnimeSkyCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC7F2FF),
    onSecondaryContainer = Color(0xFF003146),
    tertiary = AnimeSunnyYellow,
    onTertiary = AnimeInkBlack,
    tertiaryContainer = Color(0xFFFFF0A6),
    onTertiaryContainer = AnimeInkBlack,
    background = Color(0xFFFFF8EC),
    onBackground = AnimeInkBlack,
    surface = Color(0xFFFFFFFF),
    onSurface = AnimeInkBlack,
    surfaceContainerLow = Color(0xFFFFEBF5),
    surfaceContainer = Color(0xFFEAF9FF),
    surfaceContainerHigh = Color(0xFFFFF3BE),
    onSurfaceVariant = Color(0xFF493259),
    outlineVariant = AnimeInkBlack,
)

private val Anime2dDarkColors = darkColorScheme(
    primary = AnimeSakuraSoft,
    onPrimary = Color(0xFF3B0018),
    primaryContainer = Color(0xFF7D114A),
    onPrimaryContainer = Color(0xFFFFD8EB),
    secondary = AnimeSkyCyanBright,
    onSecondary = Color(0xFF002D3E),
    secondaryContainer = Color(0xFF064B6B),
    onSecondaryContainer = Color(0xFFD2F5FF),
    tertiary = AnimeSunnyYellow,
    onTertiary = AnimeInkBlack,
    tertiaryContainer = Color(0xFF544200),
    onTertiaryContainer = Color(0xFFFFEE9C),
    background = Color(0xFF17112B),
    onBackground = Color(0xFFFFF2FC),
    surface = Color(0xFF21183D),
    onSurface = Color(0xFFFFF2FC),
    surfaceContainerLow = Color(0xFF291E4A),
    surfaceContainer = Color(0xFF1C2D4F),
    surfaceContainerHigh = Color(0xFF3B285C),
    onSurfaceVariant = Color(0xFFE1C9F5),
    outlineVariant = AnimeInkNeon,
)

@Composable
fun AppPhotoTheme(
    themeMode: ThemeMode,
    forceDarkSystemBars: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM,
        ThemeMode.ANDROID_17,
        ThemeMode.IOS,
        ThemeMode.ANIME_2D -> systemDark
    }

    val colorScheme = when (themeMode) {
        ThemeMode.SYSTEM -> if (useDark) PrimaryDarkColors else PrimaryLightColors
        ThemeMode.LIGHT -> PrimaryLightColors
        ThemeMode.DARK -> PrimaryDarkColors
        ThemeMode.ANDROID_17 -> if (useDark) Android17DarkColors else Android17LightColors
        ThemeMode.IOS -> if (useDark) IosDarkColors else IosLightColors
        ThemeMode.ANIME_2D -> if (useDark) Anime2dDarkColors else Anime2dLightColors
    }

    val themeStyle = when (themeMode) {
        ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM -> AppThemeStyle(
            themeMode = themeMode,
            isDark = useDark,
            useNavyTopBar = true,
            topBarContainerColor = if (useDark) NavyDarkSurface else SlateNavyTopBar,
            topBarContentColor = Color.White,
            topBarSubContentColor = Color(0xFFD9E3EE),
            topBarBorderColor = if (useDark) NavyDarkOutline else AmberGoldPrimary,
            topBarAccentDotColor = AmberGoldPrimary,
            photoCellCornerDp = 6.dp,
            photoGridSpacingDp = 4.dp,
            albumCardCornerDp = 14.dp,
            pillCornerDp = 12.dp,
            cardBorderWidthDp = 1.dp,
            photoBorderWidthDp = 0.dp,
            cardOutlineColor = if (useDark) NavyDarkOutline else CreamOutline,
            isCartoonAnime = false,
            comicShadowOffsetDp = 0.dp,
        )
        ThemeMode.ANDROID_17 -> AppThemeStyle(
            themeMode = themeMode,
            isDark = useDark,
            useNavyTopBar = false,
            topBarContainerColor = colorScheme.surface,
            topBarContentColor = colorScheme.onSurface,
            topBarSubContentColor = colorScheme.onSurfaceVariant,
            topBarBorderColor = colorScheme.outlineVariant,
            topBarAccentDotColor = colorScheme.primary,
            photoCellCornerDp = 4.dp,
            photoGridSpacingDp = 3.dp,
            albumCardCornerDp = 14.dp,
            pillCornerDp = 14.dp,
            cardBorderWidthDp = 0.dp,
            photoBorderWidthDp = 0.dp,
            cardOutlineColor = colorScheme.outlineVariant,
            isCartoonAnime = false,
            comicShadowOffsetDp = 0.dp,
        )
        ThemeMode.IOS -> AppThemeStyle(
            themeMode = themeMode,
            isDark = useDark,
            useNavyTopBar = false,
            topBarContainerColor = colorScheme.surface,
            topBarContentColor = colorScheme.onSurface,
            topBarSubContentColor = colorScheme.onSurfaceVariant,
            topBarBorderColor = colorScheme.outlineVariant,
            topBarAccentDotColor = colorScheme.primary,
            photoCellCornerDp = 18.dp,
            photoGridSpacingDp = 6.dp,
            albumCardCornerDp = 28.dp,
            pillCornerDp = 999.dp,
            cardBorderWidthDp = 0.5.dp,
            photoBorderWidthDp = 0.dp,
            cardOutlineColor = colorScheme.outlineVariant,
            isCartoonAnime = false,
            comicShadowOffsetDp = 0.dp,
        )
        ThemeMode.ANIME_2D -> AppThemeStyle(
            themeMode = themeMode,
            isDark = useDark,
            useNavyTopBar = false,
            topBarContainerColor = if (useDark) Color(0xFF281B4B) else Color(0xFFFFD8EC),
            topBarContentColor = if (useDark) Color(0xFFFFF2FC) else AnimeInkBlack,
            topBarSubContentColor = if (useDark) Color(0xFFE1C9F5) else Color(0xFF4A2F5C),
            topBarBorderColor = if (useDark) AnimeInkNeon else AnimeInkBlack,
            topBarAccentDotColor = AnimeSakuraPink,
            photoCellCornerDp = 14.dp,
            photoGridSpacingDp = 6.dp,
            albumCardCornerDp = 20.dp,
            pillCornerDp = 16.dp,
            cardBorderWidthDp = 2.5.dp,
            photoBorderWidthDp = 2.dp,
            cardOutlineColor = if (useDark) AnimeInkNeon else AnimeInkBlack,
            isCartoonAnime = true,
            comicShadowOffsetDp = 3.dp,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                val darkStatusBar = when {
                    forceDarkSystemBars -> true
                    themeStyle.useNavyTopBar -> true
                    else -> useDark
                }
                val darkNavBar = useDark || forceDarkSystemBars
                controller.isAppearanceLightStatusBars = !darkStatusBar
                controller.isAppearanceLightNavigationBars = !darkNavBar
            }
        }
    }

    CompositionLocalProvider(LocalThemeStyle provides themeStyle) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UbuntuTypography,
            content = content,
        )
    }
}
