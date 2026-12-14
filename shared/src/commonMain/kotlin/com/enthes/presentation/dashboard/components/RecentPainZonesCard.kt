package com.enthes.presentation.dashboard.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enthes.domain.dashboard.PainZoneCount
import com.enthes.presentation.checkin.labelRes
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.today_pain_zone_count
import enthes.shared.generated.resources.today_pain_zone_count_cd
import enthes.shared.generated.resources.today_recent_zones_empty
import enthes.shared.generated.resources.today_recent_zones_title
import enthes.shared.generated.resources.today_recent_zones_window
import org.jetbrains.compose.resources.stringResource

@Composable
fun RecentPainZonesCard(
    recentPainZones: List<PainZoneCount>,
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.today_recent_zones_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.today_recent_zones_window),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (recentPainZones.isEmpty()) {
                Text(
                    text = stringResource(Res.string.today_recent_zones_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recentPainZones.forEach { painZoneCount ->
                        PainZoneCountChip(painZoneCount = painZoneCount)
                    }
                }
            }
        }
    }
}

@Composable
private fun PainZoneCountChip(
    painZoneCount: PainZoneCount,
    modifier: Modifier = Modifier,
) {
    val zoneLabel = stringResource(painZoneCount.zone.labelRes())
    val chipText = stringResource(
        Res.string.today_pain_zone_count,
        zoneLabel,
        painZoneCount.daysCount,
    )
    val accessibilityLabel = stringResource(
        Res.string.today_pain_zone_count_cd,
        zoneLabel,
        painZoneCount.daysCount,
    )

    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = accessibilityLabel
        },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = chipText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
