package com.boardinghousefinder.security;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Accounts that an administrator suspended or deactivated. Checked on every request (in memory, no
 * database call), so a suspension takes effect immediately even for login tokens that are still valid.
 * It is filled at startup from the database and updated by the admin actions. This works because the
 * backend runs as a single instance; several instances would need a shared store (for example Redis).
 */
@Component
public class BlockedAccounts {

    private final Set<String> blocked = ConcurrentHashMap.newKeySet();

    public boolean isBlocked(String uid) {
        return uid != null && blocked.contains(uid);
    }

    public void block(String uid) {
        blocked.add(uid);
    }

    public void unblock(String uid) {
        blocked.remove(uid);
    }

    public void blockAll(Collection<String> uids) {
        blocked.addAll(uids);
    }
}
