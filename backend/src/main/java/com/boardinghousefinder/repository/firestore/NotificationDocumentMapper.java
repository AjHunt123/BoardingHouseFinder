package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Notification;
import com.boardinghousefinder.model.NotificationType;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;

import java.util.HashMap;
import java.util.Map;

import static com.boardinghousefinder.repository.firestore.FirestoreValues.toInstant;
import static com.boardinghousefinder.repository.firestore.FirestoreValues.toTimestamp;

final class NotificationDocumentMapper {

    private NotificationDocumentMapper() {
    }

    /** Notifications live under the user: users/{uid}/notifications. */
    static CollectionReference collection(Firestore firestore, String userId) {
        return firestore.collection("users").document(userId).collection("notifications");
    }

    static Map<String, Object> toMap(Notification n) {
        Map<String, Object> m = new HashMap<>();
        m.put("type", n.getType().name());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("referenceId", n.getReferenceId());
        m.put("read", n.isRead());
        m.put("createdAt", toTimestamp(n.getCreatedAt()));
        return m;
    }

    static Notification fromSnapshot(String userId, DocumentSnapshot s) {
        return Notification.builder()
                .id(s.getId())
                .userId(userId)
                .type(NotificationType.valueOf(s.getString("type")))
                .title(s.getString("title"))
                .message(s.getString("message"))
                .referenceId(s.getString("referenceId"))
                .read(Boolean.TRUE.equals(s.getBoolean("read")))
                .createdAt(toInstant(s.getTimestamp("createdAt")))
                .build();
    }
}
