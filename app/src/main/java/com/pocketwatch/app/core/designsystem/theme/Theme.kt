package com.pocketwatch.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.pocketwatch.app.domain.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = BrushedSilver,
    onPrimary = ObsidianBackground,
    primaryContainer = SilverTintSoft,
    onPrimaryContainer = BrushedSilver,
    secondary = WarmOffWhite,
    onSecondary = ObsidianBackground,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = WarmOffWhite,
    background = ObsidianBackground,
    onBackground = WarmOffWhite,
    surface = CharcoalSurface,
    onSurface = WarmOffWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalHighest,
    outline = SubtleOutline,
    outlineVariant = SubtleOutline,
    error = CrimsonMuted,
    onError = ObsidianBackground
)

private val LightColorScheme = lightColorScheme(
    primary = SilverDark,
    onPrimary = PaperBackground,
    primaryContainer = SilverTintSoft,
    onPrimaryContainer = SilverDark,
    secondary = InkPrimary,
    onSecondary = PaperBackground,
    secondaryContainer = PaperElevated,
    onSecondaryContainer = InkPrimary,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperElevated,
    onSurfaceVariant = InkSecondary,
    outline = PaperOutline,
    outlineVariant = PaperOutline,
    error = CrimsonMuted,
    onError = PaperBackground
)

val PocketwatchShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun PocketwatchTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = PocketwatchTypography,
        shapes = PocketwatchShapes,
        content = content
    )
}
