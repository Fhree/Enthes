package com.enthes.presentation.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.ic_nav_reports
import enthes.shared.generated.resources.ic_nav_settings
import enthes.shared.generated.resources.ic_nav_today
import enthes.shared.generated.resources.nav_tab_reports
import enthes.shared.generated.resources.nav_tab_settings
import enthes.shared.generated.resources.nav_tab_today
import enthes.shared.generated.resources.placeholder_coming_soon
import enthes.shared.generated.resources.placeholder_reports_subtitle
import enthes.shared.generated.resources.placeholder_settings_subtitle
import enthes.shared.generated.resources.placeholder_today_subtitle
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TodayDashboardPlaceholderScreen(modifier: Modifier = Modifier) {
    TabPlaceholderScreen(
        titleRes = Res.string.nav_tab_today,
        subtitleRes = Res.string.placeholder_today_subtitle,
        iconRes = Res.drawable.ic_nav_today,
        modifier = modifier,
    )
}

@Composable
fun ReportsPlaceholderScreen(modifier: Modifier = Modifier) {
    TabPlaceholderScreen(
        titleRes = Res.string.nav_tab_reports,
        subtitleRes = Res.string.placeholder_reports_subtitle,
        iconRes = Res.drawable.ic_nav_reports,
        modifier = modifier,
    )
}

@Composable
fun SettingsPlaceholderScreen(modifier: Modifier = Modifier) {
    TabPlaceholderScreen(
        titleRes = Res.string.nav_tab_settings,
        subtitleRes = Res.string.placeholder_settings_subtitle,
        iconRes = Res.drawable.ic_nav_settings,
        modifier = modifier,
    )
}

@Composable
private fun TabPlaceholderScreen(
    titleRes: StringResource,
    subtitleRes: StringResource,
    iconRes: DrawableResource,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(titleRes)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(Res.string.placeholder_coming_soon),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(subtitleRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
