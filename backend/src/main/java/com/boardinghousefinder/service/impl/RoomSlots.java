package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.Room;

import java.time.Instant;

/** Changes the free slots of one room and keeps the listing totals in step. */
final class RoomSlots {

    private RoomSlots() {
    }

    static Room find(BoardingHouse listing, String roomId) {
        return listing.getRooms().stream().filter(r -> r.getId().equals(roomId)).findFirst().orElse(null);
    }

    /** delta = -1 takes a slot, +1 gives one back. Never goes below 0 or above the room's total. */
    static void change(BoardingHouse listing, String roomId, int delta, Instant now) {
        Room room = find(listing, roomId);
        if (room == null) {
            return;
        }
        int updated = Math.max(0, Math.min(room.getTotalSlots(), room.getAvailableSlots() + delta));
        room.setAvailableSlots(updated);
        listing.recalculateSummary();
        listing.setUpdatedAt(now);
    }
}
