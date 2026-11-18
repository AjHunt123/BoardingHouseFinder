package com.boardinghousefinder.repository;

import com.boardinghousefinder.model.Report;
import com.boardinghousefinder.model.ReportStatus;

import java.util.List;
import java.util.Optional;

public interface ReportRepository {

    /** Saves the report. When it has no id yet, one is created and set on the object. */
    Report save(Report report);

    Optional<Report> findById(String id);

    List<Report> findByStatus(ReportStatus status);

    List<Report> findByReporter(String reporterId);
}
