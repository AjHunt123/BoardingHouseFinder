package com.boardinghousefinder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.boardinghousefinder.app.data.Reservation
import com.boardinghousefinder.app.data.UserProfile

@Composable
fun SavedScreen(vm: SavedViewModel, onOpen: (String) -> Unit) {
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.load() }
    when {
        state.loading && state.items.isEmpty() -> Loading()
        state.error != null -> ErrorBox(state.error!!, onRetry = { vm.load() })
        state.items.isEmpty() -> EmptyBox("You have not saved any boarding houses yet.")
        else -> LazyColumn(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.items, key = { it.id }) { h ->
                ListingCard(h, saved = true, onOpen = { onOpen(h.id) }, onToggleSaved = { vm.remove(h.id) })
            }
        }
    }
}

@Composable
fun ReservationsScreen(vm: ReservationsViewModel) {
    val state by vm.state.collectAsState()
    var confirm by remember { mutableStateOf<Reservation?>(null) }
    LaunchedEffect(Unit) { vm.load() }

    confirm?.let { r ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Cancel reservation?") },
            text = { Text("Cancel your request for ${r.roomLabel} at ${r.boardingHouseName}?") },
            confirmButton = { Button(onClick = { vm.cancel(r.id); confirm = null }) { Text("Yes, cancel") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Keep it") } },
        )
    }

    Column(Modifier.fillMaxWidth()) {
        state.note?.let { Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary) }
        when {
            state.loading && state.items.isEmpty() -> Loading()
            state.error != null -> ErrorBox(state.error!!, onRetry = { vm.load() })
            state.items.isEmpty() -> EmptyBox("You have no reservations yet.")
            else -> LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.items, key = { it.id }) { r ->
                    BhfCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(r.boardingHouseName, style = MaterialTheme.typography.titleMedium)
                            Text("${r.roomLabel} · ${peso(r.monthlyPrice)} / month")
                            StatusChip(r.status)
                            if (!r.moveInDate.isNullOrBlank()) Text("Move-in: ${dateOnly(r.moveInDate)}")
                            r.decisionNote?.takeIf { it.isNotBlank() }?.let { Text("Landlord note: $it") }
                            if (r.status == "PENDING" || r.status == "APPROVED") {
                                OutlinedButton(onClick = { confirm = r }) { Text("Cancel") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountScreen(user: UserProfile, onLogout: () -> Unit, onOpenListing: (String) -> Unit = {}, onProfileSaved: (UserProfile) -> Unit = {}) {
    var editing by remember { mutableStateOf(false) }
    if (editing) EditProfileDialog(user, onDismiss = { editing = false }, onSaved = onProfileSaved)
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BhfCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(user.fullName, style = MaterialTheme.typography.titleLarge)
                Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Pill(statusLabel(user.role), com.boardinghousefinder.app.ui.theme.Bhf.Blue, com.boardinghousefinder.app.ui.theme.Bhf.BlueSoft)
                user.contactNumber?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Button(onClick = { editing = true }) { Text("Edit profile") }
                    OutlinedButton(onClick = onLogout) { Text("Log out") }
                }
            }
        }
        if (user.role == "STUDENT") NearbyAlertsCard(onOpen = onOpenListing)
    }
}
