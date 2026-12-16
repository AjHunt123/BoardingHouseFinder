package com.boardinghousefinder.mapper;

import com.boardinghousefinder.dto.ReservationResponse;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {

    /** The student's own view: no student details needed. */
    public ReservationResponse forStudent(Reservation r) {
        return build(r, null, null, null);
    }

    /** The landlord's view: the student's name always, the contact number only once approved. */
    public ReservationResponse forLandlord(Reservation r) {
        return forLandlord(r, null);
    }

    /** Same, plus whether the email copy of the decision was sent (shown to the landlord after approve/decline). */
    public ReservationResponse forLandlord(Reservation r, String emailStatus) {
        boolean shareContact = r.getStatus() == ReservationStatus.APPROVED
                || r.getStatus() == ReservationStatus.COMPLETED;
        return build(r, r.getStudentName(), shareContact ? r.getStudentContactNumber() : null, emailStatus);
    }

    private ReservationResponse build(Reservation r, String studentName, String contact, String emailStatus) {
        return new ReservationResponse(r.getId(), r.getBoardingHouseId(), r.getBoardingHouseName(),
                r.getRoomId(), r.getRoomLabel(), r.getMonthlyPrice(), r.getStatus(), r.getMoveInDate(),
                r.getMessage(), r.getDecisionNote(), studentName, contact, r.getDecidedAt(), r.getCreatedAt(), emailStatus);
    }
}
