package com.boardinghousefinder.seed;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.LandlordVerification;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.Notification;
import com.boardinghousefinder.model.Reservation;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.model.ReviewStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.Room;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.repository.DemoDataStore;
import com.boardinghousefinder.repository.LandlordVerificationRepository;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.repository.NotificationRepository;
import com.boardinghousefinder.repository.SavedListingRepository;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.seed.DemoAccounts.DemoAccount;
import com.boardinghousefinder.seed.DemoCatalog.HouseSpec;
import com.boardinghousefinder.seed.DemoCatalog.ReservationSpec;
import com.boardinghousefinder.seed.DemoCatalog.ReviewSpec;
import com.boardinghousefinder.seed.DemoCatalog.RoomSpec;
import com.boardinghousefinder.service.ApprovedListingCache;
import com.boardinghousefinder.service.IdentityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DEVELOPMENT ONLY. Builds the demonstration data: accounts, listings, reservations, reviews, saved
 * listings and notifications, all consistent with each other (for example a room's free slots are the
 * total minus its approved reservations). It runs once: a marker document stops a restart from creating
 * duplicates, and reset() removes the demo data and builds it again.
 */
@Slf4j
@Service
@Profile("dev")
@RequiredArgsConstructor
public class DemoDataService {

    static final int VERSION = 1;
    private static final ZoneId MANILA = ZoneId.of("Asia/Manila");

    private final IdentityService identityService;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final LandlordVerificationRepository verificationRepository;
    private final SavedListingRepository savedListingRepository;
    private final NotificationRepository notificationRepository;
    private final DemoDataStore store;
    private final ApprovedListingCache listingCache;

    public record Summary(int accounts, int listings, int reservations, int reviews,
                          int savedListings, int notifications) {
    }

    /** Creates the demo data unless it is already there. Returns empty when nothing was done. */
    public synchronized Optional<Summary> seedIfMissing() {
        if (store.hasMarker()) {
            log.info("Demo data is already present; nothing to do. Reset it with POST /api/admin/dev/reset-demo.");
            return Optional.empty();
        }
        Summary summary = seed();
        listingCache.invalidate();
        return Optional.of(summary);
    }

    /** Deletes the demo data (and only the demo data) and creates it again. */
    public synchronized Summary reset() {
        List<String> uids = new ArrayList<>();
        for (DemoAccount account : DemoAccounts.ALL) {
            if (!account.key().equals(DemoAccounts.PRIMARY_ADMIN_KEY)) {
                identityService.findUidByEmail(account.email()).ifPresent(uids::add);
            }
        }
        store.deleteDemoData(uids, DemoCatalog.houseIds(), DemoCatalog.reservationIds());
        uids.forEach(identityService::deleteUser);
        listingCache.invalidate();
        Summary summary = seed();
        listingCache.invalidate();
        return summary;
    }

    // ---------------------------------------------------------------------------------------------

    private Summary seed() {
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(MANILA);

        // 1) accounts and their profiles
        Map<String, String> uid = new HashMap<>();
        for (DemoAccount account : DemoAccounts.ALL) {
            String id = identityService.findUidByEmail(account.email()).orElseGet(() ->
                    identityService.createUser(account.uid(), account.email(), DemoAccounts.PASSWORD,
                            account.fullName(), account.role()));
            identityService.ensureRole(id, account.role());
            uid.put(account.key(), id);
            userRepository.save(UserAccount.builder()
                    .uid(id).email(account.email()).fullName(account.fullName()).contactNumber(account.contactNumber())
                    .role(account.role()).accountStatus(AccountStatus.ACTIVE)
                    .landlordVerificationStatus(verificationOf(account))
                    .createdAt(ago(now, 60)).updatedAt(ago(now, 40)).build());
        }
        String admin = uid.get(DemoAccounts.PRIMARY_ADMIN_KEY);

        // 2) landlord verification requests (landlord 5 is still waiting, to try the admin queue)
        for (DemoAccount account : DemoAccounts.ALL) {
            if (account.role() != Role.LANDLORD) {
                continue;
            }
            int n = Integer.parseInt(account.key().substring("landlord".length()));
            boolean pending = verificationOf(account) == VerificationStatus.PENDING;
            Instant created = ago(now, pending ? 2 : 45);
            verificationRepository.save(LandlordVerification.builder()
                    .id("demo-verif-" + n)
                    .landlordId(uid.get(account.key())).landlordName(account.fullName()).landlordEmail(account.email())
                    .idDocumentUrl("https://picsum.photos/seed/demo-id-" + n + "/600/400")
                    .ownershipDocumentUrl("https://picsum.photos/seed/demo-title-" + n + "/600/400")
                    .notes("DEMO documents (placeholder images).")
                    .status(pending ? VerificationStatus.PENDING : VerificationStatus.VERIFIED)
                    .reviewedBy(pending ? null : admin).reviewedAt(pending ? null : created.plus(1, ChronoUnit.DAYS))
                    .createdAt(created).updatedAt(created).build());
        }

        // 3) listings, built in memory first
        Map<Integer, BoardingHouse> houses = new HashMap<>();
        for (HouseSpec spec : DemoCatalog.HOUSES) {
            List<Room> rooms = new ArrayList<>();
            for (RoomSpec r : spec.rooms()) {
                rooms.add(Room.builder().id(DemoCatalog.roomId(spec.no(), r.suffix())).roomType(r.type())
                        .label(r.label()).monthlyPrice(r.price()).totalSlots(r.total()).availableSlots(r.total()).build());
            }
            houses.put(spec.no(), BoardingHouse.builder()
                    .id(DemoCatalog.houseId(spec.no())).landlordId(uid.get(spec.landlordKey()))
                    .name(spec.name()).description(spec.description()).addressLine(spec.address())
                    .city(spec.address().contains("Mandaue") ? "Mandaue City" : "Cebu City")
                    .latitude(spec.latitude()).longitude(spec.longitude()).houseRules(spec.rules())
                    .status(spec.status()).amenityIds(new ArrayList<>(spec.amenities())).rooms(rooms)
                    .photos(photos(spec.no())).geofenceRadiusM(300).demo(true)
                    .createdAt(ago(now, 40)).updatedAt(ago(now, 30)).build());
        }

        // 4) reservations: approved ones take a slot, pending/approved ones hold the "one active request" lock
        List<Reservation> reservations = new ArrayList<>();
        Map<Integer, Reservation> byNo = new HashMap<>();
        for (ReservationSpec spec : DemoCatalog.RESERVATIONS) {
            BoardingHouse house = houses.get(spec.house());
            Room room = house.getRooms().stream()
                    .filter(r -> r.getId().equals(DemoCatalog.roomId(spec.house(), spec.roomSuffix())))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Unknown demo room in reservation " + spec.no()));
            DemoAccount student = account(spec.studentKey());
            Instant created = ago(now, spec.createdDaysAgo());
            Instant decided = spec.status() == ReservationStatus.PENDING ? null : created.plus(1, ChronoUnit.DAYS);
            if (spec.status() == ReservationStatus.APPROVED) {
                if (room.getAvailableSlots() <= 0) {
                    throw new IllegalStateException("Demo data would overbook room " + room.getId());
                }
                room.setAvailableSlots(room.getAvailableSlots() - 1);
            }
            Reservation reservation = Reservation.builder()
                    .id(DemoCatalog.reservationId(spec.no()))
                    .studentId(uid.get(spec.studentKey())).studentName(student.fullName())
                    .studentContactNumber(student.contactNumber())
                    .landlordId(house.getLandlordId()).boardingHouseId(house.getId()).boardingHouseName(house.getName())
                    .roomId(room.getId()).roomLabel(room.getLabel()).monthlyPrice(room.getMonthlyPrice())
                    .status(spec.status()).moveInDate(today.plusDays(spec.moveInDays()))
                    .message(spec.message()).decisionNote(spec.decisionNote())
                    .decidedAt(decided).createdAt(created)
                    .updatedAt(spec.status() == ReservationStatus.COMPLETED ? ago(now, 5) : (decided != null ? decided : created))
                    .build();
            reservations.add(reservation);
            byNo.put(spec.no(), reservation);
        }

        // 5) reviews: only for approved or completed stays; they set each listing's rating
        List<Review> reviews = new ArrayList<>();
        Map<Integer, int[]> ratingTotals = new HashMap<>(); // house -> {sum, count}
        for (ReviewSpec spec : DemoCatalog.REVIEWS) {
            Reservation r = byNo.get(spec.reservationNo());
            if (r.getStatus() != ReservationStatus.APPROVED && r.getStatus() != ReservationStatus.COMPLETED) {
                throw new IllegalStateException("Demo review " + spec.reservationNo() + " is not for an approved or completed stay");
            }
            Instant created = ago(now, spec.daysAgo());
            reviews.add(Review.builder().id(r.getId()).reservationId(r.getId()).studentId(r.getStudentId())
                    .studentName(r.getStudentName()).boardingHouseId(r.getBoardingHouseId()).rating(spec.rating())
                    .reviewText(spec.text()).status(ReviewStatus.VISIBLE).createdAt(created).updatedAt(created).build());
            int houseNo = Integer.parseInt(r.getBoardingHouseId().substring("demo-house-".length()));
            int[] totals = ratingTotals.computeIfAbsent(houseNo, k -> new int[2]);
            totals[0] += spec.rating();
            totals[1]++;
        }
        ratingTotals.forEach((houseNo, totals) -> {
            BoardingHouse h = houses.get(houseNo);
            h.setRatingSum(totals[0]);
            h.setReviewCount(totals[1]);
            h.setAvgRating(Math.round((double) totals[0] / totals[1] * 100.0) / 100.0);
        });

        // 6) write everything
        for (BoardingHouse house : houses.values()) {
            house.recalculateSummary();
            listingRepository.save(house);
        }
        for (Reservation r : reservations) {
            store.saveReservation(r);
            if (r.getStatus() == ReservationStatus.PENDING || r.getStatus() == ReservationStatus.APPROVED) {
                store.lockActive(r.activeKey(), r.getId());
            }
        }
        reviews.forEach(store::saveReview);

        int saved = 0;
        for (DemoCatalog.SavedSpec spec : DemoCatalog.SAVED) {
            for (int houseNo : spec.houses()) {
                savedListingRepository.add(uid.get(spec.studentKey()), DemoCatalog.houseId(houseNo));
                saved++;
            }
        }
        for (DemoCatalog.NoteSpec n : DemoCatalog.NOTES) {
            notificationRepository.save(Notification.builder().userId(uid.get(n.userKey())).type(n.type())
                    .title(n.title()).message(n.message()).referenceId(n.referenceId()).read(n.read())
                    .createdAt(ago(now, n.daysAgo())).build());
        }
        store.writeMarker(VERSION);

        Summary summary = new Summary(DemoAccounts.ALL.size(), houses.size(), reservations.size(), reviews.size(),
                saved, DemoCatalog.NOTES.size());
        log.info("Demo data created: {}", summary);
        return summary;
    }

    private static VerificationStatus verificationOf(DemoAccount account) {
        if (account.role() != Role.LANDLORD) {
            return null;
        }
        return account.key().equals("landlord5") ? VerificationStatus.PENDING : VerificationStatus.VERIFIED;
    }

    private static DemoAccount account(String key) {
        return DemoAccounts.ALL.stream().filter(a -> a.key().equals(key)).findFirst().orElseThrow();
    }

    private static Instant ago(Instant now, int days) {
        return now.minus(days, ChronoUnit.DAYS);
    }

    /** Placeholder photos (random but fixed pictures from picsum.photos); three per listing. */
    private static List<String> photos(int houseNo) {
        List<String> urls = new ArrayList<>();
        for (String letter : List.of("a", "b", "c")) {
            urls.add("https://picsum.photos/seed/bhf-demo-" + houseNo + "-" + letter + "/1200/800");
        }
        return urls;
    }
}
