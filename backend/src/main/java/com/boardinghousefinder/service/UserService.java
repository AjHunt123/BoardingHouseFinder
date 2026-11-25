package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.RegisterRequest;
import com.boardinghousefinder.dto.UpdateProfileRequest;
import com.boardinghousefinder.dto.UserResponse;

public interface UserService {

    UserResponse register(RegisterRequest request);

    /** First Google sign-in: creates the profile and role for an account that has none yet. Idempotent. */
    UserResponse completeGoogleSignIn(com.boardinghousefinder.security.AuthenticatedUser user,
                                      com.boardinghousefinder.dto.GoogleCompleteRequest request);

    UserResponse getProfile(String uid);

    UserResponse updateProfile(String uid, UpdateProfileRequest request);
}
