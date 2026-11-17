package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import com.google.cloud.firestore.DocumentSnapshot;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static com.boardinghousefinder.repository.firestore.FirestoreValues.num;
import static com.boardinghousefinder.repository.firestore.FirestoreValues.toInstant;
import static com.boardinghousefinder.repository.firestore.FirestoreValues.toTimestamp;

final class ReservationDocumentMapper {

    static final String COLLECTION = "reservations";
    static final String LOCK_COLLECTION = "activeReservations";

    private ReservationDocumentMapper() {
    }

    static Map<String, Object> toMap(Reservation r) {
        Map<String, Object> m = new HashMap<>();
        m.put("studentId", r.getStudentId());
        m.put("studentName", r.getStudentName());
        m.put("studentContactNumber", r.getStudentContactNumber());
        m.put("landlordId", r.getLandlordId());
        m.put("boardingHouseId", r.getBoardingHouseId());
        m.put("boardingHouseName", r.getBoardingHouseName());
        m.put("roomId", r.getRoomId());
        m.put("roomLabel", r.getRoomLabel());
        m.put("monthlyPrice", r.getMonthlyPrice());
        m.put("status", r.getStatus().name());
        m.put("moveInDate", r.getMoveInDate() == null ? null : r.getMoveInDate().toString());
        m.put("message", r.getMessage());
        m.put("decisionNote", r.getDecisionNote());
        m.put("decidedAt", toTimestamp(r.getDecidedAt()));
        m.put("createdAt", toTimestamp(r.getCreatedAt()));
        m.put("updatedAt", toTimestamp(r.getUpdatedAt()));
        return m;
    }

    static Reservation fromSnapshot(DocumentSnapshot s) {
        String moveIn = s.getString("moveInDate");
        return Reservation.builder()
                .id(s.getId())
                .studentId(s.getString("studentId"))
                .studentName(s.getString("studentName"))
                .studentContactNumber(s.getString("studentContactNumber"))
                .landlordId(s.getString("landlordId"))
                .boardingHouseId(s.getString("boardingHouseId"))
                .boardingHouseName(s.getString("boardingHouseName"))
                .roomId(s.getString("roomId"))
                .roomLabel(s.getString("roomLabel"))
                .monthlyPrice(num(s.get("monthlyPrice")).doubleValue())
                .status(ReservationStatus.valueOf(s.getString("status")))
                .moveInDate(moveIn == null ? null : LocalDate.parse(moveIn))
                .message(s.getString("message"))
                .decisionNote(s.getString("decisionNote"))
                .decidedAt(toInstant(s.getTimestamp("decidedAt")))
                .createdAt(toInstant(s.getTimestamp("createdAt")))
                .updatedAt(toInstant(s.getTimestamp("updatedAt")))
                .build();
    }
}
