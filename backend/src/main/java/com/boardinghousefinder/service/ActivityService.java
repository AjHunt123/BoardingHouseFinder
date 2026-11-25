package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ActivityResponse;
import com.boardinghousefinder.security.AuthenticatedUser;

import java.util.List;

public interface ActivityService {

    /** Records an action. Never throws: a logging problem must not break the user's request. */
    void record(AuthenticatedUser user, String action);

    List<ActivityResponse> recent(int limit);

    List<ActivityResponse> forUser(String uid, int limit);
}
