package com.enthes.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

const val MIN_EVA_LEVEL = 0
const val MAX_EVA_LEVEL = 10
const val EVA_LEVEL_COUNT = 11

@Immutable
data class EvaSeverityColor(
    val container: Color,
    val onContainer: Color,
)

@Immutable
data class EvaSeverityPalette(
    val levels: List<EvaSeverityColor>,
) {
    init {
        require(levels.size == EVA_LEVEL_COUNT) {
            "EVA severity palette must contain exactly $EVA_LEVEL_COUNT levels (0..10), got ${levels.size}."
        }
    }

    fun colorFor(level: Int): EvaSeverityColor =
        levels[level.coerceIn(MIN_EVA_LEVEL, MAX_EVA_LEVEL)]
}

val LightEvaSeverityPalette = EvaSeverityPalette(
    levels = listOf(
        EvaSeverityColor(container = Color(0xFF52DC82), onContainer = Color(0xFF052B12)), // 0
        EvaSeverityColor(container = Color(0xFF7BE268), onContainer = Color(0xFF102E09)), // 1
        EvaSeverityColor(container = Color(0xFFA8E656), onContainer = Color(0xFF1C3005)), // 2
        EvaSeverityColor(container = Color(0xFFD2E64E), onContainer = Color(0xFF282E03)), // 3
        EvaSeverityColor(container = Color(0xFFF5DD4B), onContainer = Color(0xFF332800)), // 4
        EvaSeverityColor(container = Color(0xFFFFC542), onContainer = Color(0xFF382000)), // 5
        EvaSeverityColor(container = Color(0xFFFFAA4A), onContainer = Color(0xFF3A1A00)), // 6
        EvaSeverityColor(container = Color(0xFFFF9352), onContainer = Color(0xFF381200)), // 7
        EvaSeverityColor(container = Color(0xFFFF825E), onContainer = Color(0xFF290701)), // 8
        EvaSeverityColor(container = Color(0xFFFF796C), onContainer = Color(0xFF290302)), // 9
        EvaSeverityColor(container = Color(0xFFFF7378), onContainer = Color(0xFF260105)), // 10
    ),
)

val DarkEvaSeverityPalette = EvaSeverityPalette(
    levels = listOf(
        EvaSeverityColor(container = Color(0xFF0A5C2C), onContainer = Color(0xFFE8FFF0)), // 0
        EvaSeverityColor(container = Color(0xFF1F5D17), onContainer = Color(0xFFEDFFE8)), // 1
        EvaSeverityColor(container = Color(0xFF3A5B0D), onContainer = Color(0xFFF4FFE2)), // 2
        EvaSeverityColor(container = Color(0xFF545408), onContainer = Color(0xFFFCFFDE)), // 3
        EvaSeverityColor(container = Color(0xFF644E05), onContainer = Color(0xFFFFF8DC)), // 4
        EvaSeverityColor(container = Color(0xFF744704), onContainer = Color(0xFFFFF7E6)), // 5
        EvaSeverityColor(container = Color(0xFF853C06), onContainer = Color(0xFFFFF3EA)), // 6
        EvaSeverityColor(container = Color(0xFF902B0B), onContainer = Color(0xFFFFF1EB)), // 7
        EvaSeverityColor(container = Color(0xFF991E11), onContainer = Color(0xFFFFEFEE)), // 8
        EvaSeverityColor(container = Color(0xFF9E141B), onContainer = Color(0xFFFFF0F1)), // 9
        EvaSeverityColor(container = Color(0xFFA10E24), onContainer = Color(0xFFFFF0F3)), // 10
    ),
)

val LocalEvaSeverityPalette = staticCompositionLocalOf { LightEvaSeverityPalette }

@Composable
@ReadOnlyComposable
fun evaSeverityColorFor(level: Int): EvaSeverityColor =
    LocalEvaSeverityPalette.current.colorFor(level)
