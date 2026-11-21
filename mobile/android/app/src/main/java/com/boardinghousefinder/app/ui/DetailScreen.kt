package com.boardinghousefinder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import com.boardinghousefinder.app.data.ListingDetail

@Composable
fun DetailScreen(vm: DetailViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onBack, modifier = Modifier.padding(8.dp)) { Text("← Back") }
        when {
            state.loading -> Loading()
            state.listing == null -> ErrorBox(state.error ?: "Not found.", onRetry = { vm.load() })
            else -> DetailBody(state, vm)
        }
    }
}

@Composable
private fun DetailBody(state: DetailState, vm: DetailViewModel) {
    val l: ListingDetail = state.listing!!
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (l.photos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(l.photos) { url ->
                    AsyncImage(model = url, contentDescription = l.name, contentScale = ContentScale.Crop, modifier = Modifier.width(280.dp).height(180.dp))
                }
            }
        }
        Text(l.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text("${l.addressLine}, ${l.city}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            (if (l.reviewCount > 0) "★ ${"%.1f".format(l.avgRating)} (${l.reviewCount} reviews)" else "No reviews yet") +
                "  ·  ${l.totalAvailableSlots} free slot(s)",
        )
        l.description?.takeIf { it.isNotBlank() }?.let { Text(it) }

        if (l.campusDistances.isNotEmpty()) {
            SectionTitle("Distance to campuses")
            l.campusDistances.forEach { Text("${it.campusName}: ${distance(it.distanceMeters)} · ${it.travelTimeMinutes} min walk") }
        }
        SectionTitle("Location")
        Text("Latitude: ${String.format(java.util.Locale.US, "%.6f", l.latitude)}")
        Text("Longitude: ${String.format(java.util.Locale.US, "%.6f", l.longitude)}")
        Text("Nearby alert radius: ${l.geofenceRadiusM} m", color = MaterialTheme.colorScheme.onSurfaceVariant)
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        OutlinedButton(onClick = {
            val la = String.format(java.util.Locale.US, "%.6f", l.latitude)
            val ln = String.format(java.util.Locale.US, "%.6f", l.longitude)
            uriHandler.openUri("https://www.openstreetmap.org/?mlat=$la&mlon=$ln#map=18/$la/$ln")
        }) { Text("📍 Open on map") }

        if (l.amenities.isNotEmpty()) {
            SectionTitle("Amenities")
            Text(l.amenities.joinToString(", "))
        }
        l.houseRules?.takeIf { it.isNotBlank() }?.let {
            SectionTitle("House rules")
            Text(it)
        }

        SectionTitle("Rooms")
        l.rooms.forEach { r ->
            BhfCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${r.label} (${roomTypeLabel(r.roomType)})", style = MaterialTheme.typography.titleSmall)
                    Text("${peso(r.monthlyPrice)} / month  ·  ${r.availableSlots} of ${r.totalSlots} free")
                }
            }
        }

        ReserveForm(state, l, vm)

        SectionTitle("Reviews")
        if (state.reviews.isEmpty()) Text("No reviews yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.reviews.forEach { r ->
            BhfCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${"★".repeat(r.rating.coerceIn(0, 5))}  ${r.authorName}", style = MaterialTheme.typography.titleSmall)
                    r.reviewText?.takeIf { it.isNotBlank() }?.let { Text(it) }
                }
            }
        }
    }
}

@Composable
private fun ReserveForm(state: DetailState, l: ListingDetail, vm: DetailViewModel) {
    var roomId by rememberSaveable { mutableStateOf("") }
    var moveIn by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    val free = l.rooms.filter { it.availableSlots > 0 }

    SectionTitle("Reserve a room")
    if (free.isEmpty()) {
        Text("All rooms are full right now.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    free.forEach { r ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = roomId == r.id, onClick = { roomId = r.id })
            Text("${r.label} – ${peso(r.monthlyPrice)}")
        }
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    OutlinedButton(
        onClick = {
            val now = java.util.Calendar.getInstance()
            val dialog = android.app.DatePickerDialog(
                context,
                { _, year, month, day -> moveIn = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month + 1, day) },
                now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH),
            )
            dialog.datePicker.minDate = System.currentTimeMillis() - 1000L
            dialog.show()
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text(if (moveIn.isEmpty()) "📅 Pick move-in date" else "📅 Move-in date: $moveIn") }
    OutlinedTextField(
        value = message, onValueChange = { message = it }, label = { Text("Message to landlord (optional)") },
        modifier = Modifier.fillMaxWidth(),
    )
    state.reserveError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    state.reserveMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    Button(
        onClick = { vm.reserve(roomId, moveIn.trim(), message.trim()) },
        enabled = !state.reserving && roomId.isNotEmpty() && moveIn.length == 10,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(if (state.reserving) "Sending..." else "Send reservation request") }
}
