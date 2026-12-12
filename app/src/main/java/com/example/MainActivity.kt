package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ai.configureAppCheck
import com.example.reminders.NotificationHelper
import com.example.ui.MainAppScreen
import com.example.ui.theme.AquaTrackTheme

class MainActivity : ComponentActivity() {

    private var pendingQuickLogMl by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannel(this)
        extractQuickLogExtra(intent)

        setContent {
            AquaTrackTheme {
                MainAppScreen(
                    pendingQuickLogMl = pendingQuickLogMl,
                    onQuickLogHandled = { pendingQuickLogMl = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractQuickLogExtra(intent)
    }

    private fun extractQuickLogExtra(intent: Intent?) {
        val quickMl = intent?.getLongExtra(NotificationHelper.EXTRA_QUICK_LOG_ML, 0L) ?: 0L
        if (quickMl > 0L) {
            pendingQuickLogMl = quickMl
            intent?.removeExtra(NotificationHelper.EXTRA_QUICK_LOG_ML)
        }
    }
}
