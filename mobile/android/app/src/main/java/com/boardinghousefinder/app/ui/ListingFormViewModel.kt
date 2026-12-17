package com.boardinghousefinder.app.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boardinghousefinder.app.Container
import com.boardinghousefinder.app.data.AmenityItem
import com.boardinghousefinder.app.data.ApiException
import com.boardinghousefinder.app.data.PhotoUploader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class RoomForm(
    val key: Int,
    val id: String? = null,
    val roomType: String = "SINGLE",
    val label: String = "",
    val price: String = "",
    val slots: String = "1",
)

data class FormState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val uploading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val name: String = "",
    val description: String = "",
    val address: String = "",
    val city: String = "Cebu City",
    val lat: Double? = null,
    val lng: Double? = null,
    val houseRules: String = "",
    val radius: String = "300",
    val allAmenities: List<AmenityItem> = emptyList(),
    val amenityIds: Set<String> = emptySet(),
    val photos: List<String> = emptyList(),
    val rooms: List<RoomForm> = emptyList(),
    val removedRoomIds: List<String> = emptyList(),
    val status: String = "",
    val rejectionReason: String? = null,
    val listingId: String? = null,
    val finished: Boolean = false,
    val defaultLat: Double = 10.3407,
    val defaultLng: Double = 123.9114,
)

val ROOM_TYPES = listOf("SINGLE", "DOUBLE", "SHARED", "BEDSPACE", "STUDIO")

class ListingFormViewModel : ViewModel() {
    private val staff = Container.staff
    private val _state = MutableStateFlow(FormState())
    val state: StateFlow<FormState> = _state.asStateFlow()
    private var started = false
    private var nextKey = 1

    fun start(listingId: String?) {
        if (started) return
        started = true
        viewModelScope.launch {
            try {
                val amenities = try { staff.amenities() } catch (e: Exception) { emptyList() }
                _state.update { it.copy(allAmenities = amenities) }
                try {
                    val campus = staff.campuses().let { list -> list.firstOrNull { it.id == "uc-banilad" } ?: list.firstOrNull() }
                    if (campus != null) _state.update { it.copy(defaultLat = campus.latitude, defaultLng = campus.longitude) }
                } catch (e: Exception) {
                    // keep the Cebu default
                }
                if (listingId != null) apply(staff.landlordListing(listingId))
                else _state.update { it.copy(loading = false, rooms = listOf(RoomForm(nextKey++))) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = describe(e)) }
            }
        }
    }

    private fun apply(o: JSONObject) {
        val rooms = o.optJSONArray("rooms") ?: JSONArray()
        val roomForms = (0 until rooms.length()).map { i ->
            val r = rooms.getJSONObject(i)
            RoomForm(nextKey++, r.getString("id"), r.optString("roomType", "SINGLE"), r.optString("label"), trimPrice(r.optDouble("monthlyPrice")), r.optInt("totalSlots", 1).toString())
        }
        val photos = o.optJSONArray("photos")
        val amenities = o.optJSONArray("amenities")
        _state.update {
            it.copy(
                loading = false,
                listingId = o.optString("id"),
                name = o.optString("name"),
                description = if (o.isNull("description")) "" else o.optString("description"),
                address = o.optString("addressLine"),
                city = o.optString("city"),
                lat = o.optDouble("latitude"),
                lng = o.optDouble("longitude"),
                houseRules = if (o.isNull("houseRules")) "" else o.optString("houseRules"),
                radius = o.optInt("geofenceRadiusM", 300).toString(),
                amenityIds = (0 until (amenities?.length() ?: 0)).map { i -> amenities!!.getJSONObject(i).getString("id") }.toSet(),
                photos = (0 until (photos?.length() ?: 0)).map { i -> photos!!.getString(i) },
                rooms = roomForms,
                removedRoomIds = emptyList(),
                status = o.optString("status"),
                rejectionReason = if (o.isNull("rejectionReason")) null else o.optString("rejectionReason"),
            )
        }
    }

    private fun trimPrice(v: Double): String = if (v == Math.floor(v)) v.toLong().toString() else v.toString()

    fun edit(block: (FormState) -> FormState) = _state.update(block)

    fun toggleAmenity(id: String) = _state.update { it.copy(amenityIds = if (id in it.amenityIds) it.amenityIds - id else it.amenityIds + id) }
    /** Adds a photo by its https link (no gallery needed). */
    fun addPhotoLink(link: String) {
        val url = link.trim()
        when {
            !url.startsWith("https://") || url.contains(' ') -> _state.update { it.copy(error = "The link must start with https:// and have no spaces.", message = null) }
            _state.value.photos.size >= 10 -> _state.update { it.copy(error = "A listing can have at most 10 photos.", message = null) }
            url in _state.value.photos -> _state.update { it.copy(error = "That photo is already added.", message = null) }
            else -> _state.update { it.copy(photos = it.photos + url, error = null) }
        }
    }

    fun removePhoto(index: Int) = _state.update { it.copy(photos = it.photos.filterIndexed { i, _ -> i != index }) }
    fun addRoom() = _state.update { it.copy(rooms = it.rooms + RoomForm(nextKey++)) }
    fun updateRoom(key: Int, block: (RoomForm) -> RoomForm) = _state.update { s -> s.copy(rooms = s.rooms.map { if (it.key == key) block(it) else it }) }
    fun removeRoom(key: Int) = _state.update { s ->
        val gone = s.rooms.firstOrNull { it.key == key }
        s.copy(rooms = s.rooms.filter { it.key != key }, removedRoomIds = if (gone?.id != null) s.removedRoomIds + gone.id else s.removedRoomIds)
    }

    fun addPhotos(resolver: ContentResolver, uris: List<Uri>) {
        if (uris.isEmpty()) return
        _state.update { it.copy(uploading = true, error = null, message = null) }
        viewModelScope.launch {
            for (uri in uris) {
                if (_state.value.photos.size >= 10) {
                    _state.update { it.copy(error = "A listing can have at most 10 photos.") }
                    break
                }
                try {
                    val url = PhotoUploader.upload(resolver, uri)
                    _state.update { it.copy(photos = it.photos + url) }
                } catch (e: Exception) {
                    _state.update { it.copy(error = describe(e)) }
                    break
                }
            }
            _state.update { it.copy(uploading = false) }
        }
    }

    /** Saves the listing and its rooms. With submit = true it is also sent to the administrators for approval. */
    fun save(submit: Boolean) {
        val s = _state.value
        val problem = validate(s) ?: if (submit) submitProblem(s) else null
        if (problem != null) {
            _state.update { it.copy(error = problem, message = null) }
            return
        }
        _state.update { it.copy(saving = true, error = null, message = null) }
        viewModelScope.launch {
            var id: String? = s.listingId
            try {
                val request = JSONObject()
                    .put("name", s.name.trim())
                    .put("description", s.description.trim())
                    .put("addressLine", s.address.trim())
                    .put("city", s.city.trim())
                    .put("latitude", s.lat)
                    .put("longitude", s.lng)
                    .put("houseRules", s.houseRules.trim())
                    .put("amenityIds", JSONArray(s.amenityIds.toList()))
                    .put("photoUrls", JSONArray(s.photos))
                    .put("geofenceRadiusM", s.radius.trim().toInt())
                val lid = staff.saveListing(id, request)
                id = lid
                _state.update { it.copy(listingId = lid) }
                for (roomId in s.removedRoomIds) staff.deleteRoom(lid, roomId)
                for (r in s.rooms) {
                    val body = JSONObject().put("roomType", r.roomType).put("label", r.label.trim())
                        .put("monthlyPrice", r.price.trim().toDouble()).put("totalSlots", r.slots.trim().toInt())
                    if (r.id == null) staff.addRoom(lid, body) else staff.updateRoom(lid, r.id, body)
                }
                // reload so the rooms get their server ids (a retry will not create duplicates)
                apply(staff.landlordListing(lid))
                if (submit) {
                    staff.submitListing(lid)
                    _state.update { it.copy(saving = false, finished = true) }
                } else {
                    _state.update { it.copy(saving = false, message = "Draft saved.") }
                }
            } catch (e: Exception) {
                val saved = if (id != null && id != s.listingId) " Your changes so far were saved as a draft." else ""
                _state.update { it.copy(saving = false, error = describe(e) + saved) }
            }
        }
    }

    /** Extra rules that only apply when sending the listing for approval (the server checks them too). */
    private fun submitProblem(s: FormState): String? {
        if (s.photos.size < 3) return "Add at least 3 photos before submitting (you have ${s.photos.size})."
        if (s.rooms.isEmpty()) return "Add at least one room before submitting."
        return null
    }

    private fun validate(s: FormState): String? {
        if (s.name.isBlank()) return "Enter the boarding house name."
        if (s.address.isBlank()) return "Enter the street address."
        if (s.city.isBlank()) return "Enter the city."
        if (s.lat == null || s.lng == null) return "Pick the location on the map."
        val radius = s.radius.trim().toIntOrNull()
        if (radius == null || radius < 50 || radius > 5000) return "Notification radius must be between 50 and 5000 metres."
        for ((i, r) in s.rooms.withIndex()) {
            val n = i + 1
            if (r.label.isBlank()) return "Room $n: enter a name (for example \"Room A\")."
            val price = r.price.trim().toDoubleOrNull()
            if (price == null || price <= 0) return "Room $n: enter a monthly price above 0."
            val slots = r.slots.trim().toIntOrNull()
            if (slots == null || slots < 1 || slots > 200) return "Room $n: slots must be between 1 and 200."
        }
        return null
    }

    private fun describe(e: Exception): String =
        if (e is ApiException) e.message ?: "Something went wrong." else "Something went wrong (${e.javaClass.simpleName}: ${e.message})."
}
