package com.boardinghousefinder.service;

import com.boardinghousefinder.model.ListingSort;
import com.boardinghousefinder.model.RoomType;

import java.util.List;

public record ListingSearchCriteria(String q, Double minPrice, Double maxPrice, RoomType roomType,
                                    List<String> amenityIds, String campusId, Integer maxDistanceM,
                                    Double minRating, ListingSort sort, int page, int size) {
}
