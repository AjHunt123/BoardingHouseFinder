package com.boardinghousefinder.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.UserProfile

private val LANDLORD_TABS = listOf("Overview" to "📊", "Listings" to "🏠", "Requests" to "📥", "Verify" to "✅")
private val ADMIN_TABS = listOf("Overview" to "📊", "Listings" to "🏠", "Landlords" to "✅", "Reports" to "🚩", "Users" to "👥", "Activity" to "🟢")

@Composable
private fun Header(user: UserProfile, title: String, onLogout: () -> Unit, onProfileSaved: (UserProfile) -> Unit) {
    var editing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    if (editing) EditProfileDialog(user, onDismiss = { editing = false }, onSaved = onProfileSaved)
    TopBar(subtitle = "$title · ${user.fullName}") {
        androidx.compose.material3.TextButton(onClick = { editing = true }) { Text("Profile") }
        OutlinedButton(onClick = onLogout) { Text("Log out") }
    }
}

@Composable
fun LandlordApp(user: UserProfile, onLogout: () -> Unit, onProfileSaved: (UserProfile) -> Unit = {}) {
    val staff = Container.staff
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var form by rememberSaveable { mutableStateOf<String?>(null) }
    if (form != null) {
        ListingFormScreen(target = form!!, onClose = { form = null })
        return
    }
    Scaffold(
        bottomBar = {
            NavigationBar {
                LANDLORD_TABS.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Text(icon) }, label = { Text(label, maxLines = 1) })
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Header(user, "Landlord dashboard", onLogout, onProfileSaved)
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    0 -> RowsScreen("ll-overview", emptyList(), "No data yet.") { staff.landlordOverview() }
                    1 -> Column(Modifier.fillMaxSize()) {
                        Button(onClick = { form = "" }, modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 0.dp)) { Text("＋ New listing") }
                        RowsScreen("ll-listings", emptyList(), "You have no listings yet. Tap New listing.", onEdit = { form = it }) { staff.landlordListings() }
                    }
                    2 -> RowsScreen(
                        "ll-requests",
                        listOf("PENDING" to "Pending", "APPROVED" to "Approved", "DECLINED" to "Declined", "COMPLETED" to "Completed"),
                        "No reservation requests here.",
                    ) { staff.landlordRequests(it) }
                    else -> RowsScreen("ll-verify", emptyList(), "Nothing to show.") { staff.landlordVerification() }
                }
            }
        }
    }
}

@Composable
fun AdminApp(user: UserProfile, onLogout: () -> Unit, onProfileSaved: (UserProfile) -> Unit = {}) {
    val staff = Container.staff
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                ADMIN_TABS.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Text(icon) }, label = { Text(label, maxLines = 1) })
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Header(user, "Admin dashboard", onLogout, onProfileSaved)
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    0 -> RowsScreen("ad-overview", emptyList(), "No data yet.") { staff.adminOverview() }
                    1 -> RowsScreen(
                        "ad-listings",
                        listOf("PENDING" to "Pending", "APPROVED" to "Approved", "REJECTED" to "Rejected", "SUSPENDED" to "Suspended"),
                        "No listings with this status.",
                    ) { staff.adminListings(it) }
                    2 -> RowsScreen(
                        "ad-landlords",
                        listOf("PENDING" to "Pending", "VERIFIED" to "Verified", "REJECTED" to "Rejected"),
                        "No landlords with this status.",
                    ) { staff.adminLandlords(it) }
                    3 -> RowsScreen(
                        "ad-reports",
                        listOf("OPEN" to "Open", "RESOLVED" to "Resolved", "DISMISSED" to "Dismissed"),
                        "No reports here.",
                    ) { staff.adminReports(it) }
                    5 -> RowsScreen(
                        "ad-activity",
                        listOf("ONLINE" to "Online now", "ALL" to "All users", "FEED" to "Recent activity"),
                        "Nothing to show yet. Tap the selected button to refresh.",
                    ) { staff.adminActivity(it) }
                    else -> RowsScreen(
                        "ad-users",
                        listOf("STUDENT" to "Students", "LANDLORD" to "Landlords"),
                        "No users found.",
                    ) { staff.adminUsers(it) }
                }
            }
        }
    }
}
