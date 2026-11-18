package com.boardinghousefinder.controller;

import com.boardinghousefinder.dto.ReportResponse;
import com.boardinghousefinder.dto.ResolveReportRequest;
import com.boardinghousefinder.model.ReportStatus;
import com.boardinghousefinder.security.AuthenticatedUser;
import com.boardinghousefinder.service.ReportService;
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

@RestController
@RequestMapping(value = "/api/admin/reports", produces = MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    /** GET /api/admin/reports?status=OPEN (default OPEN). */
    @GetMapping
    public List<ReportResponse> list(@RequestParam(defaultValue = "OPEN") ReportStatus status) {
        return reportService.listForAdmin(status);
    }

    /** Body: {"action": "DISMISS" | "HIDE_REVIEW" | "SUSPEND_LISTING", "note": "..."}. */
    @PostMapping(value = "/{id}/resolve", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ReportResponse resolve(@AuthenticationPrincipal AuthenticatedUser admin, @PathVariable String id,
                                  @Valid @RequestBody ResolveReportRequest request) {
        return reportService.resolve(admin.uid(), id, request);
    }
}
