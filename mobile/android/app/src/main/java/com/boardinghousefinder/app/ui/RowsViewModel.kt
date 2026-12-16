package com.boardinghousefinder.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.Action
import com.boardinghousefinder.app.data.Row
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RowsState(
    val rows: List<Row> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val note: String? = null,
    val busy: Boolean = false,
)

/** One list of cards (landlord requests, admin reports, ...). The screen says what to load. */
class RowsViewModel : ViewModel() {
    private val staff = Container.staff
    private val _state = MutableStateFlow(RowsState())
    val state: StateFlow<RowsState> = _state.asStateFlow()
    private var loader: (suspend () -> List<Row>)? = null

    fun load(newLoader: suspend () -> List<Row>) {
        loader = newLoader
        reload()
    }

    fun reload() {
        val l = loader ?: return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val rows = l()
                _state.update { it.copy(rows = rows, loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = describe(e)) }
            }
        }
    }

    fun act(action: Action, reason: String?) {
        _state.update { it.copy(busy = true, note = null, error = null) }
        viewModelScope.launch {
            try {
                val emailNote = staff.act(action, reason)
                _state.update { it.copy(busy = false, note = "Done: ${action.label}.$emailNote") }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = describe(e)) }
            }
            reload()
        }
    }

    private fun describe(e: Exception): String =
        if (e is com.boardinghousefinder.app.data.ApiException) e.message ?: "Something went wrong." else "Something went wrong (${e.javaClass.simpleName}: ${e.message})."
}
