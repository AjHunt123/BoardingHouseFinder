package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.Notification;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.Review;

import java.util.Optional;

/**
 * Everything a service may touch inside ONE atomic transaction. Either all of the changes are saved
 * or none are, and if another request changes the same data meanwhile, the work is retried.
 * RULE: do all the get/is... calls FIRST, then the save/lock/add calls (a database requirement).
 */
public interface DataTransaction {

    Optional<Reservation> getReservation(String id);

    Optional<BoardingHouse> getListing(String id);

    Optional<Review> getReview(String reservationId);

    boolean isActiveLocked(String activeKey);

    /** A fresh id for a new reservation (no database access). */
    String newReservationId();

    void saveReservation(Reservation reservation);

    void saveListing(BoardingHouse listing);

    void saveReview(Review review);

    void lockActive(String activeKey, String reservationId);

    void unlockActive(String activeKey);

    void addNotification(Notification notification);
}
