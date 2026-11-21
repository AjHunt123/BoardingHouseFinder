package com.boardinghousefinder.app.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import android.os.Build
import androidx.core.content.ContextCompat
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.ApiException
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class RefreshResult(val ok: Boolean, val count: Int, val message: String, val places: List<com.boardinghousefinder.app.data.NearbyListing> = emptyList())

/**
 * Registers a geofence (ENTER only) around each approved listing that still has free rooms near the student.
 * Android allows at most 100 geofences per app; we use the 50 nearest the server returns.
 * Your position is used only to ask the server for nearby listings; the server does not store it.
 */
object GeofenceManager {
    private const val CANDIDATE_RADIUS_M = 5000

    fun hasLocationPermission(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun hasBackgroundPermission(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun pendingIntent(ctx: Context): PendingIntent {
        val intent = Intent(ctx, GeofenceReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        return PendingIntent.getBroadcast(ctx, 0, intent, flags)
    }

    private suspend fun <T> Task<T>.awaitDone() = suspendCancellableCoroutine<Unit> { cont ->
        addOnSuccessListener { cont.resume(Unit) }
        addOnFailureListener { cont.resumeWithException(it) }
    }

    private suspend fun Task<Location>.awaitLocation(): Location? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resume(null) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(ctx: Context): Location? {
        val fused = LocationServices.getFusedLocationProviderClient(ctx)
        // 1) a fresh fix from Google's fused provider
        withTimeoutOrNull(8_000L) {
            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).awaitLocation()
        }?.let { return it }
        // 2) the last position it knows
        withTimeoutOrNull(4_000L) { fused.lastLocation.awaitLocation() }?.let { return it }
        // 3) ask for one live update (wakes the emulator's GPS up)
        withTimeoutOrNull(12_000L) { oneUpdate(fused) }?.let { return it }
        // 4) the phone's own location providers
        return platformLocation(ctx)
    }

    @SuppressLint("MissingPermission")
    private suspend fun oneUpdate(fused: com.google.android.gms.location.FusedLocationProviderClient): Location? =
        suspendCancellableCoroutine { cont ->
            val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000L).setMaxUpdates(1).build()
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    fused.removeLocationUpdates(this)
                    if (cont.isActive) cont.resume(result.lastLocation)
                }
            }
            fused.requestLocationUpdates(request, callback, Looper.getMainLooper())
            cont.invokeOnCancellation { fused.removeLocationUpdates(callback) }
        }

    @SuppressLint("MissingPermission")
    private fun platformLocation(ctx: Context): Location? {
        val manager = ctx.getSystemService(LocationManager::class.java) ?: return null
        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)) {
            try {
                manager.getLastKnownLocation(provider)?.let { return it }
            } catch (e: Exception) {
                // provider not available
            }
        }
        return null
    }

    /** Re-reads your position and the nearby listings, then replaces the geofences. Safe to call often. */
    @SuppressLint("MissingPermission")
    suspend fun refresh(ctx: Context): RefreshResult {
        if (!GeofencePrefs.enabled(ctx)) return RefreshResult(false, 0, "Nearby alerts are off.")
        if (!hasLocationPermission(ctx)) return RefreshResult(false, 0, "Location permission is needed. Allow it in the phone's app settings.")
        return try {
            val location = currentLocation(ctx)
                ?: return RefreshResult(false, 0, "Could not get your location. Turn the phone's Location on (and in the emulator set a location), then tap Refresh.")
            val nearby = Container.repository.nearby(location.latitude, location.longitude, CANDIDATE_RADIUS_M)
            val client = LocationServices.getGeofencingClient(ctx)
            withTimeoutOrNull(10_000L) { client.removeGeofences(pendingIntent(ctx)).awaitDone() }
            GeofencePrefs.saveCache(ctx, nearby)
            if (nearby.isEmpty()) return RefreshResult(true, 0, "No approved listings with free rooms within 5 km.")
            val geofences = nearby.take(50).map {
                Geofence.Builder()
                    .setRequestId(it.id)
                    .setCircularRegion(it.latitude, it.longitude, it.geofenceRadiusM.toFloat())
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                    .build()
            }
            val request = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofences(geofences)
                .build()
            val added = withTimeoutOrNull(10_000L) { client.addGeofences(request, pendingIntent(ctx)).awaitDone() }
            if (added == null) return RefreshResult(false, 0, "Google Play services did not answer. Try again in a moment.")
            RefreshResult(true, geofences.size, "Watching ${geofences.size} nearby boarding house(s):", nearby.take(50))
        } catch (e: ApiException) {
            RefreshResult(false, 0, e.message ?: "Could not load nearby listings.")
        } catch (e: SecurityException) {
            RefreshResult(false, 0, "Location permission is needed.")
        } catch (e: Exception) {
            RefreshResult(false, 0, "Could not start nearby alerts (${e.javaClass.simpleName}). Is Google Play services available?")
        }
    }

    /** Turns alerts off and removes every geofence. */
    fun disable(ctx: Context) {
        GeofencePrefs.setEnabled(ctx, false)
        try {
            LocationServices.getGeofencingClient(ctx).removeGeofences(pendingIntent(ctx))
        } catch (e: Exception) {
            // nothing registered
        }
    }

    /** Called on logout: removes geofences and forgets everything stored for alerts. */
    fun clearOnLogout(ctx: Context) {
        disable(ctx)
        GeofencePrefs.clearAll(ctx)
    }
}
