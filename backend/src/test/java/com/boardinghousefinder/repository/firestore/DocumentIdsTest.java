package com.boardinghousefinder.repository.firestore;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentIdsTest {

    @Test
    void idsAreReadableWithTypeDateAndTime() {
        // 2026-11-20T23:30:12Z is 2026-11-21 07:30:12 in the Philippines (UTC+8)
        String id = DocumentIds.next(DocumentIds.HOUSE, Instant.parse("2026-11-20T23:30:12Z"));
        assertTrue(id.startsWith("house-20261121-073012-"), id);
        assertTrue(id.matches("house-\\d{8}-\\d{6}-[a-z0-9]{4}"), id);
    }

    @Test
    void laterIdsSortAfterEarlierIdsOfTheSameType() {
        String earlier = DocumentIds.next(DocumentIds.RESERVATION, Instant.parse("2026-11-20T01:00:00Z"));
        String later = DocumentIds.next(DocumentIds.RESERVATION, Instant.parse("2026-11-21T01:00:00Z"));
        assertTrue(later.compareTo(earlier) > 0);
    }

    @Test
    void sameSecondStillGivesDifferentIds() {
        Instant now = Instant.parse("2026-11-21T00:00:00Z");
        assertNotEquals(DocumentIds.next("report", now), DocumentIds.next("report", now));
    }

    @Test
    void prefixesAreFixedNames() {
        assertEquals("house", DocumentIds.HOUSE);
        assertEquals("verification", DocumentIds.VERIFICATION);
    }
}
