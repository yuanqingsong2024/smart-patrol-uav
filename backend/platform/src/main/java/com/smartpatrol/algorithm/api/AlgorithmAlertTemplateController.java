package com.smartpatrol.algorithm.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.audit.application.AuditLogService;
import com.smartpatrol.algorithm.application.AlgorithmAlertTemplateService;
import com.smartpatrol.algorithm.domain.AlgorithmAlertTemplate;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/algorithm-alert-templates")
public class AlgorithmAlertTemplateController {
    private final AlgorithmAlertTemplateService templateService;
    private final AuditLogService auditLogService;

    public AlgorithmAlertTemplateController(
        AlgorithmAlertTemplateService templateService,
        AuditLogService auditLogService
    ) {
        this.templateService = templateService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @SaCheckPermission("algo.view")
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String keyword
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<AlgorithmDtos.AlertTemplateResponse> response = PageResponse.from(
                templateService.page(p, s, status, keyword).convert(this::toResponse)
            );
            return ApiResponse.ok(response);
        }
        List<AlgorithmDtos.AlertTemplateResponse> templates = templateService.list(status, keyword).stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return ApiResponse.ok(templates);
    }

    @GetMapping("/{id}")
    @SaCheckPermission("algo.view")
    public ApiResponse<AlgorithmDtos.AlertTemplateResponse> get(@PathVariable Long id) {
        AlgorithmAlertTemplate template = templateService.get(id);
        return ApiResponse.ok(toResponse(template));
    }

    @PostMapping
    @SaCheckPermission("algo.update")
    public ApiResponse<AlgorithmDtos.AlertTemplateResponse> create(
        @RequestBody AlgorithmDtos.AlertTemplateRequest request,
        HttpServletRequest httpRequest
    ) {
        AlgorithmAlertTemplate template = templateService.create(request);
        recordAudit("algo.template.create", template, httpRequest);
        return ApiResponse.ok(toResponse(template));
    }

    @PostMapping("/{id}")
    @SaCheckPermission("algo.update")
    public ApiResponse<AlgorithmDtos.AlertTemplateResponse> update(
        @PathVariable Long id,
        @RequestBody AlgorithmDtos.AlertTemplateRequest request,
        HttpServletRequest httpRequest
    ) {
        AlgorithmAlertTemplate template = templateService.update(id, request);
        recordAudit("algo.template.update", template, httpRequest);
        return ApiResponse.ok(toResponse(template));
    }

    @PostMapping("/{id}/delete")
    @SaCheckPermission("algo.update")
    public ApiResponse<Void> delete(
        @PathVariable Long id,
        HttpServletRequest httpRequest
    ) {
        AlgorithmAlertTemplate template = templateService.get(id);
        templateService.delete(id);
        recordAudit("algo.template.delete", template, httpRequest);
        return ApiResponse.ok(null);
    }

    private AlgorithmDtos.AlertTemplateResponse toResponse(AlgorithmAlertTemplate template) {
        return new AlgorithmDtos.AlertTemplateResponse(
            template.getCode(),
            template.getName(),
            template.getLevel(),
            template.getReason()
        );
    }

    private void recordAudit(String action, AlgorithmAlertTemplate template, HttpServletRequest request) {
        try {
            String operator = StpUtil.getLoginIdAsString();
            String targetId = template == null
                ? null
                : (template.getId() == null ? template.getCode() : String.valueOf(template.getId()));
            String message = template == null ? null : "code=" + template.getCode();
            auditLogService.recordOperation(
                operator,
                action,
                targetId,
                "SUCCESS",
                message,
                request == null ? null : request.getRemoteAddr(),
                request == null ? null : request.getHeader("User-Agent")
            );
        } catch (Exception ignored) {
            // ignore audit failures
        }
    }
}
