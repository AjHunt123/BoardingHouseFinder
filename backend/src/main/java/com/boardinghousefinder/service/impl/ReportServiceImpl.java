package com.boardinghousefinder.service.impl;

import com.boardinghousefinder.dto.ReportRequest;
import com.boardinghousefinder.dto.ReportResponse;
import com.boardinghousefinder.dto.ResolveReportRequest;
import com.boardinghousefinder.exception.BadRequestException;
import com.boardinghousefinder.exception.ConflictException;
import com.boardinghousefinder.exception.NotFoundException;
import com.boardinghousefinder.model.BoardingHouse;
import com.boardinghousefinder.model.ListingStatus;
import com.boardinghousefinder.model.Report;
import com.boardinghousefinder.model.ReportStatus;
import com.boardinghousefinder.model.ReportTargetType;
import com.boardinghousefinder.model.Review;
import com.boardinghousefinder.model.ReviewStatus;
import com.boardinghousefinder.model.UserAccount;
import com.boardinghousefinder.repository.ListingRepository;
import com.boardinghousefinder.repository.ReportRepository;
import com.boardinghousefinder.repository.ReviewRepository;
import com.boardinghousefinder.repository.UserRepository;
import com.boardinghousefinder.service.ListingModerationService;
import com.boardinghousefinder.service.ReportService;
import com.boardinghousefinder.service.ReviewModerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final ReviewRepository reviewRepository;
    private final ListingModerationService listingModeration;
    private final ReviewModerationService reviewModeration;

    @Override
    public ReportResponse create(String reporterUid, ReportRequest request) {
        UserAccount reporter = userRepository.findById(reporterUid)
                .orElseThrow(() -> new NotFoundException("No profile exists for this account."));
        String label = request.targetType() == ReportTargetType.LISTING
                ? labelForListing(reporterUid, request.targetId())
                : labelForReview(reporterUid, request.targetId());

        boolean duplicate = reportRepository.findByReporter(reporterUid).stream().anyMatch(r ->
                r.getStatus() == ReportStatus.OPEN && r.getTargetType() == request.targetType()
                        && r.getTargetId().equals(request.targetId()));
        if (duplicate) {
            throw new ConflictException("You already have an open report about this.");
        }
        Instant now = Instant.now();
        Report report = reportRepository.save(Report.builder()
                .reporterId(reporterUid)
                .reporterName(reporter.getFullName())
                .targetType(request.targetType())
                .targetId(request.targetId())
                .targetLabel(label)
                .reason(request.reason().trim())
                .details(request.details() == null || request.details().isBlank() ? null : request.details().trim())
                .status(ReportStatus.OPEN)
                .createdAt(now)
                .updatedAt(now)
                .build());
        return forReporter(report);
    }

    @Override
    public List<ReportResponse> listMine(String reporterUid) {
        return newestFirst(reportRepository.findByReporter(reporterUid)).stream().map(this::forReporter).toList();
    }

    @Override
    public List<ReportResponse> listForAdmin(ReportStatus status) {
        return newestFirst(reportRepository.findByStatus(status)).stream().map(this::forAdmin).toList();
    }

    @Override
    public ReportResponse resolve(String adminUid, String reportId, ResolveReportRequest request) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new NotFoundException("Report not found."));
        if (report.getStatus() != ReportStatus.OPEN) {
            throw new ConflictException("This report was already handled.");
        }
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        switch (request.action()) {
            case DISMISS -> report.setStatus(ReportStatus.DISMISSED);
            case HIDE_REVIEW -> {
                requireTarget(report, ReportTargetType.REVIEW, "HIDE_REVIEW");
                reviewModeration.hide(report.getTargetId());
                report.setStatus(ReportStatus.RESOLVED);
            }
            case SUSPEND_LISTING -> {
                requireTarget(report, ReportTargetType.LISTING, "SUSPEND_LISTING");
                listingModeration.suspend(report.getTargetId(), note != null ? note : report.getReason());
                report.setStatus(ReportStatus.RESOLVED);
            }
        }
        Instant now = Instant.now();
        report.setResolutionNote(note);
        report.setHandledBy(adminUid);
        report.setResolvedAt(now);
        report.setUpdatedAt(now);
        reportRepository.save(report);
        return forAdmin(report);
    }

    // ---------- helpers ----------

    private String labelForListing(String reporterUid, String listingId) {
        BoardingHouse listing = listingRepository.findById(listingId)
                .filter(h -> h.getStatus() == ListingStatus.APPROVED)
                .orElseThrow(() -> new NotFoundException("Listing not found."));
        if (reporterUid.equals(listing.getLandlordId())) {
            throw new BadRequestException("You cannot report your own listing.");
        }
        return listing.getName();
    }

    private String labelForReview(String reporterUid, String reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .filter(r -> r.getStatus() == ReviewStatus.VISIBLE)
                .orElseThrow(() -> new NotFoundException("Review not found."));
        if (reporterUid.equals(review.getStudentId())) {
            throw new BadRequestException("You cannot report your own review.");
        }
        String text = review.getReviewText() == null ? "(no text)" : review.getReviewText();
        String snippet = text.length() > 80 ? text.substring(0, 80) + "..." : text;
        return "Review " + review.getRating() + "/5: " + snippet;
    }

    private void requireTarget(Report report, ReportTargetType expected, String action) {
        if (report.getTargetType() != expected) {
            throw new BadRequestException(action + " only applies to reports about a "
                    + expected.name().toLowerCase() + ".");
        }
    }

    private List<Report> newestFirst(List<Report> reports) {
        return reports.stream()
                .sorted(Comparator.comparing(Report::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private ReportResponse forAdmin(Report r) {
        return new ReportResponse(r.getId(), r.getReporterId(), r.getReporterName(), r.getTargetType(),
                r.getTargetId(), r.getTargetLabel(), r.getReason(), r.getDetails(), r.getStatus(),
                r.getResolutionNote(), r.getResolvedAt(), r.getCreatedAt());
    }

    private ReportResponse forReporter(Report r) {
        return new ReportResponse(r.getId(), null, null, r.getTargetType(), r.getTargetId(), r.getTargetLabel(),
                r.getReason(), r.getDetails(), r.getStatus(), r.getResolutionNote(), r.getResolvedAt(), r.getCreatedAt());
    }
}
