package com.boardinghousefinder.app.data

import org.json.JSONArray
import org.json.JSONObject

/** All the calls the screens need, one function each. The server decides every rule. */
class Repository(private val api: ApiClient) {
    val isConfigured: Boolean get() = api.isConfigured
    val hasSession: Boolean get() = api.hasStoredSession()

    suspend fun login(email: String, password: String): UserProfile {
        api.signIn(email, password)
        return try {
            me()
        } catch (e: ApiException) {
            api.logout()
            throw e
        }
    }

    suspend fun register(email: String, password: String, fullName: String, contact: String, role: String): UserProfile {
        val body = JSONObject().put("email", email.trim()).put("password", password).put("fullName", fullName.trim()).put("role", role)
        if (contact.isNotBlank()) body.put("contactNumber", contact.trim())
        api.call("POST", "/api/auth/register", body = body, auth = false)
        return login(email, password)
    }

    suspend fun me(): UserProfile = UserProfile.from(api.getObject("/api/users/me"))

    fun logout() = api.logout()

    /** Development-only list for the demo selector. An empty list when the server does not offer it. */
    suspend fun demoAccounts(): List<DemoAccount> = try {
        JSONArray(api.call("GET", "/api/dev/demo-accounts", auth = false)).mapObjects { DemoAccount.from(it) }
    } catch (e: Exception) {
        emptyList()
    }

    suspend fun campuses(): List<Campus> = JSONArray(api.call("GET", "/api/campuses")).mapObjects { Campus.from(it) }

    suspend fun listings(filters: ListingFilters, campusId: String?, page: Int, size: Int = 10): ListingPage {
        val query = mapOf(
            "q" to filters.q.trim(),
            "maxPrice" to filters.maxPrice.trim(),
            "roomType" to filters.roomType,
            "sort" to filters.sort,
            "campusId" to (campusId ?: ""),
            "page" to page.toString(),
            "size" to size.toString(),
        )
        val o = api.getObject("/api/listings", query)
        return ListingPage(
            items = o.optJSONArray("items").mapObjects { ListingSummary.from(it) },
            page = o.optInt("page"),
            totalPages = o.optInt("totalPages"),
            totalItems = o.optInt("totalItems"),
        )
    }

    suspend fun listing(id: String): ListingDetail = ListingDetail.from(api.getObject("/api/listings/$id"))

    suspend fun reviews(id: String): List<Review> = JSONArray(api.call("GET", "/api/listings/$id/reviews")).mapObjects { Review.from(it) }

    suspend fun saved(): List<ListingSummary> = JSONArray(api.call("GET", "/api/saved")).mapObjects { ListingSummary.from(it) }

    suspend fun setSaved(id: String, saved: Boolean) {
        api.call(if (saved) "PUT" else "DELETE", "/api/saved/$id")
    }

    suspend fun reserve(listingId: String, roomId: String, moveInDate: String, message: String) {
        val body = JSONObject().put("listingId", listingId).put("roomId", roomId)
        if (moveInDate.isNotBlank()) body.put("moveInDate", moveInDate.trim())
        if (message.isNotBlank()) body.put("message", message.trim())
        api.call("POST", "/api/reservations", body = body)
    }

    suspend fun myReservations(): List<Reservation> = JSONArray(api.call("GET", "/api/reservations/mine")).mapObjects { Reservation.from(it) }

    suspend fun cancelReservation(id: String) {
        api.call("POST", "/api/reservations/$id/cancel")
    }

    /** Approved listings with free rooms around a position. The server does not store the position. */
    suspend fun nearby(latitude: Double, longitude: Double, radiusM: Int): List<NearbyListing> =
        JSONArray(
            api.call("GET", "/api/listings/nearby", mapOf("latitude" to latitude.toString(), "longitude" to longitude.toString(), "radius" to radiusM.toString())),
        ).mapObjects { NearbyListing.from(it) }
}
