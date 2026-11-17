package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.model.Notification;
import com.boardinghousefinder.model.NotificationType;
import com.boardinghousefinder.model.Reservation;

import java.time.Instant;

/** Builds the notifications sent when a reservation changes. */
final class ReservationNotices {

    private ReservationNotices() {
    }

    static Notification newRequest(Reservation r, Instant now) {
        return build(r.getLandlordId(), NotificationType.NEW_RESERVATION_REQUEST, "New reservation request",
                r.getStudentName() + " asked to reserve " + r.getRoomLabel() + " at " + r.getBoardingHouseName() + ".",
                r, now);
    }

    static Notification approved(Reservation r, Instant now) {
        return build(r.getStudentId(), NotificationType.RESERVATION_APPROVED, "Reservation approved",
                "Your request for " + r.getRoomLabel() + " at " + r.getBoardingHouseName() + " was approved.", r, now);
    }

    static Notification declined(Reservation r, Instant now) {
        String note = r.getDecisionNote() == null ? "" : " Reason: " + r.getDecisionNote();
        return build(r.getStudentId(), NotificationType.RESERVATION_DECLINED, "Reservation declined",
                "Your request for " + r.getRoomLabel() + " at " + r.getBoardingHouseName() + " was declined." + note,
                r, now);
    }

    static Notification cancelledByStudent(Reservation r, Instant now) {
        return build(r.getLandlordId(), NotificationType.RESERVATION_CANCELLED, "Reservation cancelled",
                r.getStudentName() + " cancelled the reservation for " + r.getRoomLabel()
                        + " at " + r.getBoardingHouseName() + ".", r, now);
    }

    private static Notification build(String userId, NotificationType type, String title, String message,
                                      Reservation r, Instant now) {
        return Notification.builder().userId(userId).type(type).title(title).message(message)
                .referenceId(r.getId()).read(false).createdAt(now).build();
    }
}
