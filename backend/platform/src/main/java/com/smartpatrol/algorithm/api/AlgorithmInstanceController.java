package com.smartpatrol.algorithm.api;

import com.smartpatrol.algorithm.application.AlgorithmService;
import com.smartpatrol.algorithm.application.AlgorithmMonitorService;
import com.smartpatrol.algorithm.domain.AlgorithmInstance;
import com.smartpatrol.fleet.api.IssueDtos;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/algorithm-instances")
public class AlgorithmInstanceController {
    private final AlgorithmService algorithmService;
    private final AlgorithmMonitorService monitorService;

    public AlgorithmInstanceController(AlgorithmService algorithmService, AlgorithmMonitorService monitorService) {
        this.algorithmService = algorithmService;
        this.monitorService = monitorService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Long libraryId,
        @RequestParam(required = false) String projectId,
        @RequestParam(required = false) String keyword
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<AlgorithmDtos.InstanceResponse> response = PageResponse.from(
                algorithmService.pageInstances(p, s, status, libraryId, projectId, keyword)
                    .convert(this::toResponse)
            );
            return ApiResponse.ok(response);
        }
        List<AlgorithmDtos.InstanceResponse> instances = algorithmService.listInstances(status, libraryId, projectId, keyword)
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return ApiResponse.ok(instances);
    }

    @GetMapping("/{id}")
    public ApiResponse<AlgorithmDtos.InstanceResponse> get(@PathVariable Long id) {
        AlgorithmInstance instance = algorithmService.getInstance(id);
        return ApiResponse.ok(toResponse(instance));
    }

    @PostMapping
    public ApiResponse<AlgorithmDtos.InstanceResponse> create(
        @Valid @RequestBody AlgorithmDtos.CreateInstanceRequest request
    ) {
        AlgorithmInstance instance = algorithmService.createInstance(request);
        return ApiResponse.ok(toResponse(instance));
    }

    @PostMapping("/{id}")
    public ApiResponse<AlgorithmDtos.InstanceResponse> update(
        @PathVariable Long id,
        @RequestBody AlgorithmDtos.UpdateInstanceRequest request
    ) {
        AlgorithmInstance instance = algorithmService.updateInstance(id, request);
        return ApiResponse.ok(toResponse(instance));
    }

    @PutMapping("/{id}/config")
    public ApiResponse<AlgorithmDtos.InstanceResponse> updateConfig(
        @PathVariable Long id,
        @RequestBody AlgorithmDtos.UpdateConfigRequest request
    ) {
        AlgorithmInstance instance = algorithmService.updateConfig(id, request);
        return ApiResponse.ok(toResponse(instance));
    }

    @PostMapping("/{id}/start")
    public ApiResponse<AlgorithmDtos.InstanceResponse> start(@PathVariable Long id) {
        AlgorithmInstance instance = algorithmService.start(id);
        return ApiResponse.ok(toResponse(instance));
    }

    @PostMapping("/{id}/stop")
    public ApiResponse<AlgorithmDtos.InstanceResponse> stop(@PathVariable Long id) {
        AlgorithmInstance instance = algorithmService.stop(id);
        return ApiResponse.ok(toResponse(instance));
    }

    @PostMapping("/{id}/rollback")
    public ApiResponse<AlgorithmDtos.InstanceResponse> rollback(@PathVariable Long id) {
        AlgorithmInstance instance = algorithmService.rollback(id);
        return ApiResponse.ok(toResponse(instance));
    }

    @GetMapping("/{id}/health")
    public ApiResponse<AlgorithmDtos.HealthResponse> health(@PathVariable Long id) {
        return ApiResponse.ok(monitorService.getHealth(id));
    }

    @PostMapping("/{id}/heartbeat")
    public ApiResponse<AlgorithmDtos.HealthResponse> heartbeat(
        @PathVariable Long id,
        @RequestBody AlgorithmDtos.HeartbeatRequest request
    ) {
        return ApiResponse.ok(monitorService.reportHeartbeat(id, request));
    }

    @PostMapping("/{id}/alert")
    public ApiResponse<IssueDtos.IssueResponse> pushAlert(
        @PathVariable Long id,
        @RequestBody(required = false) AlgorithmDtos.AlertRequest request
    ) {
        DeviceIssue issue = monitorService.pushAlert(
            id,
            request == null ? null : request.reason(),
            request == null ? null : request.level()
        );
        return ApiResponse.ok(IssueDtos.IssueResponse.from(issue));
    }

    @GetMapping("/alert/templates")
    public ApiResponse<List<AlgorithmDtos.AlertTemplateResponse>> alertTemplates() {
        return ApiResponse.ok(monitorService.listAlertTemplates());
    }

    @GetMapping("/health")
    public ApiResponse<Object> listHealth(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status
    ) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<AlgorithmDtos.HealthResponse> response = PageResponse.from(
                monitorService.pageHealth(p, s, status).convert(monitorService::toResponse)
            );
            return ApiResponse.ok(response);
        }
        return ApiResponse.ok(
            monitorService.listHealth(status).stream()
                .map(monitorService::toResponse)
                .collect(Collectors.toList())
        );
    }

    @GetMapping("/{id}/health/logs")
    public ApiResponse<PageResponse<AlgorithmDtos.HealthLogResponse>> healthLogs(
        @PathVariable Long id,
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size
    ) {
        long p = page == null ? PageQuery.defaultQuery().page() : page;
        long s = size == null ? PageQuery.defaultQuery().size() : size;
        PageResponse<AlgorithmDtos.HealthLogResponse> response = PageResponse.from(
            monitorService.pageHealthLogs(id, p, s).convert(AlgorithmDtos.HealthLogResponse::from)
        );
        return ApiResponse.ok(response);
    }

    private AlgorithmDtos.InstanceResponse toResponse(AlgorithmInstance instance) {
        Map<String, Object> params = algorithmService.parseParams(instance.getConfigParams());
        return AlgorithmDtos.InstanceResponse.from(instance, params);
    }
}
