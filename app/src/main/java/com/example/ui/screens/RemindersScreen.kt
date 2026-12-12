package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.HydrationFormatters
import com.example.model.HydrationSettings
import com.example.model.UiState
import com.example.model.VolumeUnit
import com.example.reminders.NotificationHelper
import com.example.ui.theme.AmberNotice
import kotlin.math.roundToLong

private enum class ActiveTimePickerTarget {
    START, END
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    settingsState: UiState<HydrationSettings>,
    onUpdateSettings: (HydrationSettings, String?) -> Unit,
    onSendTestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var timePickerTarget by remember { mutableStateOf<ActiveTimePickerTarget?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onSendTestNotification()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (settingsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = settingsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            is UiState.Success -> {
                val settings = settingsState.data
                val unit = settings.unitEnum
                val intervalPresets = remember { listOf(15L, 30L, 45L, 60L, 90L, 120L, 180L) }
                val goalPresetsMl = remember { listOf(1500L, 2000L, 2500L, 3000L, 3500L) }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            text = "Reminders & Goal",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Customize your alert schedule and daily hydration target",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Permission warning banner on Android 13+
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = AmberNotice.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsNone,
                                            contentDescription = null,
                                            tint = AmberNotice
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Notification permission needed",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Allow AquaTrack to post notifications so periodic drink reminders appear in your status bar.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        modifier = Modifier.testTag("grant_notifications_button")
                                    ) {
                                        Text("Enable Notifications")
                                    }
                                }
                            }
                        }
                    }

                    // Reminder Schedule Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.NotificationsActive,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Periodic Reminders",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (settings.remindersEnabled) "Active during chosen hours" else "Paused",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = settings.remindersEnabled,
                                        onCheckedChange = { enabled ->
                                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            onUpdateSettings(
                                                settings.copy(remindersEnabled = enabled),
                                                if (enabled) "Reminders enabled" else "Reminders paused"
                                            )
                                        },
                                        modifier = Modifier.testTag("reminders_toggle_switch")
                                    )
                                }

                                AnimatedVisibility(visible = settings.remindersEnabled) {
                                    Column {
                                        Spacer(modifier = Modifier.height(18.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Reminder Frequency: ${
                                                    HydrationFormatters.formatIntervalLabel(settings.reminderIntervalMinutes)
                                                }",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            intervalPresets.forEach { mins ->
                                                FilterChip(
                                                    selected = settings.reminderIntervalMinutes == mins,
                                                    onClick = {
                                                        onUpdateSettings(
                                                            settings.copy(reminderIntervalMinutes = mins),
                                                            "Reminder set to every ${
                                                                HydrationFormatters.formatIntervalLabel(mins)
                                                            }"
                                                        )
                                                    },
                                                    label = { Text(HydrationFormatters.formatIntervalLabel(mins)) },
                                                    modifier = Modifier.testTag("interval_chip_$mins")
                                                )
                                            }
                                        }

                                        var sliderMinutes by remember(settings.reminderIntervalMinutes) {
                                            mutableStateOf(settings.reminderIntervalMinutes.toFloat())
                                        }
                                        Slider(
                                            value = sliderMinutes,
                                            onValueChange = { sliderMinutes = it },
                                            onValueChangeFinished = {
                                                val snapped = ((sliderMinutes / 15f).roundToLong() * 15L)
                                                    .coerceIn(15L, 240L)
                                                if (snapped != settings.reminderIntervalMinutes) {
                                                    onUpdateSettings(
                                                        settings.copy(reminderIntervalMinutes = snapped),
                                                        "Frequency updated to ${
                                                            HydrationFormatters.formatIntervalLabel(snapped)
                                                        }"
                                                    )
                                                }
                                            },
                                            valueRange = 15f..240f,
                                            steps = 14,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("interval_slider")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.AccessTime,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Active Hours Window",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))

                                        ActiveHoursTimelineBar(
                                            startMinutes = settings.activeStartMinutes.toInt(),
                                            endMinutes = settings.activeEndMinutes.toInt()
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            TimeWindowButton(
                                                label = "Start Time",
                                                formattedTime = HydrationFormatters.formatMinutesOfDay(
                                                    settings.activeStartMinutes.toInt()
                                                ),
                                                onClick = { timePickerTarget = ActiveTimePickerTarget.START },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("start_time_button")
                                            )
                                            TimeWindowButton(
                                                label = "End Time",
                                                formattedTime = HydrationFormatters.formatMinutesOfDay(
                                                    settings.activeEndMinutes.toInt()
                                                ),
                                                onClick = { timePickerTarget = ActiveTimePickerTarget.END },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("end_time_button")
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Pause when daily goal is met",
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Skip alerts once you reach 100% today",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = settings.pauseWhenGoalMet,
                                                onCheckedChange = { pause ->
                                                    onUpdateSettings(
                                                        settings.copy(pauseWhenGoalMet = pause),
                                                        null
                                                    )
                                                },
                                                modifier = Modifier.testTag("pause_goal_met_switch")
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(16.dp))

                                        OutlinedButton(
                                            onClick = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    onSendTestNotification()
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("send_test_notification_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Send,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Send Test Alert Now")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Daily Goal & Units Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Daily Hydration Goal",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = HydrationFormatters.formatVolume(settings.dailyGoalMl, unit),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    goalPresetsMl.forEach { goalMl ->
                                        FilterChip(
                                            selected = settings.dailyGoalMl == goalMl,
                                            onClick = {
                                                onUpdateSettings(
                                                    settings.copy(dailyGoalMl = goalMl),
                                                    "Goal updated to ${HydrationFormatters.formatVolume(goalMl, unit)}"
                                                )
                                            },
                                            label = {
                                                Text(HydrationFormatters.formatVolume(goalMl, unit))
                                            }
                                        )
                                    }
                                }

                                var goalSlider by remember(settings.dailyGoalMl) {
                                    mutableStateOf(settings.dailyGoalMl.toFloat())
                                }
                                Slider(
                                    value = goalSlider,
                                    onValueChange = { goalSlider = it },
                                    onValueChangeFinished = {
                                        val snapped = ((goalSlider / 100f).roundToLong() * 100L)
                                            .coerceIn(500L, 5000L)
                                        if (snapped != settings.dailyGoalMl) {
                                            onUpdateSettings(
                                                settings.copy(dailyGoalMl = snapped),
                                                "Goal set to ${HydrationFormatters.formatVolume(snapped, unit)}"
                                            )
                                        }
                                    },
                                    valueRange = 1000f..5000f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("daily_goal_slider")
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Display Unit",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    VolumeUnit.entries.forEachIndexed { index, volumeUnit ->
                                        SegmentedButton(
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = VolumeUnit.entries.size
                                            ),
                                            onClick = {
                                                onUpdateSettings(
                                                    settings.copy(preferredUnit = volumeUnit.name),
                                                    "Switched units to ${volumeUnit.shortLabel}"
                                                )
                                            },
                                            selected = unit == volumeUnit
                                        ) {
                                            Text(
                                                text = if (volumeUnit == VolumeUnit.ML) {
                                                    "Milliliters (ml)"
                                                } else {
                                                    "Fluid Ounces (fl oz)"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                timePickerTarget?.let { target ->
                    val currentMinutes = if (target == ActiveTimePickerTarget.START) {
                        settings.activeStartMinutes.toInt()
                    } else {
                        settings.activeEndMinutes.toInt()
                    }
                    val pickerState = rememberTimePickerState(
                        initialHour = currentMinutes / 60,
                        initialMinute = currentMinutes % 60,
                        is24Hour = false
                    )
                    AlertDialog(
                        onDismissRequest = { timePickerTarget = null },
                        title = {
                            Text(
                                text = if (target == ActiveTimePickerTarget.START) {
                                    "Active Hours Start"
                                } else {
                                    "Active Hours End"
                                }
                            )
                        },
                        text = { TimePicker(state = pickerState) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val newMinutes = (pickerState.hour * 60 + pickerState.minute).toLong()
                                    val updated = if (target == ActiveTimePickerTarget.START) {
                                        settings.copy(activeStartMinutes = newMinutes)
                                    } else {
                                        settings.copy(activeEndMinutes = newMinutes)
                                    }
                                    timePickerTarget = null
                                    onUpdateSettings(updated, "Active hours updated")
                                }
                            ) {
                                Text("Set Time")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { timePickerTarget = null }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeWindowButton(
    label: String,
    formattedTime: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ActiveHoursTimelineBar(
    startMinutes: Int,
    endMinutes: Int
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )

            val startFrac = (startMinutes / 1440f).coerceIn(0f, 1f)
            val endFrac = (endMinutes / 1440f).coerceIn(0f, 1f)

            if (startMinutes == endMinutes) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius
                )
            } else if (startMinutes < endMinutes) {
                val left = size.width * startFrac
                val width = (size.width * (endFrac - startFrac)).coerceAtLeast(6.dp.toPx())
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(left, 0f),
                    size = Size(width, size.height),
                    cornerRadius = radius
                )
            } else {
                val rightSegmentLeft = size.width * startFrac
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(rightSegmentLeft, 0f),
                    size = Size(size.width - rightSegmentLeft, size.height),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width * endFrac, size.height),
                    cornerRadius = radius
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("12 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("12 PM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("12 AM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
