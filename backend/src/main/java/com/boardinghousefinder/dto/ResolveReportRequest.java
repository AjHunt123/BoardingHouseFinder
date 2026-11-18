package com.boardinghousefinder.dto;

import com.boardinghousefinder.model.ReportAction;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveReportRequest(
        @NotNull(message = "action is required: DISMISS, HIDE_REVIEW or SUSPEND_LISTING.") ReportAction action,
        @Size(max = 500) String note
) {
}
