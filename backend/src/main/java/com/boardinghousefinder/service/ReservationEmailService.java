package com.boardinghousefinder.service;

import com.boardinghousefinder.integration.email.EmailResult;
import com.boardinghousefinder.model.Reservation;

/**
 * Sends the email copy of a reservation notification through the external email system.
 * The in-app notification is always created separately, so these methods never throw: a failed
 * email is reported in the result and the reservation is not affected.
 */
public interface ReservationEmailService {

    /** Tells the landlord that a student asked for a room. */
    EmailResult notifyLandlordOfRequest(Reservation reservation);

    /** Tells the student the request was approved. */
    EmailResult notifyStudentApproved(Reservation reservation);

    /** Tells the student the request was declined (with the landlord's note, if any). */
    EmailResult notifyStudentDeclined(Reservation reservation);
}
