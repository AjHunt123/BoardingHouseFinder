package com.boardinghousefinder.app.data

import com.boardinghousefinder.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** An error answered by the API (or a network problem, status 0) with a message safe to show. */
class ApiException(val status: Int, message: String) : Exception(message)

/**
 * Talks to the Spring Boot API. Login goes to Firebase's REST endpoint (the same email and password
 * the web app uses); every API call then carries the Firebase ID token. Business rules stay on the server.
 */
class ApiClient(private val session: SessionStore) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val json = "application/json".toMediaType()
    private val refreshLock = Mutex()

    val isConfigured: Boolean get() = BuildConfig.API_BASE_URL.isNotEmpty() && BuildConfig.FIREBASE_WEB_API_KEY.isNotEmpty()

    // ---- Firebase sign-in (REST) --------------------------------------------------------------

    suspend fun signIn(email: String, password: String) {
        val body = JSONObject().put("email", email.trim()).put("password", password).put("returnSecureToken", true)
        val url = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${BuildConfig.FIREBASE_WEB_API_KEY}"
        val reply = rawCall(Request.Builder().url(url).post(body.toString().toRequestBody(json)).build(), firebase = true)
        storeTokens(reply.getString("idToken"), reply.getString("refreshToken"), reply.optString("expiresIn", "3600"))
    }

    /**
     * Signs in with a Google ID token obtained on the phone (Credential Manager). Firebase checks the token and
     * creates the account on first use. Returns the Google display name and email.
     */
    suspend fun signInWithGoogle(googleIdToken: String): Pair<String, String> {
        val body = JSONObject()
            .put("postBody", "id_token=$googleIdToken&providerId=google.com")
            .put("requestUri", "http://localhost")
            .put("returnIdpCredential", true)
            .put("returnSecureToken", true)
        val url = "https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=${BuildConfig.FIREBASE_WEB_API_KEY}"
        val reply = rawCall(Request.Builder().url(url).post(body.toString().toRequestBody(json)).build(), firebase = true)
        storeTokens(reply.getString("idToken"), reply.getString("refreshToken"), reply.optString("expiresIn", "3600"))
        return Pair(reply.optString("displayName"), reply.optString("email"))
    }

    /** Throws the current ID token away so the next call fetches a new one (it then carries the role claim). */
    fun expireToken() {
        session.expiresAtMs = 0L
    }

    private fun storeTokens(idToken: String, refreshToken: String, expiresInSeconds: String) {
        session.idToken = idToken
        session.refreshToken = refreshToken
        session.expiresAtMs = System.currentTimeMillis() + (expiresInSeconds.toLongOrNull() ?: 3600L) * 1000L
    }

    /** A valid ID token, refreshed when it is about to expire. Null when nobody is logged in. */
    private suspend fun token(): String? {
        return refreshLock.withLock {
            val refresh = session.refreshToken
            if (refresh == null) {
                null
            } else {
                val current = session.idToken
                if (current != null && System.currentTimeMillis() < session.expiresAtMs - 60_000L) {
                    current
                } else {
                    val form = FormBody.Builder().add("grant_type", "refresh_token").add("refresh_token", refresh).build()
                    val url = "https://securetoken.googleapis.com/v1/token?key=${BuildConfig.FIREBASE_WEB_API_KEY}"
                    val reply = try {
                        rawCall(Request.Builder().url(url).post(form).build(), firebase = true)
                    } catch (e: ApiException) {
                        session.clear()
                        throw ApiException(401, "Your session expired. Please log in again.")
                    }
                    storeTokens(reply.getString("id_token"), reply.getString("refresh_token"), reply.optString("expires_in", "3600"))
                    session.idToken
                }
            }
        }
    }

    fun logout() = session.clear()

    fun hasStoredSession(): Boolean = session.hasSession()

    // ---- API calls ------------------------------------------------------------------------------

    /** Returns the parsed JSON text of the answer ("" for an empty answer). Throws ApiException on errors. */
    suspend fun call(
        method: String,
        path: String,
        query: Map<String, String> = emptyMap(),
        body: JSONObject? = null,
        auth: Boolean = true,
    ): String {
        if (BuildConfig.API_BASE_URL.isEmpty()) {
            throw ApiException(0, "API_BASE_URL is missing. Add it to local.properties and rebuild (see mobile/android/README.md).")
        }
        val url = (BuildConfig.API_BASE_URL + path).toHttpUrlOrNull()
            ?: throw ApiException(0, "API_BASE_URL is not a valid address: ${BuildConfig.API_BASE_URL}")
        val builder = url.newBuilder()
        query.forEach { (k, v) -> if (v.isNotBlank()) builder.addQueryParameter(k, v) }
        val request = Request.Builder().url(builder.build()).header("Accept", "application/json")
        if (auth) {
            val t = token() ?: throw ApiException(401, "Please log in.")
            request.header("Authorization", "Bearer $t")
        }
        val payload = (body ?: JSONObject()).toString().toRequestBody(json)
        when (method) {
            "GET" -> request.get()
            "DELETE" -> request.delete()
            "PUT" -> request.put(payload)
            else -> request.post(payload)
        }
        return execute(request.build())
    }

    suspend fun getObject(path: String, query: Map<String, String> = emptyMap()) = JSONObject(call("GET", path, query))

    // ---- plumbing -------------------------------------------------------------------------------

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        try {
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw ApiException(response.code, readMessage(text, response.code))
                if (text.trimStart().startsWith("<")) {
                    throw ApiException(0, "The server sent a web page instead of data. In Codespaces, set port 8080 to Public and make sure the backend is running.")
                }
                text
            }
        } catch (e: IOException) {
            throw ApiException(0, "Cannot reach the server. Check your internet and that the backend is running.")
        }
    }

    private suspend fun rawCall(request: Request, firebase: Boolean): JSONObject {
        val text = withContext(Dispatchers.IO) {
            try {
                http.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) throw ApiException(response.code, if (firebase) firebaseMessage(body) else readMessage(body, response.code))
                    body
                }
            } catch (e: IOException) {
                throw ApiException(0, "Cannot reach the server. Check your internet connection.")
            }
        }
        return JSONObject(text)
    }

    private fun readMessage(body: String, status: Int): String {
        if (body.isNotBlank()) {
            try {
                val o = JSONObject(body)
                val fields = o.optJSONObject("fieldErrors")
                val message = o.optString("message")
                if (fields != null && fields.length() > 0) {
                    val first = fields.keys().asSequence().first()
                    return "$message ($first: ${fields.optString(first)})"
                }
                if (message.isNotBlank()) return message
            } catch (_: Exception) {
                // not JSON (for example an HTML page from a closed Codespaces port)
            }
        }
        return when (status) {
            401 -> "Please log in again."
            403 -> "You are not allowed to do that."
            404 -> "Not found."
            502, 503 -> "The server is not reachable. Is the backend running and the port public?"
            else -> "The request failed (HTTP $status)."
        }
    }

    private fun firebaseMessage(body: String): String {
        val code = try {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        } catch (_: Exception) {
            ""
        }
        return when {
            code.startsWith("INVALID_LOGIN_CREDENTIALS") || code.startsWith("INVALID_PASSWORD") || code.startsWith("EMAIL_NOT_FOUND") ||
                code.startsWith("INVALID_EMAIL") -> "Wrong email or password."
            code.startsWith("INVALID_IDP_RESPONSE") || code.startsWith("INVALID_ID_TOKEN") ->
                "Google sign-in was rejected. Check that the Google provider is on in Firebase and GOOGLE_WEB_CLIENT_ID is correct."
            code.startsWith("OPERATION_NOT_ALLOWED") -> "Google sign-in is not turned on in Firebase yet."
            code.startsWith("USER_DISABLED") -> "This account is suspended or deactivated. Please contact an administrator."
            code.startsWith("TOO_MANY_ATTEMPTS") -> "Too many attempts. Please wait a minute and try again."
            code.startsWith("API_KEY") || code.contains("API key") -> "The Firebase Web API key in local.properties is not valid."
            else -> "Could not log in. Please try again."
        }
    }
}
