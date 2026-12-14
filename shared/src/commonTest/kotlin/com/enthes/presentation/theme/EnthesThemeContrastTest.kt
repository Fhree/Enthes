package com.enthes.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WCAG_AA_MIN_CONTRAST_RATIO = 4.5
private const val WCAG_LUMINANCE_OFFSET = 0.05

class EnthesThemeContrastTest {

    @Test
    fun lightColorSchemeMeetsWcagAaContrastForAllKeyPairs() {
        assertSchemeMeetsWcagAa(schemeName = "EnthesLightColorScheme", scheme = EnthesLightColorScheme)
    }

    @Test
    fun darkColorSchemeMeetsWcagAaContrastForAllKeyPairs() {
        assertSchemeMeetsWcagAa(schemeName = "EnthesDarkColorScheme", scheme = EnthesDarkColorScheme)
    }

    @Test
    fun lightAndDarkSchemesWireBrandAnchorsAndSurfaceContainers() {
        assertEquals(PrimaryLight, EnthesLightColorScheme.primary)
        assertEquals(SecondaryLight, EnthesLightColorScheme.secondary)
        assertEquals(SurfaceContainerLowestLight, EnthesLightColorScheme.surfaceContainerLowest)
        assertEquals(SurfaceContainerLowLight, EnthesLightColorScheme.surfaceContainerLow)
        assertEquals(SurfaceContainerLight, EnthesLightColorScheme.surfaceContainer)
        assertEquals(SurfaceContainerHighLight, EnthesLightColorScheme.surfaceContainerHigh)
        assertEquals(SurfaceContainerHighestLight, EnthesLightColorScheme.surfaceContainerHighest)

        assertEquals(PrimaryDark, EnthesDarkColorScheme.primary)
        assertEquals(PrimaryContainerDark, EnthesDarkColorScheme.primaryContainer)
        assertEquals(SecondaryDark, EnthesDarkColorScheme.secondary)
        assertEquals(SurfaceContainerLowestDark, EnthesDarkColorScheme.surfaceContainerLowest)
        assertEquals(SurfaceContainerLowDark, EnthesDarkColorScheme.surfaceContainerLow)
        assertEquals(SurfaceContainerDark, EnthesDarkColorScheme.surfaceContainer)
        assertEquals(SurfaceContainerHighDark, EnthesDarkColorScheme.surfaceContainerHigh)
        assertEquals(SurfaceContainerHighestDark, EnthesDarkColorScheme.surfaceContainerHighest)
    }

    private fun assertSchemeMeetsWcagAa(schemeName: String, scheme: ColorScheme) {
        for (pair in keyColorPairs(scheme)) {
            val ratio = contrastRatio(pair.background, pair.foreground)
            assertTrue(
                actual = ratio >= WCAG_AA_MIN_CONTRAST_RATIO,
                message = "$schemeName ${pair.name} contrast ratio was $ratio " +
                    "(expected >= $WCAG_AA_MIN_CONTRAST_RATIO)",
            )
        }
    }

    private fun keyColorPairs(scheme: ColorScheme): List<ColorPair> = listOf(
        ColorPair("primary/onPrimary", scheme.primary, scheme.onPrimary),
        ColorPair("primaryContainer/onPrimaryContainer", scheme.primaryContainer, scheme.onPrimaryContainer),
        ColorPair("secondary/onSecondary", scheme.secondary, scheme.onSecondary),
        ColorPair("secondaryContainer/onSecondaryContainer", scheme.secondaryContainer, scheme.onSecondaryContainer),
        ColorPair("tertiary/onTertiary", scheme.tertiary, scheme.onTertiary),
        ColorPair("tertiaryContainer/onTertiaryContainer", scheme.tertiaryContainer, scheme.onTertiaryContainer),
        ColorPair("background/onBackground", scheme.background, scheme.onBackground),
        ColorPair("surface/onSurface", scheme.surface, scheme.onSurface),
        ColorPair("surface/primary", scheme.surface, scheme.primary),
        ColorPair("surfaceVariant/onSurface", scheme.surfaceVariant, scheme.onSurface),
        ColorPair("surfaceVariant/onSurfaceVariant", scheme.surfaceVariant, scheme.onSurfaceVariant),
        ColorPair("surfaceContainer/onSurfaceVariant", scheme.surfaceContainer, scheme.onSurfaceVariant),
        ColorPair("error/onError", scheme.error, scheme.onError),
        ColorPair("errorContainer/onErrorContainer", scheme.errorContainer, scheme.onErrorContainer),
        ColorPair("inverseSurface/inverseOnSurface", scheme.inverseSurface, scheme.inverseOnSurface),
    )

    private fun contrastRatio(first: Color, second: Color): Double {
        val firstLuminance = first.luminance().toDouble()
        val secondLuminance = second.luminance().toDouble()
        val lighter = max(firstLuminance, secondLuminance)
        val darker = min(firstLuminance, secondLuminance)
        return (lighter + WCAG_LUMINANCE_OFFSET) / (darker + WCAG_LUMINANCE_OFFSET)
    }

    private data class ColorPair(
        val name: String,
        val background: Color,
        val foreground: Color,
    )
}
