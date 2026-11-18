package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.AdminUserResponse;
import com.boardinghousefinder.dto.RejectRequest;
import com.boardinghousefinder.model.AccountStatus;
import com.boardinghousefinder.model.Role;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.AccountAdminService;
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

/** User management for administrators. The "reason" in the body of suspend/deactivate is required. */
@RestController
@RequestMapping(value = "/api/admin/users", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final AccountAdminService accountAdminService;

    /** GET /api/admin/users?role=STUDENT&status=ACTIVE&q=maria (all parameters optional). */
    @GetMapping
    public List<AdminUserResponse> list(@RequestParam(required = false) Role role,
                                        @RequestParam(required = false) AccountStatus status,
                                        @RequestParam(required = false) String q) {
        return accountAdminService.list(role, status, q);
    }

    @GetMapping("/{uid}")
    public AdminUserResponse get(@PathVariable String uid) {
        return accountAdminService.get(uid);
    }

    @PostMapping(value = "/{uid}/suspend", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AdminUserResponse suspend(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable String uid,
                                     @Valid @RequestBody RejectRequest request) {
        return accountAdminService.suspend(admin.uid(), uid, request.reason());
    }

    @PostMapping(value = "/{uid}/deactivate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AdminUserResponse deactivate(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable String uid,
                                        @Valid @RequestBody RejectRequest request) {
        return accountAdminService.deactivate(admin.uid(), uid, request.reason());
    }

    @PostMapping("/{uid}/reactivate")
    public AdminUserResponse reactivate(@PathVariable String uid) {
        return accountAdminService.reactivate(uid);
    }
}
