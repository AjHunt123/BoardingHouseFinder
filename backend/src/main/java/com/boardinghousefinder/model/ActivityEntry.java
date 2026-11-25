package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One thing a user did, e.g. "Signed in" or "Created a reservation". Stored in "activityLog". */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityEntry {
    private String id;
    private String uid;
    private String email;
    private Role role;
    private String action;
    private Instant timestamp;
}
