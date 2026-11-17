package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A school campus used as the reference point for distance: Firestore collection "campuses". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Campus {
    private String id;
    private String name;
    private String address;
    private double latitude;
    private double longitude;
}
