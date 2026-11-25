package com.boardinghousefinder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row as LayoutRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boardinghousefinder.app.data.Action
import com.boardinghousefinder.app.data.Row

/**
 * A list of cards with optional filter buttons on top.
 * filters: (value sent to the server, label). Pass an empty list for no filter buttons.
 */
@Composable
fun RowsScreen(
    key: String,
    filters: List<Pair<String, String>>,
    emptyText: String,
    onEdit: ((String) -> Unit)? = null,
    loader: suspend (String) -> List<Row>,
) {
    val vm: RowsViewModel = viewModel(key = key)
    val state by vm.state.collectAsState()
    var filter by rememberSaveable(key) { mutableStateOf(filters.firstOrNull()?.first ?: "") }
    var pending by remember { mutableStateOf<Action?>(null) }
    var reason by remember { mutableStateOf("") }

    LaunchedEffect(filter) { vm.load { loader(filter) } }

    pending?.let { a ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(a.label) },
            text = {
                OutlinedTextField(
                    value = reason, onValueChange = { reason = it },
                    label = { Text(if (a.reasonRequired) "Reason (required)" else "Note (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = !a.reasonRequired || reason.isNotBlank(),
                    onClick = { vm.act(a, reason); pending = null; reason = "" },
                ) { Text(a.label) }
            },
            dismissButton = { TextButton(onClick = { pending = null; reason = "" }) { Text("Cancel") } },
        )
    }

    Column(Modifier.fillMaxWidth()) {
        if (filters.isNotEmpty()) {
            LayoutRow(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                filters.forEach { (value, label) ->
                    if (value == filter) Button(onClick = { vm.reload() }) { Text(label) } // tap again to refresh
                    else OutlinedButton(onClick = { filter = value }) { Text(label) }
                }
            }
        }
        state.note?.let { Text(it, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.primary) }
        state.error?.let { ErrorBox(it, onRetry = { vm.reload() }) }
        when {
            state.loading && state.rows.isEmpty() -> Loading()
            state.rows.isEmpty() && state.error == null -> EmptyBox(emptyText)
            else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.rows, key = { it.id }) { r ->
                    BhfCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(r.title, style = MaterialTheme.typography.titleMedium)
                            if (r.status.isNotEmpty()) StatusChip(r.status)
                            r.lines.forEach { Text(it) }
                            if (r.actions.isNotEmpty() || onEdit != null) {
                                LayoutRow(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (onEdit != null) OutlinedButton(onClick = { onEdit(r.id) }) { Text("Edit") }
                                    r.actions.forEach { a ->
                                        OutlinedButton(
                                            enabled = !state.busy,
                                            onClick = { if (a.reasonKey != null) { reason = ""; pending = a } else vm.act(a, null) },
                                        ) { Text(a.label) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
