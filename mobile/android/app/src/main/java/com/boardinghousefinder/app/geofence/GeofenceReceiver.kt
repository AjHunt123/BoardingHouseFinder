package com.boardinghousefinder.app.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.boardinghousefinder.app.Container
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Receives geofence ENTER events from Google Play services and shows at most one notification per listing per day. */
class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError() || event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return
        val ids = event.triggeringGeofences?.map { it.requestId } ?: return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(app, ids)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(ctx: Context, ids: List<String>) {
        if (!GeofencePrefs.enabled(ctx)) return
        Container.init(ctx)
        val repo = Container.repository
        if (!repo.hasSession) return // logged out: no notifications
        var shown = 0
        for (id in ids) {
            if (shown >= 3) break
            if (GeofencePrefs.recentlyNotified(ctx, id)) continue
            val cached = GeofencePrefs.cached(ctx, id)
            val fresh = try { repo.listing(id) } catch (e: Exception) { null }
            val name = fresh?.name ?: cached?.name ?: continue
            val slots = fresh?.totalAvailableSlots ?: cached?.availableSlots ?: 0
            if (slots <= 0) continue // fully occupied: never notify
            val price = fresh?.rooms?.minOfOrNull { it.monthlyPrice } ?: cached?.monthlyPrice
            if (Notifier.show(ctx, id, name, price, slots)) {
                GeofencePrefs.markNotified(ctx, id)
                shown++
            }
        }
    }
}
