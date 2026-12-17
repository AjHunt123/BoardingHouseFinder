package com.boardinghousefinder.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boardinghousefinder.app.R
import com.boardinghousefinder.app.data.DemoAccount
import com.boardinghousefinder.app.ui.theme.Bhf

@Composable
private fun AuthShell(content: @Composable () -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    painter = painterResource(R.drawable.bhf_logo),
                    contentDescription = "BoardingHouse Finder logo",
                    modifier = Modifier.size(64.dp),
                )
                Column {
                    Text("BOARDING HOUSE", color = androidx.compose.ui.graphics.Color(0xFF14305F), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Text("FINDER", color = androidx.compose.ui.graphics.Color(0xFF1C9AA8), fontWeight = FontWeight.Medium, fontSize = 16.sp, letterSpacing = 7.sp)
                }
            }
            Text("Find a place to stay near your campus.", color = Bhf.Muted)
        }
        BhfCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@Composable
fun LoginScreen(auth: AuthViewModel, onRegister: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val busy by auth.busy.collectAsState()
    val error by auth.error.collectAsState()
    val demos by auth.demoAccounts.collectAsState()
    var menuOpen by remember { mutableStateOf(false) }
    val pending by auth.pendingGoogle.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (pending != null) {
        GoogleRoleStep(auth, pending!!.name, pending!!.email)
        return
    }

    AuthShell {
        Text("Log in", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (!auth.isConfigured) {
            ErrorBox("The app is not configured. Add API_BASE_URL and FIREBASE_WEB_API_KEY to local.properties and rebuild.")
        }
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
        )
        PasswordField("Password", password, { password = it })
        error?.let { Text(it, color = Bhf.Red) }
        Button(onClick = { auth.login(email, password) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Logging in..." else "Log in", Modifier.padding(vertical = 4.dp))
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    when (val result = requestGoogleIdToken(context)) {
                        is GoogleResult.Token -> auth.loginWithGoogle(result.idToken)
                        is GoogleResult.Failed -> auth.googleFailed(result.message)
                        GoogleResult.Cancelled -> Unit
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Continue with Google", Modifier.padding(vertical = 4.dp)) }
        TextButton(onClick = { auth.clearError(); onRegister() }, modifier = Modifier.fillMaxWidth()) { Text("Create an account") }

        if (demos.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(10.dp), color = Bhf.AmberSoft, border = BorderStroke(1.dp, Bhf.AmberLine)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Demo accounts (development only)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Column {
                        OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Pick a demo account") }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            demos.forEach { d: DemoAccount ->
                                DropdownMenuItem(
                                    text = { Text("${d.label} (${d.role})") },
                                    onClick = { email = d.email; password = d.password; menuOpen = false },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RegisterScreen(auth: AuthViewModel, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var mismatch by rememberSaveable { mutableStateOf(false) }
    var role by rememberSaveable { mutableStateOf("STUDENT") }
    val busy by auth.busy.collectAsState()
    val error by auth.error.collectAsState()

    AuthShell {
        Text("Create an account", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = contact, onValueChange = { contact = it }, label = { Text("Contact number (optional)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
        )
        PasswordField("Password (min. 8 characters)", password, { password = it })
        PasswordField("Confirm password", confirm, { confirm = it })
        Text("I am a", fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = role == "STUDENT", onClick = { role = "STUDENT" })
            Text("Student")
            RadioButton(selected = role == "LANDLORD", onClick = { role = "LANDLORD" })
            Text("Landlord")
        }
        if (mismatch) Text("The two passwords do not match.", color = Bhf.Red)
        error?.let { Text(it, color = Bhf.Red) }
        Button(onClick = { if (password != confirm) mismatch = true else { mismatch = false; auth.register(email, password, name, contact, role) } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Creating..." else "Sign up", Modifier.padding(vertical = 4.dp))
        }
        TextButton(onClick = { auth.clearError(); onBack() }, modifier = Modifier.fillMaxWidth()) { Text("I already have an account") }
    }
}

/** Step 2 of a first Google sign-in: choose Student or Landlord. */
@Composable
private fun GoogleRoleStep(auth: AuthViewModel, googleName: String, email: String) {
    var name by rememberSaveable { mutableStateOf(googleName) }
    var contact by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("STUDENT") }
    val busy by auth.busy.collectAsState()
    val error by auth.error.collectAsState()

    AuthShell {
        Text("Almost done", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("You signed in with Google as $email. Tell us what you will use BoardingHouse Finder for.", color = Bhf.Muted)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = contact, onValueChange = { contact = it }, label = { Text("Contact number (optional)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(),
        )
        Text("I am a", fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = role == "STUDENT", onClick = { role = "STUDENT" })
            Text("Student")
            RadioButton(selected = role == "LANDLORD", onClick = { role = "LANDLORD" })
            Text("Landlord")
        }
        error?.let { Text(it, color = Bhf.Red) }
        Button(onClick = { auth.completeGoogle(role, name, contact) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Creating..." else "Continue", Modifier.padding(vertical = 4.dp))
        }
        TextButton(onClick = { auth.cancelGoogle() }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
    }
}


/** A password box with a Show / Hide button so the person can check what they typed. */
@Composable
fun PasswordField(label: String, value: String, onChange: (String) -> Unit) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = { TextButton(onClick = { visible = !visible }) { Text(if (visible) "Hide" else "Show") } },
        modifier = Modifier.fillMaxWidth(),
    )
}
