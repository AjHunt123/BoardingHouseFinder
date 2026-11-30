package com.boardinghousefinder.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.UserProfile
import kotlinx.coroutines.launch

private val PHONE_RULE = Regex("^[0-9+()\\-\\s]{7,20}$")

/** Edit my profile (name and contact number). Works for students, landlords and administrators. */
@Composable
fun EditProfileDialog(user: UserProfile, onDismiss: () -> Unit, onSaved: (UserProfile) -> Unit) {
    var name by rememberSaveable { mutableStateOf(user.fullName) }
    var contact by rememberSaveable { mutableStateOf(user.contactNumber ?: "") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun save() {
        val problem = when {
            name.isBlank() -> "Enter your full name."
            name.trim().length > 150 -> "Name can be at most 150 characters."
            contact.isNotBlank() && !PHONE_RULE.matches(contact.trim()) -> "Contact number: use 7-20 digits; spaces, + ( ) and - are allowed."
            else -> null
        }
        error = problem
        if (problem != null) return
        busy = true
        scope.launch {
            try {
                onSaved(Container.repository.updateProfile(name, contact))
                onDismiss()
            } catch (e: Exception) {
                error = e.message ?: "Could not save your profile."
            } finally {
                busy = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("My profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = contact, onValueChange = { contact = it }, label = { Text("Contact number") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(onClick = { save() }, enabled = !busy) { Text(if (busy) "Saving..." else "Save") } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } },
    )
}
