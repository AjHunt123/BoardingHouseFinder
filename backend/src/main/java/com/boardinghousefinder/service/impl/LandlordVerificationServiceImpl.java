package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.VerificationRequest;
import com.boardinghousefinder.dto.VerificationResponse;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.LandlordVerification;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.repository.LandlordVerificationRepository;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.LandlordVerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;

@Service
@RequiredArgsConstructor
public class LandlordVerificationServiceImpl implements LandlordVerificationService {

    private final LandlordVerificationRepository verificationRepository;
    private final UserRepository userRepository;

    @Override
    public VerificationResponse submit(String landlordUid, VerificationRequest request) {
        UserAccount landlord = userRepository.findById(landlordUid)
                .orElseThrow(() -> new NotFoundException("No profile exists for this account."));
        if (landlord.getLandlordVerificationStatus() == VerificationStatus.VERIFIED) {
            throw new ConflictException("Your account is already verified.");
        }
        boolean pending = verificationRepository.findByLandlord(landlordUid).stream()
                .anyMatch(v -> v.getStatus() == VerificationStatus.PENDING);
        if (pending) {
            throw new ConflictException("You already have a verification request waiting for review.");
        }
        Instant now = Instant.now();
        LandlordVerification verification = verificationRepository.save(LandlordVerification.builder()
                .landlordId(landlordUid)
                .landlordName(landlord.getFullName())
                .landlordEmail(landlord.getEmail())
                .idDocumentUrl(request.idDocumentUrl())
                .ownershipDocumentUrl(blankToNull(request.ownershipDocumentUrl()))
                .notes(blankToNull(request.notes()))
                .status(VerificationStatus.PENDING)
                .createdAt(now)
                .updatedAt(now)
                .build());
        landlord.setLandlordVerificationStatus(VerificationStatus.PENDING);
        landlord.setUpdatedAt(now);
        userRepository.save(landlord);
        return VerificationMapping.toResponse(verification);
    }

    @Override
    public VerificationResponse latest(String landlordUid) {
        return verificationRepository.findByLandlord(landlordUid).stream()
                .max(Comparator.comparing(LandlordVerification::getCreatedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(VerificationMapping::toResponse)
                .orElseThrow(() -> new NotFoundException("You have not sent a verification request yet."));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
