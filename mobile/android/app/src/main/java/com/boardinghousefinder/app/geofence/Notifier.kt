package com.boardinghousefinder.app.geofence

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Notification
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.boardinghousefinder.app.MainActivity
import java.util.Locale

object Notifier {
    private const val CHANNEL = "nearby_listings"

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(ctx: Context) {
        val manager = ctx.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Nearby boarding houses", NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    /** Returns false when notifications are not allowed. listingId == null shows a plain test message. */
    fun show(ctx: Context, listingId: String?, name: String, price: Double?, slots: Int): Boolean {
        if (!canNotify(ctx)) return false
        ensureChannel(ctx)
        val text = if (listingId == null) "Nearby alerts are working." else {
            val p = if (price == null) "" else "from ₱" + String.format(Locale.US, "%,.0f", price) + " / month, "
            "You are near this boarding house: $p$slots free slot(s)."
        }
        val open = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (listingId != null) putExtra("listingId", listingId)
        }
        val pending = PendingIntent.getActivity(ctx, (listingId ?: "test").hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(if (listingId == null) "Test notification" else name)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify((listingId ?: "test").hashCode(), notification)
        return true
    }
}
