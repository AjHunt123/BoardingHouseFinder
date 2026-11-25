package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.UserPresenceResponse;
import com.boardinghousefinder.model.Presence;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.PresenceRepository;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.ActivityService;
import com.boardinghousefinder.service.PresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class PresenceServiceImpl implements PresenceService {

    private static final int LIMIT = 500;
    /** Pings closer together than this are ignored, to save Firestore writes (free plan quota). */
    private static final Duration MIN_WRITE_GAP = Duration.ofSeconds(60);

    private final PresenceRepository presenceRepository;
    private final UserRepository userRepository;
    private final ActivityService activityService;
    private final Map<String, Instant> lastWrite = new ConcurrentHashMap<>();
    private Clock clock = Clock.systemUTC();

    /** For tests. */
    void setClock(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void login(AuthenticatedUser user) {
        Instant now = clock.instant();
        Presence p = presenceRepository.findById(user.uid()).orElseGet(() -> Presence.builder().uid(user.uid()).build());
        p.setLoggedIn(true);
        p.setLastSeen(now);
        p.setLastLoginAt(now);
        presenceRepository.save(p);
        lastWrite.put(user.uid(), now);
        activityService.record(user, "Signed in");
    }

    @Override
    public void ping(AuthenticatedUser user) {
        Instant now = clock.instant();
        Instant previous = lastWrite.get(user.uid());
        if (previous != null && Duration.between(previous, now).compareTo(MIN_WRITE_GAP) < 0) {
            return;
        }
        presenceRepository.touch(user.uid(), now);
        lastWrite.put(user.uid(), now);
    }

    @Override
    public void logout(AuthenticatedUser user) {
        Instant now = clock.instant();
        Presence p = presenceRepository.findById(user.uid()).orElseGet(() -> Presence.builder().uid(user.uid()).build());
        p.setLoggedIn(false);
        p.setLastSeen(now);
        p.setLastLogoutAt(now);
        presenceRepository.save(p);
        lastWrite.remove(user.uid());
        activityService.record(user, "Signed out");
    }

    @Override
    public List<UserPresenceResponse> online() {
        Instant now = clock.instant();
        List<UserPresenceResponse> result = new ArrayList<>();
        for (Presence p : presenceRepository.findSeenSince(now.minus(Presence.ONLINE_WINDOW), LIMIT)) {
            if (!p.isOnline(now)) {
                continue;
            }
            userRepository.findById(p.getUid()).ifPresent(u -> result.add(toResponse(u, p, now)));
        }
        result.sort((x, y) -> y.lastSeen().compareTo(x.lastSeen()));
        return result;
    }

    @Override
    public List<UserPresenceResponse> allUsers() {
        Instant now = clock.instant();
        Map<String, Presence> byUid = new HashMap<>();
        presenceRepository.findAll(LIMIT).forEach(p -> byUid.put(p.getUid(), p));
        List<UserPresenceResponse> result = new ArrayList<>();
        for (UserAccount u : userRepository.findAll(LIMIT)) {
            result.add(toResponse(u, byUid.get(u.getUid()), now));
        }
        // online first, then most recently seen, then never-seen last
        result.sort((x, y) -> {
            if (x.online() != y.online()) {
                return x.online() ? -1 : 1;
            }
            if (x.lastSeen() == null || y.lastSeen() == null) {
                return x.lastSeen() == y.lastSeen() ? 0 : (x.lastSeen() == null ? 1 : -1);
            }
            return y.lastSeen().compareTo(x.lastSeen());
        });
        return result;
    }

    private UserPresenceResponse toResponse(UserAccount u, Presence p, Instant now) {
        return new UserPresenceResponse(u.getUid(), u.getEmail(), u.getFullName(), u.getRole(), u.getAccountStatus(),
                p != null && p.isOnline(now),
                p == null ? null : p.getLastSeen(),
                p == null ? null : p.getLastLoginAt(),
                p == null ? null : p.getLastLogoutAt());
    }
}
