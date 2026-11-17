package com.boardinghousefinder.repository.firestore;

import com.google.cloud.Timestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Small conversions shared by the Firestore mappers. */
final class FirestoreValues {

    private FirestoreValues() {
    }

    static Timestamp toTimestamp(Instant i) {
        return i == null ? null : Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
    }

    static Instant toInstant(Timestamp t) {
        return t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }

    /** Firestore returns whole numbers as Long and decimals as Double; this reads either as a Number. */
    static Number num(Object value) {
        return value instanceof Number n ? n : 0;
    }

    static List<String> strings(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object o : list) {
                result.add(String.valueOf(o));
            }
        }
        return result;
    }
}
