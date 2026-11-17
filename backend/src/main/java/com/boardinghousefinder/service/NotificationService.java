package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.NotificationResponse;
import com.boardinghousefinder.model.NotificationType;

import java.util.List;

public interface NotificationService {

    /** Creates an unread notification for a user (used for events outside a database transaction). */
    void send(String userId, NotificationType type, String title, String message, String referenceId);

    /** The user's latest notifications, newest first. */
    List<NotificationResponse> recent(String userId);

    long unreadCount(String userId);

    /** Throws NotFoundException when the user has no such notification. */
    void markRead(String userId, String notificationId);

    void markAllRead(String userId);
}
