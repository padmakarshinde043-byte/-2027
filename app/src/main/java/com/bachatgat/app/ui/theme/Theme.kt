package com.bachatgat.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FreshGoldenLightColorScheme = lightColorScheme(
    primary = FreshBluePrimary,
    onPrimary = Color.White,
    primaryContainer = FreshBlueLightContainer,
    onPrimaryContainer = FreshBlueDeepText,
    secondary = FreshOrangeSecondary,
    onSecondary = Color.White,
    secondaryContainer = FreshOrangeContainer,
    onSecondaryContainer = FreshOrangeDeepText,
    tertiary = FreshGreenAccent,
    onTertiary = Color.White,
    tertiaryContainer = FreshGreenContainer,
    onTertiaryContainer = FreshGreenDeepText,
    background = WarmWhiteGoldenBg,
    onBackground = CrispInkPrimary,
    surface = PureWhiteSurface,
    onSurface = CrispInkPrimary,
    surfaceVariant = SoftGoldChampagne,
    onSurfaceVariant = CrispInkSecondary,
    outline = SoftWarmOutline,
    outlineVariant = SoftWarmDivider
)

val BachatGatShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BachatGatTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FreshGoldenLightColorScheme,
        typography = BachatGatTypography,
        shapes = BachatGatShapes,
        content = content
    )
}
