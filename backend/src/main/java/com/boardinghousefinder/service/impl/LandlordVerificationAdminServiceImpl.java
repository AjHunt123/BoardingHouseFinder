package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.VerificationResponse;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.LandlordVerification;
import com.boardinghousefinder.model.NotificationType;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.repository.LandlordVerificationRepository;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.LandlordVerificationAdminService;
import com.boardinghousefinder.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class LandlordVerificationAdminServiceImpl implements LandlordVerificationAdminService {

    private final LandlordVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Override
    public List<VerificationResponse> list(VerificationStatus status) {
        return verificationRepository.findByStatus(status).stream()
                .sorted(Comparator.comparing(LandlordVerification::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(VerificationMapping::toResponse)
                .toList();
    }

    @Override
    public VerificationResponse verify(String adminUid, String landlordUid) {
        return decide(adminUid, landlordUid, VerificationStatus.VERIFIED, null);
    }

    @Override
    public VerificationResponse reject(String adminUid, String landlordUid, String reason) {
        return decide(adminUid, landlordUid, VerificationStatus.REJECTED, reason.trim());
    }

    private VerificationResponse decide(String adminUid, String landlordUid, VerificationStatus outcome, String remarks) {
        UserAccount landlord = userRepository.findById(landlordUid)
                .filter(u -> u.getRole() == Role.LANDLORD)
                .orElseThrow(() -> new NotFoundException("Landlord not found."));
        LandlordVerification pending = verificationRepository.findByLandlord(landlordUid).stream()
                .filter(v -> v.getStatus() == VerificationStatus.PENDING)
                .max(Comparator.comparing(LandlordVerification::getCreatedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())))
                .orElseThrow(() -> new ConflictException("This landlord has no pending verification request."));

        Instant now = Instant.now();
        pending.setStatus(outcome);
        pending.setRemarks(remarks);
        pending.setReviewedBy(adminUid);
        pending.setReviewedAt(now);
        pending.setUpdatedAt(now);
        verificationRepository.save(pending);

        landlord.setLandlordVerificationStatus(outcome);
        landlord.setUpdatedAt(now);
        userRepository.save(landlord);

        try {
            String message = outcome == VerificationStatus.VERIFIED
                    ? "Your landlord account is verified. You can now submit listings for approval."
                    : "Your verification request was rejected. Reason: " + remarks + " You can send a new request.";
            notificationService.send(landlordUid, NotificationType.LANDLORD_VERIFICATION_RESULT,
                    outcome == VerificationStatus.VERIFIED ? "Verification approved" : "Verification rejected",
                    message, pending.getId());
        } catch (RuntimeException e) {
            log.warn("Could not notify landlord {} about verification: {}", landlordUid, e.getMessage());
        }
        return VerificationMapping.toResponse(pending);
    }
}
