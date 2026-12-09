package com.yourco.commutecue

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.yourco.commutecue.ui.navigation.CommuteCueNavHost
import com.yourco.commutecue.ui.permission.LocationPermissionGate
import dagger.hilt.android.AndroidEntryPoint

/**
 * Using Compose Material3's default MaterialTheme for now — swap in a custom
 * ui/theme/Theme.kt (Color.kt, Type.kt) when it's time to brand this.
 *
 * If you're using the manual ServiceLocator instead of Hilt, drop @AndroidEntryPoint —
 * nothing in this class is actually injected, it just needs to exist for Hilt's
 * component graph when Hilt is in use.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                LocationPermissionGate {
                    CommuteCueNavHost()
                }
            }
        }
    }
}
