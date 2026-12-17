package com.boardinghousefinder.app.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.ApiException
import com.boardinghousefinder.app.data.PhotoUploader
import com.boardinghousefinder.app.data.Row as InfoRow
import com.boardinghousefinder.app.ui.theme.Bhf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VerificationState(
    val loading: Boolean = true,
    val rows: List<InfoRow> = emptyList(),
    val idUrl: String = "",
    val ownershipUrl: String = "",
    val notes: String = "",
    val uploading: Boolean = false,
    val sending: Boolean = false,
    val error: String? = null,
    val sent: Boolean = false,
)

class VerificationViewModel : ViewModel() {
    private val staff = Container.staff
    private val _state = MutableStateFlow(VerificationState())
    val state: StateFlow<VerificationState> = _state.asStateFlow()
    private var started = false

    fun start() {
        if (started) return
        started = true
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            try {
                val rows = staff.landlordVerification()
                _state.update { it.copy(loading = false, rows = rows, error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = describe(e)) }
            }
        }
    }

    fun setNotes(v: String) = _state.update { it.copy(notes = v) }
    fun clear(forId: Boolean) = _state.update { if (forId) it.copy(idUrl = "") else it.copy(ownershipUrl = "") }

    fun upload(resolver: ContentResolver, uri: Uri, forId: Boolean) {
        _state.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            try {
                val url = PhotoUploader.upload(resolver, uri)
                _state.update { if (forId) it.copy(idUrl = url) else it.copy(ownershipUrl = url) }
            } catch (e: Exception) {
                _state.update { it.copy(error = describe(e)) }
            }
            _state.update { it.copy(uploading = false) }
        }
    }

    fun send() {
        val s = _state.value
        if (s.idUrl.isBlank()) {
            _state.update { it.copy(error = "Add a picture of your ID first.") }
            return
        }
        _state.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            try {
                staff.submitVerification(s.idUrl, s.ownershipUrl, s.notes)
                _state.update { it.copy(sending = false, sent = true, idUrl = "", ownershipUrl = "", notes = "") }
                reload()
            } catch (e: Exception) {
                _state.update { it.copy(sending = false, error = describe(e)) }
            }
        }
    }

    private fun describe(e: Exception): String =
        if (e is ApiException) e.message ?: "Something went wrong." else "Something went wrong (${e.javaClass.simpleName}: ${e.message})."
}

/** Landlord "Verify" tab: shows the current status and, when allowed, lets the landlord pick pictures of their ID. */
@Composable
fun VerificationScreen() {
    val vm: VerificationViewModel = viewModel(key = "ll-verify")
    val s by vm.state.collectAsState()
    val context = LocalContext.current
    var target by remember { mutableStateOf(true) } // true = ID picture, false = proof of ownership
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.upload(context.contentResolver, uri, target)
    }
    LaunchedEffect(Unit) { vm.start() }

    if (s.loading) { Loading(); return }

    val status = s.rows.firstOrNull()?.status.orEmpty()
    val canSend = status == "NONE" || status == "REJECTED"

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        s.rows.forEach { row ->
            BhfCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(row.title); StatusChip(row.status)
                    }
                    row.lines.forEach { Text(it) }
                }
            }
        }
        if (s.sent) Text("Thank you. Your pictures were sent. An administrator will review them.", color = Bhf.Green)

        if (canSend) {
            BhfCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionTitle("Send your documents")
                    Text(
                        "Choose a clear picture of a government ID from your gallery. If you have one, also add a picture that proves you own or manage the house. Only administrators can see them.",
                        color = Bhf.Muted, style = MaterialTheme.typography.bodySmall,
                    )
                    PictureField("ID photo", s.idUrl, !s.uploading,
                        onPick = { target = true; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onRemove = { vm.clear(true) })
                    PictureField("Proof of ownership (optional)", s.ownershipUrl, !s.uploading,
                        onPick = { target = false; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onRemove = { vm.clear(false) })
                    if (s.uploading) Text("Uploading...", color = Bhf.Muted)
                    OutlinedTextField(
                        value = s.notes, onValueChange = { vm.setNotes(it.take(500)) }, label = { Text("Notes for the administrator (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    s.error?.let { ErrorBox(it) }
                    Button(onClick = { vm.send() }, enabled = !s.sending && !s.uploading, modifier = Modifier.fillMaxWidth()) {
                        Text(if (s.sending) "Sending..." else "Send for verification", Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        } else {
            s.error?.let { ErrorBox(it) }
        }
        Column(Modifier.height(16.dp)) {}
    }
}

@Composable
private fun PictureField(label: String, url: String, enabled: Boolean, onPick: () -> Unit, onRemove: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        if (url.isNotEmpty()) {
            AsyncImage(model = url, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(160.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPick, enabled = enabled, modifier = Modifier.weight(1f)) {
                Text(if (url.isEmpty()) "📷 Choose a picture" else "📷 Choose a different picture")
            }
            if (url.isNotEmpty()) OutlinedButton(onClick = onRemove) { Text("Remove", color = Bhf.Red) }
        }
    }
}
