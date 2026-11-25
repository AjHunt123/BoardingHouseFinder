package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.UserPresenceResponse;
import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Presence;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.PresenceRepository;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.impl.ActivityLabels;
import com.boardinghousefinder.service.impl.PresenceServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenceServiceImplTest {

    /** In-memory stand-ins, so no Firebase is needed. */
    static class FakePresence implements PresenceRepository {
        final Map<String, Presence> data = new HashMap<>();
        int writes;

        public Optional<Presence> findById(String uid) { return Optional.ofNullable(data.get(uid)); }
        public void save(Presence p) { writes++; data.put(p.getUid(), p); }
        public void touch(String uid, Instant t) {
            writes++;
            Presence p = data.computeIfAbsent(uid, u -> Presence.builder().uid(u).build());
            p.setLoggedIn(true);
            p.setLastSeen(t);
        }
        public List<Presence> findAll(int limit) { return new ArrayList<>(data.values()); }
        public List<Presence> findSeenSince(Instant since, int limit) {
            return data.values().stream().filter(p -> p.getLastSeen() != null && !p.getLastSeen().isBefore(since)).toList();
        }
    }

    static class FakeUsers implements UserRepository {
        final Map<String, UserAccount> data = new HashMap<>();
        FakeUsers add(String uid, String name, Role role) {
            data.put(uid, UserAccount.builder().uid(uid).email(uid + "@x.test").fullName(name).role(role)
                    .accountStatus(AccountStatus.ACTIVE).build());
            return this;
        }
        public Optional<UserAccount> findById(String uid) { return Optional.ofNullable(data.get(uid)); }
        public void save(UserAccount a) { data.put(a.getUid(), a); }
        public List<UserAccount> findAll(int limit) { return new ArrayList<>(data.values()); }
        public List<UserAccount> findByAccountStatuses(List<AccountStatus> s) { return List.of(); }
    }

    private final List<String> logged = new ArrayList<>();
    private final ActivityService activity = new ActivityService() {
        public void record(AuthenticatedUser user, String action) { logged.add(user.uid() + ":" + action); }
        public List<com.boardinghousefinder.dto.ActivityResponse> recent(int limit) { return List.of(); }
        public List<com.boardinghousefinder.dto.ActivityResponse> forUser(String uid, int limit) { return List.of(); }
    };

    @Test
    void presenceIsOnlineOnlyWhileLoggedInAndRecentlySeen() {
        Instant now = Instant.parse("2026-11-25T10:00:00Z");
        Presence fresh = Presence.builder().loggedIn(true).lastSeen(now.minusSeconds(120)).build();
        Presence stale = Presence.builder().loggedIn(true).lastSeen(now.minusSeconds(600)).build();
        Presence out = Presence.builder().loggedIn(false).lastSeen(now.minusSeconds(10)).build();
        assertTrue(fresh.isOnline(now));
        assertFalse(stale.isOnline(now));
        assertFalse(out.isOnline(now));
    }

    @Test
    void loginPingLogoutFlowShowsOnlineThenOffline() {
        FakePresence presence = new FakePresence();
        PresenceServiceImpl service = new PresenceServiceImpl(presence, new FakeUsers().add("u1", "Maria", Role.STUDENT), activity);
        AuthenticatedUser maria = new AuthenticatedUser("u1", "u1@x.test", Role.STUDENT);

        service.login(maria);
        List<UserPresenceResponse> online = service.online();
        assertEquals(1, online.size());
        assertTrue(online.get(0).online());

        service.logout(maria);
        assertTrue(service.online().isEmpty());
        UserPresenceResponse row = service.allUsers().get(0);
        assertFalse(row.online());
        assertEquals(List.of("u1:Signed in", "u1:Signed out"), logged);
    }

    @Test
    void pingsCloserThanAMinuteDoNotWriteAgain() {
        FakePresence presence = new FakePresence();
        PresenceServiceImpl service = new PresenceServiceImpl(presence, new FakeUsers().add("u1", "Maria", Role.STUDENT), activity);
        AuthenticatedUser maria = new AuthenticatedUser("u1", "u1@x.test", Role.STUDENT);
        service.login(maria);
        int afterLogin = presence.writes;
        service.ping(maria);
        service.ping(maria);
        assertEquals(afterLogin, presence.writes);
    }

    @Test
    void usersWhoNeverLoggedInAreListedAsOffline() {
        PresenceServiceImpl service = new PresenceServiceImpl(new FakePresence(),
                new FakeUsers().add("u1", "Maria", Role.STUDENT).add("u2", "Juan", Role.LANDLORD), activity);
        List<UserPresenceResponse> all = service.allUsers();
        assertEquals(2, all.size());
        assertTrue(all.stream().noneMatch(UserPresenceResponse::online));
    }

    @Test
    void activityLabelsAreReadable() {
        assertEquals("Made a reservation request", ActivityLabels.label("POST", "/api/reservations"));
        assertEquals("Suspended an account", ActivityLabels.label("POST", "/api/admin/users/abc/suspend"));
        assertEquals("PATCH /api/unknown", ActivityLabels.label("PATCH", "/api/unknown"));
    }
}
