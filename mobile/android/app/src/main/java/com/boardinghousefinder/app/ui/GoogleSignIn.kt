package com.boardinghousefinder.app.ui

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.boardinghousefinder.app.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** The result of asking Android for a Google account: either an ID token or a message to show. */
sealed interface GoogleResult {
    data class Token(val idToken: String) : GoogleResult
    data class Failed(val message: String) : GoogleResult
    data object Cancelled : GoogleResult
}

/** Shows the phone's Google account chooser (Credential Manager) and returns a Google ID token. */
suspend fun requestGoogleIdToken(activityContext: Context): GoogleResult {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
        return GoogleResult.Failed("Google sign-in is not set up. Add GOOGLE_WEB_CLIENT_ID to local.properties and rebuild.")
    }
    val option = GetGoogleIdOption.Builder()
        .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        .setFilterByAuthorizedAccounts(false) // also offer accounts that never used this app
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val response = CredentialManager.create(activityContext).getCredential(activityContext, request)
        val credential = response.credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleResult.Failed("Google sign-in returned something unexpected.")
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleResult.Cancelled
    } catch (e: NoCredentialException) {
        GoogleResult.Failed("No Google account found on this phone. Add one in Settings > Passwords & accounts, then try again.")
    } catch (e: GetCredentialException) {
        GoogleResult.Failed("Google sign-in failed (${e.type}). Check the SHA-1 fingerprint and Web client ID setup.")
    }
}
