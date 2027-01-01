package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EditorialColorScheme = lightColorScheme(
    primary = CarbonInk,
    onPrimary = BonePaper,
    primaryContainer = SandLedger,
    onPrimaryContainer = CarbonInk,
    secondary = SignalVermilion,
    onSecondary = Color.White,
    secondaryContainer = SignalVermilionSoft,
    onSecondaryContainer = SignalVermilion,
    tertiary = ArchivalForest,
    onTertiary = Color.White,
    tertiaryContainer = ArchivalForestSoft,
    onTertiaryContainer = ArchivalForest,
    background = BonePaper,
    onBackground = CarbonInk,
    surface = CreamCard,
    onSurface = CarbonInk,
    surfaceVariant = SandLedger,
    onSurfaceVariant = SlateUmber,
    surfaceContainerLowest = CreamCard,
    surfaceContainerLow = BonePaper,
    surfaceContainer = CreamCard,
    surfaceContainerHigh = SandLedger,
    surfaceContainerHighest = SandLedgerDeep,
    outline = HairlineInk,
    outlineVariant = SandLedgerDeep,
    error = DangerExtreme,
    onError = Color.White,
    errorContainer = DangerTintPaper,
    onErrorContainer = DangerExtreme,
)

// Crisp architectural corners — no bubbly generic rounded pills
val LensaShapes = Shapes(
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

@Composable
fun LensaHargaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EditorialColorScheme,
        typography = LensaHargaTypography,
        shapes = LensaShapes,
        content = content,
    )
}
