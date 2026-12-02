package com.enthes.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EvaSeverityPaletteTest {

    @Test
    fun lightAndDarkPalettesContainElevenSteps() {
        assertEquals(EVA_LEVEL_COUNT, LightEvaSeverityPalette.levels.size)
        assertEquals(EVA_LEVEL_COUNT, DarkEvaSeverityPalette.levels.size)
    }

    @Test
    fun colorForClampsOutOfRangeLevels() {
        assertEquals(LightEvaSeverityPalette.colorFor(0), LightEvaSeverityPalette.colorFor(-5))
        assertEquals(LightEvaSeverityPalette.colorFor(10), LightEvaSeverityPalette.colorFor(15))
        assertEquals(DarkEvaSeverityPalette.colorFor(0), DarkEvaSeverityPalette.colorFor(-1))
        assertEquals(DarkEvaSeverityPalette.colorFor(10), DarkEvaSeverityPalette.colorFor(42))
    }

    @Test
    fun paletteRejectsInvalidStepCount() {
        assertFailsWith<IllegalArgumentException> {
            EvaSeverityPalette(levels = emptyList())
        }
    }

    @Test
    fun lightPaletteMeetsWcagContrastForAllLevels() {
        for (level in MIN_EVA_LEVEL..MAX_EVA_LEVEL) {
            val colors = LightEvaSeverityPalette.colorFor(level)
            val ratio = contrastRatio(colors.container, colors.onContainer)
            assertTrue(
                actual = ratio >= 7.0,
                message = "Light EVA level $level contrast ratio was $ratio (expected >= 7.0)",
            )
        }
    }

    @Test
    fun darkPaletteMeetsWcagContrastForAllLevels() {
        for (level in MIN_EVA_LEVEL..MAX_EVA_LEVEL) {
            val colors = DarkEvaSeverityPalette.colorFor(level)
            val ratio = contrastRatio(colors.container, colors.onContainer)
            assertTrue(
                actual = ratio >= 7.0,
                message = "Dark EVA level $level contrast ratio was $ratio (expected >= 7.0)",
            )
        }
    }

    @Test
    fun lightAndDarkPalettesHaveDistinctVibrantContainers() {
        assertEquals(
            expected = EVA_LEVEL_COUNT,
            actual = LightEvaSeverityPalette.levels.map { it.container }.distinct().size,
            message = "Light EVA palette containers must all be distinct",
        )
        assertEquals(
            expected = EVA_LEVEL_COUNT,
            actual = DarkEvaSeverityPalette.levels.map { it.container }.distinct().size,
            message = "Dark EVA palette containers must all be distinct",
        )

        for (level in MIN_EVA_LEVEL..MAX_EVA_LEVEL) {
            val lightSat = hsvSaturation(LightEvaSeverityPalette.colorFor(level).container)
            assertTrue(
                actual = lightSat >= 0.50,
                message = "Light EVA level $level HSV saturation was $lightSat (expected >= 0.50)",
            )
            val darkSat = hsvSaturation(DarkEvaSeverityPalette.colorFor(level).container)
            assertTrue(
                actual = darkSat >= 0.70,
                message = "Dark EVA level $level HSV saturation was $darkSat (expected >= 0.70)",
            )
        }
    }

    private fun hsvSaturation(color: Color): Double {
        val maxChannel = max(color.red.toDouble(), max(color.green.toDouble(), color.blue.toDouble()))
        val minChannel = min(color.red.toDouble(), min(color.green.toDouble(), color.blue.toDouble()))
        return if (maxChannel == 0.0) 0.0 else (maxChannel - minChannel) / maxChannel
    }

    private fun contrastRatio(first: Color, second: Color): Double {
        val l1 = first.luminance().toDouble()
        val l2 = second.luminance().toDouble()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }
}
