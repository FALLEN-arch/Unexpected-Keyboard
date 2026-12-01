package juloo.keyboard2.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Brand colors, derived from the application logo. */
val BrandLime = Color(0xFF96C00A)
val BrandInk = Color(0xFF101010)

/* Extended tones for brand moments: hero gradients, status accents and
   illustrations. They stay outside the Material scheme so dynamic color on
   Android 12+ still owns the everyday surfaces. */
val BrandLimeBright = Color(0xFFC8F24C)
val BrandMint = Color(0xFF35D08E)
val BrandCoral = Color(0xFFFF6F5E)
val BrandAmber = Color(0xFFFFC857)
val BrandSky = Color(0xFF5BC8FF)

/** Signature lime-to-mint sweep, resolved against the composable's size. */
val BrandGradient = Brush.linearGradient(listOf(BrandLimeBright, BrandMint))

/** Warmer sweep for secondary highlights. */
val BrandWarmGradient = Brush.linearGradient(listOf(BrandAmber, BrandCoral))

/** Hand-built Material 3 schemes used when dynamic color is unavailable. */
val BrandLightColorScheme = lightColorScheme(
    primary = Color(0xFF4E6700),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8F06A),
    onPrimaryContainer = Color(0xFF141F00),
    inversePrimary = Color(0xFFAFD340),
    secondary = Color(0xFF5B6145),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDFE6C2),
    onSecondaryContainer = Color(0xFF181E08),
    tertiary = Color(0xFF9C4232),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD3),
    onTertiaryContainer = Color(0xFF3D0700),
    background = Color(0xFFFBFDF3),
    onBackground = Color(0xFF1A1C16),
    surface = Color(0xFFFBFDF3),
    onSurface = Color(0xFF1A1C16),
    surfaceVariant = Color(0xFFE3E4D5),
    onSurfaceVariant = Color(0xFF46473C),
    surfaceTint = Color(0xFF4E6700),
    inverseSurface = Color(0xFF2F3129),
    inverseOnSurface = Color(0xFFF1F2E6),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF767869),
    outlineVariant = Color(0xFFC6C7B6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFBFDF3),
    surfaceDim = Color(0xFFDBDDD1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F7EB),
    surfaceContainer = Color(0xFFEFF1E5),
    surfaceContainerHigh = Color(0xFFE9EBDF),
    surfaceContainerHighest = Color(0xFFE4E6DA),
)

val BrandDarkColorScheme = darkColorScheme(
    primary = Color(0xFFAFD340),
    onPrimary = Color(0xFF283500),
    primaryContainer = Color(0xFF3D4E00),
    onPrimaryContainer = Color(0xFFCBF06A),
    inversePrimary = Color(0xFF4E6700),
    secondary = Color(0xFFC3CA9F),
    onSecondary = Color(0xFF2D3318),
    secondaryContainer = Color(0xFF434A2D),
    onSecondaryContainer = Color(0xFFDFE6C2),
    tertiary = Color(0xFFFFB4A5),
    onTertiary = Color(0xFF5D1608),
    tertiaryContainer = Color(0xFF7D2E20),
    onTertiaryContainer = Color(0xFFFFDAD3),
    background = Color(0xFF12140D),
    onBackground = Color(0xFFE3E4D8),
    surface = Color(0xFF12140D),
    onSurface = Color(0xFFE3E4D8),
    surfaceVariant = Color(0xFF46473C),
    onSurfaceVariant = Color(0xFFC6C7B6),
    surfaceTint = Color(0xFFAFD340),
    inverseSurface = Color(0xFFE3E4D8),
    inverseOnSurface = Color(0xFF2F3129),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF909280),
    outlineVariant = Color(0xFF46473C),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF383A31),
    surfaceDim = Color(0xFF12140D),
    surfaceContainerLowest = Color(0xFF0D0F09),
    surfaceContainerLow = Color(0xFF1A1C16),
    surfaceContainer = Color(0xFF1E2019),
    surfaceContainerHigh = Color(0xFF292B23),
    surfaceContainerHighest = Color(0xFF34362E),
)
