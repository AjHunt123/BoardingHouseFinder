package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.UserPresenceResponse;
import com.boardinghousefinder.security.AuthenticatedUser;

import java.util.List;

public interface PresenceService {

    void login(AuthenticatedUser user);

    /** Called by the apps every couple of minutes while open. */
    void ping(AuthenticatedUser user);

    void logout(AuthenticatedUser user);

    /** Users who are online right now. */
    List<UserPresenceResponse> online();

    /** Every user (up to 500) with their online status. */
    List<UserPresenceResponse> allUsers();
}
