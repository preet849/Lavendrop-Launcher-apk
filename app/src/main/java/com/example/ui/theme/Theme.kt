package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LavendropDarkColorScheme = darkColorScheme(
    primary = LavenderPrimary,
    onPrimary = DeepIndigo,
    primaryContainer = PlumSurfaceVariant,
    onPrimaryContainer = LilacSoft,
    secondary = PeriwinkleAccent,
    onSecondary = DeepIndigo,
    secondaryContainer = IndigoSurface,
    onSecondaryContainer = SkyBlueTint,
    tertiary = BlushPink,
    onTertiary = DeepIndigo,
    tertiaryContainer = PlumSurfaceVariant,
    onTertiaryContainer = PearlWhite,
    background = DeepIndigo,
    onBackground = PearlWhite,
    surface = IndigoSurface,
    onSurface = PearlWhite,
    surfaceVariant = PlumSurfaceVariant,
    onSurfaceVariant = LilacSoft,
    outline = PlumOutline
)

private val LavendropLightColorScheme = lightColorScheme(
    primary = LavenderDeep,
    onPrimary = PearlWhite,
    primaryContainer = LavenderSurfaceVariant,
    onPrimaryContainer = IndigoInk,
    secondary = PeriwinkleAccent,
    onSecondary = IndigoInk,
    secondaryContainer = LavenderMist,
    onSecondaryContainer = IndigoInk,
    tertiary = BlushPink,
    onTertiary = IndigoInk,
    background = PearlWhite,
    onBackground = IndigoInk,
    surface = LavenderMist,
    onSurface = IndigoInk,
    surfaceVariant = LavenderSurfaceVariant,
    onSurfaceVariant = IndigoInkMuted,
    outline = LightOutline
)

val LavendropShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Immutable
data class LavendropSurfaceTokens(
    val wallpaperScrimTop: Color,
    val wallpaperScrimBottom: Color,
    val dockSurface: Color,
    val dockBorder: Color,
    val drawerSurface: Color,
    val homeTextColor: Color,
    val homeTextShadow: Color,
    val dropletAccentStart: Color,
    val dropletAccentEnd: Color,
    val mintBadge: Color
)

private val DarkSurfaceTokens = LavendropSurfaceTokens(
    wallpaperScrimTop = DarkWallpaperScrimTop,
    wallpaperScrimBottom = DarkWallpaperScrimBottom,
    dockSurface = DarkGlassContainer,
    dockBorder = DarkGlassBorder,
    drawerSurface = Color(0xEB18132D),
    homeTextColor = PearlWhite,
    homeTextShadow = Color(0xCC0D091C),
    dropletAccentStart = LavenderPrimary,
    dropletAccentEnd = PeriwinkleAccent,
    mintBadge = SoftMint
)

private val LightSurfaceTokens = LavendropSurfaceTokens(
    wallpaperScrimTop = LightWallpaperScrimTop,
    wallpaperScrimBottom = LightWallpaperScrimBottom,
    dockSurface = LightGlassContainer,
    dockBorder = LightGlassBorder,
    drawerSurface = Color(0xF2F7F4FF),
    homeTextColor = PearlWhite,
    homeTextShadow = Color(0xCC120D24),
    dropletAccentStart = LavenderDeep,
    dropletAccentEnd = PeriwinkleAccent,
    mintBadge = SoftMint
)

val LocalLavendropTokens = staticCompositionLocalOf { DarkSurfaceTokens }

@Composable
fun LavendropTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LavendropDarkColorScheme else LavendropLightColorScheme
    val surfaceTokens = if (darkTheme) DarkSurfaceTokens else LightSurfaceTokens

    CompositionLocalProvider(LocalLavendropTokens provides surfaceTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LavendropTypography,
            shapes = LavendropShapes,
            content = content
        )
    }
}
