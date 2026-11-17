package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Notification;

import java.util.List;

public interface NotificationRepository {

    void save(Notification notification);

    /** Newest first. */
    List<Notification> findRecent(String userId, int limit);

    long countUnread(String userId);

    /** Returns false when the user has no notification with this id. */
    boolean markRead(String userId, String notificationId);

    void markAllRead(String userId);
}
