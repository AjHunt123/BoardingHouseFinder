package com.boardinghousefinder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** An in-app notification: Firestore sub-collection users/{uid}/notifications. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
    private String id;
    private String userId;
    private NotificationType type;
    private String title;
    private String message;
    /** The reservation or listing the notification is about. */
    private String referenceId;
    private boolean read;
    private Instant createdAt;
}
