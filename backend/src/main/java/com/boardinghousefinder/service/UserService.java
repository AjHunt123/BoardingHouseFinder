package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.RegisterRequest;
import com.boardinghousefinder.dto.UpdateProfileRequest;
import com.boardinghousefinder.dto.UserResponse;

public interface UserService {

    UserResponse register(RegisterRequest request);

    UserResponse getProfile(String uid);

    UserResponse updateProfile(String uid, UpdateProfileRequest request);
}
