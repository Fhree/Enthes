package com.enthes.presentation.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enthes.domain.dashboard.DailyPulsePoint
import com.enthes.presentation.dashboard.fullNameRes
import com.enthes.presentation.dashboard.initialRes
import com.enthes.presentation.theme.MAX_EVA_LEVEL
import com.enthes.presentation.theme.MIN_EVA_LEVEL
import com.enthes.presentation.theme.evaSeverityColorFor
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.today_pulse_cd_logged
import enthes.shared.generated.resources.today_pulse_cd_logged_flare
import enthes.shared.generated.resources.today_pulse_cd_unlogged
import enthes.shared.generated.resources.today_pulse_subtitle
import enthes.shared.generated.resources.today_pulse_title
import enthes.shared.generated.resources.today_pulse_unlogged_symbol
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val PULSE_BAR_MAX_HEIGHT = 112.dp
private val PULSE_BAR_MIN_LOGGED_HEIGHT = 12.dp
private val PULSE_BAR_WIDTH = 24.dp

@Composable
fun Last7DaysPulseCard(
    last7Days: List<DailyPulsePoint>,
    todayDate: LocalDate,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.today_pulse_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.today_pulse_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                last7Days.forEach { point ->
                    DailyPulseColumn(
                        point = point,
                        isToday = point.date == todayDate,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyPulseColumn(
    point: DailyPulsePoint,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val weekdayName = stringResource(point.date.dayOfWeek.fullNameRes())
    val weekdayInitial = stringResource(point.date.dayOfWeek.initialRes())
    val painLevel = point.painLevel
    val accessibilityDescription = when {
        painLevel == null -> stringResource(Res.string.today_pulse_cd_unlogged, weekdayName)
        point.hasActiveFlare -> stringResource(
            Res.string.today_pulse_cd_logged_flare,
            weekdayName,
            painLevel,
        )
        else -> stringResource(Res.string.today_pulse_cd_logged, weekdayName, painLevel)
    }

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = accessibilityDescription
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PulseValueLabel(
            painLevel = painLevel,
            hasActiveFlare = point.hasActiveFlare,
        )

        PulseBarSlot(painLevel = painLevel)

        PulseDayLabel(
            initial = weekdayInitial,
            isToday = isToday,
        )
    }
}

@Composable
private fun PulseValueLabel(
    painLevel: Int?,
    hasActiveFlare: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = painLevel?.toString() ?: stringResource(Res.string.today_pulse_unlogged_symbol),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (painLevel != null) FontWeight.Bold else FontWeight.Normal,
            color = if (painLevel != null) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            },
        )
        if (painLevel != null && hasActiveFlare) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error),
            )
        }
    }
}

@Composable
private fun PulseBarSlot(painLevel: Int?) {
    Box(
        modifier = Modifier.height(PULSE_BAR_MAX_HEIGHT),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (painLevel != null) {
            val fraction = painLevel.coerceIn(MIN_EVA_LEVEL, MAX_EVA_LEVEL) /
                MAX_EVA_LEVEL.toFloat()
            val barHeight = PULSE_BAR_MIN_LOGGED_HEIGHT +
                (PULSE_BAR_MAX_HEIGHT - PULSE_BAR_MIN_LOGGED_HEIGHT) * fraction
            val severityColor = evaSeverityColorFor(painLevel)

            Box(
                modifier = Modifier
                    .width(PULSE_BAR_WIDTH)
                    .height(barHeight)
                    .clip(
                        RoundedCornerShape(
                            topStart = 8.dp,
                            topEnd = 8.dp,
                            bottomStart = 4.dp,
                            bottomEnd = 4.dp,
                        ),
                    )
                    .background(severityColor.container),
            )
        } else {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

@Composable
private fun PulseDayLabel(
    initial: String,
    isToday: Boolean,
) {
    if (isToday) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    } else {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
