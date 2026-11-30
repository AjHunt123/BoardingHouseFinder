package com.boardinghousefinder.app.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.ApiException
import com.boardinghousefinder.app.data.Campus
import com.boardinghousefinder.app.data.DemoAccount
import com.boardinghousefinder.app.data.ListingDetail
import com.boardinghousefinder.app.data.ListingFilters
import com.boardinghousefinder.app.data.ListingSummary
import com.boardinghousefinder.app.data.Reservation
import com.boardinghousefinder.app.data.Review
import com.boardinghousefinder.app.data.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private fun messageOf(e: Exception): String = if (e is ApiException) e.message ?: "Something went wrong." else "Something went wrong (${e.javaClass.simpleName}: ${e.message})."

// ---------------------------------------------------------------------------------------------------

class AuthViewModel : ViewModel() {
    private val repo = Container.repository

    private val _user = MutableStateFlow<UserProfile?>(null)
    val user: StateFlow<UserProfile?> = _user.asStateFlow()

    /** True while the app checks whether the phone still has a login from last time. */
    private val _restoring = MutableStateFlow(repo.hasSession)
    val restoring: StateFlow<Boolean> = _restoring.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** Set after a first Google sign-in until the person picks Student or Landlord. */
    private val _pendingGoogle = MutableStateFlow<com.boardinghousefinder.app.data.Repository.GoogleNewcomer?>(null)
    val pendingGoogle: StateFlow<com.boardinghousefinder.app.data.Repository.GoogleNewcomer?> = _pendingGoogle.asStateFlow()

    private val _demoAccounts = MutableStateFlow<List<DemoAccount>>(emptyList())
    val demoAccounts: StateFlow<List<DemoAccount>> = _demoAccounts.asStateFlow()

    val isConfigured: Boolean get() = repo.isConfigured

    init {
        if (repo.hasSession) {
            viewModelScope.launch {
                try {
                    _user.value = repo.me()
                } catch (e: Exception) {
                    repo.logout()
                }
                _restoring.value = false
            }
        }
        viewModelScope.launch { _demoAccounts.value = repo.demoAccounts() }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isEmpty()) {
            _error.value = "Enter your email and password."
            return
        }
        run { repo.login(email, password) }
    }

    fun register(email: String, password: String, fullName: String, contact: String, role: String) {
        if (fullName.isBlank() || email.isBlank() || password.length < 8) {
            _error.value = "Enter your name, email and a password of at least 8 characters."
            return
        }
        run { repo.register(email, password, fullName, contact, role) }
    }

    /** Called with the Google ID token from Credential Manager. */
    fun loginWithGoogle(googleIdToken: String) {
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            try {
                val (profile, newcomer) = repo.loginWithGoogle(googleIdToken)
                if (profile != null) {
                    _user.value = profile
                    repo.presence("login")
                } else {
                    _pendingGoogle.value = newcomer
                }
            } catch (e: Exception) {
                _error.value = messageOf(e)
            } finally {
                _busy.value = false
            }
        }
    }

    /** Called after the profile form saved, so every screen shows the new name. */
    fun profileSaved(profile: UserProfile) {
        _user.value = profile
    }

    fun googleFailed(message: String) {
        _error.value = message
    }

    fun completeGoogle(role: String, fullName: String, contact: String) {
        if (fullName.isBlank()) {
            _error.value = "Enter your name."
            return
        }
        run { repo.completeGoogle(role, fullName, contact).also { _pendingGoogle.value = null } }
    }

    fun cancelGoogle() {
        repo.logout()
        _pendingGoogle.value = null
        _error.value = null
    }

    /** One ping while the app is on screen; the server stores at most one write a minute per user. */
    suspend fun ping() = repo.presence("ping")

    private fun run(block: suspend () -> UserProfile) {
        viewModelScope.launch {
            _busy.value = true
            _error.value = null
            try {
                _user.value = block()
                repo.presence("login")
            } catch (e: Exception) {
                _error.value = messageOf(e)
            } finally {
                _busy.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun logout() {
        com.boardinghousefinder.app.geofence.GeofenceManager.clearOnLogout(Container.appContext)
        viewModelScope.launch {
            // tell the server first, while the token is still valid (but never wait more than 3 seconds)
            kotlinx.coroutines.withTimeoutOrNull(3000) { repo.presence("logout") }
            repo.logout()
            _user.value = null
        }
    }
}

// ---------------------------------------------------------------------------------------------------

data class BrowseState(
    val filters: ListingFilters = ListingFilters(),
    val items: List<ListingSummary> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val total: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
    val savedIds: Set<String> = emptySet(),
)

class BrowseViewModel : ViewModel() {
    private val repo = Container.repository
    private val _state = MutableStateFlow(BrowseState())
    val state: StateFlow<BrowseState> = _state.asStateFlow()
    private var campusId: String? = null
    private var started = false

    /** Called whenever the Browse screen appears: loads the first time, and refreshes the saved hearts. */
    fun onShown() {
        viewModelScope.launch { refreshSaved() }
        if (!started) {
            started = true
            viewModelScope.launch {
                try {
                    val campuses: List<Campus> = repo.campuses()
                    campusId = (campuses.firstOrNull { it.id == "uc-banilad" } ?: campuses.firstOrNull())?.id
                } catch (e: Exception) {
                    // distances are optional; the list still loads
                }
                search(_state.value.filters)
            }
        }
    }

    private suspend fun refreshSaved() {
        try {
            val ids = repo.saved().map { it.id }.toSet()
            _state.update { it.copy(savedIds = ids) }
        } catch (e: Exception) {
            // hearts are a convenience; ignore
        }
    }

    fun search(filters: ListingFilters) {
        _state.update { it.copy(filters = filters, loading = true, error = null) }
        viewModelScope.launch {
            try {
                val page = repo.listings(filters, campusId, 0)
                _state.update { it.copy(items = page.items, page = 0, hasMore = page.hasMore, total = page.totalItems, loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = messageOf(e)) }
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || !current.hasMore) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val page = repo.listings(current.filters, campusId, current.page + 1)
                _state.update { it.copy(items = it.items + page.items, page = page.page, hasMore = page.hasMore, loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = messageOf(e)) }
            }
        }
    }

    fun toggleSaved(id: String) {
        val wasSaved = id in _state.value.savedIds
        _state.update { it.copy(savedIds = if (wasSaved) it.savedIds - id else it.savedIds + id) }
        viewModelScope.launch {
            try {
                repo.setSaved(id, !wasSaved)
            } catch (e: Exception) {
                _state.update { it.copy(savedIds = if (wasSaved) it.savedIds + id else it.savedIds - id, error = messageOf(e)) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------

data class DetailState(
    val listing: ListingDetail? = null,
    val reviews: List<Review> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val reserving: Boolean = false,
    val reserveMessage: String? = null,
    val reserveError: String? = null,
)

class DetailViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {
    private val repo = Container.repository
    private val id: String = savedStateHandle.get<String>("id").orEmpty()
    private val _state = MutableStateFlow(DetailState())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val listing = repo.listing(id)
                val reviews = try {
                    repo.reviews(id)
                } catch (e: Exception) {
                    emptyList()
                }
                _state.update { it.copy(listing = listing, reviews = reviews, loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = messageOf(e)) }
            }
        }
    }

    fun reserve(roomId: String, moveInDate: String, message: String) {
        _state.update { it.copy(reserving = true, reserveError = null, reserveMessage = null) }
        viewModelScope.launch {
            try {
                repo.reserve(id, roomId, moveInDate, message)
                _state.update { it.copy(reserving = false, reserveMessage = "Request sent. The landlord will approve or decline it.") }
                // free slots may have changed
                try {
                    val listing = repo.listing(id)
                    _state.update { it.copy(listing = listing) }
                } catch (e: Exception) {
                    // keep the old view
                }
            } catch (e: Exception) {
                _state.update { it.copy(reserving = false, reserveError = messageOf(e)) }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------

data class ListState<T>(val items: List<T> = emptyList(), val loading: Boolean = true, val error: String? = null, val note: String? = null)

class SavedViewModel : ViewModel() {
    private val repo = Container.repository
    private val _state = MutableStateFlow(ListState<ListingSummary>())
    val state: StateFlow<ListState<ListingSummary>> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                _state.value = ListState(items = repo.saved(), loading = false)
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = messageOf(e)) }
            }
        }
    }

    fun remove(id: String) {
        _state.update { it.copy(items = it.items.filterNot { s -> s.id == id }) }
        viewModelScope.launch {
            try {
                repo.setSaved(id, false)
            } catch (e: Exception) {
                load()
            }
        }
    }
}

class ReservationsViewModel : ViewModel() {
    private val repo = Container.repository
    private val _state = MutableStateFlow(ListState<Reservation>())
    val state: StateFlow<ListState<Reservation>> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                _state.update { it.copy(items = repo.myReservations(), loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = messageOf(e)) }
            }
        }
    }

    fun cancel(id: String) {
        viewModelScope.launch {
            try {
                repo.cancelReservation(id)
                _state.update { it.copy(note = "Reservation cancelled.") }
            } catch (e: Exception) {
                _state.update { it.copy(error = messageOf(e), note = null) }
            }
            load()
        }
    }
}
