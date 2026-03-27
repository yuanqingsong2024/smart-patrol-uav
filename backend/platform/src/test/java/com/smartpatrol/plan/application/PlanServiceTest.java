package com.smartpatrol.plan.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartpatrol.plan.api.PlanDtos;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.domain.PlanApproval;
import com.smartpatrol.plan.domain.PlanStatus;
import com.smartpatrol.plan.infrastructure.PlanApprovalMapper;
import com.smartpatrol.plan.infrastructure.PlanMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.task.application.TaskService;
import com.smartpatrol.task.domain.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlanServiceTest {
    @Mock
    private PlanMapper planMapper;
    @Mock
    private PlanApprovalMapper approvalMapper;
    @Mock
    private TaskService taskService;
    @Mock
    private PlanScheduleRuleService scheduleRuleService;

    private PlanService planService;

    @BeforeEach
    void setUp() {
        planService = new PlanService(planMapper, approvalMapper, taskService, scheduleRuleService);
    }

    @Test
    void submitShouldMoveDraftPlanToSubmitted() {
        Plan plan = plan(1L, PlanStatus.DRAFT);
        when(planMapper.selectById(1L)).thenReturn(plan);

        Plan result = planService.submit(1L);

        assertEquals(PlanStatus.SUBMITTED, result.getStatus());
        verify(planMapper).updateById(plan);
    }

    @Test
    void approveShouldMoveSubmittedPlanToApprovedAndCreateTask() {
        Plan plan = plan(2L, PlanStatus.SUBMITTED);
        Task createdTask = new Task();
        createdTask.setId(99L);
        when(planMapper.selectById(2L)).thenReturn(plan);
        when(taskService.createFromPlan(plan)).thenReturn(createdTask);

        Plan result = planService.approve(2L);

        assertEquals(PlanStatus.APPROVED, result.getStatus());
        verify(planMapper).updateById(plan);
        verify(taskService).createFromPlan(plan);
        verify(approvalMapper).insert(any(PlanApproval.class));
    }

    @Test
    void approveShouldRejectPlanOutsideSubmittedState() {
        Plan plan = plan(3L, PlanStatus.DRAFT);
        when(planMapper.selectById(3L)).thenReturn(plan);

        assertThrows(ApiException.class, () -> planService.approve(3L));

        verify(planMapper, never()).updateById(any(Plan.class));
        verify(taskService, never()).createFromPlan(any(Plan.class));
    }

    @Test
    void rejectShouldRequireReason() {
        assertThrows(ApiException.class, () -> planService.reject(4L, new PlanDtos.ReviewPlanRequest(" ")));

        verify(planMapper, never()).selectById(any());
        verify(approvalMapper, never()).insert(any(PlanApproval.class));
    }

    private Plan plan(Long id, PlanStatus status) {
        Plan plan = new Plan();
        plan.setId(id);
        plan.setName("巡检计划");
        plan.setDeviceId(11L);
        plan.setRouteId(22L);
        plan.setStatus(status);
        return plan;
    }
}
