package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.CaffeineHeroMedallion
import com.example.ui.components.QuickSettingsTileCard

@Composable
fun CaffeineScreen(
    viewModel: CaffeineViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpanded = maxWidth >= 840.dp

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CaffeineTopHeader()
                        Spacer(modifier = Modifier.height(24.dp))
                        CaffeineHeroMedallion(
                            runtime = uiState.runtime,
                            onToggle = viewModel::toggleCaffeine,
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        CaffeineFooterBadge()
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SettingsCardsColumn(
                            uiState = uiState,
                            viewModel = viewModel,
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    )
                                }
                            },
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CaffeineTopHeader()

                        CaffeineHeroMedallion(
                            runtime = uiState.runtime,
                            onToggle = viewModel::toggleCaffeine,
                        )

                        SettingsCardsColumn(
                            uiState = uiState,
                            viewModel = viewModel,
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    )
                                }
                            },
                        )

                        CaffeineFooterBadge()
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (uiState.showHideIconConfirmation) {
        AlertDialog(
            onDismissRequest = viewModel::dismissHideLauncherIconDialog,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.drawer_hide_confirm_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.drawer_hide_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmHideLauncherIcon,
                    modifier = Modifier.testTag("confirm_hide_drawer_button"),
                ) {
                    Text(stringResource(R.string.drawer_hide_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissHideLauncherIconDialog,
                    modifier = Modifier.testTag("cancel_hide_drawer_button"),
                ) {
                    Text(stringResource(R.string.drawer_hide_cancel_action))
                }
            },
        )
    }
}

@Composable
private fun CaffeineTopHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                text = "QS TILE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun SettingsCardsColumn(
    uiState: CaffeineUiState,
    viewModel: CaffeineViewModel,
    onRequestNotifications: () -> Unit,
) {
    AnimatedVisibility(
        visible = uiState.needsNotificationPermission && !uiState.notificationBannerDismissed,
    ) {
        NotificationPermissionBanner(
            onAllow = onRequestNotifications,
            onDismiss = viewModel::dismissNotificationBanner,
        )
    }

    QuickSettingsTileCard(
        isActive = uiState.runtime.isActive,
        dimMode = uiState.settings.dimDisplayMode,
        tileAddStatus = uiState.tileAddStatus,
        supportsOneTapAdd = uiState.supportsOneTapTileAdd,
        showManualGuide = uiState.showManualGuide,
        onAddTileClick = viewModel::requestAddTile,
        onToggleManualGuide = viewModel::toggleManualGuide,
        onPreviewTileTap = viewModel::toggleCaffeine,
    )

    AppDrawerVisibilityCard(
        isHidden = uiState.isLauncherIconHidden,
        onToggle = viewModel::onHideLauncherIconToggled,
    )

    BatterySafeguardsCard(
        autoOffOnScreenOff = uiState.settings.autoOffOnScreenOff,
        autoOffOnLowBattery = uiState.settings.autoOffOnLowBattery,
        dimDisplayMode = uiState.settings.dimDisplayMode,
        timeoutMinutes = uiState.settings.timeoutMinutes,
        onAutoOffOnScreenOffChange = viewModel::setAutoOffOnScreenOff,
        onAutoOffOnLowBatteryChange = viewModel::setAutoOffOnLowBattery,
        onDimDisplayModeChange = viewModel::setDimDisplayMode,
        onTimeoutMinutesChange = viewModel::setTimeoutMinutes,
    )
}

@Composable
private fun NotificationPermissionBanner(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsNone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notif_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.notif_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onAllow,
                modifier = Modifier.testTag("allow_notifications_button"),
            ) {
                Text(stringResource(R.string.notif_banner_action))
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_notifications_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.drawer_hide_cancel_action),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun AppDrawerVisibilityCard(
    isHidden: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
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
            Text(
                text = stringResource(R.string.drawer_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            PreferenceSwitchRow(
                icon = if (isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Apps,
                title = stringResource(R.string.drawer_hide_title),
                subtitle = stringResource(
                    if (isHidden) {
                        R.string.drawer_hide_subtitle_hidden
                    } else {
                        R.string.drawer_hide_subtitle_visible
                    },
                ),
                checked = isHidden,
                onCheckedChange = onToggle,
                testTag = "hide_app_drawer_switch",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatterySafeguardsCard(
    autoOffOnScreenOff: Boolean,
    autoOffOnLowBattery: Boolean,
    dimDisplayMode: Boolean,
    timeoutMinutes: Int,
    onAutoOffOnScreenOffChange: (Boolean) -> Unit,
    onAutoOffOnLowBatteryChange: (Boolean) -> Unit,
    onDimDisplayModeChange: (Boolean) -> Unit,
    onTimeoutMinutesChange: (Int) -> Unit,
) {
    val timeoutOptions = listOf(
        0 to stringResource(R.string.timeout_until_off),
        15 to stringResource(R.string.timeout_15m),
        30 to stringResource(R.string.timeout_30m),
        60 to stringResource(R.string.timeout_60m),
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.safeguards_section_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            PreferenceSwitchRow(
                icon = Icons.Outlined.Lock,
                title = stringResource(R.string.safeguard_screen_off_title),
                subtitle = stringResource(R.string.safeguard_screen_off_subtitle),
                checked = autoOffOnScreenOff,
                onCheckedChange = onAutoOffOnScreenOffChange,
                testTag = "screen_off_safeguard_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            PreferenceSwitchRow(
                icon = Icons.Outlined.BatteryAlert,
                title = stringResource(R.string.safeguard_low_battery_title),
                subtitle = stringResource(R.string.safeguard_low_battery_subtitle),
                checked = autoOffOnLowBattery,
                onCheckedChange = onAutoOffOnLowBatteryChange,
                testTag = "low_battery_safeguard_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            PreferenceSwitchRow(
                icon = Icons.Outlined.BrightnessLow,
                title = stringResource(R.string.safeguard_dim_mode_title),
                subtitle = stringResource(R.string.safeguard_dim_mode_subtitle),
                checked = dimDisplayMode,
                onCheckedChange = onDimDisplayModeChange,
                testTag = "dim_display_mode_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.safeguard_timeout_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.safeguard_timeout_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        timeoutOptions.forEach { (minutes, label) ->
                            val selected = timeoutMinutes == minutes
                            FilterChip(
                                selected = selected,
                                onClick = { onTimeoutMinutesChange(minutes) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("timeout_chip_$minutes"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun CaffeineFooterBadge() {
    Text(
        text = stringResource(R.string.footer_badges),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    )
}
