package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A room type inside a listing (stored inside the listing document so one read gets everything). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Room {
    private String id;
    private RoomType roomType;
    private String label;
    private double monthlyPrice;
    private int totalSlots;
    private int availableSlots;
}
