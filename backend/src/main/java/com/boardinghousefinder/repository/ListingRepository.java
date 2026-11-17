package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;

import java.util.List;
import java.util.Optional;

public interface ListingRepository {

    Optional<BoardingHouse> findById(String id);

    List<BoardingHouse> findByStatus(ListingStatus status);

    List<BoardingHouse> findByLandlordId(String landlordId);

    /** Saves the listing. When it has no id yet, one is created and set on the object. */
    BoardingHouse save(BoardingHouse listing);
}
