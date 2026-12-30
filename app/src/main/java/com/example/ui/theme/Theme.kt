package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.model.AccentTheme

val LocalDevDeskAccent = compositionLocalOf { ElectricSky }

private val DevDeskShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun DevDeskTheme(
    accentTheme: AccentTheme = AccentTheme.ARCH_BLUE,
    uiScalePercent: Int = 100,
    content: @Composable () -> Unit,
) {
    val accentColor = Color(accentTheme.colorHex)
    val scheme = darkColorScheme(
        primary = accentColor,
        onPrimary = SlateObsidian,
        primaryContainer = accentColor.copy(alpha = 0.22f),
        onPrimaryContainer = TextPrimary,
        secondary = TerminalEmerald,
        onSecondary = SlateObsidian,
        secondaryContainer = TerminalEmeraldContainer,
        onSecondaryContainer = TextPrimary,
        tertiary = UbuntuAmber,
        onTertiary = SlateObsidian,
        tertiaryContainer = UbuntuAmberContainer,
        onTertiaryContainer = TextPrimary,
        background = SlateCanvas,
        onBackground = TextPrimary,
        surface = SlatePanel,
        onSurface = TextPrimary,
        surfaceVariant = SlateSurface,
        onSurfaceVariant = TextSecondary,
        outline = SlateBorder,
        outlineVariant = SlateBorderSubtle,
        error = DangerRose,
        onError = SlateObsidian,
    )

    val baseDensity = LocalDensity.current
    val scaleFactor = (uiScalePercent / 100f).coerceIn(0.85f, 1.25f)
    val scaledDensity = Density(
        density = baseDensity.density,
        fontScale = baseDensity.fontScale * scaleFactor,
    )

    CompositionLocalProvider(
        LocalDevDeskAccent provides accentColor,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = DevDeskTypography,
            shapes = DevDeskShapes,
            content = content,
        )
    }
}
