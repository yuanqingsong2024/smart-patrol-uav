package com.smartpatrol.plan.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.plan.api.PlanDtos;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.domain.PlanSchedule;
import com.smartpatrol.plan.domain.PlanScheduleFrequency;
import com.smartpatrol.plan.domain.PlanScheduleRule;
import com.smartpatrol.plan.domain.PlanStatus;
import com.smartpatrol.plan.infrastructure.PlanMapper;
import com.smartpatrol.plan.infrastructure.PlanScheduleMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.task.application.TaskService;
import com.smartpatrol.task.domain.Task;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class PlanScheduleService {
    private static final int DEFAULT_PREVIEW_DAYS = 30;
    private static final int DEFAULT_LIMIT = 30;
    private static final int MAX_LIMIT = 200;
    private static final int DEFAULT_FALLBACK_WINDOW_MINUTES = 60;

    private final PlanMapper planMapper;
    private final PlanScheduleRuleService scheduleRuleService;
    private final PlanScheduleMapper scheduleMapper;
    private final TaskService taskService;

    public PlanScheduleService(
        PlanMapper planMapper,
        PlanScheduleRuleService scheduleRuleService,
        PlanScheduleMapper scheduleMapper,
        TaskService taskService
    ) {
        this.planMapper = planMapper;
        this.scheduleRuleService = scheduleRuleService;
        this.scheduleMapper = scheduleMapper;
        this.taskService = taskService;
    }

    public PlanDtos.SchedulePreviewResponse preview(
        Long planId,
        LocalDate startDate,
        LocalDate endDate,
        Integer limit
    ) {
        Plan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Plan not found", String.valueOf(planId));
        }
        PlanScheduleRule rule = resolveRule(plan);
        if (rule == null) {
            return new PlanDtos.SchedulePreviewResponse(planId, null, Collections.emptyList());
        }
        LocalDate rangeStart = startDate != null ? startDate : rule.getStartDate();
        if (rangeStart == null) {
            rangeStart = LocalDate.now(ZoneId.of(rule.getTimezone()));
        }
        LocalDate rangeEnd = resolveEndDate(rule, rangeStart, endDate);
        int resolvedLimit = clampLimit(limit);

        List<PlanDtos.ScheduleItem> items = buildScheduleItems(plan, rule, rangeStart, rangeEnd, resolvedLimit);
        return new PlanDtos.SchedulePreviewResponse(planId, rule.getTimezone(), items);
    }

    public PlanDtos.GenerateResultResponse generate(
        Long planId,
        LocalDate startDate,
        LocalDate endDate,
        Integer limit
    ) {
        Plan plan = planMapper.selectById(planId);
        if (plan == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Plan not found", String.valueOf(planId));
        }
        if (plan.getStatus() != PlanStatus.APPROVED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Plan must be approved", plan.getStatus().name());
        }
        PlanScheduleRule rule = resolveRule(plan);
        if (rule == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Schedule rule required", plan.getId());
        }
        LocalDate rangeStart = startDate != null ? startDate : rule.getStartDate();
        if (rangeStart == null) {
            rangeStart = LocalDate.now(ZoneId.of(rule.getTimezone()));
        }
        LocalDate rangeEnd = resolveEndDate(rule, rangeStart, endDate);
        int resolvedLimit = clampLimit(limit);

        List<PlanDtos.ScheduleItem> items = buildScheduleItems(plan, rule, rangeStart, rangeEnd, resolvedLimit);
        if (items.isEmpty()) {
            return new PlanDtos.GenerateResultResponse(planId, 0, 0, 0, 0, 0);
        }
        Map<Instant, PlanSchedule> existing = loadExistingSchedules(planId, rangeStart, rangeEnd, rule.getTimezone());
        int generated = 0;
        int skipped = 0;
        int conflicts = 0;
        int failed = 0;
        for (PlanDtos.ScheduleItem item : items) {
            if ("conflict".equals(item.status())) {
                conflicts++;
                upsertSchedule(planId, item, existing.get(item.runAt()), "CONFLICT", "conflict");
                continue;
            }
            PlanSchedule schedule = existing.get(item.runAt());
            if (schedule != null && schedule.getTaskId() != null) {
                skipped++;
                continue;
            }
            if (schedule != null && "CONFLICT".equals(schedule.getStatus())) {
                skipped++;
                continue;
            }
            PlanSchedule record = schedule == null ? createSchedule(planId, item) : schedule;
            try {
                if (record.getId() == null) {
                    scheduleMapper.insert(record);
                }
                Task task = taskService.createFromPlan(plan);
                record.setTaskId(task.getId());
                record.setStatus("TASK_CREATED");
                record.setNote(null);
                scheduleMapper.updateById(record);
                generated++;
            } catch (Exception ex) {
                record.setStatus("FAILED");
                record.setNote(trimMessage(ex.getMessage()));
                if (record.getId() == null) {
                    scheduleMapper.insert(record);
                } else {
                    scheduleMapper.updateById(record);
                }
                failed++;
            }
        }
        int total = items.size();
        return new PlanDtos.GenerateResultResponse(planId, generated, skipped, conflicts, failed, total);
    }

    private List<PlanDtos.ScheduleItem> buildScheduleItems(
        Plan plan,
        PlanScheduleRule rule,
        LocalDate rangeStart,
        LocalDate rangeEnd,
        int limit
    ) {
        List<PlanScheduleWindow> windows = scheduleRuleService.buildWindows(rule, rangeStart, rangeEnd, limit);
        if (windows.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Plan> otherPlans = new HashMap<>();
        Map<Long, List<PlanScheduleWindow>> otherWindows = buildOtherPlanWindows(
            plan,
            rangeStart,
            rangeEnd,
            limit,
            otherPlans
        );
        List<PlanDtos.ScheduleItem> items = new ArrayList<>();
        for (PlanScheduleWindow window : windows) {
            items.add(toItem(plan, window, otherPlans, otherWindows));
        }
        return items;
    }

    private PlanDtos.ScheduleItem toItem(
        Plan plan,
        PlanScheduleWindow window,
        Map<Long, Plan> otherPlans,
        Map<Long, List<PlanScheduleWindow>> otherWindows
    ) {
        List<PlanDtos.ScheduleConflict> conflicts = new ArrayList<>();
        boolean blocked = false;
        if (plan.getDeviceId() != null && otherWindows != null && !otherWindows.isEmpty()) {
            for (Map.Entry<Long, List<PlanScheduleWindow>> entry : otherWindows.entrySet()) {
                Long otherPlanId = entry.getKey();
                Plan otherPlan = otherPlans.get(otherPlanId);
                if (otherPlan == null) {
                    continue;
                }
                for (PlanScheduleWindow otherWindow : entry.getValue()) {
                    if (!overlaps(window, otherWindow)) {
                        continue;
                    }
                    int compare = scheduleRuleService.comparePriority(plan, otherPlan);
                    String reason = compare < 0
                        ? "time overlap (higher priority plan)"
                        : (compare == 0 ? "time overlap (same priority plan)" : "time overlap (lower priority plan)");
                    conflicts.add(new PlanDtos.ScheduleConflict(
                        "device",
                        plan.getDeviceId(),
                        otherPlanId,
                        reason
                    ));
                    if (compare <= 0) {
                        blocked = true;
                    }
                }
            }
        }
        String status = blocked ? "conflict" : "scheduled";
        String scheduleId = plan.getId() + "-" + window.runAt().toEpochMilli();
        return new PlanDtos.ScheduleItem(
            scheduleId,
            window.runAt(),
            window.windowStart(),
            window.windowEnd(),
            status,
            conflicts
        );
    }

    private boolean overlaps(PlanScheduleWindow left, PlanScheduleWindow right) {
        return left.windowStart().isBefore(right.windowEnd())
            && right.windowStart().isBefore(left.windowEnd());
    }

    private Map<Long, List<PlanScheduleWindow>> buildOtherPlanWindows(
        Plan plan,
        LocalDate rangeStart,
        LocalDate rangeEnd,
        int limit,
        Map<Long, Plan> otherPlans
    ) {
        if (plan.getDeviceId() == null) {
            return Collections.emptyMap();
        }
        List<Plan> others = planMapper.selectList(
            new LambdaQueryWrapper<Plan>()
                .eq(Plan::getDeviceId, plan.getDeviceId())
                .ne(Plan::getId, plan.getId())
                .in(Plan::getStatus, PlanStatus.SUBMITTED, PlanStatus.APPROVED)
        );
        if (others.isEmpty()) {
            return Collections.emptyMap();
        }
        if (otherPlans != null) {
            for (Plan other : others) {
                otherPlans.put(other.getId(), other);
            }
        }
        Map<Long, List<PlanScheduleWindow>> result = new HashMap<>();
        for (Plan other : others) {
            PlanScheduleRule otherRule = resolveRule(other);
            if (otherRule == null) {
                continue;
            }
            List<PlanScheduleWindow> windows = scheduleRuleService.buildWindows(otherRule, rangeStart, rangeEnd, limit);
            if (!windows.isEmpty()) {
                result.put(other.getId(), windows);
            }
        }
        return result;
    }

    private PlanScheduleRule resolveRule(Plan plan) {
        if (plan == null) {
            return null;
        }
        if (plan.getScheduleRule() != null && !plan.getScheduleRule().isBlank()) {
            Map<String, Object> raw = scheduleRuleService.parseJson(plan.getScheduleRule());
            return scheduleRuleService.parseRule(raw);
        }
        if (plan.getScheduledAt() == null) {
            return null;
        }
        ZoneId zone = ZoneId.systemDefault();
        LocalDate date = plan.getScheduledAt().atZone(zone).toLocalDate();
        LocalTime time = plan.getScheduledAt().atZone(zone).toLocalTime().withSecond(0).withNano(0);
        PlanScheduleRule rule = new PlanScheduleRule();
        rule.setFrequency(PlanScheduleFrequency.ONCE);
        rule.setInterval(1);
        rule.setStartDate(date);
        rule.setEndDate(date);
        rule.setWindowStart(time);
        rule.setWindowEnd(time.plusMinutes(DEFAULT_FALLBACK_WINDOW_MINUTES));
        rule.setTimezone(zone.getId());
        return rule;
    }

    private Map<Instant, PlanSchedule> loadExistingSchedules(
        Long planId,
        LocalDate rangeStart,
        LocalDate rangeEnd,
        String timezone
    ) {
        ZoneId zone = timezone == null || timezone.isBlank()
            ? ZoneId.systemDefault()
            : ZoneId.of(timezone);
        Instant startInstant = rangeStart.atStartOfDay(zone).toInstant();
        Instant endInstant = rangeEnd.plusDays(1).atStartOfDay(zone).toInstant();
        List<PlanSchedule> schedules = scheduleMapper.selectList(
            new LambdaQueryWrapper<PlanSchedule>()
                .eq(PlanSchedule::getPlanId, planId)
                .ge(PlanSchedule::getRunAt, startInstant)
                .lt(PlanSchedule::getRunAt, endInstant)
        );
        Map<Instant, PlanSchedule> result = new HashMap<>();
        for (PlanSchedule schedule : schedules) {
            if (schedule.getRunAt() != null) {
                result.put(schedule.getRunAt(), schedule);
            }
        }
        return result;
    }

    private PlanSchedule createSchedule(Long planId, PlanDtos.ScheduleItem item) {
        PlanSchedule schedule = new PlanSchedule();
        schedule.setPlanId(planId);
        schedule.setRunAt(item.runAt());
        schedule.setWindowStart(item.windowStart());
        schedule.setWindowEnd(item.windowEnd());
        schedule.setStatus("SCHEDULED");
        schedule.setNote(null);
        return schedule;
    }

    private void upsertSchedule(
        Long planId,
        PlanDtos.ScheduleItem item,
        PlanSchedule existing,
        String status,
        String note
    ) {
        PlanSchedule schedule = existing == null ? createSchedule(planId, item) : existing;
        if (schedule.getTaskId() != null) {
            return;
        }
        schedule.setStatus(status);
        schedule.setNote(note);
        if (schedule.getId() == null) {
            scheduleMapper.insert(schedule);
        } else {
            scheduleMapper.updateById(schedule);
        }
    }

    private String trimMessage(String message) {
        if (message == null) {
            return null;
        }
        String trimmed = message.trim();
        if (trimmed.length() <= 240) {
            return trimmed;
        }
        return trimmed.substring(0, 240);
    }

    private LocalDate resolveEndDate(PlanScheduleRule rule, LocalDate rangeStart, LocalDate endDate) {
        if (endDate != null) {
            return endDate;
        }
        if (rule.getEndDate() != null) {
            return rule.getEndDate();
        }
        return rangeStart.plusDays(DEFAULT_PREVIEW_DAYS - 1L);
    }

    private int clampLimit(Integer limit) {
        int resolved = limit == null ? DEFAULT_LIMIT : limit;
        if (resolved <= 0) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "schedule limit must be positive", resolved);
        }
        return Math.min(resolved, MAX_LIMIT);
    }
}
