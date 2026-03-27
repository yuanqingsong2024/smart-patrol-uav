package com.smartpatrol.plan.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.plan.api.PlanDtos;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.domain.PlanApproval;
import com.smartpatrol.plan.domain.PlanStatus;
import com.smartpatrol.plan.infrastructure.PlanApprovalMapper;
import com.smartpatrol.plan.infrastructure.PlanMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.task.application.TaskService;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanService {
    private final PlanMapper planMapper;
    private final PlanApprovalMapper approvalMapper;
    private final TaskService taskService;
    private final PlanScheduleRuleService scheduleRuleService;

    public PlanService(
        PlanMapper planMapper,
        PlanApprovalMapper approvalMapper,
        TaskService taskService,
        PlanScheduleRuleService scheduleRuleService
    ) {
        this.planMapper = planMapper;
        this.approvalMapper = approvalMapper;
        this.taskService = taskService;
        this.scheduleRuleService = scheduleRuleService;
    }

    public List<Plan> list(String status, Long deviceId) {
        LambdaQueryWrapper<Plan> wrapper = buildWrapper(status, deviceId);
        return planMapper.selectList(wrapper);
    }

    public IPage<Plan> page(long page, long size, String status, Long deviceId) {
        Page<Plan> pager = new Page<>(page, size);
        LambdaQueryWrapper<Plan> wrapper = buildWrapper(status, deviceId);
        return planMapper.selectPage(pager, wrapper);
    }

    public Plan get(Long id) {
        Plan plan = planMapper.selectById(id);
        if (plan == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Plan not found", String.valueOf(id));
        }
        return plan;
    }

    public Plan create(PlanDtos.CreatePlanRequest request) {
        Plan plan = new Plan();
        plan.setName(request.name());
        plan.setDeviceId(request.deviceId());
        plan.setRouteId(request.routeId());
        plan.setScheduledAt(request.scheduledAt());
        plan.setDescription(request.description());
        if (request.scheduleRule() != null) {
            plan.setScheduleRule(scheduleRuleService.normalizeToJson(
                scheduleRuleService.parseRule(request.scheduleRule())
            ));
        }
        planMapper.insert(plan);
        return plan;
    }

    @Transactional
    public Plan update(Long id, PlanDtos.UpdatePlanRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Plan request required", null);
        }
        Plan plan = get(id);
        ensureEditable(plan);
        boolean changed = false;
        if (request.name() != null) {
            plan.setName(request.name());
            changed = true;
        }
        if (request.deviceId() != null) {
            plan.setDeviceId(request.deviceId());
            changed = true;
        }
        if (request.routeId() != null) {
            plan.setRouteId(request.routeId());
            changed = true;
        }
        if (request.scheduledAt() != null) {
            plan.setScheduledAt(request.scheduledAt());
            changed = true;
        }
        if (request.description() != null) {
            plan.setDescription(request.description());
            changed = true;
        }
        if (request.scheduleRule() != null) {
            plan.setScheduleRule(scheduleRuleService.normalizeToJson(
                scheduleRuleService.parseRule(request.scheduleRule())
            ));
            changed = true;
        }
        if (!changed) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "No plan fields provided", null);
        }
        planMapper.updateById(plan);
        return plan;
    }

    @Transactional
    public void delete(Long id) {
        Plan plan = get(id);
        ensureEditable(plan);
        planMapper.deleteById(plan.getId());
    }

    @Transactional
    public Plan submit(Long id) {
        Plan plan = get(id);
        if (plan.getStatus() != PlanStatus.DRAFT && plan.getStatus() != PlanStatus.REJECTED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Plan cannot be submitted", plan.getStatus().name());
        }
        plan.setStatus(PlanStatus.SUBMITTED);
        planMapper.updateById(plan);
        return plan;
    }

    @Transactional
    public Plan approve(Long id) {
        Plan plan = get(id);
        if (plan.getStatus() != PlanStatus.SUBMITTED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Plan cannot be approved", plan.getStatus().name());
        }
        PlanStatus fromStatus = plan.getStatus();
        plan.setStatus(PlanStatus.APPROVED);
        planMapper.updateById(plan);
        recordApproval(plan, "APPROVE", fromStatus, plan.getStatus(), null);
        taskService.createFromPlan(plan);
        return plan;
    }

    @Transactional
    public Plan reject(Long id, PlanDtos.ReviewPlanRequest request) {
        if (request == null || request.reason() == null || request.reason().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Reject reason required", null);
        }
        Plan plan = get(id);
        if (plan.getStatus() != PlanStatus.SUBMITTED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Plan cannot be rejected", plan.getStatus().name());
        }
        PlanStatus fromStatus = plan.getStatus();
        plan.setStatus(PlanStatus.REJECTED);
        planMapper.updateById(plan);
        recordApproval(plan, "REJECT", fromStatus, plan.getStatus(), request.reason());
        return plan;
    }

    public List<PlanApproval> approvals(Long planId) {
        get(planId);
        return approvalMapper.selectList(
            new LambdaQueryWrapper<PlanApproval>()
                .eq(PlanApproval::getPlanId, planId)
                .orderByDesc(PlanApproval::getReviewedAt)
                .orderByDesc(PlanApproval::getCreatedAt)
        );
    }

    public PlanDtos.PlanResponse toResponse(Plan plan) {
        Map<String, Object> scheduleRule = scheduleRuleService.parseJson(plan.getScheduleRule());
        return PlanDtos.PlanResponse.from(plan, scheduleRule);
    }

    private LambdaQueryWrapper<Plan> buildWrapper(String status, Long deviceId) {
        LambdaQueryWrapper<Plan> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            try {
                wrapper.eq(Plan::getStatus, PlanStatus.valueOf(status.trim().toUpperCase()));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid plan status", status);
            }
        }
        if (deviceId != null) {
            wrapper.eq(Plan::getDeviceId, deviceId);
        }
        wrapper.orderByDesc(Plan::getCreatedAt);
        return wrapper;
    }

    private void ensureEditable(Plan plan) {
        if (plan.getStatus() != PlanStatus.DRAFT && plan.getStatus() != PlanStatus.REJECTED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Plan cannot be edited", plan.getStatus().name());
        }
    }

    private void recordApproval(
        Plan plan,
        String action,
        PlanStatus fromStatus,
        PlanStatus toStatus,
        String reason
    ) {
        if (plan == null || plan.getId() == null) {
            return;
        }
        PlanApproval approval = new PlanApproval();
        approval.setPlanId(plan.getId());
        approval.setAction(action);
        approval.setFromStatus(fromStatus);
        approval.setToStatus(toStatus);
        approval.setReviewer(resolveOperator());
        approval.setReason(reason);
        approval.setReviewedAt(Instant.now());
        approvalMapper.insert(approval);
    }

    private String resolveOperator() {
        try {
            if (StpUtil.isLogin()) {
                return StpUtil.getLoginIdAsString();
            }
        } catch (Exception ignored) {
            // ignore auth context issues
        }
        return "SYSTEM";
    }
}
