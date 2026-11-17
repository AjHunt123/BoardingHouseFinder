package com.boardinghousefinder.mapper;

import com.boardinghousefinder.dto.UserResponse;
import com.boardinghousefinder.model.UserAccount;
import org.springframework.stereotype.Component;

/** Converts the stored UserAccount into the safe response shown to clients. */
@Component
public class UserMapper {

    public UserResponse toResponse(UserAccount u) {
        return new UserResponse(u.getUid(), u.getEmail(), u.getFullName(), u.getContactNumber(),
                u.getRole(), u.getAccountStatus(), u.getLandlordVerificationStatus(), u.getCreatedAt());
    }
}
