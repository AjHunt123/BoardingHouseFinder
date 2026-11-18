package com.boardinghousefinder.dto;

import java.time.Instant;
import java.util.Map;

public record AdminDashboardResponse(Map<String, Integer> usersByRole, Map<String, Integer> usersByStatus,
                                     Map<String, Integer> listingsByStatus,
                                     Map<String, Integer> reservationsByStatus,
                                     Map<String, Integer> reportsByStatus,
                                     Map<String, Integer> reviewsByStatus,
                                     int pendingLandlordVerifications, Instant generatedAt) {
}
