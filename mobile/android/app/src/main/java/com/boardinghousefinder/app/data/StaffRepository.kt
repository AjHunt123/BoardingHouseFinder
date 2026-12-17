package com.boardinghousefinder.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/** A button on a card. If reasonKey is set, the user is asked for a reason first and it is sent under that JSON key. */
data class Action(
    val label: String,
    val path: String,
    val body: Map<String, String> = emptyMap(),
    val reasonKey: String? = null,
    val reasonRequired: Boolean = true,
)

data class AmenityItem(val id: String, val name: String, val icon: String)

/** One card in a landlord/admin list. */
data class Row(
    val id: String,
    val title: String,
    val lines: List<String>,
    val status: String = "",
    val actions: List<Action> = emptyList(),
)

private fun money(v: Double): String = "₱" + String.format(Locale.US, "%,.0f", v)
private fun JSONObject.counts(name: String): String {
    val o = optJSONObject(name) ?: return "none"
    if (o.length() == 0) return "none"
    return o.keys().asSequence().sorted().joinToString(", ") { "$it: ${o.optInt(it)}" }
}

/** Landlord and admin calls. The server decides who may do what; these only show and send. */
class StaffRepository(private val api: ApiClient) {

    private suspend fun list(path: String, query: Map<String, String> = emptyMap()): JSONArray = JSONArray(api.call("GET", path, query))

    /** Sends the action. Returns an extra sentence about the email copy when the server reports one (approve / decline). */
    suspend fun act(action: Action, reason: String?): String {
        val body = JSONObject()
        action.body.forEach { (k, v) -> body.put(k, v) }
        if (action.reasonKey != null && !reason.isNullOrBlank()) body.put(action.reasonKey, reason.trim())
        val reply = api.call("POST", action.path, body = body)
        val emailStatus = try { JSONObject(reply).optString("emailStatus") } catch (e: Exception) { "" }
        return when (emailStatus) {
            "SENT" -> " An email was sent to the student."
            "FAILED" -> " The email service is not responding, so no email was sent, but the student still got the in-app notification."
            else -> ""
        }
    }

    // ---------------------------------------------------------------- landlord

    suspend fun landlordOverview(): List<Row> {
        val o = api.getObject("/api/landlord/stats")
        return listOf(
            Row("listings", "My listings", listOf(o.counts("listingsByStatus"))),
            Row("reservations", "Reservation requests", listOf(o.counts("reservationsByStatus"))),
            Row("slots", "Room slots", listOf("${o.optInt("availableSlots")} free of ${o.optInt("totalSlots")}")),
            Row("rating", "Reviews", listOf("Average ${String.format(Locale.US, "%.1f", o.optDouble("averageRating"))} from ${o.optInt("totalReviews")} review(s)")),
        )
    }

    suspend fun landlordListings(): List<Row> = list("/api/landlord/listings").mapObjects { o ->
        val status = o.optString("status")
        val id = o.getString("id")
        val lines = mutableListOf("${o.optString("addressLine")}, ${o.optString("city")}")
        lines += (if (o.isNull("minPrice")) "No rooms yet" else "From ${money(o.optDouble("minPrice"))} / month") +
            "  ·  ${o.optInt("totalAvailableSlots")} free slot(s)  ·  ${o.optJSONArray("photos")?.length() ?: 0} photo(s)"
        o.str("rejectionReason")?.let { lines += "Reason: $it" }
        val actions = mutableListOf<Action>()
        if (status == "DRAFT" || status == "REJECTED") actions += Action("Submit for approval", "/api/landlord/listings/$id/submit")
        if (status != "ARCHIVED") actions += Action("Archive", "/api/landlord/listings/$id/archive")
        Row(id, o.optString("name"), lines, status, actions)
    }

    suspend fun landlordRequests(status: String): List<Row> =
        list("/api/landlord/reservations", mapOf("status" to status)).mapObjects { o ->
            val id = o.getString("id")
            val st = o.optString("status")
            val lines = mutableListOf("${o.optString("boardingHouseName")} · ${o.optString("roomLabel")} · ${money(o.optDouble("monthlyPrice"))}")
            o.str("moveInDate")?.let { lines += "Move-in: ${it.take(10)}" }
            o.str("message")?.let { lines += "Message: $it" }
            o.str("studentContactNumber")?.let { lines += "Contact: $it" }
            o.str("decisionNote")?.let { lines += "Note: $it" }
            val actions = when (st) {
                "PENDING" -> listOf(
                    Action("Approve", "/api/landlord/reservations/$id/approve"),
                    Action("Decline", "/api/landlord/reservations/$id/decline", reasonKey = "note", reasonRequired = false),
                )
                "APPROVED" -> listOf(Action("Mark completed", "/api/landlord/reservations/$id/complete"))
                else -> emptyList()
            }
            Row(id, o.str("studentName") ?: "Student", lines, st, actions)
        }

    suspend fun landlordVerification(): List<Row> {
        val o = try {
            api.getObject("/api/landlord/verification")
        } catch (e: ApiException) {
            if (e.status == 404) return listOf(Row("none", "Not submitted yet", listOf("Send a picture of your ID below. An administrator will review it."), "NONE"))
            throw e
        }
        val lines = mutableListOf<String>()
        o.str("remarks")?.let { lines += "Admin remarks: $it" }
        o.str("notes")?.let { lines += "Your notes: $it" }
        if (o.optString("status") == "REJECTED") lines += "Send new pictures below."
        if (o.optString("status") == "PENDING") lines += "Waiting for an administrator."
        if (o.optString("status") == "VERIFIED") lines += "You can submit listings for approval."
        return listOf(Row("v", "Verification", lines, o.optString("status")))
    }

    /** Sends the landlord's ID (and optional proof of ownership) pictures for an administrator to review. */
    suspend fun submitVerification(idUrl: String, ownershipUrl: String?, notes: String?) {
        val body = JSONObject().put("idDocumentUrl", idUrl)
        if (!ownershipUrl.isNullOrBlank()) body.put("ownershipDocumentUrl", ownershipUrl)
        if (!notes.isNullOrBlank()) body.put("notes", notes.trim())
        api.call("POST", "/api/landlord/verification", body = body)
    }

    // ---------------------------------------------------------------- admin

    suspend fun adminOverview(): List<Row> {
        val o = api.getObject("/api/admin/dashboard")
        return listOf(
            Row("users", "Users", listOf("By role: ${o.counts("usersByRole")}", "By status: ${o.counts("usersByStatus")}")),
            Row("listings", "Listings", listOf(o.counts("listingsByStatus"))),
            Row("reservations", "Reservations", listOf(o.counts("reservationsByStatus"))),
            Row("reports", "Reports", listOf(o.counts("reportsByStatus"))),
            Row("reviews", "Reviews", listOf(o.counts("reviewsByStatus"))),
            Row("pending", "Landlords waiting for verification", listOf("${o.optInt("pendingLandlordVerifications")}")),
        )
    }

    suspend fun adminListings(status: String): List<Row> =
        list("/api/admin/listings", mapOf("status" to status)).mapObjects { o ->
            val id = o.getString("id")
            val st = o.optString("status")
            val lines = mutableListOf("${o.optString("addressLine")}, ${o.optString("city")}")
            lines += (if (o.isNull("minPrice")) "No rooms" else "From ${money(o.optDouble("minPrice"))}") +
                "  ·  ${o.optJSONArray("rooms")?.length() ?: 0} room(s)  ·  ${o.optJSONArray("photos")?.length() ?: 0} photo(s)"
            o.str("description")?.let { lines += it.take(160) }
            o.str("rejectionReason")?.let { lines += "Reason: $it" }
            val actions = when (st) {
                "PENDING" -> listOf(
                    Action("Approve", "/api/admin/listings/$id/approve"),
                    Action("Reject", "/api/admin/listings/$id/reject", reasonKey = "reason"),
                )
                "APPROVED" -> listOf(Action("Suspend", "/api/admin/listings/$id/suspend", reasonKey = "reason"))
                "SUSPENDED" -> listOf(Action("Reinstate", "/api/admin/listings/$id/reinstate"))
                else -> emptyList()
            }
            Row(id, o.optString("name"), lines, st, actions)
        }

    suspend fun adminLandlords(status: String): List<Row> =
        list("/api/admin/landlords", mapOf("status" to status)).mapObjects { o ->
            val uid = o.getString("landlordId")
            val st = o.optString("status")
            val lines = mutableListOf(o.optString("landlordEmail"))
            o.str("idDocumentUrl")?.let { lines += "ID: $it" }
            o.str("ownershipDocumentUrl")?.let { lines += "Ownership: $it" }
            o.str("notes")?.let { lines += "Notes: $it" }
            o.str("remarks")?.let { lines += "Remarks: $it" }
            val actions = if (st == "PENDING") listOf(
                Action("Verify", "/api/admin/landlords/$uid/verify"),
                Action("Reject", "/api/admin/landlords/$uid/reject", reasonKey = "reason"),
            ) else emptyList()
            Row(o.getString("id"), o.str("landlordName") ?: "Landlord", lines, st, actions)
        }

    suspend fun adminReports(status: String): List<Row> =
        list("/api/admin/reports", mapOf("status" to status)).mapObjects { o ->
            val id = o.getString("id")
            val type = o.optString("targetType")
            val lines = mutableListOf("${type.lowercase()}: ${o.optString("reason")}")
            o.str("details")?.let { lines += it }
            o.str("reporterName")?.let { lines += "Reported by $it" }
            o.str("resolutionNote")?.let { lines += "Resolution: $it" }
            val path = "/api/admin/reports/$id/resolve"
            val actions = if (o.optString("status") == "OPEN") {
                val a = mutableListOf(Action("Dismiss", path, mapOf("action" to "DISMISS"), reasonKey = "note", reasonRequired = false))
                if (type == "REVIEW") a += Action("Hide review", path, mapOf("action" to "HIDE_REVIEW"), reasonKey = "note", reasonRequired = false)
                if (type == "LISTING") a += Action("Suspend listing", path, mapOf("action" to "SUSPEND_LISTING"), reasonKey = "note", reasonRequired = false)
                a
            } else emptyList()
            Row(id, o.str("targetLabel") ?: "Report", lines, o.optString("status"), actions)
        }

    suspend fun adminUsers(role: String): List<Row> =
        list("/api/admin/users", mapOf("role" to role)).mapObjects { o ->
            val uid = o.getString("uid")
            val st = o.optString("accountStatus")
            val r = o.optString("role")
            val lines = mutableListOf(o.optString("email"), r.lowercase().replaceFirstChar { it.uppercase() })
            o.str("statusNote")?.let { lines += "Note: $it" }
            val actions = when {
                r == "ADMIN" -> emptyList()
                st == "ACTIVE" -> listOf(Action("Suspend", "/api/admin/users/$uid/suspend", reasonKey = "reason"))
                else -> listOf(Action("Reactivate", "/api/admin/users/$uid/reactivate"))
            }
            Row(uid, o.optString("fullName"), lines, st, actions)
        }

    /** filter: ONLINE (who is online now), ALL (every user with online/offline), FEED (recent actions). */
    suspend fun adminActivity(filter: String): List<Row> {
        if (filter == "FEED") {
            return list("/api/admin/activity", mapOf("limit" to "100")).mapObjects { o ->
                Row(o.getString("id"), o.optString("action"), listOf(o.str("email") ?: o.optString("uid"), o.str("timestamp") ?: ""))
            }
        }
        return list("/api/admin/presence", if (filter == "ONLINE") mapOf("onlineOnly" to "true") else emptyMap()).mapObjects { o ->
            val online = o.optBoolean("online")
            val role = o.optString("role").lowercase().replaceFirstChar { it.uppercase() }
            val lines = mutableListOf(o.optString("email") + " · " + role)
            lines += if (online) "Active now" else "Last seen: " + (o.str("lastSeen") ?: "never")
            o.str("lastLoginAt")?.let { lines += "Last login: $it" }
            Row(o.getString("uid"), o.optString("fullName"), lines, if (online) "ONLINE" else "OFFLINE")
        }
    }

    // ---------------------------------------------------------------- landlord listing form

    suspend fun amenities(): List<AmenityItem> = list("/api/amenities").mapObjects { AmenityItem(it.getString("id"), it.optString("name"), it.optString("icon")) }

    suspend fun landlordListing(id: String): JSONObject = api.getObject("/api/landlord/listings/$id")

    /** Creates (id == null) or updates a listing; returns its id. */
    suspend fun saveListing(id: String?, request: JSONObject): String {
        val text = if (id == null) api.call("POST", "/api/landlord/listings", body = request)
        else api.call("PUT", "/api/landlord/listings/$id", body = request)
        return JSONObject(text).getString("id")
    }

    suspend fun addRoom(listingId: String, room: JSONObject) { api.call("POST", "/api/landlord/listings/$listingId/rooms", body = room) }
    suspend fun updateRoom(listingId: String, roomId: String, room: JSONObject) { api.call("PUT", "/api/landlord/listings/$listingId/rooms/$roomId", body = room) }
    suspend fun deleteRoom(listingId: String, roomId: String) { api.call("DELETE", "/api/landlord/listings/$listingId/rooms/$roomId") }
    suspend fun submitListing(listingId: String) { api.call("POST", "/api/landlord/listings/$listingId/submit", body = JSONObject()) }
    suspend fun campuses(): List<Campus> = JSONArray(api.call("GET", "/api/campuses")).mapObjects { Campus.from(it) }
}
