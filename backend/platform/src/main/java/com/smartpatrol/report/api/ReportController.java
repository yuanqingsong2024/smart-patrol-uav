package com.smartpatrol.report.api;

import com.smartpatrol.report.application.ReportService;
import com.smartpatrol.report.application.ReportSummary;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/summary")
    public ApiResponse<ReportSummary> summary() {
        return ApiResponse.ok(reportService.getSummary());
    }
}
