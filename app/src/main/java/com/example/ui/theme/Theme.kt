package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BattlezoneDarkColorScheme = darkColorScheme(
    primary = TacticalOrange,
    onPrimary = ObsidianBg,
    primaryContainer = TacticalRed,
    onPrimaryContainer = TextPrimary,
    secondary = TacticalBlue,
    onSecondary = ObsidianBg,
    secondaryContainer = TacticalBlueDark,
    onSecondaryContainer = TextPrimary,
    tertiary = TacticalGold,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    outline = SteelBorder,
    error = DangerCrimson,
    onError = TextPrimary,
)

private val BattlezoneShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
)

@Composable
fun BattlezoneIndiaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BattlezoneDarkColorScheme,
        typography = Typography,
        shapes = BattlezoneShapes,
        content = content,
    )
}
