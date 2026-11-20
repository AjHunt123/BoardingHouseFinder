package com.boardinghousefinder.app.geofence

import android.content.Context
import com.boardinghousefinder.app.data.NearbyListing
import org.json.JSONArray
import org.json.JSONObject

/** Small on-phone settings for nearby alerts. Nothing here is sent anywhere. */
object GeofencePrefs {
    private const val FILE = "bhf_geofence"
    private const val COOLDOWN_MS = 24L * 60 * 60 * 1000

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun enabled(ctx: Context): Boolean = prefs(ctx).getBoolean("enabled", false)
    fun setEnabled(ctx: Context, value: Boolean) = prefs(ctx).edit().putBoolean("enabled", value).apply()

    /** The geofenced listings (so a notification can still be written when the phone is offline). */
    fun saveCache(ctx: Context, items: List<NearbyListing>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("price", it.monthlyPrice ?: JSONObject.NULL)
                .put("slots", it.availableSlots).put("radius", it.geofenceRadiusM))
        }
        prefs(ctx).edit().putString("cache", arr.toString()).apply()
    }

    fun cached(ctx: Context, id: String): NearbyListing? {
        val arr = try { JSONArray(prefs(ctx).getString("cache", "[]")) } catch (e: Exception) { return null }
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.getString("id") == id) {
                return NearbyListing(id, o.getString("name"), 0.0, 0.0, 0, if (o.isNull("price")) null else o.getDouble("price"), o.getInt("slots"), o.getInt("radius"))
            }
        }
        return null
    }

    fun cachedCount(ctx: Context): Int = try { JSONArray(prefs(ctx).getString("cache", "[]")).length() } catch (e: Exception) { 0 }

    /** True when this listing already produced a notification during the last 24 hours (no repeats). */
    fun recentlyNotified(ctx: Context, id: String): Boolean {
        val map = try { JSONObject(prefs(ctx).getString("notified", "{}")) } catch (e: Exception) { return false }
        return System.currentTimeMillis() - map.optLong(id, 0L) < COOLDOWN_MS
    }

    fun markNotified(ctx: Context, id: String) {
        val map = try { JSONObject(prefs(ctx).getString("notified", "{}")) } catch (e: Exception) { JSONObject() }
        map.put(id, System.currentTimeMillis())
        prefs(ctx).edit().putString("notified", map.toString()).apply()
    }

    fun clearAll(ctx: Context) = prefs(ctx).edit().clear().apply()
}
