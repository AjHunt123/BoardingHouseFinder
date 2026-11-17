package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** An amenity a listing can offer: Firestore collection "amenities" (document ID is a short slug like "wifi"). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Amenity {
    private String id;
    private String name;
    private String icon;
}
