package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.api.MaintenanceDtos;
import com.smartpatrol.fleet.domain.MaintenancePlan;
import com.smartpatrol.fleet.domain.MaintenanceRecord;
import com.smartpatrol.fleet.infrastructure.MaintenancePlanMapper;
import com.smartpatrol.fleet.infrastructure.MaintenanceRecordMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MaintenanceService {
    private static final String STATUS_PLANNED = "PLANNED";
    private static final String STATUS_DONE = "DONE";

    private final MaintenancePlanMapper planMapper;
    private final MaintenanceRecordMapper recordMapper;

    public MaintenanceService(
        MaintenancePlanMapper planMapper,
        MaintenanceRecordMapper recordMapper
    ) {
        this.planMapper = planMapper;
        this.recordMapper = recordMapper;
    }

    public List<MaintenancePlan> listPlans(String status, String targetType, Long targetId) {
        LambdaQueryWrapper<MaintenancePlan> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(MaintenancePlan::getStatus, status.trim().toUpperCase());
        }
        if (targetType != null && !targetType.isBlank()) {
            wrapper.eq(MaintenancePlan::getTargetType, targetType.trim().toUpperCase());
        }
        if (targetId != null) {
            wrapper.eq(MaintenancePlan::getTargetId, targetId);
        }
        wrapper.orderByDesc(MaintenancePlan::getScheduledAt).orderByDesc(MaintenancePlan::getCreatedAt);
        return planMapper.selectList(wrapper);
    }

    public List<MaintenanceRecord> listRecords(Long planId, String targetType, Long targetId) {
        LambdaQueryWrapper<MaintenanceRecord> wrapper = new LambdaQueryWrapper<>();
        if (planId != null) {
            wrapper.eq(MaintenanceRecord::getPlanId, planId);
        }
        if (targetType != null && !targetType.isBlank()) {
            wrapper.eq(MaintenanceRecord::getTargetType, targetType.trim().toUpperCase());
        }
        if (targetId != null) {
            wrapper.eq(MaintenanceRecord::getTargetId, targetId);
        }
        wrapper.orderByDesc(MaintenanceRecord::getPerformedAt).orderByDesc(MaintenanceRecord::getCreatedAt);
        return recordMapper.selectList(wrapper);
    }

    public MaintenancePlan createPlan(MaintenanceDtos.CreatePlanRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Plan request required", null);
        }
        MaintenancePlan plan = new MaintenancePlan();
        plan.setTargetType(request.targetType().trim().toUpperCase());
        plan.setTargetId(request.targetId());
        plan.setTitle(request.title());
        plan.setScheduledAt(request.scheduledAt());
        plan.setStatus(STATUS_PLANNED);
        plan.setDescription(request.description());
        planMapper.insert(plan);
        return plan;
    }

    @Transactional
    public MaintenanceRecord createRecord(MaintenanceDtos.CreateRecordRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Record request required", null);
        }
        MaintenancePlan plan = null;
        if (request.planId() != null) {
            plan = planMapper.selectById(request.planId());
            if (plan == null) {
                throw new ApiException(ErrorCode.NOT_FOUND, "Maintenance plan not found", String.valueOf(request.planId()));
            }
        }
        MaintenanceRecord record = new MaintenanceRecord();
        record.setPlanId(request.planId());
        record.setTargetType(request.targetType().trim().toUpperCase());
        record.setTargetId(request.targetId());
        record.setPerformedAt(request.performedAt() == null ? Instant.now() : request.performedAt());
        record.setEngineer(request.engineer());
        record.setResult(request.result());
        record.setNotes(request.notes());
        recordMapper.insert(record);
        if (plan != null) {
            plan.setStatus(STATUS_DONE);
            planMapper.updateById(plan);
        }
        return record;
    }
}
