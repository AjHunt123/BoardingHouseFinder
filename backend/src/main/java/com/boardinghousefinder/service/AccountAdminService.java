package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.AdminUserResponse;
import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;

import java.util.List;

public interface AccountAdminService {

    List<AdminUserResponse> list(Role role, AccountStatus status, String query);

    AdminUserResponse get(String uid);

    AdminUserResponse suspend(String adminUid, String uid, String reason);

    AdminUserResponse deactivate(String adminUid, String uid, String reason);

    AdminUserResponse reactivate(String uid);
}
