package com.boardinghousefinder.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.boardinghousefinder.app.ui.theme.Bhf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.boardinghousefinder.app.data.ListingFilters
import com.boardinghousefinder.app.data.ListingSummary

private val SORTS = listOf(
    "NEWEST" to "Newest",
    "PRICE_ASC" to "Price: low to high",
    "PRICE_DESC" to "Price: high to low",
    "DISTANCE" to "Nearest to campus",
    "RATING" to "Top rated",
)
private val TYPES = listOf("" to "Any room type", "SINGLE" to "Single", "DOUBLE" to "Double", "SHARED" to "Shared", "BEDSPACE" to "Bedspace", "STUDIO" to "Studio")

@Composable
fun ListingCard(item: ListingSummary, saved: Boolean, onOpen: () -> Unit, onToggleSaved: () -> Unit) {
    BhfCard(Modifier.fillMaxWidth().clickable { onOpen() }) {
        Box {
            if (item.coverPhoto != null) {
                AsyncImage(
                    model = item.coverPhoto, contentDescription = item.name, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                )
            } else {
                Box(Modifier.fillMaxWidth().height(170.dp).background(Bhf.BlueSoft), contentAlignment = Alignment.Center) {
                    Text("🏠", fontSize = 40.sp)
                }
            }
            Pill("From ${peso(item.minPrice)} / mo", Color.White, Bhf.Blue, Modifier.align(Alignment.BottomStart).padding(10.dp))
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(38.dp).clickable { onToggleSaved() },
                shape = CircleShape, color = Color.White.copy(alpha = 0.92f),
            ) {
                Box(contentAlignment = Alignment.Center) { Text(if (saved) "♥" else "♡", color = Bhf.Red, fontSize = 20.sp) }
            }
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${item.addressLine}, ${item.city}", color = Bhf.Muted, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (item.reviewCount > 0) Pill("★ ${"%.1f".format(item.avgRating)} (${item.reviewCount})", Bhf.Amber, Bhf.Amber.copy(alpha = 0.12f))
                else Pill("New", Bhf.Muted, Bhf.BlueSoft)
                if (item.totalAvailableSlots > 0) Pill("${item.totalAvailableSlots} free", Bhf.Green, Bhf.Green.copy(alpha = 0.12f))
                else Pill("Full", Bhf.Red, Bhf.Red.copy(alpha = 0.12f))
                if (item.distanceToCampusM != null) Pill(distance(item.distanceToCampusM), Bhf.Blue, Bhf.BlueSoft)
            }
            if (item.travelTimeMinutes != null) Text("🚶 ${item.travelTimeMinutes} min walk to campus", color = Bhf.Muted, fontSize = 12.sp)
        }
    }
}

@Composable
fun BrowseScreen(vm: BrowseViewModel, onOpen: (String) -> Unit) {
    val state by vm.state.collectAsState()
    LaunchedEffect(Unit) { vm.onShown() }

    var q by rememberSaveable { mutableStateOf("") }
    var maxPrice by rememberSaveable { mutableStateOf("") }
    var roomType by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf("NEWEST") }
    var typeMenu by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }

    fun apply() = vm.search(ListingFilters(q = q.trim(), maxPrice = maxPrice.trim(), roomType = roomType, sort = sort))

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            BhfCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = q, onValueChange = { q = it }, label = { Text("Search name or address") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { apply() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = maxPrice, onValueChange = { maxPrice = it.filter { c -> c.isDigit() } }, label = { Text("Max price") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f),
                    )
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(onClick = { typeMenu = true }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                            Text(TYPES.first { it.first == roomType }.second, maxLines = 1)
                        }
                        DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                            TYPES.forEach { (value, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { roomType = value; typeMenu = false })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(onClick = { sortMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(SORTS.first { it.first == sort }.second, maxLines = 1)
                        }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            SORTS.forEach { (value, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { sort = value; sortMenu = false })
                            }
                        }
                    }
                    Button(onClick = { apply() }) { Text("Search") }
                }
                if (!state.loading && state.error == null) {
                    Text("${state.total} boarding house(s) found", style = MaterialTheme.typography.bodySmall, color = Bhf.Muted)
                }
            } }
        }
        state.error?.let { msg -> item { ErrorBox(msg, onRetry = { apply() }) } }
        items(state.items, key = { it.id }) { h ->
            ListingCard(h, saved = h.id in state.savedIds, onOpen = { onOpen(h.id) }, onToggleSaved = { vm.toggleSaved(h.id) })
        }
        if (state.loading) item { Loading(Modifier.height(80.dp)) }
        if (!state.loading && state.error == null && state.items.isEmpty()) item { EmptyBox("No boarding houses match your search.") }
        if (state.hasMore && !state.loading) {
            item { OutlinedButton(onClick = { vm.loadMore() }, modifier = Modifier.fillMaxWidth()) { Text("Load more") } }
        }
    }
}
