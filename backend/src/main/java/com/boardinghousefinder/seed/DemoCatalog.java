package com.boardinghousefinder.seed;

import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.NotificationType;
import com.boardinghousefinder.model.ReservationStatus;
import com.boardinghousefinder.model.RoomType;

import java.util.List;
import java.util.stream.Collectors;

/**
 * What the demo data contains. EVERYTHING here is FICTIONAL demonstration data. Listing positions are
 * measured offsets from real landmarks (UC Main, UC Banilad, Cebu City Hall, Mandaue City Hall); they
 * are approximate map points, not real properties.
 */
final class DemoCatalog {

    private DemoCatalog() {
    }

    record RoomSpec(String suffix, RoomType type, String label, double price, int total) {
    }

    record HouseSpec(int no, String landlordKey, String name, String description, String address,
                     double latitude, double longitude, String rules, ListingStatus status,
                     List<String> amenities, List<RoomSpec> rooms) {
    }

    record ReservationSpec(int no, String studentKey, int house, String roomSuffix, ReservationStatus status,
                           int moveInDays, String message, String decisionNote, int createdDaysAgo) {
    }

    record ReviewSpec(int reservationNo, int rating, String text, int daysAgo) {
    }

    record SavedSpec(String studentKey, List<Integer> houses) {
    }

    record NoteSpec(String userKey, NotificationType type, String title, String message, String referenceId,
                    boolean read, int daysAgo) {
    }

    static String houseId(int no) {
        return String.format("demo-house-%02d", no);
    }

    static String roomId(int houseNo, String suffix) {
        return houseId(houseNo) + "-" + suffix;
    }

    static String reservationId(int no) {
        return String.format("demo-res-%02d", no);
    }

    static List<String> houseIds() {
        return HOUSES.stream().map(h -> houseId(h.no())).collect(Collectors.toList());
    }

    static List<String> reservationIds() {
        return RESERVATIONS.stream().map(r -> reservationId(r.no())).collect(Collectors.toList());
    }

    private static final String DEMO_NOTE = " FICTIONAL demonstration property.";

    static final List<HouseSpec> HOUSES = List.of(
            new HouseSpec(1, "landlord1", "Sunrise Boarding House (Demo)",
                    "Quiet two-storey boarding house a short walk from UC Banilad, with a study lounge and 24-hour CCTV." + DEMO_NOTE,
                    "Demo address, Gov. M. Cuenco Ave., Banilad, Cebu City (about 150 m from UC Banilad)",
                    10.33950, 123.91260, "No smoking indoors. Visitors until 9 PM. Quiet hours 10 PM to 6 AM. Keep common areas clean.",
                    ListingStatus.APPROVED, List.of("wifi", "fan", "private-bathroom", "cctv-security", "laundry", "study-area"),
                    List.of(new RoomSpec("single", RoomType.SINGLE, "Single room with fan", 3500, 3),
                            new RoomSpec("double", RoomType.DOUBLE, "Double room (2 persons)", 4800, 2))),
            new HouseSpec(2, "landlord1", "Banilad Scholars' Lodge (Demo)",
                    "Air-conditioned rooms and shared kitchen for serious students, no curfew." + DEMO_NOTE,
                    "Demo address, Banilad, Cebu City (about 290 m from UC Banilad)",
                    10.33610, 123.91050, "Clean as you go. No loud music after 10 PM. One guest at a time.",
                    ListingStatus.APPROVED, List.of("wifi", "air-conditioning", "kitchen", "laundry", "cctv-security", "no-curfew"),
                    List.of(new RoomSpec("single", RoomType.SINGLE, "Aircon single room", 5200, 3),
                            new RoomSpec("shared", RoomType.SHARED, "Shared room (4 beds), per bed", 2200, 8))),
            new HouseSpec(3, "landlord2", "Cuenco Study Nook (Demo)",
                    "Small bedspace house with a quiet study area. Currently fully booked, which is useful for testing nearby alerts." + DEMO_NOTE,
                    "Demo address, Gov. M. Cuenco Ave., Banilad, Cebu City (about 370 m from UC Banilad)",
                    10.34100, 123.91400, "Lights out at 11 PM on weekdays. No cooking in rooms.",
                    ListingStatus.APPROVED, List.of("wifi", "study-area", "fan", "shared-bathroom", "water-included"),
                    List.of(new RoomSpec("bed", RoomType.BEDSPACE, "Bedspace in shared room", 1800, 2))),
            new HouseSpec(4, "landlord2", "Kasambagan Budget Rooms (Demo)",
                    "Affordable single and double rooms with parking and a shared kitchen." + DEMO_NOTE,
                    "Demo address, Cebu City (about 800 m from UC Banilad)",
                    10.33250, 123.91600, "Deposit of one month. Visitors in the common area only.",
                    ListingStatus.APPROVED, List.of("fan", "shared-bathroom", "water-included", "kitchen", "parking"),
                    List.of(new RoomSpec("single", RoomType.SINGLE, "Single room", 2600, 3),
                            new RoomSpec("double", RoomType.DOUBLE, "Double room (2 persons)", 3800, 2))),
            new HouseSpec(5, "landlord3", "Sanciangko Student Dorm (Demo)",
                    "Air-conditioned dorm near UC Main with laundry area and refrigerator in every room." + DEMO_NOTE,
                    "Demo address, Sanciangko St., Cebu City (about 170 m from UC Main)",
                    10.29800, 123.89800, "ID required for visitors. Quiet hours 10 PM to 6 AM. Electricity included up to a fair-use limit.",
                    ListingStatus.APPROVED, List.of("wifi", "air-conditioning", "cctv-security", "laundry", "refrigerator", "electricity-included"),
                    List.of(new RoomSpec("bed", RoomType.BEDSPACE, "Bedspace (aircon dorm)", 2500, 10),
                            new RoomSpec("single", RoomType.SINGLE, "Private single, aircon", 6500, 2))),
            new HouseSpec(6, "landlord3", "Jakosalem Heritage Rooms (Demo)",
                    "Rooms in an old house in the city center. Waiting for administrator approval (use it to try the approval queue)." + DEMO_NOTE,
                    "Demo address, D. Jakosalem St., Cebu City (near Cebu City Hall, about 470 m from UC Main)",
                    10.29400, 123.90000, "No curfew. Respect the neighbors. No pets.",
                    ListingStatus.PENDING, List.of("wifi", "fan", "kitchen", "shared-bathroom", "no-curfew"),
                    List.of(new RoomSpec("single", RoomType.SINGLE, "Single room", 3200, 4),
                            new RoomSpec("shared", RoomType.SHARED, "Shared room, per bed", 2000, 6))),
            new HouseSpec(7, "landlord4", "Briones Budget Bedspace (Demo)",
                    "Basic, low-cost bedspaces and singles near Cebu City Hall." + DEMO_NOTE,
                    "Demo address, M. C. Briones St., Cebu City (near Cebu City Hall)",
                    10.29200, 123.90250, "Pay rent by the 5th of each month. No overnight guests.",
                    ListingStatus.APPROVED, List.of("fan", "shared-bathroom", "water-included", "cctv-security"),
                    List.of(new RoomSpec("bed", RoomType.BEDSPACE, "Bedspace", 1700, 8),
                            new RoomSpec("single", RoomType.SINGLE, "Single room", 3000, 2))),
            new HouseSpec(8, "landlord4", "Mandaue Centro Residences (Demo)",
                    "Furnished air-conditioned rooms with private bathrooms and parking, near Mandaue City Hall." + DEMO_NOTE,
                    "Demo address, Brgy. Centro, Mandaue City (near Mandaue City Hall)",
                    10.32850, 123.94200, "Two months deposit. No smoking. Visitors until 8 PM.",
                    ListingStatus.APPROVED, List.of("wifi", "air-conditioning", "private-bathroom", "parking", "cctv-security", "furnished", "laundry"),
                    List.of(new RoomSpec("single", RoomType.SINGLE, "Furnished aircon single", 4500, 4),
                            new RoomSpec("double", RoomType.DOUBLE, "Furnished aircon double", 6500, 3))),
            new HouseSpec(9, "landlord5", "Mandaue Plaza Boarders' Inn (Demo)",
                    "Draft listing: the landlord cannot submit it until an administrator verifies the account." + DEMO_NOTE,
                    "Demo address, Brgy. Centro, Mandaue City (near the city plaza)",
                    10.32600, 123.94500, "Quiet hours 10 PM to 6 AM.",
                    ListingStatus.DRAFT, List.of("wifi", "fan", "shared-bathroom", "kitchen"),
                    List.of(new RoomSpec("shared", RoomType.SHARED, "Shared room, per bed", 2100, 6),
                            new RoomSpec("single", RoomType.SINGLE, "Single room", 3300, 2))),
            new HouseSpec(10, "landlord5", "Centro Family Boarding (Demo)",
                    "Draft listing, pet-friendly rooms with parking." + DEMO_NOTE,
                    "Demo address, Brgy. Centro, Mandaue City",
                    10.32500, 123.94050, "Pets allowed with a small deposit.",
                    ListingStatus.DRAFT, List.of("fan", "private-bathroom", "pet-friendly", "parking", "no-curfew"),
                    List.of(new RoomSpec("single", RoomType.SINGLE, "Single room", 3900, 3))));

    static final List<ReservationSpec> RESERVATIONS = List.of(
            new ReservationSpec(1, "student1", 1, "single", ReservationStatus.APPROVED, 14, "I will enroll at UC Banilad this semester.", null, 20),
            new ReservationSpec(2, "student2", 1, "double", ReservationStatus.APPROVED, 21, "Sharing with my cousin.", null, 18),
            new ReservationSpec(3, "student3", 1, "single", ReservationStatus.PENDING, 30, "Is the room still available for January?", null, 1),
            new ReservationSpec(4, "student4", 2, "single", ReservationStatus.DECLINED, 10, "Looking for a quiet room.", "Sorry, this room type is reserved for returning tenants.", 12),
            new ReservationSpec(5, "student5", 2, "shared", ReservationStatus.CANCELLED, 7, "Need a bed near campus.", null, 9),
            new ReservationSpec(6, "student6", 3, "bed", ReservationStatus.APPROVED, 5, "Late-night study sessions are fine with me.", null, 15),
            new ReservationSpec(7, "student7", 3, "bed", ReservationStatus.APPROVED, 5, null, null, 14),
            new ReservationSpec(8, "student8", 4, "single", ReservationStatus.PENDING, 20, "Can I visit the room first?", null, 2),
            new ReservationSpec(9, "student9", 5, "bed", ReservationStatus.APPROVED, 12, null, null, 16),
            new ReservationSpec(10, "student10", 5, "single", ReservationStatus.PENDING, 25, "Prefer the aircon single.", null, 3),
            new ReservationSpec(11, "student1", 7, "bed", ReservationStatus.COMPLETED, -150, "Stayed last semester.", null, 160),
            new ReservationSpec(12, "student2", 8, "single", ReservationStatus.APPROVED, 18, null, null, 8),
            new ReservationSpec(13, "student4", 8, "double", ReservationStatus.PENDING, 28, "Two of us from the same course.", null, 1),
            new ReservationSpec(14, "student5", 7, "single", ReservationStatus.PENDING, 15, null, null, 1));

    /** Only for APPROVED or COMPLETED reservations (the seeder refuses anything else). */
    static final List<ReviewSpec> REVIEWS = List.of(
            new ReviewSpec(1, 5, "Clean rooms and a very responsive owner. Walking distance to UC Banilad.", 10),
            new ReviewSpec(2, 4, "Good value for two. The Wi-Fi gets slow in the evening.", 9),
            new ReviewSpec(6, 5, "Quiet at night and great for studying.", 6),
            new ReviewSpec(9, 4, "Aircon dorm is comfortable, and the laundry area is a plus.", 5),
            new ReviewSpec(11, 3, "Basic and affordable, but the street can be noisy.", 120),
            new ReviewSpec(12, 5, "Furnished room, safe building, close to the plaza.", 3));

    static final List<SavedSpec> SAVED = List.of(
            new SavedSpec("student1", List.of(1, 2, 5)),
            new SavedSpec("student2", List.of(1, 8)),
            new SavedSpec("student3", List.of(1, 2, 4, 5)),
            new SavedSpec("student4", List.of(3, 4)),
            new SavedSpec("student5", List.of(2)),
            new SavedSpec("student6", List.of(1, 7)),
            new SavedSpec("student7", List.of(4)),
            new SavedSpec("student8", List.of(8)),
            new SavedSpec("student9", List.of(5, 7)),
            new SavedSpec("student10", List.of(1, 8)));

    private static NoteSpec verified(String landlord, int daysAgo) {
        return new NoteSpec(landlord, NotificationType.LANDLORD_VERIFICATION_RESULT, "Verification approved",
                "Your landlord account is verified. You can now submit listings for approval.", null, true, daysAgo);
    }

    private static NoteSpec listingApproved(String landlord, int house, int daysAgo) {
        return new NoteSpec(landlord, NotificationType.LISTING_APPROVAL_RESULT, "Listing approved",
                "Your listing \"" + findHouse(house).name() + "\" is now visible to students.", houseId(house), true, daysAgo);
    }

    private static NoteSpec newRequest(String landlord, int res, String studentName, String room, int house, int daysAgo) {
        return new NoteSpec(landlord, NotificationType.NEW_RESERVATION_REQUEST, "New reservation request",
                studentName + " asked to reserve " + room + " at " + findHouse(house).name() + ".",
                reservationId(res), false, daysAgo);
    }

    private static NoteSpec approved(String student, int res, String room, int house, boolean read, int daysAgo) {
        return new NoteSpec(student, NotificationType.RESERVATION_APPROVED, "Reservation approved",
                "Your request for " + room + " at " + findHouse(house).name() + " was approved.",
                reservationId(res), read, daysAgo);
    }

    private static HouseSpec findHouse(int no) {
        return HOUSES.stream().filter(h -> h.no() == no).findFirst().orElseThrow();
    }

    static final List<NoteSpec> NOTES = List.of(
            verified("landlord1", 40), listingApproved("landlord1", 1, 35), listingApproved("landlord1", 2, 34),
            newRequest("landlord1", 3, "Ana Reyes", "Single room with fan", 1, 1),
            new NoteSpec("landlord1", NotificationType.RESERVATION_CANCELLED, "Reservation cancelled",
                    "Bea Villanueva cancelled the reservation for Shared room (4 beds), per bed at " + findHouse(2).name() + ".",
                    reservationId(5), true, 9),
            verified("landlord2", 38), listingApproved("landlord2", 3, 30), listingApproved("landlord2", 4, 29),
            newRequest("landlord2", 8, "Miguel Torres", "Single room", 4, 2),
            verified("landlord3", 36), listingApproved("landlord3", 5, 28),
            newRequest("landlord3", 10, "Nico Fernandez", "Private single, aircon", 5, 3),
            verified("landlord4", 33), listingApproved("landlord4", 7, 27), listingApproved("landlord4", 8, 26),
            newRequest("landlord4", 13, "Carlo Mendoza", "Furnished aircon double", 8, 1),
            newRequest("landlord4", 14, "Bea Villanueva", "Single room", 7, 1),
            approved("student1", 1, "Single room with fan", 1, true, 19),
            approved("student1", 11, "Bedspace", 7, true, 155),
            approved("student2", 2, "Double room (2 persons)", 1, true, 17),
            approved("student2", 12, "Furnished aircon single", 8, false, 7),
            new NoteSpec("student4", NotificationType.RESERVATION_DECLINED, "Reservation declined",
                    "Your request for Aircon single room at " + findHouse(2).name()
                            + " was declined. Reason: Sorry, this room type is reserved for returning tenants.",
                    reservationId(4), false, 11),
            approved("student6", 6, "Bedspace in shared room", 3, true, 14),
            approved("student7", 7, "Bedspace in shared room", 3, false, 13),
            approved("student9", 9, "Bedspace (aircon dorm)", 5, false, 15));
}
