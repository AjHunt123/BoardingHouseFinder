package com.boardinghousefinder.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.ApiException
import com.boardinghousefinder.app.data.ListingFilters
import com.boardinghousefinder.app.data.ListingSummary
import com.boardinghousefinder.app.ui.theme.Bhf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

data class MapState(
    val items: List<ListingSummary> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val centerLat: Double = 10.3407,
    val centerLng: Double = 123.9114,
)

class MapViewModel : ViewModel() {
    private val repo = Container.repository
    private val _state = MutableStateFlow(MapState())
    val state: StateFlow<MapState> = _state.asStateFlow()
    private var started = false

    fun load() {
        if (started) return
        started = true
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val campus = try {
                    repo.campuses().let { l -> l.firstOrNull { it.id == "uc-banilad" } ?: l.firstOrNull() }
                } catch (e: Exception) {
                    null
                }
                val all = mutableListOf<ListingSummary>()
                var page = 0
                while (page < 10) {
                    val p = repo.listings(ListingFilters(), campus?.id, page, 50)
                    all += p.items
                    if (!p.hasMore) break
                    page++
                }
                _state.update {
                    it.copy(items = all, loading = false, centerLat = campus?.latitude ?: it.centerLat, centerLng = campus?.longitude ?: it.centerLng)
                }
            } catch (e: Exception) {
                started = false
                _state.update { it.copy(loading = false, error = if (e is ApiException) e.message else "Could not load the map.") }
            }
        }
    }
}

@Composable
fun MapScreen(onOpen: (String) -> Unit) {
    val vm: MapViewModel = viewModel()
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var selectedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.load() }

    val mapView = remember {
        setupOsmdroid(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
        }
    }
    LaunchedEffect(state.centerLat, state.centerLng) {
        mapView.controller.setCenter(GeoPoint(state.centerLat, state.centerLng))
    }
    DisposableEffect(Unit) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                view.overlays.removeAll { it is Marker }
                state.items.forEach { h ->
                    val marker = Marker(view)
                    marker.position = GeoPoint(h.latitude, h.longitude)
                    marker.title = h.name
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    marker.setOnMarkerClickListener { _, _ ->
                        selectedId = h.id
                        true
                    }
                    view.overlays.add(marker)
                }
                view.invalidate()
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (state.loading) Loading()
        state.error?.let { ErrorBox(it, onRetry = { vm.load() }, modifier = Modifier.align(Alignment.TopCenter)) }
        val picked = state.items.firstOrNull { it.id == selectedId }
        if (picked != null) {
            BhfCard(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(picked.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${picked.addressLine}, ${picked.city}", color = Bhf.Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill("From ${peso(picked.minPrice)} / mo", Bhf.Blue, Bhf.BlueSoft)
                        if (picked.totalAvailableSlots > 0) Pill("${picked.totalAvailableSlots} free", Bhf.Green, Bhf.Green.copy(alpha = 0.12f))
                        else Pill("Full", Bhf.Red, Bhf.Red.copy(alpha = 0.12f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onOpen(picked.id) }) { Text("View details") }
                        androidx.compose.material3.OutlinedButton(onClick = { selectedId = null }) { Text("Close") }
                    }
                }
            }
        }
    }
}
