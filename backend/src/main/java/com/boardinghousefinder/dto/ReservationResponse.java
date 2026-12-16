package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.ReservationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.time.LocalDate;

/**
 * emailStatus (SENT / FAILED / SKIPPED) is only filled in the answer to approve and decline: it tells the landlord
 * whether the email copy reached the external email service. The in-app notification is always created.
 * studentName / studentContactNumber are only filled in the landlord's view (contact only once approved). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReservationResponse(String id, String boardingHouseId, String boardingHouseName,
                                  String roomId, String roomLabel, double monthlyPrice,
                                  ReservationStatus status, LocalDate moveInDate, String message,
                                  String decisionNote, String studentName, String studentContactNumber,
                                  Instant decidedAt, Instant createdAt,
                                  String emailStatus) {
}
