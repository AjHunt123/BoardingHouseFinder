package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Duration;
import java.time.Instant;

/** Whether a user is signed in right now, stored in the Firestore collection "presence" (document ID = uid). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Presence {

    /** A signed-in user counts as online while their app has pinged within this window. */
    public static final Duration ONLINE_WINDOW = Duration.ofMinutes(5);

    private String uid;
    /** True from sign-in until sign-out. */
    private boolean loggedIn;
    private Instant lastSeen;
    private Instant lastLoginAt;
    private Instant lastLogoutAt;

    public boolean isOnline(Instant now) {
        return loggedIn && lastSeen != null && Duration.between(lastSeen, now).compareTo(ONLINE_WINDOW) <= 0;
    }
}
