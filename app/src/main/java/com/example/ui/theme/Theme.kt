package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalFellahStrings
import com.example.ui.i18n.stringsForLanguage

private val FellahLightColorScheme = lightColorScheme(
    primary = FarmGreenPrimary,
    onPrimary = SurfaceLowest,
    primaryContainer = FarmGreenContainer,
    onPrimaryContainer = OnFarmGreenContainer,
    inversePrimary = FarmGreenFixedDim,
    secondary = LoamSecondary,
    onSecondary = SurfaceLowest,
    secondaryContainer = LoamContainer,
    onSecondaryContainer = OnLoamContainer,
    tertiary = HarvestTertiary,
    onTertiary = SurfaceLowest,
    tertiaryContainer = HarvestContainer,
    onTertiaryContainer = SurfaceLowest,
    background = SurfaceCanvas,
    onBackground = OnSurfaceCharcoal,
    surface = SurfaceMint,
    onSurface = OnSurfaceCharcoal,
    surfaceVariant = SurfaceHighest,
    onSurfaceVariant = OnSurfaceVariantOlive,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceContainerColor,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    surfaceDim = SurfaceDimColor,
    surfaceBright = SurfaceMint,
    outline = OutlineSage,
    outlineVariant = OutlineVariantSage,
    inverseSurface = InverseSurfaceDark,
    inverseOnSurface = InverseOnSurfaceMint,
    error = ErrorRed,
    onError = SurfaceLowest,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerDark,
)

private val FellahDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF042610),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFDCFCE7),
    inversePrimary = FarmGreenPrimary,
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF2E1A00),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFFFB923C),
    onTertiary = Color(0xFF331700),
    tertiaryContainer = Color(0xFF7C2D12),
    onTertiaryContainer = Color(0xFFFFEDD5),
    background = Color(0xFF0E1510),
    onBackground = Color(0xFFE6EFE8),
    surface = Color(0xFF151F18),
    onSurface = Color(0xFFE6EFE8),
    surfaceVariant = Color(0xFF233026),
    onSurfaceVariant = Color(0xFFB1C2B4),
    surfaceContainerLowest = Color(0xFF141D17),
    surfaceContainerLow = Color(0xFF1A261E),
    surfaceContainer = Color(0xFF1F2D24),
    surfaceContainerHigh = Color(0xFF26362B),
    surfaceContainerHighest = Color(0xFF2E4034),
    surfaceDim = Color(0xFF0B110D),
    surfaceBright = Color(0xFF28392D),
    outline = Color(0xFF7A8C7D),
    outlineVariant = Color(0xFF354539),
    inverseSurface = Color(0xFFE6EFE8),
    inverseOnSurface = Color(0xFF151D18),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

val FellahShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun FellahMarketTheme(
    darkTheme: Boolean = false,
    language: String = "العربية",
    content: @Composable () -> Unit,
) {
    val strings = stringsForLanguage(language)
    val layoutDirection = if (strings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val scheme = if (darkTheme) FellahDarkColorScheme else FellahLightColorScheme

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalFellahStrings provides strings,
        LocalIsDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = FellahTypography,
            shapes = FellahShapes,
            content = content,
        )
    }
}
