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

@Immutable
data class NutritionAccentColors(
    val protein: Color,
    val proteinContainer: Color,
    val carbs: Color,
    val carbsContainer: Color,
    val fat: Color,
    val fatContainer: Color,
    val water: Color,
    val waterContainer: Color,
    val cardElevated: Color
)

private val LightNutritionAccents = NutritionAccentColors(
    protein = SoftTerracotta,
    proteinContainer = TerracottaContainerLight,
    carbs = HoneyAmber,
    carbsContainer = HoneyContainerLight,
    fat = EucalyptusTeal,
    fatContainer = TealContainerLight,
    water = EucalyptusTeal,
    waterContainer = TealContainerLight,
    cardElevated = SoftAlabaster
)

private val DarkNutritionAccents = NutritionAccentColors(
    protein = WarmApricotDark,
    proteinContainer = TerracottaContainerDark,
    carbs = WarmHoneyDark,
    carbsContainer = HoneyContainerDark,
    fat = SoftTealDark,
    fatContainer = TealContainerDark,
    water = SoftTealDark,
    waterContainer = TealContainerDark,
    cardElevated = ElevatedMoss
)

val LocalNutritionAccents = staticCompositionLocalOf { LightNutritionAccents }

private val LightColorScheme = lightColorScheme(
    primary = BotanicalSage,
    onPrimary = SoftAlabaster,
    primaryContainer = SageContainerLight,
    onPrimaryContainer = BotanicalSageDark,
    secondary = SoftTerracotta,
    onSecondary = SoftAlabaster,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = Color(0xFF5D2612),
    tertiary = EucalyptusTeal,
    onTertiary = SoftAlabaster,
    tertiaryContainer = TealContainerLight,
    onTertiaryContainer = Color(0xFF143C3B),
    background = OatCream,
    onBackground = DeepOliveInk,
    surface = OatCream,
    onSurface = DeepOliveInk,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = MutedOliveText,
    surfaceContainerLow = SoftAlabaster,
    surfaceContainer = WarmParchment,
    surfaceContainerHigh = SageTint,
    outline = WarmStoneBorder,
    outlineVariant = Color(0xFFE8E3D9),
    error = SoftClayError,
    onError = SoftAlabaster
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftLeafPrimary,
    onPrimary = DeepLeafOnPrimary,
    primaryContainer = SageContainerDark,
    onPrimaryContainer = MistInk,
    secondary = WarmApricotDark,
    onSecondary = Color(0xFF421709),
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = MistInk,
    tertiary = SoftTealDark,
    onTertiary = Color(0xFF0A2E2D),
    tertiaryContainer = TealContainerDark,
    onTertiaryContainer = MistInk,
    background = ForestCharcoal,
    onBackground = MistInk,
    surface = ForestCharcoal,
    onSurface = MistInk,
    surfaceVariant = MossSurface,
    onSurfaceVariant = MutedMistText,
    surfaceContainerLow = MossSurface,
    surfaceContainer = ElevatedMoss,
    surfaceContainerHigh = Color(0xFF28332D),
    outline = DarkMossBorder,
    outlineVariant = Color(0xFF27312B),
    error = CoralErrorDark,
    onError = Color(0xFF3E0F0B)
)

val NourishShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NourishTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val accents = if (darkTheme) DarkNutritionAccents else LightNutritionAccents

    CompositionLocalProvider(LocalNutritionAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NourishTypography,
            shapes = NourishShapes,
            content = content
        )
    }
}
