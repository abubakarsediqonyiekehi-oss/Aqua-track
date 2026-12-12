package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.BeverageType
import com.example.model.HydrationFormatters
import com.example.model.HydrationSettings
import com.example.model.UiState
import com.example.model.WaterIntakeLog
import com.example.ui.DayHydrationSummary
import com.example.ui.components.AddOrEditDrinkDialog
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.SeafoamSuccess
import kotlin.math.max

@Composable
fun HistoryScreen(
    settingsState: UiState<HydrationSettings>,
    logsState: UiState<List<WaterIntakeLog>>,
    buildLast7Days: (List<WaterIntakeLog>, Long) -> List<DayHydrationSummary>,
    calculateStreak: (List<WaterIntakeLog>, Long) -> Int,
    onEditDrink: (String, Long, BeverageType, String?) -> Unit,
    onDeleteDrink: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = (settingsState as? UiState.Success)?.data ?: HydrationSettings()
    val unit = settings.unitEnum
    var selectedDateKey by remember { mutableStateOf(HydrationFormatters.todayDateKey()) }
    var editingLog by remember { mutableStateOf<WaterIntakeLog?>(null) }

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
                val logs = logsState.data
                val last7Days = remember(logs, settings.dailyGoalMl) {
                    buildLast7Days(logs, settings.dailyGoalMl)
                }
                val streakDays = remember(logs, settings.dailyGoalMl) {
                    calculateStreak(logs, settings.dailyGoalMl)
                }
                val weeklyAverageMl = remember(last7Days) {
                    if (last7Days.isEmpty()) 0L else last7Days.sumOf { it.totalMl } / last7Days.size
                }
                val goalsHitThisWeek = remember(last7Days) {
                    last7Days.count { it.totalMl >= it.goalMl }
                }
                val selectedDaySummary = last7Days.firstOrNull { it.dateKey == selectedDateKey }
                    ?: last7Days.lastOrNull()
                val activeDateKey = selectedDaySummary?.dateKey ?: selectedDateKey
                val selectedDayLogs = remember(logs, activeDateKey) {
                    logs.filter { it.dateKey == activeDateKey }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            text = "Hydration Trends",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Last 7 days • Tap any bar to inspect entries",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Summary KPI row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatTile(
                                icon = Icons.Default.LocalFireDepartment,
                                iconTint = AmberNotice,
                                label = "Streak",
                                value = if (streakDays == 1) "1 day" else "$streakDays days",
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                icon = Icons.Default.Timeline,
                                iconTint = MaterialTheme.colorScheme.primary,
                                label = "7-Day Avg",
                                value = HydrationFormatters.formatVolume(weeklyAverageMl, unit),
                                modifier = Modifier.weight(1f)
                            )
                            StatTile(
                                icon = Icons.Default.WaterDrop,
                                iconTint = SeafoamSuccess,
                                label = "Goals Hit",
                                value = "$goalsHitThisWeek / 7",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 7-day bar chart card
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
                                    Text(
                                        text = selectedDaySummary?.fullDateLabel ?: "This Week",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = HydrationFormatters.formatVolume(
                                            selectedDaySummary?.totalMl ?: 0L,
                                            unit
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                WeeklyHydrationBarChart(
                                    days = last7Days,
                                    selectedDateKey = activeDateKey,
                                    onSelectDay = { selectedDateKey = it }
                                )
                            }
                        }
                    }

                    // Selected day logs
                    item {
                        Text(
                            text = "${selectedDaySummary?.fullDateLabel ?: "Day"} Entries (${selectedDayLogs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (selectedDayLogs.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No water entries logged for ${selectedDaySummary?.fullDateLabel ?: "this day"}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else {
                        items(selectedDayLogs, key = { it.id }) { log ->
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
private fun StatTile(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeeklyHydrationBarChart(
    days: List<DayHydrationSummary>,
    selectedDateKey: String,
    onSelectDay: (String) -> Unit
) {
    val maxScaleMl = remember(days) {
        val peak = days.maxOfOrNull { max(it.totalMl, it.goalMl) } ?: 2500L
        (peak * 1.15f).toLong().coerceAtLeast(1000L)
    }
    val goalLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            // Goal reference dashed line
            val goalRatio = if (days.isNotEmpty() && maxScaleMl > 0L) {
                (days.first().goalMl.toFloat() / maxScaleMl.toFloat()).coerceIn(0f, 1f)
            } else 0.7f

            Canvas(modifier = Modifier.fillMaxSize()) {
                val goalY = size.height * (1f - goalRatio)
                drawLine(
                    color = goalLineColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
            }

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val ratio = (day.totalMl.toFloat() / maxScaleMl.toFloat()).coerceIn(0f, 1f)
                    val isSelected = day.dateKey == selectedDateKey
                    val goalMet = day.totalMl >= day.goalMl && day.goalMl > 0L
                    val barColor = when {
                        goalMet -> SeafoamSuccess
                        isSelected -> primaryColor
                        else -> primaryColor.copy(alpha = 0.55f)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectDay(day.dateKey) }
                            .testTag("history_bar_${day.dateKey}"),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barWidth = size.width * 0.58f
                            val left = (size.width - barWidth) / 2f
                            val radius = CornerRadius(8.dp.toPx(), 8.dp.toPx())

                            // Track
                            drawRoundRect(
                                color = if (isSelected) trackColor else trackColor.copy(alpha = 0.45f),
                                topLeft = Offset(left, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = radius
                            )

                            if (ratio > 0f) {
                                val barHeight = (size.height * ratio).coerceAtLeast(8.dp.toPx())
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = radius
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEach { day ->
                val isSelected = day.dateKey == selectedDateKey
                Text(
                    text = day.dayShortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
