package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.PersonalBotViewModel
import com.example.data.HydrationRepository
import com.example.data.local.AquaTrackDatabase
import com.example.games.GamesHubScreen
import com.example.model.BeverageType
import com.example.model.HydrationSettings
import com.example.model.UiState
import com.example.reminders.ReminderPreferencesStore
import com.example.reminders.ReminderScheduler
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PersonalBotScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.TodayScreen

enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY(R.string.nav_today, Icons.Filled.WaterDrop, Icons.Outlined.WaterDrop, "nav_today"),
    HISTORY(R.string.nav_history, Icons.Filled.Timeline, Icons.Outlined.Timeline, "nav_history"),
    AI_BOT(R.string.nav_ai_bot, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_bot"),
    GAMES(R.string.nav_games, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
    REMINDERS(R.string.nav_reminders, Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsNone, "nav_reminders")
}

@Composable
fun MainAppScreen(
    pendingQuickLogMl: Long?,
    onQuickLogHandled: () -> Unit
) {
    val viewModel: HydrationViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dao = AquaTrackDatabase.getInstance(app).hydrationDao()
                HydrationViewModel(
                    repository = HydrationRepository(dao),
                    reminderScheduler = ReminderScheduler(app),
                    reminderStore = ReminderPreferencesStore(app)
                )
            }
        }
    )

    val botViewModel: PersonalBotViewModel = viewModel(
        factory = viewModelFactory {
            initializer { PersonalBotViewModel() }
        }
    )

    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val botMessages by botViewModel.messages.collectAsStateWithLifecycle()
    val botResponseState by botViewModel.responseState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var activeDestination by rememberSaveable { mutableStateOf(AppDestination.TODAY) }

    BackHandler(enabled = activeDestination != AppDestination.TODAY) {
        activeDestination = AppDestination.TODAY
    }

    LaunchedEffect(pendingQuickLogMl) {
        if (pendingQuickLogMl != null && pendingQuickLogMl > 0L) {
            viewModel.logDrink(pendingQuickLogMl, BeverageType.WATER, "From reminder")
            onQuickLogHandled()
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = activeDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = activeDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeDestination) {
                        AppDestination.TODAY -> TodayScreen(
                            settingsState = settingsState,
                            logsState = logsState,
                            onLogDrink = { amount, beverage, note ->
                                viewModel.logDrink(amount, beverage, note)
                            },
                            onEditDrink = { id, amount, beverage, note ->
                                viewModel.updateDrink(id, amount, beverage, note)
                            },
                            onDeleteDrink = { id -> viewModel.deleteDrink(id) },
                            onOpenReminders = { activeDestination = AppDestination.REMINDERS }
                        )
                        AppDestination.HISTORY -> HistoryScreen(
                            settingsState = settingsState,
                            logsState = logsState,
                            buildLast7Days = viewModel::buildLast7Days,
                            calculateStreak = viewModel::calculateStreakDays,
                            onEditDrink = { id, amount, beverage, note ->
                                viewModel.updateDrink(id, amount, beverage, note)
                            },
                            onDeleteDrink = { id -> viewModel.deleteDrink(id) }
                        )
                        AppDestination.AI_BOT -> PersonalBotScreen(
                            messages = botMessages,
                            responseState = botResponseState,
                            onSendMessage = { prompt ->
                                val currentSettings = (settingsState as? UiState.Success)?.data
                                    ?: HydrationSettings()
                                val currentLogs = (logsState as? UiState.Success)?.data
                                    ?: emptyList()
                                botViewModel.sendMessage(prompt, currentSettings, currentLogs)
                            },
                            onRetry = { botViewModel.retryLastMessage() },
                            onClearChat = { botViewModel.clearChat() }
                        )
                        AppDestination.GAMES -> GamesHubScreen()
                        AppDestination.REMINDERS -> RemindersScreen(
                            settingsState = settingsState,
                            onUpdateSettings = { updated, feedback ->
                                viewModel.updateSettings(updated, feedback)
                            },
                            onSendTestNotification = { viewModel.sendTestNotification() }
                        )
                    }
                }
            }
        }
    }
}
