package com.boardinghousefinder.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Small helpers: org.json returns "null" text for missing values, so read them safely. */
internal fun JSONObject.str(name: String): String? = if (isNull(name)) null else optString(name).takeIf { it.isNotEmpty() }
internal fun JSONObject.dbl(name: String): Double? = if (isNull(name)) null else optDouble(name)
internal fun JSONObject.int(name: String): Int? = if (isNull(name)) null else optInt(name)

internal fun <T> JSONArray?.mapObjects(block: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return (0 until length()).map { block(getJSONObject(it)) }
}

internal fun JSONArray?.strings(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).map { getString(it) }
}

data class UserProfile(
    val uid: String,
    val email: String,
    val fullName: String,
    val contactNumber: String?,
    val role: String,
    val landlordVerificationStatus: String?,
) {
    companion object {
        fun from(o: JSONObject) = UserProfile(
            uid = o.getString("uid"),
            email = o.getString("email"),
            fullName = o.getString("fullName"),
            contactNumber = o.str("contactNumber"),
            role = o.getString("role"),
            landlordVerificationStatus = o.str("landlordVerificationStatus"),
        )
    }
}

data class Campus(val id: String, val name: String, val latitude: Double, val longitude: Double) {
    companion object {
        fun from(o: JSONObject) = Campus(o.getString("id"), o.getString("name"), o.getDouble("latitude"), o.getDouble("longitude"))
    }
}

data class DemoAccount(val label: String, val email: String, val password: String, val role: String) {
    companion object {
        fun from(o: JSONObject) = DemoAccount(o.getString("label"), o.getString("email"), o.getString("password"), o.getString("role"))
    }
}

data class ListingSummary(
    val id: String,
    val name: String,
    val addressLine: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val minPrice: Double?,
    val totalAvailableSlots: Int,
    val avgRating: Double,
    val reviewCount: Int,
    val coverPhoto: String?,
    val distanceToCampusM: Int?,
    val travelTimeMinutes: Int?,
) {
    companion object {
        fun from(o: JSONObject) = ListingSummary(
            id = o.getString("id"),
            name = o.getString("name"),
            addressLine = o.optString("addressLine"),
            city = o.optString("city"),
            latitude = o.optDouble("latitude"),
            longitude = o.optDouble("longitude"),
            minPrice = o.dbl("minPrice"),
            totalAvailableSlots = o.optInt("totalAvailableSlots"),
            avgRating = o.optDouble("avgRating", 0.0),
            reviewCount = o.optInt("reviewCount"),
            coverPhoto = o.str("coverPhoto"),
            distanceToCampusM = o.int("distanceToCampusM"),
            travelTimeMinutes = o.int("travelTimeMinutes"),
        )
    }
}

data class ListingPage(val items: List<ListingSummary>, val page: Int, val totalPages: Int, val totalItems: Int) {
    val hasMore: Boolean get() = page + 1 < totalPages
}

data class Room(val id: String, val roomType: String, val label: String, val monthlyPrice: Double, val totalSlots: Int, val availableSlots: Int) {
    companion object {
        fun from(o: JSONObject) = Room(
            o.getString("id"), o.optString("roomType"), o.optString("label"),
            o.optDouble("monthlyPrice"), o.optInt("totalSlots"), o.optInt("availableSlots"),
        )
    }
}

data class CampusDistance(val campusName: String, val distanceMeters: Int, val travelTimeMinutes: Int) {
    companion object {
        fun from(o: JSONObject) = CampusDistance(o.optString("campusName"), o.optInt("distanceMeters"), o.optInt("travelTimeMinutes"))
    }
}

data class ListingDetail(
    val id: String,
    val name: String,
    val description: String?,
    val addressLine: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val houseRules: String?,
    val photos: List<String>,
    val amenities: List<String>,
    val geofenceRadiusM: Int,
    val avgRating: Double,
    val reviewCount: Int,
    val totalAvailableSlots: Int,
    val rooms: List<Room>,
    val campusDistances: List<CampusDistance>,
) {
    companion object {
        fun from(o: JSONObject) = ListingDetail(
            id = o.getString("id"),
            name = o.getString("name"),
            description = o.str("description"),
            addressLine = o.optString("addressLine"),
            city = o.optString("city"),
            latitude = o.optDouble("latitude"),
            longitude = o.optDouble("longitude"),
            houseRules = o.str("houseRules"),
            photos = o.optJSONArray("photos").strings(),
            amenities = o.optJSONArray("amenities").mapObjects { it.optString("name") },
            geofenceRadiusM = o.optInt("geofenceRadiusM", 300),
            avgRating = o.optDouble("avgRating", 0.0),
            reviewCount = o.optInt("reviewCount"),
            totalAvailableSlots = o.optInt("totalAvailableSlots"),
            rooms = o.optJSONArray("rooms").mapObjects { Room.from(it) },
            campusDistances = o.optJSONArray("campusDistances").mapObjects { CampusDistance.from(it) },
        )
    }
}

data class Review(val id: String, val authorName: String, val rating: Int, val reviewText: String?, val createdAt: String?) {
    companion object {
        fun from(o: JSONObject) = Review(o.getString("id"), o.optString("authorName"), o.optInt("rating"), o.str("reviewText"), o.str("createdAt"))
    }
}

data class Reservation(
    val id: String,
    val boardingHouseId: String,
    val boardingHouseName: String,
    val roomLabel: String,
    val monthlyPrice: Double,
    val status: String,
    val moveInDate: String?,
    val message: String?,
    val decisionNote: String?,
    val createdAt: String?,
) {
    companion object {
        fun from(o: JSONObject) = Reservation(
            id = o.getString("id"),
            boardingHouseId = o.optString("boardingHouseId"),
            boardingHouseName = o.optString("boardingHouseName"),
            roomLabel = o.optString("roomLabel"),
            monthlyPrice = o.optDouble("monthlyPrice"),
            status = o.optString("status"),
            moveInDate = o.str("moveInDate"),
            message = o.str("message"),
            decisionNote = o.str("decisionNote"),
            createdAt = o.str("createdAt"),
        )
    }
}

/** What the search form can set (same options as the web app). */
data class ListingFilters(
    val q: String = "",
    val maxPrice: String = "",
    val roomType: String = "",
    val sort: String = "NEWEST",
)

/** A nearby approved listing with free rooms, from GET /api/listings/nearby. */
data class NearbyListing(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val distanceM: Int,
    val monthlyPrice: Double?,
    val availableSlots: Int,
    val geofenceRadiusM: Int,
) {
    companion object {
        fun from(o: JSONObject) = NearbyListing(
            id = o.getString("boardingHouseId"),
            name = o.getString("name"),
            latitude = o.getDouble("latitude"),
            longitude = o.getDouble("longitude"),
            distanceM = o.optInt("distanceInMeters"),
            monthlyPrice = o.dbl("monthlyPrice"),
            availableSlots = o.optInt("availableSlots"),
            geofenceRadiusM = o.optInt("geofenceRadiusM", 300),
        )
    }
}
