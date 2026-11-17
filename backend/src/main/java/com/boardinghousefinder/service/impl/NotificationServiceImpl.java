package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.NotificationResponse;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.Notification;
import com.boardinghousefinder.model.NotificationType;
import com.boardinghousefinder.repository.NotificationRepository;
import com.boardinghousefinder.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final int RECENT_LIMIT = 50;

    private final NotificationRepository notificationRepository;

    @Override
    public void send(String userId, NotificationType type, String title, String message, String referenceId) {
        notificationRepository.save(Notification.builder().userId(userId).type(type).title(title)
                .message(message).referenceId(referenceId).read(false).createdAt(Instant.now()).build());
    }

    @Override
    public List<NotificationResponse> recent(String userId) {
        return notificationRepository.findRecent(userId, RECENT_LIMIT).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(),
                        n.getReferenceId(), n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Override
    public long unreadCount(String userId) {
        return notificationRepository.countUnread(userId);
    }

    @Override
    public void markRead(String userId, String notificationId) {
        if (!notificationRepository.markRead(userId, notificationId)) {
            throw new NotFoundException("Notification not found.");
        }
    }

    @Override
    public void markAllRead(String userId) {
        notificationRepository.markAllRead(userId);
    }
}
