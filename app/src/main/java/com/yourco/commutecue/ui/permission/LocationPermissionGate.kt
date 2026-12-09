package com.yourco.commutecue.ui.permission

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.Context as AndroidContext
import android.content.pm.PackageManager as AndroidPackageManager

/**
 * Gates [content] behind three permission steps, in order:
 *  1. ACCESS_FINE_LOCATION and (API 33+) POST_NOTIFICATIONS, requested together.
 *  2. A rationale screen for ACCESS_BACKGROUND_LOCATION (API 29+ only), since geofencing
 *     needs to keep working after the app is closed.
 *  3. [content], once everything above is satisfied.
 *
 * Background location is never requested through the normal runtime dialog — since
 * Android 11 that dialog no longer offers "Allow all the time" as an option, so step 2's
 * button always goes straight to the app's Settings page instead.
 */
@Composable
fun LocationPermissionGate(content: @Composable () -> Unit) {
    val context = LocalContext.current

    var fineLocationGranted by remember {
        mutableStateOf(hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION))
    }
    var notificationsGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        )
    }
    var backgroundLocationGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                hasPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        )
    }
    var corePermissionPermanentlyDenied by remember { mutableStateOf(false) }

    // Covers returning from either the system permission dialog (handled below via the
    // launcher callback) or the Settings app (which has no callback we can hook into
    // directly) — re-checking on every resume catches both.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                fineLocationGranted = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                backgroundLocationGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                    hasPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val corePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        results[Manifest.permission.ACCESS_FINE_LOCATION]?.let { fineLocationGranted = it }
        results[Manifest.permission.POST_NOTIFICATIONS]?.let { notificationsGranted = it }

        if (!fineLocationGranted) {
            val activity = context as? Activity
            val canAskAgain = activity == null ||
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity, Manifest.permission.ACCESS_FINE_LOCATION
                )
            corePermissionPermanentlyDenied = !canAskAgain
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        backgroundLocationGranted = hasPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    }

    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        settingsLauncher.launch(intent)
    }

    val corePermissionsSatisfied = fineLocationGranted && notificationsGranted

    when {
        !corePermissionsSatisfied -> CorePermissionRationale(
            needsNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted,
            permanentlyDenied = corePermissionPermanentlyDenied,
            onContinue = {
                if (corePermissionPermanentlyDenied) {
                    openAppSettings()
                } else {
                    val permissions = buildList {
                        if (!fineLocationGranted) add(Manifest.permission.ACCESS_FINE_LOCATION)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
                            add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    corePermissionLauncher.launch(permissions.toTypedArray())
                }
            }
        )

        !backgroundLocationGranted -> BackgroundLocationRationale(onOpenSettings = ::openAppSettings)

        else -> content()
    }
}

private fun hasPermission(context: AndroidContext, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == AndroidPackageManager.PERMISSION_GRANTED

@Composable
private fun CorePermissionRationale(
    needsNotifications: Boolean,
    permanentlyDenied: Boolean,
    onContinue: () -> Unit
) {
    val description = buildString {
        if (permanentlyDenied) {
            append(
                "Location was denied, so CommuteCue can't watch for your saved stops. Open " +
                    "Settings and allow Location to use reminders."
            )
        } else {
            append(
                "CommuteCue watches your saved stops and stores so it can alert you the " +
                    "moment you're nearby."
            )
            if (needsNotifications) {
                append(" It also needs permission to show you that alert as a notification.")
            }
        }
    }

    PermissionRationaleScaffold(
        icon = Icons.Default.LocationOn,
        title = if (permanentlyDenied) "Location permission needed" else "Location access needed",
        description = description,
        buttonLabel = if (permanentlyDenied) "Open settings" else "Continue",
        onClick = onContinue
    )
}

@Composable
private fun BackgroundLocationRationale(onOpenSettings: () -> Unit) {
    PermissionRationaleScaffold(
        icon = Icons.Default.LocationOn,
        title = "Allow all the time",
        description = "To alert you even when CommuteCue isn't open, Android needs " +
            "\"Allow all the time\" for location — not just \"while using the app.\" Tap " +
            "below, then choose Permissions \u2192 Location \u2192 Allow all the time.",
        buttonLabel = "Open settings",
        onClick = onOpenSettings
    )
}

@Composable
private fun PermissionRationaleScaffold(
    icon: ImageVector,
    title: String,
    description: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Scaffold { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = description, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Text(buttonLabel)
            }
        }
    }
}
