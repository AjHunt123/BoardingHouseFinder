package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.RegisterRequest;
import com.boardinghousefinder.dto.UpdateProfileRequest;
import com.boardinghousefinder.dto.UserResponse;
import com.boardinghousefinder.exception.ForbiddenActionException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.mapper.UserMapper;
import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.IdentityService;
import com.boardinghousefinder.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final IdentityService identityService;
    private final UserRepository userRepository;
    private final UserMapper mapper;

    @Override
    public UserResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) {
            throw new ForbiddenActionException("Administrator accounts cannot be created through registration.");
        }
        String email = request.email().trim().toLowerCase();
        String uid = identityService.createUser(email, request.password(), request.fullName().trim(), request.role());

        Instant now = Instant.now();
        UserAccount account = UserAccount.builder()
                .uid(uid)
                .email(email)
                .fullName(request.fullName().trim())
                .contactNumber(blankToNull(request.contactNumber()))
                .role(request.role())
                .accountStatus(AccountStatus.ACTIVE)
                .landlordVerificationStatus(request.role() == Role.LANDLORD ? VerificationStatus.PENDING : null)
                .createdAt(now)
                .updatedAt(now)
                .build();
        try {
            userRepository.save(account);
        } catch (RuntimeException e) {
            identityService.deleteUser(uid); // do not leave a login account without a profile
            throw e;
        }
        return mapper.toResponse(account);
    }

    @Override
    public UserResponse getProfile(String uid) {
        return mapper.toResponse(find(uid));
    }

    @Override
    public UserResponse updateProfile(String uid, UpdateProfileRequest request) {
        UserAccount account = find(uid);
        account.setFullName(request.fullName().trim());
        account.setContactNumber(blankToNull(request.contactNumber()));
        account.setUpdatedAt(Instant.now());
        userRepository.save(account);
        return mapper.toResponse(account);
    }

    private UserAccount find(String uid) {
        return userRepository.findById(uid)
                .orElseThrow(() -> new NotFoundException("No profile exists for this account."));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
