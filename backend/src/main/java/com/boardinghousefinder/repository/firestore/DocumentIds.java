package com.boardinghousefinder.repository.firestore;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Readable document ids: "house-20261121-073012-k3x9" = type, date (yyyyMMdd), time (HHmmss, Philippine time)
 * and 4 random letters/digits so two documents created in the same second never collide.
 * The Firebase console lists documents by id, so documents of one type are in time order (oldest first).
 */
public final class DocumentIds {

    public static final String HOUSE = "house";
    public static final String RESERVATION = "reservation";
    public static final String REPORT = "report";
    public static final String VERIFICATION = "verification";
    public static final String NOTIFICATION = "notification";
    public static final String CAMPUS = "campus";

    private static final ZoneId ZONE = ZoneId.of("Asia/Manila");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZONE);
    private static final char[] ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private DocumentIds() {
    }

    public static String next(String prefix) {
        return next(prefix, Instant.now());
    }

    static String next(String prefix, Instant when) {
        StringBuilder sb = new StringBuilder(prefix.length() + 21);
        sb.append(prefix).append('-').append(STAMP.format(when)).append('-');
        for (int i = 0; i < 4; i++) {
            sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}
