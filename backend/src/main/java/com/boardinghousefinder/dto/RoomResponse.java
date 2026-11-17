package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.RoomType;

public record RoomResponse(String id, RoomType roomType, String label, double monthlyPrice,
                           int totalSlots, int availableSlots) {
}
