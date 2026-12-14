package com.enthes.presentation.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enthes.domain.model.DiseaseActivity
import com.enthes.presentation.checkin.components.labelRes
import com.enthes.presentation.dashboard.stiffnessOptionForMinutes
import com.enthes.presentation.theme.evaSeverityColorFor
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.action_yes
import enthes.shared.generated.resources.label_active_flare
import enthes.shared.generated.resources.metric_eva_value
import enthes.shared.generated.resources.metric_fatigue
import enthes.shared.generated.resources.today_action_edit_checkin
import enthes.shared.generated.resources.today_action_log_today
import enthes.shared.generated.resources.today_completed_badge
import enthes.shared.generated.resources.today_completed_title
import enthes.shared.generated.resources.today_flare_none
import enthes.shared.generated.resources.today_metric_morning_stiffness
import enthes.shared.generated.resources.today_metric_pain_evn
import enthes.shared.generated.resources.today_pending_subtitle
import enthes.shared.generated.resources.today_pending_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun TodayHeroCard(
    todayActivity: DiseaseActivity?,
    onAddCheckin: () -> Unit,
    onEditActivity: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (todayActivity == null) {
        TodayPendingCard(
            onAddCheckin = onAddCheckin,
            modifier = modifier,
        )
    } else {
        TodayCompletedCard(
            activity = todayActivity,
            onEditActivity = { onEditActivity(todayActivity.id) },
            modifier = modifier,
        )
    }
}

@Composable
private fun TodayPendingCard(
    onAddCheckin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.today_pending_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.today_pending_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAddCheckin,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(Res.string.today_action_log_today),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun TodayCompletedCard(
    activity: DiseaseActivity,
    onEditActivity: () -> Unit,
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
            CompletedCardHeader(hasActiveFlare = activity.hasActiveFlare)
            CompletedMetricsGrid(activity = activity)
            OutlinedButton(
                onClick = onEditActivity,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text(
                    text = stringResource(Res.string.today_action_edit_checkin),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun CompletedMetricsGrid(
    activity: DiseaseActivity,
    modifier: Modifier = Modifier,
) {
    val painColor = evaSeverityColorFor(activity.globalPainLevel)
    val fatigueColor = evaSeverityColorFor(activity.fatigueLevel)
    val stiffnessOption = stiffnessOptionForMinutes(activity.morningStiffnessMinutes)
    val stiffnessColor = evaSeverityColorFor(stiffnessOption.severityLevel)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SeverityMetricTile(
                label = stringResource(Res.string.today_metric_pain_evn),
                value = stringResource(Res.string.metric_eva_value, activity.globalPainLevel),
                containerColor = painColor.container,
                contentColor = painColor.onContainer,
                modifier = Modifier.weight(1f),
            )
            SeverityMetricTile(
                label = stringResource(Res.string.metric_fatigue),
                value = stringResource(Res.string.metric_eva_value, activity.fatigueLevel),
                containerColor = fatigueColor.container,
                contentColor = fatigueColor.onContainer,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SeverityMetricTile(
                label = stringResource(Res.string.today_metric_morning_stiffness),
                value = stringResource(stiffnessOption.labelRes()),
                containerColor = stiffnessColor.container,
                contentColor = stiffnessColor.onContainer,
                modifier = Modifier.weight(1f),
            )
            FlareStatusTile(
                hasActiveFlare = activity.hasActiveFlare,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CompletedCardHeader(
    hasActiveFlare: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.today_completed_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (hasActiveFlare) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
            contentColor = if (hasActiveFlare) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        ) {
            Text(
                text = stringResource(
                    if (hasActiveFlare) {
                        Res.string.label_active_flare
                    } else {
                        Res.string.today_completed_badge
                    },
                ),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SeverityMetricTile(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun FlareStatusTile(
    hasActiveFlare: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (hasActiveFlare) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (hasActiveFlare) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    SeverityMetricTile(
        label = stringResource(Res.string.label_active_flare),
        value = stringResource(
            if (hasActiveFlare) Res.string.action_yes else Res.string.today_flare_none,
        ),
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = modifier,
    )
}
