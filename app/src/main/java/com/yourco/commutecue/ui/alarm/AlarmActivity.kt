package com.yourco.commutecue.ui.alarm

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.yourco.commutecue.notification.AlarmNotifier

/**
 * Minimal, functional full-screen alarm UI — this is part of the alarm engine (it's what
 * AlarmNotifier's full-screen intent launches), not one of the app's main screens, so it's
 * intentionally bare. Style it however fits once the rest of the UI exists.
 */
class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        showOverLockScreenAndWake()

        val notificationId = intent.getIntExtra(AlarmNotifier.EXTRA_NOTIFICATION_ID, -1)
        val title = intent.getStringExtra(AlarmNotifier.EXTRA_REMINDER_TITLE) ?: "Reminder"
        val note = intent.getStringExtra(AlarmNotifier.EXTRA_REMINDER_NOTE) ?: ""

        setContent {
            MaterialTheme {
                AlarmScreen(
                    title = title,
                    note = note,
                    onDismiss = {
                        if (notificationId != -1) {
                            NotificationManagerCompat.from(this).cancel(notificationId)
                        }
                        finish()
                    }
                )
            }
        }
    }

    /**
     * setShowWhenLocked()/setTurnScreenOn() only exist from API 27 (O_MR1) — minSdk here is
     * 26, so API 26 needs the older window-flag path instead. Both branches end up showing
     * the activity over the lock screen with the screen forced on.
     */
    private fun showOverLockScreenAndWake() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val keyguardManager = getSystemService(KeyguardManager::class.java)
        keyguardManager?.requestDismissKeyguard(this, null)
    }
}

@Composable
private fun AlarmScreen(title: String, note: String, onDismiss: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))
            if (note.isNotBlank()) {
                Text(text = note, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(32.dp))
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Dismiss")
            }
        }
    }
}
