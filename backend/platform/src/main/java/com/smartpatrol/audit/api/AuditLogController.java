package com.smartpatrol.audit.api;

import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.audit.application.AuditLogService;
import com.smartpatrol.audit.domain.LoginLog;
import com.smartpatrol.audit.domain.OperationLog;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/logs")
public class AuditLogController {
    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping("/op")
    public ApiResponse<Object> opLogs(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String operatorId,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String result,
        @RequestParam(required = false) Instant startAt,
        @RequestParam(required = false) Instant endAt
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<AuditLogDtos.OperationLogResponse> response = PageResponse.from(
                auditLogService.pageOperations(p, s, operatorId, keyword, result, startAt, endAt)
                    .convert(log -> AuditLogDtos.OperationLogResponse.from(log, auditLogService.maskIpIfNeeded(log.getRemoteIp())))
            );
            return ApiResponse.ok(response);
        }
        List<AuditLogDtos.OperationLogResponse> records = auditLogService
            .pageOperations(PageQuery.defaultQuery().page(), PageQuery.defaultQuery().size(), operatorId, keyword, result, startAt, endAt)
            .getRecords()
            .stream()
            .map(log -> AuditLogDtos.OperationLogResponse.from(log, auditLogService.maskIpIfNeeded(log.getRemoteIp())))
            .collect(Collectors.toList());
        return ApiResponse.ok(records);
    }

    @GetMapping("/login")
    public ApiResponse<Object> loginLogs(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String userId,
        @RequestParam(required = false) String ip,
        @RequestParam(required = false) String result,
        @RequestParam(required = false) Instant startAt,
        @RequestParam(required = false) Instant endAt
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<AuditLogDtos.LoginLogResponse> response = PageResponse.from(
                auditLogService.pageLoginLogs(p, s, userId, ip, result, startAt, endAt)
                    .convert(log -> AuditLogDtos.LoginLogResponse.from(log, auditLogService.maskIpIfNeeded(log.getIp())))
            );
            return ApiResponse.ok(response);
        }
        List<AuditLogDtos.LoginLogResponse> records = auditLogService
            .pageLoginLogs(PageQuery.defaultQuery().page(), PageQuery.defaultQuery().size(), userId, ip, result, startAt, endAt)
            .getRecords()
            .stream()
            .map(log -> AuditLogDtos.LoginLogResponse.from(log, auditLogService.maskIpIfNeeded(log.getIp())))
            .collect(Collectors.toList());
        return ApiResponse.ok(records);
    }

    @GetMapping(value = "/op/export", produces = "text/csv")
    public void exportOpLogs(
        @RequestParam(required = false) String operatorId,
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) String result,
        @RequestParam(required = false) Instant startAt,
        @RequestParam(required = false) Instant endAt,
        @RequestParam(required = false, defaultValue = "1000") Long limit,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("log.download");
        long size = limit == null ? 1000 : Math.min(Math.max(limit, 1), 5000);
        List<OperationLog> logs = auditLogService
            .pageOperations(1, size, operatorId, keyword, result, startAt, endAt)
            .getRecords();
        response.setHeader("Content-Disposition", "attachment; filename=op-logs.csv");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("id,operatorId,action,targetId,result,message,remoteIp,userAgent,createdAt\n");
        for (OperationLog log : logs) {
            String row = String.join(",",
                escapeCsv(log.getId()),
                escapeCsv(log.getOperatorId()),
                escapeCsv(log.getAction()),
                escapeCsv(log.getTargetId()),
                escapeCsv(log.getResult()),
                escapeCsv(log.getMessage()),
                escapeCsv(auditLogService.maskIpIfNeeded(log.getRemoteIp())),
                escapeCsv(log.getUserAgent()),
                escapeCsv(log.getCreatedAt())
            );
            response.getWriter().write(row + "\n");
        }
    }

    @GetMapping(value = "/login/export", produces = "text/csv")
    public void exportLoginLogs(
        @RequestParam(required = false) String userId,
        @RequestParam(required = false) String ip,
        @RequestParam(required = false) String result,
        @RequestParam(required = false) Instant startAt,
        @RequestParam(required = false) Instant endAt,
        @RequestParam(required = false, defaultValue = "1000") Long limit,
        HttpServletResponse response
    ) throws IOException {
        StpUtil.checkPermission("log.download");
        long size = limit == null ? 1000 : Math.min(Math.max(limit, 1), 5000);
        List<LoginLog> logs = auditLogService
            .pageLoginLogs(1, size, userId, ip, result, startAt, endAt)
            .getRecords();
        response.setHeader("Content-Disposition", "attachment; filename=login-logs.csv");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("id,userId,ip,device,result,reason,createdAt\n");
        for (LoginLog log : logs) {
            String row = String.join(",",
                escapeCsv(log.getId()),
                escapeCsv(log.getUserId()),
                escapeCsv(auditLogService.maskIpIfNeeded(log.getIp())),
                escapeCsv(log.getDevice()),
                escapeCsv(log.getResult()),
                escapeCsv(log.getReason()),
                escapeCsv(log.getCreatedAt())
            );
            response.getWriter().write(row + "\n");
        }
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
