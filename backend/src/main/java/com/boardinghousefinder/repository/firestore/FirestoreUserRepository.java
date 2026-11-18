package com.boardinghousefinder.repository.firestore;

import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.repository.UserRepository;
import java.util.List;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

@Repository
@RequiredArgsConstructor
public class FirestoreUserRepository implements UserRepository {

    private static final String COLLECTION = "users";

    private final Firestore firestore;

    @Override
    public Optional<UserAccount> findById(String uid) {
        try {
            DocumentSnapshot snapshot = firestore.collection(COLLECTION).document(uid).get().get();
            return snapshot.exists() ? Optional.of(fromSnapshot(snapshot)) : Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading the user", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Could not read the user from Firestore", e);
        }
    }

    @Override
    public void save(UserAccount account) {
        try {
            firestore.collection(COLLECTION).document(account.getUid()).set(toMap(account)).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while saving the user", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Could not save the user to Firestore", e);
        }
    }

    @Override
    public List<UserAccount> findAll(int limit) {
        return FirestoreFutures.await(firestore.collection(COLLECTION).limit(limit).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    @Override
    public List<UserAccount> findByAccountStatuses(List<AccountStatus> statuses) {
        return FirestoreFutures.await(firestore.collection(COLLECTION)
                        .whereIn("accountStatus", statuses.stream().map(Enum::name).toList()).get())
                .getDocuments().stream().map(this::fromSnapshot).toList();
    }

    private Map<String, Object> toMap(UserAccount u) {
        Map<String, Object> map = new HashMap<>();
        map.put("email", u.getEmail());
        map.put("fullName", u.getFullName());
        map.put("contactNumber", u.getContactNumber());
        map.put("role", u.getRole().name());
        map.put("accountStatus", u.getAccountStatus().name());
        map.put("statusNote", u.getStatusNote());
        map.put("landlordVerificationStatus",
                u.getLandlordVerificationStatus() == null ? null : u.getLandlordVerificationStatus().name());
        map.put("createdAt", toTimestamp(u.getCreatedAt()));
        map.put("updatedAt", toTimestamp(u.getUpdatedAt()));
        return map;
    }

    private UserAccount fromSnapshot(DocumentSnapshot s) {
        String verification = s.getString("landlordVerificationStatus");
        return UserAccount.builder()
                .uid(s.getId())
                .email(s.getString("email"))
                .fullName(s.getString("fullName"))
                .contactNumber(s.getString("contactNumber"))
                .role(Role.valueOf(s.getString("role")))
                .accountStatus(AccountStatus.valueOf(s.getString("accountStatus")))
                .statusNote(s.getString("statusNote"))
                .landlordVerificationStatus(verification == null ? null : VerificationStatus.valueOf(verification))
                .createdAt(toInstant(s.getTimestamp("createdAt")))
                .updatedAt(toInstant(s.getTimestamp("updatedAt")))
                .build();
    }

    private Timestamp toTimestamp(Instant i) {
        return i == null ? null : Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
    }

    private Instant toInstant(Timestamp t) {
        return t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }
}
