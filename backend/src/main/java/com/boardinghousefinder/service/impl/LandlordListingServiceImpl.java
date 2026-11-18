package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ListingRequest;
import com.boardinghousefinder.dto.ListingResponse;
import com.boardinghousefinder.dto.RoomRequest;
import com.boardinghousefinder.exception.BadRequestException;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.ForbiddenActionException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.mapper.ListingViewAssembler;
import com.boardinghousefinder.model.Amenity;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.model.Room;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.repository.ReservationRepository;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.LandlordListingService;
import com.boardinghousefinder.service.ReferenceDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LandlordListingServiceImpl implements LandlordListingService {

    private static final int MIN_PHOTOS_TO_SUBMIT = 3;

    private final ListingRepository listingRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final ReferenceDataService referenceData;
    private final ListingViewAssembler assembler;
    private final ApprovedListingCache cache;

    @Override
    public ListingResponse create(String landlordUid, ListingRequest request) {
        Instant now = Instant.now();
        BoardingHouse listing = BoardingHouse.builder()
                .landlordId(landlordUid).status(ListingStatus.DRAFT).createdAt(now).build();
        apply(listing, request);
        listing.setUpdatedAt(now);
        listing.recalculateSummary();
        return saveAndView(listing);
    }

    @Override
    public List<ListingResponse> listOwn(String landlordUid) {
        return listingRepository.findByLandlordId(landlordUid).stream()
                .sorted(Comparator.comparing(BoardingHouse::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(h -> assembler.detail(h, true))
                .toList();
    }

    @Override
    public ListingResponse getOwn(String landlordUid, String listingId) {
        return assembler.detail(loadOwned(landlordUid, listingId), true);
    }

    @Override
    public ListingResponse update(String landlordUid, String listingId, ListingRequest request) {
        BoardingHouse listing = loadEditable(landlordUid, listingId);
        apply(listing, request);
        return touchAndSave(listing);
    }

    @Override
    public ListingResponse submitForApproval(String landlordUid, String listingId) {
        BoardingHouse listing = loadOwned(landlordUid, listingId);
        UserAccount landlord = userRepository.findById(landlordUid)
                .orElseThrow(() -> new NotFoundException("No profile exists for this account."));
        if (landlord.getLandlordVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new ForbiddenActionException(
                    "Your landlord account must be verified by an administrator before you can submit a listing. See POST /api/landlord/verification.");
        }
        if (listing.getStatus() != ListingStatus.DRAFT && listing.getStatus() != ListingStatus.REJECTED) {
            throw new ConflictException("Only draft or rejected listings can be submitted for approval.");
        }
        if (listing.getPhotos().size() < MIN_PHOTOS_TO_SUBMIT) {
            throw new BadRequestException("At least " + MIN_PHOTOS_TO_SUBMIT
                    + " photos are required before submitting (you have " + listing.getPhotos().size() + ").");
        }
        if (listing.getRooms().isEmpty()) {
            throw new BadRequestException("Add at least one room before submitting.");
        }
        listing.setStatus(ListingStatus.PENDING);
        listing.setRejectionReason(null);
        return touchAndSave(listing);
    }

    @Override
    public ListingResponse archive(String landlordUid, String listingId) {
        BoardingHouse listing = loadOwned(landlordUid, listingId);
        if (listing.getStatus() == ListingStatus.ARCHIVED) {
            throw new ConflictException("This listing is already archived.");
        }
        listing.setStatus(ListingStatus.ARCHIVED);
        return touchAndSave(listing);
    }

    @Override
    public ListingResponse addRoom(String landlordUid, String listingId, RoomRequest request) {
        BoardingHouse listing = loadEditable(landlordUid, listingId);
        int available = request.availableSlots() == null ? request.totalSlots() : request.availableSlots();
        requireSlotsInRange(available, request.totalSlots());
        listing.getRooms().add(Room.builder()
                .id(UUID.randomUUID().toString())
                .roomType(request.roomType())
                .label(request.label().trim())
                .monthlyPrice(request.monthlyPrice())
                .totalSlots(request.totalSlots())
                .availableSlots(available)
                .build());
        listing.recalculateSummary();
        return touchAndSave(listing);
    }

    @Override
    public ListingResponse updateRoom(String landlordUid, String listingId, String roomId, RoomRequest request) {
        BoardingHouse listing = loadEditable(landlordUid, listingId);
        Room room = findRoom(listing, roomId);
        int available = request.availableSlots() == null
                ? Math.min(room.getAvailableSlots(), request.totalSlots())
                : request.availableSlots();
        requireSlotsInRange(available, request.totalSlots());
        int approved = reservationRepository.countByRoomAndStatus(roomId, ReservationStatus.APPROVED);
        if (available + approved > request.totalSlots()) {
            throw new BadRequestException("availableSlots + approved reservations (" + approved
                    + ") cannot be more than totalSlots (" + request.totalSlots() + ").");
        }
        room.setRoomType(request.roomType());
        room.setLabel(request.label().trim());
        room.setMonthlyPrice(request.monthlyPrice());
        room.setTotalSlots(request.totalSlots());
        room.setAvailableSlots(available);
        listing.recalculateSummary();
        return touchAndSave(listing);
    }

    @Override
    public ListingResponse deleteRoom(String landlordUid, String listingId, String roomId) {
        BoardingHouse listing = loadEditable(landlordUid, listingId);
        Room room = findRoom(listing, roomId);
        int active = reservationRepository.countByRoomAndStatus(roomId, ReservationStatus.PENDING)
                + reservationRepository.countByRoomAndStatus(roomId, ReservationStatus.APPROVED);
        if (active > 0) {
            throw new ConflictException("This room has pending or approved reservations and cannot be deleted.");
        }
        listing.getRooms().remove(room);
        listing.recalculateSummary();
        return touchAndSave(listing);
    }

    // ---------- helpers ----------

    /** A landlord can only touch their own listings. Someone else's listing looks like it does not exist (404). */
    private BoardingHouse loadOwned(String landlordUid, String listingId) {
        return listingRepository.findById(listingId)
                .filter(h -> landlordUid.equals(h.getLandlordId()))
                .orElseThrow(() -> new NotFoundException("Listing not found."));
    }

    private BoardingHouse loadEditable(String landlordUid, String listingId) {
        BoardingHouse listing = loadOwned(landlordUid, listingId);
        if (listing.getStatus() == ListingStatus.ARCHIVED || listing.getStatus() == ListingStatus.SUSPENDED) {
            throw new ConflictException("An archived or suspended listing cannot be edited.");
        }
        return listing;
    }

    private Room findRoom(BoardingHouse listing, String roomId) {
        return listing.getRooms().stream().filter(r -> r.getId().equals(roomId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Room not found."));
    }

    private void requireSlotsInRange(int available, int total) {
        if (available < 0 || available > total) {
            throw new BadRequestException("availableSlots must be between 0 and totalSlots (" + total + ").");
        }
    }

    private void apply(BoardingHouse listing, ListingRequest request) {
        List<String> amenityIds = request.amenityIds() == null ? List.of()
                : request.amenityIds().stream().distinct().toList();
        validateAmenities(amenityIds);
        listing.setName(request.name().trim());
        listing.setDescription(blankToNull(request.description()));
        listing.setAddressLine(request.addressLine().trim());
        listing.setCity(request.city().trim());
        listing.setLatitude(request.latitude());
        listing.setLongitude(request.longitude());
        listing.setHouseRules(blankToNull(request.houseRules()));
        listing.setAmenityIds(new ArrayList<>(amenityIds));
        listing.setPhotos(request.photoUrls() == null ? new ArrayList<>()
                : new ArrayList<>(request.photoUrls().stream().distinct().toList()));
        if (request.geofenceRadiusM() != null) {
            listing.setGeofenceRadiusM(request.geofenceRadiusM());
        }
    }

    private void validateAmenities(List<String> amenityIds) {
        Set<String> known = referenceData.amenities().stream().map(Amenity::getId).collect(Collectors.toSet());
        List<String> unknown = amenityIds.stream().filter(id -> !known.contains(id)).toList();
        if (!unknown.isEmpty()) {
            throw new BadRequestException("Unknown amenity ids: " + unknown + ". See GET /api/amenities.");
        }
    }

    private ListingResponse touchAndSave(BoardingHouse listing) {
        listing.setUpdatedAt(Instant.now());
        return saveAndView(listing);
    }

    private ListingResponse saveAndView(BoardingHouse listing) {
        listingRepository.save(listing);
        cache.invalidate();
        return assembler.detail(listing, true);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
