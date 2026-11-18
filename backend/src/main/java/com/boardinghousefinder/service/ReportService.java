package com.boardinghousefinder.service;

import com.boardinghousefinder.dto.ReportRequest;
import com.boardinghousefinder.dto.ReportResponse;
import com.boardinghousefinder.dto.ResolveReportRequest;
import com.boardinghousefinder.model.ReportStatus;

import java.util.List;

public interface ReportService {

    ReportResponse create(String reporterUid, ReportRequest request);

    List<ReportResponse> listMine(String reporterUid);

    List<ReportResponse> listForAdmin(ReportStatus status);

    ReportResponse resolve(String adminUid, String reportId, ResolveReportRequest request);
}
