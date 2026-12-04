package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightSareeColorScheme = lightColorScheme(
    primary = SilkCrimson,
    onPrimary = Color.White,
    primaryContainer = SilkCrimsonContainer,
    onPrimaryContainer = OnSilkCrimsonContainer,
    secondary = PeacockEmerald,
    onSecondary = Color.White,
    secondaryContainer = PeacockEmeraldContainer,
    onSecondaryContainer = OnPeacockEmeraldContainer,
    tertiary = ZariGold,
    onTertiary = Color(0xFF2B2000),
    tertiaryContainer = ZariGoldContainer,
    onTertiaryContainer = OnZariGoldContainer,
    background = IvorySilk,
    onBackground = CharcoalInk,
    surface = IvorySilk,
    onSurface = CharcoalInk,
    surfaceVariant = WarmParchment,
    onSurfaceVariant = MutedTaupe,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = WarmParchment,
    surfaceContainer = SandLinen,
    outline = SoftOutline,
    outlineVariant = Color(0xFFE7DDD0)
)

private val DarkSareeColorScheme = darkColorScheme(
    primary = RoseSilkLight,
    onPrimary = Color(0xFF56071C),
    primaryContainer = SilkCrimsonDark,
    onPrimaryContainer = SilkCrimsonContainer,
    secondary = EmeraldMintLight,
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF0A4D42),
    onSecondaryContainer = PeacockEmeraldContainer,
    tertiary = ZariGoldLight,
    onTertiary = Color(0xFF3B2D00),
    tertiaryContainer = Color(0xFF564200),
    onTertiaryContainer = ZariGoldContainer,
    background = DarkAtelierBg,
    onBackground = Color(0xFFF4ECEE),
    surface = DarkAtelierSurface,
    onSurface = Color(0xFFF4ECEE),
    surfaceVariant = DarkAtelierSurfaceVariant,
    onSurfaceVariant = Color(0xFFD1BFC3),
    outline = Color(0xFF5B494E)
)

val SareeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SareeBazaarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkSareeColorScheme else LightSareeColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SareeTypography,
        shapes = SareeShapes,
        content = content
    )
}
