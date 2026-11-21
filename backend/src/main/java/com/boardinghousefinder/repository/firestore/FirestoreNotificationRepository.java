package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.Notification;
import com.boardinghousefinder.repository.NotificationRepository;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.cloud.firestore.WriteBatch;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class FirestoreNotificationRepository implements NotificationRepository {

    private final Firestore firestore;

    @Override
    public void save(Notification n) {
        DocumentReference ref = NotificationDocumentMapper.collection(firestore, n.getUserId()).document(DocumentIds.next(DocumentIds.NOTIFICATION));
        n.setId(ref.getId());
        FirestoreFutures.await(ref.set(NotificationDocumentMapper.toMap(n)));
    }

    @Override
    public List<Notification> findRecent(String userId, int limit) {
        return FirestoreFutures.await(NotificationDocumentMapper.collection(firestore, userId)
                        .orderBy("createdAt", Query.Direction.DESCENDING).limit(limit).get())
                .getDocuments().stream()
                .map(d -> NotificationDocumentMapper.fromSnapshot(userId, d)).toList();
    }

    @Override
    public long countUnread(String userId) {
        return FirestoreFutures.await(NotificationDocumentMapper.collection(firestore, userId)
                .whereEqualTo("read", false).count().get()).getCount();
    }

    @Override
    public boolean markRead(String userId, String notificationId) {
        DocumentReference ref = NotificationDocumentMapper.collection(firestore, userId).document(notificationId);
        DocumentSnapshot snapshot = FirestoreFutures.await(ref.get());
        if (!snapshot.exists()) {
            return false;
        }
        FirestoreFutures.await(ref.update("read", true));
        return true;
    }

    @Override
    public void markAllRead(String userId) {
        CollectionReference collection = NotificationDocumentMapper.collection(firestore, userId);
        List<QueryDocumentSnapshot> unread = FirestoreFutures.await(
                collection.whereEqualTo("read", false).get()).getDocuments();
        if (unread.isEmpty()) {
            return;
        }
        WriteBatch batch = firestore.batch(); // a batch holds up to 500 writes; plenty for one user
        unread.stream().limit(400).forEach(d -> batch.update(d.getReference(), "read", true));
        FirestoreFutures.await(batch.commit());
    }
}
