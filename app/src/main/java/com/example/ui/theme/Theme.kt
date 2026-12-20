package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeAccentMode

@Immutable
data class HoneyAccentPalette(
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val primaryBorder: Color,
    val secondaryBorder: Color,
    val glowColor: Color
)

val LocalHoneyAccent = staticCompositionLocalOf {
    HoneyAccentPalette(
        primaryAccent = IceBlue,
        secondaryAccent = VioletPrism,
        primaryBorder = IceBlueBorder,
        secondaryBorder = VioletBorder,
        glowColor = IceBlueGlow
    )
}

private val HoneyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HoneyManagerTheme(
    themeAccent: String = ThemeAccentMode.QUANTUM_ICE,
    content: @Composable () -> Unit
) {
    val palette = when (themeAccent) {
        ThemeAccentMode.VIOLET_PULSE -> HoneyAccentPalette(
            primaryAccent = VioletPrism,
            secondaryAccent = IceBlue,
            primaryBorder = Color(0x669B6BFF),
            secondaryBorder = IceBlueBorder,
            glowColor = VioletGlow
        )
        ThemeAccentMode.TITANIUM_SILVER -> HoneyAccentPalette(
            primaryAccent = MetallicSilver,
            secondaryAccent = IceBlue,
            primaryBorder = Color(0x55DCE4F2),
            secondaryBorder = Color(0x337CE8FF),
            glowColor = Color(0xFF94A3B8)
        )
        else -> HoneyAccentPalette(
            primaryAccent = IceBlue,
            secondaryAccent = VioletPrism,
            primaryBorder = IceBlueBorder,
            secondaryBorder = VioletBorder,
            glowColor = IceBlueGlow
        )
    }

    val colorScheme = darkColorScheme(
        primary = palette.primaryAccent,
        onPrimary = ObsidianVoid,
        primaryContainer = palette.primaryAccent.copy(alpha = 0.16f),
        onPrimaryContainer = TextPrimary,
        secondary = palette.secondaryAccent,
        onSecondary = ObsidianVoid,
        secondaryContainer = palette.secondaryAccent.copy(alpha = 0.16f),
        onSecondaryContainer = TextPrimary,
        tertiary = IncomeEmerald,
        onTertiary = ObsidianVoid,
        background = ObsidianVoid,
        onBackground = TextPrimary,
        surface = TitaniumSurface,
        onSurface = TextPrimary,
        surfaceVariant = TitaniumElevated,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianVoid,
        surfaceContainerLow = TitaniumSurface,
        surfaceContainer = TitaniumElevated,
        surfaceContainerHigh = Color(0xFF172033),
        surfaceContainerHighest = Color(0xFF1E2940),
        outline = palette.primaryBorder,
        outlineVariant = GlassDivider,
        error = ExpenseCoral,
        onError = ObsidianVoid,
        errorContainer = ExpenseCoralSoft,
        onErrorContainer = ExpenseCoral
    )

    CompositionLocalProvider(LocalHoneyAccent provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HoneyTypography,
            shapes = HoneyShapes,
            content = content
        )
    }
}
