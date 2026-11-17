package com.boardinghousefinder.dto;

import java.util.Map;

public record LandlordStatsResponse(Map<String, Integer> listingsByStatus,
                                    Map<String, Integer> reservationsByStatus,
                                    int totalSlots, int availableSlots,
                                    double averageRating, int totalReviews) {
}
