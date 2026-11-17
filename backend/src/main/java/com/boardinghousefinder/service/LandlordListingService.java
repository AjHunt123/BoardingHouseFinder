package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ListingRequest;
import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.RoomRequest;

import java.util.List;

/** What a landlord can do with THEIR OWN listings. Every method checks ownership. */
public interface LandlordListingService {

    ListingResponse create(String landlordUid, ListingRequest request);

    List<ListingResponse> listOwn(String landlordUid);

    ListingResponse getOwn(String landlordUid, String listingId);

    ListingResponse update(String landlordUid, String listingId, ListingRequest request);

    ListingResponse submitForApproval(String landlordUid, String listingId);

    ListingResponse archive(String landlordUid, String listingId);

    ListingResponse addRoom(String landlordUid, String listingId, RoomRequest request);

    ListingResponse updateRoom(String landlordUid, String listingId, String roomId, RoomRequest request);

    ListingResponse deleteRoom(String landlordUid, String listingId, String roomId);
}
