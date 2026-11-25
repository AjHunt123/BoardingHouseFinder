package com.boardinghousefinder.service.impl;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Turns "POST /api/reservations" into readable text like "Made a reservation request". */
public final class ActivityLabels {

    private static final Map<Pattern, String> LABELS = new LinkedHashMap<>();

    private static void add(String method, String pathRegex, String label) {
        LABELS.put(Pattern.compile("^" + method + " " + pathRegex + "$"), label);
    }

    static {
        add("PUT", "/api/users/me", "Updated their profile");
        add("POST", "/api/reservations", "Made a reservation request");
        add("POST", "/api/reservations/[^/]+/cancel", "Cancelled a reservation");
        add("POST", "/api/landlord/reservations/[^/]+/approve", "Approved a reservation");
        add("POST", "/api/landlord/reservations/[^/]+/decline", "Declined a reservation");
        add("POST", "/api/landlord/reservations/[^/]+/complete", "Completed a reservation");
        add("POST", "/api/landlord/listings", "Created a boarding house listing");
        add("PUT", "/api/landlord/listings/[^/]+", "Edited a listing");
        add("POST", "/api/landlord/listings/[^/]+/submit", "Submitted a listing for approval");
        add("POST", "/api/landlord/listings/[^/]+/archive", "Archived a listing");
        add("POST", "/api/landlord/listings/[^/]+/rooms", "Added a room");
        add("PUT", "/api/landlord/listings/[^/]+/rooms/[^/]+", "Edited a room");
        add("DELETE", "/api/landlord/listings/[^/]+/rooms/[^/]+", "Removed a room");
        add("POST", "/api/landlord/verification", "Submitted landlord verification");
        add("POST", "/api/reviews", "Wrote a review");
        add("POST", "/api/reports", "Reported a listing");
        add("PUT", "/api/saved/[^/]+", "Saved a boarding house");
        add("DELETE", "/api/saved/[^/]+", "Removed a saved boarding house");
        add("POST", "/api/notifications/read-all", "Marked notifications as read");
        add("POST", "/api/admin/users/[^/]+/suspend", "Suspended an account");
        add("POST", "/api/admin/users/[^/]+/deactivate", "Deactivated an account");
        add("POST", "/api/admin/users/[^/]+/reactivate", "Reactivated an account");
        add("POST", "/api/admin/landlords/[^/]+/verify", "Verified a landlord");
        add("POST", "/api/admin/landlords/[^/]+/reject", "Rejected a landlord verification");
        add("POST", "/api/admin/listings/[^/]+/approve", "Approved a listing");
        add("POST", "/api/admin/listings/[^/]+/reject", "Rejected a listing");
        add("POST", "/api/admin/listings/[^/]+/suspend", "Suspended a listing");
        add("POST", "/api/admin/listings/[^/]+/reinstate", "Reinstated a listing");
        add("POST", "/api/admin/reports/[^/]+/resolve", "Resolved a report");
        add("POST", "/api/admin/reviews/[^/]+/hide", "Hid a review");
        add("POST", "/api/admin/reviews/[^/]+/restore", "Restored a review");
        add("POST", "/api/admin/campuses", "Added a campus");
        add("PUT", "/api/admin/campuses/[^/]+", "Edited a campus");
    }

    private ActivityLabels() {
    }

    /** A friendly label; unknown requests fall back to "METHOD path" with ids shortened. */
    public static String label(String method, String path) {
        String key = method + " " + path;
        for (Map.Entry<Pattern, String> e : LABELS.entrySet()) {
            if (e.getKey().matcher(key).matches()) {
                return e.getValue();
            }
        }
        return method + " " + path;
    }
}
