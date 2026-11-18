package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.RejectRequest;
import com.boardinghousefinder.dto.VerificationResponse;
import com.boardinghousefinder.model.VerificationStatus;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.LandlordVerificationAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Administrators review landlord verification requests. {uid} is the landlord's user id. */
@RestController
@RequestMapping(value = "/api/admin/landlords", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminLandlordController {

    private final LandlordVerificationAdminService verificationAdminService;

    /** GET /api/admin/landlords?status=PENDING (default PENDING). */
    @GetMapping
    public List<VerificationResponse> list(@RequestParam(defaultValue = "PENDING") VerificationStatus status) {
        return verificationAdminService.list(status);
    }

    @PostMapping("/{uid}/verify")
    public VerificationResponse verify(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable String uid) {
        return verificationAdminService.verify(admin.uid(), uid);
    }

    @PostMapping(value = "/{uid}/reject", consumes = MediaType.APPLICATION_JSON_VALUE)
    public VerificationResponse reject(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable String uid,
                                       @Valid @RequestBody RejectRequest request) {
        return verificationAdminService.reject(admin.uid(), uid, request.reason());
    }
}
