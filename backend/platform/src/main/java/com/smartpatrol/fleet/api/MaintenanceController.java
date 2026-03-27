package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.MaintenanceService;
import com.smartpatrol.fleet.domain.MaintenancePlan;
import com.smartpatrol.fleet.domain.MaintenanceRecord;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {
    private final MaintenanceService maintenanceService;

    public MaintenanceController(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @GetMapping("/plans")
    public ApiResponse<List<MaintenanceDtos.PlanResponse>> listPlans(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String targetType,
        @RequestParam(required = false) Long targetId
    ) {
        List<MaintenanceDtos.PlanResponse> plans = maintenanceService.listPlans(status, targetType, targetId).stream()
            .map(MaintenanceDtos.PlanResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(plans);
    }

    @PostMapping("/plans")
    public ApiResponse<MaintenanceDtos.PlanResponse> createPlan(
        @Valid @RequestBody MaintenanceDtos.CreatePlanRequest request
    ) {
        MaintenancePlan plan = maintenanceService.createPlan(request);
        return ApiResponse.ok(MaintenanceDtos.PlanResponse.from(plan));
    }

    @GetMapping("/records")
    public ApiResponse<List<MaintenanceDtos.RecordResponse>> listRecords(
        @RequestParam(required = false) Long planId,
        @RequestParam(required = false) String targetType,
        @RequestParam(required = false) Long targetId
    ) {
        List<MaintenanceDtos.RecordResponse> records = maintenanceService.listRecords(planId, targetType, targetId).stream()
            .map(MaintenanceDtos.RecordResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(records);
    }

    @PostMapping("/records")
    public ApiResponse<MaintenanceDtos.RecordResponse> createRecord(
        @Valid @RequestBody MaintenanceDtos.CreateRecordRequest request
    ) {
        MaintenanceRecord record = maintenanceService.createRecord(request);
        return ApiResponse.ok(MaintenanceDtos.RecordResponse.from(record));
    }
}
