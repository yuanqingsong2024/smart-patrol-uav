package com.smartpatrol.task.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import com.smartpatrol.task.application.TaskDispatchService;
import com.smartpatrol.task.application.TaskService;
import com.smartpatrol.task.application.TaskWaylineService;
import com.smartpatrol.task.application.TaskTrackService;
import com.smartpatrol.task.domain.Task;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {
    private final TaskService taskService;
    private final TaskDispatchService taskDispatchService;
    private final TaskWaylineService taskWaylineService;
    private final TaskTrackService taskTrackService;

    public TaskController(
        TaskService taskService,
        TaskDispatchService taskDispatchService,
        TaskWaylineService taskWaylineService,
        TaskTrackService taskTrackService
    ) {
        this.taskService = taskService;
        this.taskDispatchService = taskDispatchService;
        this.taskWaylineService = taskWaylineService;
        this.taskTrackService = taskTrackService;
    }

    @GetMapping
    @SaCheckPermission("task.view")
    public ApiResponse<Object> list(@RequestParam(required = false) Long planId,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(required = false) Long deviceId,
                                    @RequestParam(required = false) Long page,
                                    @RequestParam(required = false) Long size) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<TaskDtos.TaskResponse> response = PageResponse.from(
                taskService.page(planId, status, deviceId, p, s).convert(TaskDtos.TaskResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<TaskDtos.TaskResponse> tasks = taskService.list(planId, status, deviceId).stream()
            .map(TaskDtos.TaskResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(tasks);
    }

    @GetMapping("/{id}")
    @SaCheckPermission("task.view")
    public ApiResponse<TaskDtos.TaskResponse> get(@PathVariable Long id) {
        Task task = taskService.get(id);
        return ApiResponse.ok(TaskDtos.TaskResponse.from(task));
    }

    @PostMapping("/{id}/start")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskDtos.TaskResponse> start(@PathVariable Long id) {
        Task task = taskService.start(id);
        return ApiResponse.ok(TaskDtos.TaskResponse.from(task));
    }

    @PostMapping("/{id}/cancel")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskDtos.TaskResponse> cancel(@PathVariable Long id) {
        Task task = taskService.cancel(id);
        return ApiResponse.ok(TaskDtos.TaskResponse.from(task));
    }

    @PostMapping("/{id}/suspend")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskDtos.TaskResponse> suspend(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskSuspendRequest request
    ) {
        Task task = taskService.suspend(id, request);
        return ApiResponse.ok(TaskDtos.TaskResponse.from(task));
    }

    @PostMapping("/{id}/resume")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskDtos.TaskResponse> resume(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskResumeRequest request
    ) {
        Task task = taskService.resume(id, request);
        return ApiResponse.ok(TaskDtos.TaskResponse.from(task));
    }

    @PostMapping("/{id}/emergency")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskDtos.TaskResponse> emergency(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskEmergencyRequest request
    ) {
        Task task = taskService.emergency(id, request);
        return ApiResponse.ok(TaskDtos.TaskResponse.from(task));
    }

    @PostMapping("/{id}/complete")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskDtos.TaskResponse> complete(@PathVariable Long id) {
        Task task = taskService.complete(id);
        return ApiResponse.ok(TaskDtos.TaskResponse.from(task));
    }

    @GetMapping("/{id}/summary")
    @SaCheckPermission("task.view")
    public ApiResponse<TaskExtraDtos.TaskSummaryResponse> summary(@PathVariable Long id) {
        return ApiResponse.ok(taskService.summary(id));
    }

    @GetMapping("/{id}/streams")
    @SaCheckPermission("task.view")
    public ApiResponse<List<TaskExtraDtos.StreamInfoResponse>> streams(@PathVariable Long id) {
        return ApiResponse.ok(taskService.streams(id));
    }

    @PostMapping("/{id}/control")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskControlResponse> control(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskControlRequest request
    ) {
        return ApiResponse.ok(taskService.control(id, request));
    }

    @PostMapping("/{id}/control/ack")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskCommandAckResponse> acknowledge(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskCommandAckRequest request
    ) {
        return ApiResponse.ok(taskService.acknowledge(id, request));
    }

    @PostMapping("/{id}/status/report")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskStatusReportResponse> reportStatus(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskStatusReportRequest request
    ) {
        return ApiResponse.ok(taskService.reportStatus(id, request));
    }

    @GetMapping("/{id}/status/reports")
    @SaCheckPermission("task.view")
    public ApiResponse<List<TaskExtraDtos.TaskStatusReportResponse>> statusReports(@PathVariable Long id) {
        return ApiResponse.ok(taskService.statusReports(id));
    }

    @GetMapping("/{id}/status/audits")
    @SaCheckPermission("task.view")
    public ApiResponse<List<TaskExtraDtos.TaskStatusAuditResponse>> statusAudits(@PathVariable Long id) {
        return ApiResponse.ok(taskService.statusAudits(id));
    }

    @PostMapping("/{id}/status/force")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskForceStatusResponse> forceStatus(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskForceStatusRequest request
    ) {
        return ApiResponse.ok(taskService.forceStatus(id, request));
    }

    @GetMapping("/{id}/track")
    @SaCheckPermission("task.view")
    public ApiResponse<TaskExtraDtos.TaskTrackResponse> track(
        @PathVariable Long id,
        @RequestParam(required = false) java.time.Instant startAt,
        @RequestParam(required = false) java.time.Instant endAt,
        @RequestParam(required = false) Integer limit,
        @RequestParam(required = false) Integer stepSeconds
    ) {
        return ApiResponse.ok(taskTrackService.track(id, startAt, endAt, limit, stepSeconds));
    }

    @GetMapping("/{id}/replay")
    @SaCheckPermission("task.view")
    public ApiResponse<TaskExtraDtos.TaskReplayResponse> replay(
        @PathVariable Long id,
        @RequestParam(required = false) java.time.Instant startAt,
        @RequestParam(required = false) java.time.Instant endAt,
        @RequestParam(required = false) Integer stepSeconds,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(taskTrackService.replay(id, startAt, endAt, stepSeconds, limit));
    }

    @GetMapping("/{id}/commands")
    @SaCheckPermission("task.view")
    public ApiResponse<List<TaskExtraDtos.TaskCommandAuditResponse>> commands(@PathVariable Long id) {
        return ApiResponse.ok(taskService.commandAudits(id));
    }

    @PostMapping("/{id}/dispatch")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskDispatchResponse> dispatch(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskDispatchRequest request
    ) {
        return ApiResponse.ok(taskDispatchService.dispatch(id, request));
    }

    @PostMapping("/{id}/dispatch/retry")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskDispatchResponse> retryDispatch(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskDispatchRetryRequest request
    ) {
        return ApiResponse.ok(taskDispatchService.retry(id, request));
    }

    @PostMapping("/{id}/dispatch/timeout-check")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskDispatchTimeoutResponse> checkDispatchTimeout(
        @PathVariable Long id
    ) {
        return ApiResponse.ok(taskDispatchService.checkTimeouts(id));
    }

    @PostMapping("/{id}/dispatch/ack")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.TaskDispatchAckResponse> dispatchAck(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.TaskDispatchAckRequest request
    ) {
        return ApiResponse.ok(taskDispatchService.acknowledge(id, request));
    }

    @GetMapping("/{id}/dispatches")
    @SaCheckPermission("task.view")
    public ApiResponse<List<TaskExtraDtos.TaskDispatchRecordResponse>> dispatches(@PathVariable Long id) {
        return ApiResponse.ok(taskDispatchService.list(id));
    }

    @PostMapping("/{id}/wayline/upload")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.WaylineCommandResponse> uploadWayline(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.WaylineUploadRequest request
    ) {
        return ApiResponse.ok(taskWaylineService.upload(id, request));
    }

    @PostMapping("/{id}/wayline/execute")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.WaylineCommandResponse> executeWayline(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.WaylineExecuteRequest request
    ) {
        return ApiResponse.ok(taskWaylineService.execute(id, request));
    }

    @PostMapping("/{id}/wayline/cancel")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.WaylineCommandResponse> cancelWayline(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.WaylineCancelRequest request
    ) {
        return ApiResponse.ok(taskWaylineService.cancel(id, request));
    }

    @PostMapping("/{id}/wayline/progress")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.WaylineProgressResponse> reportWaylineProgress(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.WaylineProgressRequest request
    ) {
        return ApiResponse.ok(taskWaylineService.reportProgress(id, request));
    }

    @GetMapping("/{id}/commands/metrics")
    @SaCheckPermission("task.view")
    public ApiResponse<TaskExtraDtos.CommandMetricsResponse> commandMetrics(@PathVariable Long id) {
        return ApiResponse.ok(taskService.commandMetrics(id));
    }

    @PostMapping("/{id}/streams/heartbeat")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.StreamHeartbeatResponse> heartbeat(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.StreamHeartbeatRequest request
    ) {
        return ApiResponse.ok(taskService.heartbeat(id, request));
    }

    @GetMapping("/{id}/streams/stats")
    @SaCheckPermission("task.view")
    public ApiResponse<List<TaskExtraDtos.StreamStatsResponse>> streamStats(@PathVariable Long id) {
        return ApiResponse.ok(taskService.streamStats(id));
    }

    @PostMapping("/{id}/streams/sign")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.StreamSignResponse> signStream(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.StreamSignRequest request
    ) {
        return ApiResponse.ok(taskService.signStream(id, request));
    }

    @GetMapping("/{id}/ai/events")
    @SaCheckPermission("task.view")
    public ApiResponse<List<TaskExtraDtos.AiEventResponse>> aiEvents(@PathVariable Long id) {
        return ApiResponse.ok(taskService.aiEvents(id));
    }

    @PostMapping("/{id}/ai/events")
    @SaCheckPermission("task.manage")
    public ApiResponse<TaskExtraDtos.AiEventResponse> createAiEvent(
        @PathVariable Long id,
        @RequestBody TaskExtraDtos.CreateAiEventRequest request
    ) {
        return ApiResponse.ok(taskService.createAiEvent(id, request));
    }
}
