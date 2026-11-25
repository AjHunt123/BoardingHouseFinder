package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ActivityResponse;
import com.boardinghousefinder.model.ActivityEntry;
import com.boardinghousefinder.repository.ActivityRepository;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.ActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    private static final int MAX = 200;

    private final ActivityRepository repository;
    /** Writes happen off the request thread so users never wait for the log. */
    private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "activity-writer");
        t.setDaemon(true);
        return t;
    });

    @Override
    public void record(AuthenticatedUser user, String action) {
        if (user == null || action == null) {
            return;
        }
        ActivityEntry entry = ActivityEntry.builder()
                .uid(user.uid()).email(user.email()).role(user.role())
                .action(action).timestamp(Instant.now()).build();
        writer.execute(() -> {
            try {
                repository.save(entry);
            } catch (RuntimeException e) {
                log.warn("Could not save activity entry: {}", e.getMessage());
            }
        });
    }

    @Override
    public List<ActivityResponse> recent(int limit) {
        return repository.findRecent(clamp(limit)).stream().map(this::toResponse).toList();
    }

    @Override
    public List<ActivityResponse> forUser(String uid, int limit) {
        return repository.findByUser(uid, clamp(limit)).stream().map(this::toResponse).toList();
    }

    private int clamp(int limit) {
        return Math.max(1, Math.min(limit, MAX));
    }

    private ActivityResponse toResponse(ActivityEntry e) {
        return new ActivityResponse(e.getId(), e.getUid(), e.getEmail(), e.getRole(), e.getAction(), e.getTimestamp());
    }
}
