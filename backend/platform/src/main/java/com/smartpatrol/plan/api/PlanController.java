package com.smartpatrol.plan.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.plan.application.PlanDjiTaskModelService;
import com.smartpatrol.plan.application.PlanScheduleService;
import com.smartpatrol.plan.application.PlanService;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
@RequestMapping("/api/plans")
public class PlanController {
    private final PlanService planService;
    private final PlanScheduleService planScheduleService;
    private final PlanDjiTaskModelService planDjiTaskModelService;

    public PlanController(
        PlanService planService,
        PlanScheduleService planScheduleService,
        PlanDjiTaskModelService planDjiTaskModelService
    ) {
        this.planService = planService;
        this.planScheduleService = planScheduleService;
        this.planDjiTaskModelService = planDjiTaskModelService;
    }

    @GetMapping
    @SaCheckPermission("plan.view")
    public ApiResponse<Object> list(@RequestParam(required = false) Long page,
                                    @RequestParam(required = false) Long size,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(required = false) Long deviceId) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<PlanDtos.PlanResponse> response = PageResponse.from(
                planService.page(p, s, status, deviceId).convert(planService::toResponse)
            );
            return ApiResponse.ok(response);
        }
        List<PlanDtos.PlanResponse> plans = planService.list(status, deviceId).stream()
            .map(planService::toResponse)
            .collect(Collectors.toList());
        return ApiResponse.ok(plans);
    }

    @GetMapping("/{id}")
    @SaCheckPermission("plan.view")
    public ApiResponse<PlanDtos.PlanResponse> get(@PathVariable Long id) {
        Plan plan = planService.get(id);
        return ApiResponse.ok(planService.toResponse(plan));
    }

    @GetMapping("/{id}/dji-task-model")
    @SaCheckPermission("plan.view")
    public ApiResponse<PlanDtos.DjiTaskModelResponse> djiTaskModel(
        @PathVariable Long id,
        @RequestParam(required = false) String version
    ) {
        return ApiResponse.ok(planDjiTaskModelService.build(id, version));
    }

    @GetMapping("/{id}/schedule")
    @SaCheckPermission("plan.view")
    public ApiResponse<PlanDtos.SchedulePreviewResponse> schedule(
        @PathVariable Long id,
        @RequestParam(required = false) LocalDate startDate,
        @RequestParam(required = false) LocalDate endDate,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(planScheduleService.preview(id, startDate, endDate, limit));
    }

    @PostMapping("/{id}/generate")
    @SaCheckPermission("plan.approve")
    public ApiResponse<PlanDtos.GenerateResultResponse> generate(
        @PathVariable Long id,
        @RequestParam(required = false) LocalDate startDate,
        @RequestParam(required = false) LocalDate endDate,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(planScheduleService.generate(id, startDate, endDate, limit));
    }

    @PostMapping
    @SaCheckPermission("plan.create")
    public ApiResponse<PlanDtos.PlanResponse> create(@Valid @RequestBody PlanDtos.CreatePlanRequest request) {
        Plan plan = planService.create(request);
        return ApiResponse.ok(planService.toResponse(plan));
    }

    @PostMapping("/{id}")
    @SaCheckPermission("plan.update")
    public ApiResponse<PlanDtos.PlanResponse> update(
        @PathVariable Long id,
        @RequestBody PlanDtos.UpdatePlanRequest request
    ) {
        Plan plan = planService.update(id, request);
        return ApiResponse.ok(planService.toResponse(plan));
    }

    @PostMapping("/{id}/delete")
    @SaCheckPermission("plan.update")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        planService.delete(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/submit")
    @SaCheckPermission("plan.update")
    public ApiResponse<PlanDtos.PlanResponse> submit(@PathVariable Long id) {
        Plan plan = planService.submit(id);
        return ApiResponse.ok(planService.toResponse(plan));
    }

    @PostMapping("/{id}/approve")
    @SaCheckPermission("plan.approve")
    public ApiResponse<PlanDtos.PlanResponse> approve(@PathVariable Long id) {
        Plan plan = planService.approve(id);
        return ApiResponse.ok(planService.toResponse(plan));
    }

    @PostMapping("/{id}/reject")
    @SaCheckPermission("plan.approve")
    public ApiResponse<PlanDtos.PlanResponse> reject(
        @PathVariable Long id,
        @RequestBody PlanDtos.ReviewPlanRequest request
    ) {
        Plan plan = planService.reject(id, request);
        return ApiResponse.ok(planService.toResponse(plan));
    }

    @GetMapping("/{id}/approvals")
    @SaCheckPermission("plan.view")
    public ApiResponse<List<PlanDtos.PlanApprovalResponse>> approvals(@PathVariable Long id) {
        List<PlanDtos.PlanApprovalResponse> approvals = planService.approvals(id).stream()
            .map(PlanDtos.PlanApprovalResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(approvals);
    }
}
