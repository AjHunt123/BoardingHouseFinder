package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/** A student's request to reserve a slot in one room type: Firestore collection "reservations". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reservation {
    private String id;
    private String studentId;
    private String studentName;
    private String studentContactNumber;
    private String landlordId;
    private String boardingHouseId;
    private String boardingHouseName;
    private String roomId;
    private String roomLabel;
    /** Price when the request was made (a later price change does not alter it). */
    private double monthlyPrice;
    private ReservationStatus status;
    private LocalDate moveInDate;
    private String message;
    private String decisionNote;
    private Instant decidedAt;
    private Instant createdAt;
    private Instant updatedAt;

    /** One student can have only one PENDING/APPROVED reservation per room: this key is locked while it is active. */
    public String activeKey() {
        return studentId + "_" + roomId;
    }
}
