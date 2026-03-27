package com.smartpatrol.report.api;

import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.report.application.ReportProperties;
import com.smartpatrol.report.application.ReportService;
import com.smartpatrol.report.domain.ReportInspection;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reportService;
    private final ReportProperties reportProperties;

    public ReportController(ReportService reportService, ReportProperties reportProperties) {
        this.reportService = reportService;
        this.reportProperties = reportProperties;
    }

    @GetMapping("/summary")
    public ApiResponse<ReportDtos.SummaryResponse> summary(
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId
    ) {
        return ApiResponse.ok(reportService.summary(startAt, endAt, timeRange, projectId, orgId));
    }

    @GetMapping("/flight-trends")
    public ApiResponse<List<ReportDtos.TrendPoint>> flightTrends(
        @RequestParam(name = "metric", required = false) String metric,
        @RequestParam(name = "bucket", required = false) String bucket,
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId
    ) {
        return ApiResponse.ok(reportService.flightTrends(metric, startAt, endAt, bucket, timeRange, projectId, orgId));
    }

    @GetMapping("/task-status")
    public ApiResponse<List<ReportDtos.TaskStatusResponse>> taskStatus(
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId
    ) {
        return ApiResponse.ok(reportService.taskStatus(startAt, endAt, timeRange, projectId, orgId));
    }

    @GetMapping("/pilot-rank")
    public ApiResponse<List<ReportDtos.RankResponse>> pilotRank(
        @RequestParam(name = "metric", required = false) String metric,
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId
    ) {
        return ApiResponse.ok(reportService.pilotRank(metric, startAt, endAt, timeRange, projectId, orgId));
    }

    @GetMapping("/device-exception-rank")
    public ApiResponse<List<ReportDtos.RankResponse>> deviceExceptionRank(
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId
    ) {
        return ApiResponse.ok(reportService.deviceExceptionRank(startAt, endAt, timeRange, projectId, orgId));
    }

    @PostMapping("/inspection")
    public ApiResponse<ReportDtos.InspectionResponse> createInspection(
        @RequestBody ReportDtos.InspectionCreateRequest request
    ) {
        ReportInspection report = reportService.createInspection(request);
        Map<String, Object> metrics = reportService.parseMetrics(report.getMetrics());
        return ApiResponse.ok(ReportDtos.InspectionResponse.from(report, metrics));
    }

    @GetMapping("/inspection/{id}")
    public ApiResponse<ReportDtos.InspectionResponse> inspection(@PathVariable Long id) {
        ReportInspection report = reportService.getInspection(id);
        Map<String, Object> metrics = reportService.parseMetrics(report.getMetrics());
        return ApiResponse.ok(ReportDtos.InspectionResponse.from(report, metrics));
    }

    @GetMapping("/inspection")
    public ApiResponse<PageResponse<ReportDtos.InspectionResponse>> inspections(
        @RequestParam(name = "page", required = false) Long page,
        @RequestParam(name = "size", required = false) Long size
    ) {
        long p = page == null ? PageQuery.defaultQuery().page() : page;
        long s = size == null ? PageQuery.defaultQuery().size() : size;
        PageResponse<ReportDtos.InspectionResponse> response = PageResponse.from(
            reportService.pageInspections(p, s).convert(report -> {
                Map<String, Object> metrics = reportService.parseMetrics(report.getMetrics());
                return ReportDtos.InspectionResponse.from(report, metrics);
            })
        );
        return ApiResponse.ok(response);
    }

    @GetMapping(value = "/summary/export", produces = "text/csv")
    public void exportSummary(
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("report.view");
        ReportDtos.SummaryResponse summary = reportService.summary(startAt, endAt, timeRange, projectId, orgId);
        prepareCsv(response, "report-summary.csv", "metric,value");
        writeCsvRow(response, "flightCount", summary.flightCount());
        writeCsvRow(response, "flightTimeMinutes", summary.flightTime());
        writeCsvRow(response, "flightDistance", summary.flightDistance());
        writeCsvRow(response, "taskCount", summary.taskCount());
        writeCsvRow(response, "taskCompletionRate", summary.taskCompletionRate());
        writeCsvRow(response, "alertCount", summary.alertCount());
        writeCsvRow(response, "deviceExceptionCount", summary.deviceExceptionCount());
    }

    @GetMapping(value = "/flight-trends/export", produces = "text/csv")
    public void exportFlightTrends(
        @RequestParam(name = "metric", required = false) String metric,
        @RequestParam(name = "bucket", required = false) String bucket,
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId,
        @RequestParam(name = "limit", required = false) Long limit,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("report.view");
        long size = resolveExportLimit(limit);
        List<ReportDtos.TrendPoint> rows = reportService
            .flightTrends(metric, startAt, endAt, bucket, timeRange, projectId, orgId)
            .stream()
            .limit(size)
            .collect(Collectors.toList());
        prepareCsv(response, "report-flight-trends.csv", "timestamp,value,metric,bucket");
        for (ReportDtos.TrendPoint row : rows) {
            writeCsvRow(response, row.timestamp(), row.value(), metric, bucket);
        }
    }

    @GetMapping(value = "/task-status/export", produces = "text/csv")
    public void exportTaskStatus(
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId,
        @RequestParam(name = "limit", required = false) Long limit,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("report.view");
        long size = resolveExportLimit(limit);
        List<ReportDtos.TaskStatusResponse> rows = reportService.taskStatus(startAt, endAt, timeRange, projectId, orgId)
            .stream()
            .limit(size)
            .collect(Collectors.toList());
        prepareCsv(response, "report-task-status.csv", "status,count");
        for (ReportDtos.TaskStatusResponse row : rows) {
            writeCsvRow(response, row.status(), row.count());
        }
    }

    @GetMapping(value = "/pilot-rank/export", produces = "text/csv")
    public void exportPilotRank(
        @RequestParam(name = "metric", required = false) String metric,
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId,
        @RequestParam(name = "limit", required = false) Long limit,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("report.view");
        long size = resolveExportLimit(limit);
        List<ReportDtos.RankResponse> rows = reportService
            .pilotRank(metric, startAt, endAt, timeRange, projectId, orgId)
            .stream()
            .limit(size)
            .collect(Collectors.toList());
        prepareCsv(response, "report-pilot-rank.csv", "pilotId,pilotName,value,metric");
        for (ReportDtos.RankResponse row : rows) {
            writeCsvRow(response, row.id(), row.name(), row.value(), metric);
        }
    }

    @GetMapping(value = "/device-exception-rank/export", produces = "text/csv")
    public void exportDeviceExceptionRank(
        @RequestParam(name = "startAt", required = false) Instant startAt,
        @RequestParam(name = "endAt", required = false) Instant endAt,
        @RequestParam(name = "timeRange", required = false) String timeRange,
        @RequestParam(name = "projectId", required = false) Long projectId,
        @RequestParam(name = "orgId", required = false) Long orgId,
        @RequestParam(name = "limit", required = false) Long limit,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("report.view");
        long size = resolveExportLimit(limit);
        List<ReportDtos.RankResponse> rows = reportService
            .deviceExceptionRank(startAt, endAt, timeRange, projectId, orgId)
            .stream()
            .limit(size)
            .collect(Collectors.toList());
        prepareCsv(response, "report-device-exception-rank.csv", "deviceId,deviceName,value");
        for (ReportDtos.RankResponse row : rows) {
            writeCsvRow(response, row.id(), row.name(), row.value());
        }
    }

    @GetMapping(value = "/inspection/export", produces = "text/csv")
    public void exportInspections(
        @RequestParam(name = "limit", required = false) Long limit,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("report.view");
        long size = resolveExportLimit(limit);
        List<ReportInspection> rows = reportService.pageInspections(1, size).getRecords();
        prepareCsv(response, "report-inspections.csv", "reportId,taskId,deviceId,title,summary,templateCode,signature,fileUrl,previewUrl,createdAt,metrics");
        for (ReportInspection report : rows) {
            writeCsvRow(
                response,
                report.getId(),
                report.getTaskId(),
                report.getDeviceId(),
                report.getTitle(),
                report.getSummary(),
                report.getTemplateCode(),
                report.getSignature(),
                report.getFileUrl(),
                report.getPreviewUrl(),
                report.getCreatedAt(),
                report.getMetrics()
            );
        }
    }

    private long resolveExportLimit(Long limit) {
        long maxRows = reportProperties.getExportMaxRows();
        if (limit == null) {
            return maxRows;
        }
        long resolved = Math.max(1, limit);
        return Math.min(resolved, Math.max(1, maxRows));
    }

    private void prepareCsv(HttpServletResponse response, String filename, String headerLine) throws IOException {
        response.setHeader("Content-Disposition", "attachment; filename=" + filename);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(headerLine + "\n");
    }

    private void writeCsvRow(HttpServletResponse response, Object... values) throws IOException {
        String row = java.util.Arrays.stream(values)
            .map(this::escapeCsv)
            .collect(Collectors.joining(","));
        response.getWriter().write(row + "\n");
    }

    private String escapeCsv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
