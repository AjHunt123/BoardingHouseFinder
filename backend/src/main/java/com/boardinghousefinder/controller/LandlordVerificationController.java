package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.VerificationRequest;
import com.boardinghousefinder.dto.VerificationResponse;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.LandlordVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** A landlord sends identity/ownership documents for an administrator to check. */
@RestController
@RequestMapping(value = "/api/landlord/verification", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('LANDLORD')")
@RequiredArgsConstructor
public class LandlordVerificationController {

    private final LandlordVerificationService verificationService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public VerificationResponse submit(@AuthenticationPrincipal AuthenticatedUser user,
                                       @Valid @RequestBody VerificationRequest request) {
        return verificationService.submit(user.uid(), request);
    }

    @GetMapping
    public VerificationResponse latest(@AuthenticationPrincipal AuthenticatedUser user) {
        return verificationService.latest(user.uid());
    }
}
