package com.boardinghousefinder.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.boardinghousefinder.app.ui.theme.Bhf
import java.util.Locale

/** target: "" = new listing, otherwise the id of the listing to edit. */
@Composable
fun ListingFormScreen(target: String, onClose: () -> Unit) {
    val vm: ListingFormViewModel = viewModel(key = "form-$target")
    val s by vm.state.collectAsState()
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(target) { vm.start(target.ifEmpty { null }) }
    LaunchedEffect(s.finished) { if (s.finished) onClose() }
    BackHandler { if (picking) picking = false else onClose() }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        vm.addPhotos(context.contentResolver, uris)
    }

    if (picking) {
        MapPickerScreen(
            startLat = s.lat ?: s.defaultLat, startLng = s.lng ?: s.defaultLng, hasPin = s.lat != null,
            onConfirm = { la, ln -> vm.edit { it.copy(lat = la, lng = ln) }; picking = false },
            onCancel = { picking = false },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(subtitle = if (target.isEmpty()) "New listing" else "Edit listing") {
            OutlinedButton(onClick = onClose) { Text("Close") }
        }
        if (s.loading) {
            Loading()
            return
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (s.status.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Status:"); StatusChip(s.status)
                }
                s.rejectionReason?.let { Text("Rejected: $it", color = Bhf.Red) }
            }

            BhfCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Basic information")
                    TextBox("Name", s.name) { v -> vm.edit { it.copy(name = v) } }
                    TextBox("Street address", s.address) { v -> vm.edit { it.copy(address = v) } }
                    TextBox("City", s.city) { v -> vm.edit { it.copy(city = v) } }
                    TextBox("Description", s.description, singleLine = false) { v -> vm.edit { it.copy(description = v) } }
                    TextBox("House rules", s.houseRules, singleLine = false) { v -> vm.edit { it.copy(houseRules = v) } }
                }
            }

            BhfCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Location")
                    val la = s.lat
                    val ln = s.lng
                    Text(
                        if (la != null && ln != null) "Pin at ${String.format(Locale.US, "%.5f, %.5f", la, ln)}" else "No location picked yet.",
                        color = if (la != null) Bhf.Green else Bhf.Muted,
                    )
                    OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (la == null) "📍 Pick on map" else "📍 Change location")
                    }
                    TextBox("Notify students within (metres)", s.radius, KeyboardType.Number) { v -> vm.edit { it.copy(radius = v.filter { c -> c.isDigit() }) } }
                }
            }

            BhfCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Photos (${s.photos.size}/10, at least 3 to submit)")
                    if (s.photos.size < 3) {
                        Text(
                            "You have ${s.photos.size} photo(s). Add at least 3 to submit for approval.",
                            color = Bhf.Red, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (s.photos.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(s.photos) { i, url ->
                                Box {
                                    AsyncImage(
                                        model = url, contentDescription = "Photo ${i + 1}", contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(110.dp),
                                    )
                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp).clickable { vm.removePhoto(i) },
                                        shape = CircleShape, color = Color.White.copy(alpha = 0.9f),
                                    ) { Box(contentAlignment = Alignment.Center) { Text("✕", color = Bhf.Red) } }
                                }
                            }
                        }
                    }
                    Button(onClick = { photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !s.uploading && s.photos.size < 10, modifier = Modifier.fillMaxWidth()) {
                        Text(if (s.uploading) "Uploading..." else "📷 Add photos")
                    }
                    var link by rememberSaveable { mutableStateOf("") }
                    OutlinedTextField(
                        value = link, onValueChange = { link = it }, label = { Text("Or paste an image link (https://...)") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = { vm.addPhotoLink(link); if (link.trim().startsWith("https://")) link = "" },
                        enabled = link.isNotBlank() && s.photos.size < 10,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add link") }
                }
            }

            if (s.allAmenities.isNotEmpty()) {
                BhfCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        SectionTitle("Amenities")
                        s.allAmenities.forEach { a ->
                            Row(Modifier.fillMaxWidth().clickable { vm.toggleAmenity(a.id) }, verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = a.id in s.amenityIds, onCheckedChange = { vm.toggleAmenity(a.id) })
                                Text(a.name)
                            }
                        }
                    }
                }
            }

            SectionTitle("Rooms")
            s.rooms.forEachIndexed { i, r -> RoomCard(i + 1, r, vm) }
            OutlinedButton(onClick = { vm.addRoom() }, modifier = Modifier.fillMaxWidth()) { Text("＋ Add a room") }

            s.error?.let { ErrorBox(it) }
            s.message?.let { Text(it, color = Bhf.Green) }
            Button(onClick = { vm.save(false) }, enabled = !s.saving && !s.uploading, modifier = Modifier.fillMaxWidth()) {
                Text(if (s.saving) "Saving..." else "Save draft", Modifier.padding(vertical = 4.dp))
            }
            val canSubmit = s.status.isEmpty() || s.status == "DRAFT" || s.status == "REJECTED"
            if (canSubmit) {
                val missing = when {
                    s.photos.size < 3 -> "Add at least 3 photos (you have ${s.photos.size})."
                    s.rooms.isEmpty() -> "Add at least one room."
                    else -> null
                }
                OutlinedButton(onClick = { vm.save(true) }, enabled = !s.saving && !s.uploading, modifier = Modifier.fillMaxWidth()) {
                    Text("Save & submit for approval", Modifier.padding(vertical = 4.dp))
                }
                Text(
                    if (missing != null) "To submit: $missing" else "Ready to submit. A verified landlord account is also required.",
                    color = if (missing != null) Bhf.Red else Bhf.Muted, style = MaterialTheme.typography.bodySmall,
                )
            }
            Box(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TextBox(label: String, value: String, keyboard: KeyboardType = KeyboardType.Text, singleLine: Boolean = true, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard), modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RoomCard(number: Int, r: RoomForm, vm: ListingFormViewModel) {
    var menu by remember { mutableStateOf(false) }
    BhfCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Room $number", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = { vm.removeRoom(r.key) }) { Text("Remove", color = Bhf.Red) }
            }
            TextBox("Name (e.g. Room A)", r.label) { v -> vm.updateRoom(r.key) { it.copy(label = v) } }
            Column {
                OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) { Text("Type: ${roomTypeLabel(r.roomType)}") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    ROOM_TYPES.forEach { t ->
                        DropdownMenuItem(text = { Text(roomTypeLabel(t)) }, onClick = { vm.updateRoom(r.key) { it.copy(roomType = t) }; menu = false })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = r.price, onValueChange = { v -> vm.updateRoom(r.key) { it.copy(price = v.filter { c -> c.isDigit() || c == '.' }) } },
                    label = { Text("Price / month") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = r.slots, onValueChange = { v -> vm.updateRoom(r.key) { it.copy(slots = v.filter { c -> c.isDigit() }) } },
                    label = { Text("Slots") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
