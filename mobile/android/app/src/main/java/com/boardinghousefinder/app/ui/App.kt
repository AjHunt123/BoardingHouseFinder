package com.boardinghousefinder.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boardinghousefinder.app.Container
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme

@Composable
fun App() {
    val auth: AuthViewModel = viewModel()
    val user by auth.user.collectAsState()
    val restoring by auth.restoring.collectAsState()
    val nav = rememberNavController()

    // Presence: while someone is logged in and the app is on screen, tell the server every 2 minutes.
    val lifecycleOwner = (androidx.compose.ui.platform.LocalContext.current as androidx.lifecycle.LifecycleOwner)
    androidx.compose.runtime.LaunchedEffect(user?.uid) {
        if (user != null) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                while (true) {
                    auth.ping()
                    kotlinx.coroutines.delay(120_000L)
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when {
            restoring -> Loading()
            user == null -> {
                NavHost(nav, startDestination = "login") {
                    composable("login") { LoginScreen(auth, onRegister = { nav.navigate("register") }) }
                    composable("register") { RegisterScreen(auth, onBack = { nav.popBackStack() }) }
                }
            }
            user!!.role == "LANDLORD" -> LandlordApp(user!!, onLogout = { auth.logout() }, onProfileSaved = { auth.profileSaved(it) })
            user!!.role == "ADMIN" -> AdminApp(user!!, onLogout = { auth.logout() }, onProfileSaved = { auth.profileSaved(it) })
            else -> StudentApp(auth)
        }
    }
}

private val TABS = listOf("Browse" to "🔎", "Map" to "🗺", "Saved" to "♥", "Reservations" to "📋", "Account" to "👤")

@Composable
private fun StudentApp(auth: AuthViewModel) {
    val nav = rememberNavController()
    val browse: BrowseViewModel = viewModel()
    val saved: SavedViewModel = viewModel()
    val reservations: ReservationsViewModel = viewModel()
    val user by auth.user.collectAsState()
    val pendingListing by Container.pendingListingId.collectAsState()
    LaunchedEffect(pendingListing) {
        pendingListing?.let {
            nav.navigate("listing/$it")
            Container.pendingListingId.value = null
        }
    }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        if (com.boardinghousefinder.app.geofence.GeofencePrefs.enabled(appContext)) com.boardinghousefinder.app.geofence.GeofenceManager.refresh(appContext)
    }

    NavHost(nav, startDestination = "main") {
        composable("main") {
            var tab by rememberSaveable { mutableIntStateOf(0) }
            Scaffold(
                bottomBar = {
                    NavigationBar {
                        TABS.forEachIndexed { i, (label, icon) ->
                            NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Text(icon) }, label = { Text(label, maxLines = 1) })
                        }
                    }
                },
            ) { padding: PaddingValues ->
                Column(Modifier.padding(padding).fillMaxSize()) {
                    TopBar(subtitle = TABS[tab].first)
                    Box(Modifier.fillMaxSize()) {
                        when (tab) {
                            0 -> BrowseScreen(browse, onOpen = { nav.navigate("listing/$it") })
                            1 -> MapScreen(onOpen = { nav.navigate("listing/$it") })
                            2 -> SavedScreen(saved, onOpen = { nav.navigate("listing/$it") })
                            3 -> ReservationsScreen(reservations)
                            else -> user?.let { AccountScreen(it, onLogout = { auth.logout() }, onProfileSaved = { p -> auth.profileSaved(p) }, onOpenListing = { id -> nav.navigate("listing/$id") }) }
                        }
                    }
                }
            }
        }
        composable("listing/{id}") {
            val detail: DetailViewModel = viewModel()
            DetailScreen(detail, onBack = { nav.popBackStack() })
        }
    }
}
