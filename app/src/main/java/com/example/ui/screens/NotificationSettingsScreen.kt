package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.UserSettings
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.LocalAppStrings
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onHourlyChange: (Boolean) -> Unit,
    onRainChange: (Boolean) -> Unit,
    onWarningsChange: (Boolean) -> Unit,
    onThunderstormChange: (Boolean) -> Unit,
    onRainThresholdChange: (Int) -> Unit,
    onFrequencyHoursChange: (Int) -> Unit,
    onQuietHoursEnabledChange: (Boolean) -> Unit,
    onQuietHoursRangeChange: (Int, Int) -> Unit,
    onSendTestNotification: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
    }

    fun requestPermissionIfNeeded(then: () -> Unit) {
        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        then()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.notifScreenTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("notif_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AmberWarn.copy(alpha = 0.15f)),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.notifPermissionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberWarn,
                            )
                            Text(
                                text = strings.notifPermissionDesc,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier.testTag("grant_notif_permission_button"),
                            ) {
                                Text(strings.grantPermission)
                            }
                        }
                    }
                }
            }

            // Alert Toggles
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        NotifToggleRow(
                            title = strings.notifHourlyToggle,
                            subtitle = strings.notifHourlyDesc,
                            checked = settings.hourlyNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) requestPermissionIfNeeded { onHourlyChange(true) }
                                else onHourlyChange(false)
                            },
                            testTag = "toggle_hourly_notif",
                        )
                        NotifToggleRow(
                            title = strings.notifRainToggle,
                            subtitle = strings.notifRainDesc,
                            checked = settings.rainAlertsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) requestPermissionIfNeeded { onRainChange(true) }
                                else onRainChange(false)
                            },
                            testTag = "toggle_rain_alerts",
                        )
                        NotifToggleRow(
                            title = strings.notifWarningToggle,
                            subtitle = strings.notifWarningDesc,
                            checked = settings.weatherWarningsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) requestPermissionIfNeeded { onWarningsChange(true) }
                                else onWarningsChange(false)
                            },
                            testTag = "toggle_weather_warnings",
                        )
                        NotifToggleRow(
                            title = strings.notifThunderToggle,
                            subtitle = strings.notifThunderDesc,
                            checked = settings.thunderstormAlertsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) requestPermissionIfNeeded { onThunderstormChange(true) }
                                else onThunderstormChange(false)
                            },
                            testTag = "toggle_thunder_alerts",
                        )
                    }
                }
            }

            // Threshold & Frequency
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strings.rainThresholdLabel(settings.rainThresholdPercent),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Slider(
                            value = settings.rainThresholdPercent.toFloat(),
                            onValueChange = { onRainThresholdChange((it / 5f).roundToInt() * 5) },
                            valueRange = 20f..95f,
                            steps = 14,
                            modifier = Modifier.testTag("rain_threshold_slider"),
                        )

                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.notifFrequencyLabel(settings.notificationFrequencyHours),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3, 6).forEach { hours ->
                                FilterChip(
                                    selected = settings.notificationFrequencyHours == hours,
                                    onClick = { onFrequencyHoursChange(hours) },
                                    label = { Text("${hours}h") },
                                    modifier = Modifier.testTag("notif_freq_${hours}h"),
                                )
                            }
                        }
                    }
                }
            }

            // Quiet Hours
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NotifToggleRow(
                            title = strings.quietHoursToggle,
                            subtitle = strings.quietHoursRange(settings.quietStartHour, settings.quietEndHour),
                            checked = settings.quietHoursEnabled,
                            onCheckedChange = onQuietHoursEnabledChange,
                            testTag = "toggle_quiet_hours",
                        )
                        if (settings.quietHoursEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                HourStepper(
                                    label = strings.quietStartLabel,
                                    hour = settings.quietStartHour,
                                    onChange = { onQuietHoursRangeChange(it, settings.quietEndHour) },
                                )
                                HourStepper(
                                    label = strings.quietEndLabel,
                                    hour = settings.quietEndHour,
                                    onChange = { onQuietHoursRangeChange(settings.quietStartHour, it) },
                                )
                            }
                        }
                    }
                }
            }

            // WorkManager Battery / Timing Notice + Test Button
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = strings.workManagerNoteTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = strings.workManagerNoteBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                requestPermissionIfNeeded {
                                    onSendTestNotification()
                                    scope.launch {
                                        snackbarHostState.showSnackbar(strings.testNotificationSent)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_test_notification_button"),
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.testNotificationButton)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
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
private fun HourStepper(
    label: String,
    hour: Int,
    onChange: (Int) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onChange((hour + 23) % 24) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text("-")
            }
            Text(
                text = String.format("%02d:00", hour),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            OutlinedButton(
                onClick = { onChange((hour + 1) % 24) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text("+")
            }
        }
    }
}
