package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiFoodBeverage
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BeverageType
import com.example.model.HydrationFormatters
import com.example.model.HydrationSettings
import com.example.model.UiState
import com.example.model.WaterIntakeLog
import com.example.ui.components.AddOrEditDrinkDialog
import com.example.ui.components.WaterWaveOrb
import com.example.ui.theme.SeafoamSuccess

private data class QuickAddPreset(
    val amountMl: Long,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun TodayScreen(
    settingsState: UiState<HydrationSettings>,
    logsState: UiState<List<WaterIntakeLog>>,
    onLogDrink: (Long, BeverageType, String?) -> Unit,
    onEditDrink: (String, Long, BeverageType, String?) -> Unit,
    onDeleteDrink: (String) -> Unit,
    onOpenReminders: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCustomAddDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<WaterIntakeLog?>(null) }

    val settings = (settingsState as? UiState.Success)?.data ?: HydrationSettings()
    val unit = settings.unitEnum

    val quickPresets = remember {
        listOf(
            QuickAddPreset(150L, "150 ml", "Small cup", Icons.Default.LocalDrink, "quick_add_150"),
            QuickAddPreset(250L, "250 ml", "Glass", Icons.Default.WaterDrop, "quick_add_250"),
            QuickAddPreset(500L, "500 ml", "Bottle", Icons.Default.WaterDrop, "quick_add_500"),
            QuickAddPreset(750L, "750 ml", "Sport flask", Icons.Default.WaterDrop, "quick_add_750")
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (logsState) {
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
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = logsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val todayKey = HydrationFormatters.todayDateKey()
                val todayLogs = remember(logsState.data, todayKey) {
                    logsState.data.filter { it.dateKey == todayKey }
                }
                val todayTotalMl = remember(todayLogs) { todayLogs.sumOf { it.amountMl } }
                val remainingMl = (settings.dailyGoalMl - todayTotalMl).coerceAtLeast(0L)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Today's Hydration",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = if (remainingMl == 0L) {
                                        "Daily goal reached! Great job."
                                    } else {
                                        "${HydrationFormatters.formatVolume(remainingMl, unit)} remaining"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (remainingMl == 0L) SeafoamSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            FilledTonalButton(
                                onClick = { showCustomAddDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_custom_drink_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Custom")
                            }
                        }
                    }

                    // Active reminder status pill
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (settings.remindersEnabled) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenReminders)
                                .testTag("reminder_status_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = if (settings.remindersEnabled) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (settings.remindersEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (settings.remindersEnabled) {
                                            "Reminders every ${HydrationFormatters.formatIntervalLabel(settings.reminderIntervalMinutes)}"
                                        } else {
                                            "Hydration reminders paused"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (settings.remindersEnabled) {
                                            "Active ${HydrationFormatters.formatMinutesOfDay(settings.activeStartMinutes.toInt())} – ${
                                                HydrationFormatters.formatMinutesOfDay(settings.activeEndMinutes.toInt())
                                            } • Tap to customize"
                                        } else {
                                            "Tap to enable periodic alerts"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Animated wave orb
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WaterWaveOrb(
                                intakeMl = todayTotalMl,
                                goalMl = settings.dailyGoalMl,
                                unit = unit
                            )
                        }
                    }

                    // Quick Add Grid (2x2)
                    item {
                        Text(
                            text = "Quick Add",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            quickPresets.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowPresets.forEach { preset ->
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 2.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .clickable {
                                                    onLogDrink(preset.amountMl, BeverageType.WATER, null)
                                                }
                                                .minimumInteractiveComponentSize()
                                                .testTag(preset.testTag)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(14.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                                ) {
                                                    Icon(
                                                        imageVector = preset.icon,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = "+${HydrationFormatters.formatVolume(preset.amountMl, unit)}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = preset.subtitle,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Today's Drink Log Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today's Log (${todayLogs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    if (todayLogs.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WaterDrop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "No sips logged yet today",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Tap any quick-add button above to start filling your hydration orb.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { onLogDrink(250L, BeverageType.WATER, null) },
                                        modifier = Modifier.testTag("empty_state_log_button")
                                    ) {
                                        Text("Log first glass")
                                    }
                                }
                            }
                        }
                    } else {
                        items(todayLogs, key = { it.id }) { log ->
                            IntakeLogRow(
                                log = log,
                                unit = unit,
                                onEdit = { editingLog = log },
                                onDelete = { onDeleteDrink(log.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomAddDialog) {
        AddOrEditDrinkDialog(
            unit = unit,
            onDismiss = { showCustomAddDialog = false },
            onConfirm = { amountMl, beverage, note ->
                showCustomAddDialog = false
                onLogDrink(amountMl, beverage, note)
            }
        )
    }

    editingLog?.let { log ->
        AddOrEditDrinkDialog(
            initialAmountMl = log.amountMl,
            initialBeverage = log.beverageEnum,
            initialNote = log.note.orEmpty(),
            unit = unit,
            isEditing = true,
            onDismiss = { editingLog = null },
            onConfirm = { amountMl, beverage, note ->
                editingLog = null
                onEditDrink(log.id, amountMl, beverage, note)
            }
        )
    }
}

@Composable
fun IntakeLogRow(
    log: WaterIntakeLog,
    unit: com.example.model.VolumeUnit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val icon = when (log.beverageEnum) {
        BeverageType.WATER -> Icons.Default.WaterDrop
        BeverageType.SPARKLING -> Icons.Default.BubbleChart
        BeverageType.TEA -> Icons.Default.EmojiFoodBeverage
        BeverageType.INFUSED -> Icons.Default.Spa
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = HydrationFormatters.formatVolume(log.amountMl, unit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = buildString {
                    append(log.beverageEnum.label)
                    append(" • ")
                    append(HydrationFormatters.formatTimeFromMillis(log.loggedAtMillis))
                    if (!log.note.isNullOrBlank()) {
                        append(" • ")
                        append(log.note)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit drink entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete drink entry",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
