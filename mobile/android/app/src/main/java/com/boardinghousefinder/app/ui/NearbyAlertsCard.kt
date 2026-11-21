package com.boardinghousefinder.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.boardinghousefinder.app.geofence.GeofenceManager
import com.boardinghousefinder.app.geofence.GeofencePrefs
import com.boardinghousefinder.app.geofence.Notifier
import com.boardinghousefinder.app.ui.theme.Bhf
import kotlinx.coroutines.launch

/** Settings card for the proximity alerts: on/off switch, permission explanation, status and a test button. */
@Composable
fun NearbyAlertsCard(onOpen: (String) -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(GeofencePrefs.enabled(context)) }
    var status by remember { mutableStateOf("") }
    var places by remember { mutableStateOf<List<com.boardinghousefinder.app.data.NearbyListing>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var showConsent by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            busy = true
            val r = GeofenceManager.refresh(context)
            status = r.message
            places = r.places
            busy = false
        }
    }

    fun turnOn() {
        GeofencePrefs.setEnabled(context, true)
        enabled = true
        refresh()
    }

    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> refresh() }

    val foregroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
        if (GeofenceManager.hasLocationPermission(context)) {
            turnOn()
            if (Build.VERSION.SDK_INT >= 29 && !GeofenceManager.hasBackgroundPermission(context)) {
                backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
        } else {
            enabled = false
            status = "Location permission was denied, so nearby alerts stay off."
        }
    }

    LaunchedEffect(Unit) { if (enabled) refresh() }

    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text("Nearby boarding house alerts") },
            text = {
                Text(
                    "The app will ask for your location to tell you when you are close to an approved boarding house that still has free rooms.\n\n" +
                        "• Your position is used only to look up nearby listings. The server does not store it.\n" +
                        "• Each boarding house notifies you at most once a day.\n" +
                        "• You can turn this off at any time here, and logging out removes it.\n\n" +
                        "For alerts while the app is closed, choose \"Allow all the time\" when asked.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    showConsent = false
                    val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                    if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
                    foregroundLauncher.launch(perms.toTypedArray())
                }) { Text("Continue") }
            },
            dismissButton = { TextButton(onClick = { showConsent = false }) { Text("Not now") } },
        )
    }

    BhfCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Nearby alerts", style = MaterialTheme.typography.titleMedium)
                    Text("Notify me when I am close to a boarding house with free rooms.", color = Bhf.Muted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { on ->
                        if (on) showConsent = true
                        else {
                            GeofenceManager.disable(context)
                            enabled = false
                            status = "Nearby alerts are off."
                            places = emptyList()
                        }
                    },
                )
            }
            if (status.isNotEmpty()) Text(status, color = if (enabled) Bhf.Green else Bhf.Muted)
            places.forEach { p ->
                Column(Modifier.fillMaxWidth().clickable { onOpen(p.id) }.padding(vertical = 6.dp)) {
                    Text("📍 ${p.name}", style = MaterialTheme.typography.bodyMedium, color = Bhf.Blue)
                    Text("${distance(p.distanceM)} away · alert within ${p.geofenceRadiusM} m", color = Bhf.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (enabled) {
                if (Build.VERSION.SDK_INT >= 29 && !GeofenceManager.hasBackgroundPermission(context)) {
                    Text("Alerts only work while the app is open. Allow location \"all the time\" in the phone's app settings for background alerts.", color = Bhf.Amber, style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { refresh() }, enabled = !busy) { Text(if (busy) "Updating..." else "Refresh") }
                    OutlinedButton(onClick = {
                        status = if (Notifier.show(context, null, "", null, 0)) "Test notification sent." else "Notifications are blocked. Allow them in the phone's app settings."
                    }) { Text("Test notification") }
                }
            }
        }
    }
}
