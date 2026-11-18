package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.Review;

import java.util.Collection;

/** Raw writes and clean-up used only by the development demo-data seeder. */
public interface DemoDataStore {

    /** True when the demo data was already created (so a restart does not duplicate it). */
    boolean hasMarker();

    void writeMarker(int version);

    /** Saves a reservation with the id it already has. */
    void saveReservation(Reservation reservation);

    /** Saves a review with the id it already has (the reservation id). */
    void saveReview(Review review);

    void lockActive(String activeKey, String reservationId);

    /** Removes everything the demo data created, including the marker. Other data is left alone. */
    void deleteDemoData(Collection<String> demoUserUids, Collection<String> demoListingIds,
                        Collection<String> demoReservationIds);
}
