package com.smartpatrol.task.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceBinding;
import com.smartpatrol.fleet.domain.DeviceStatus;
import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.fleet.domain.DockStatus;
import com.smartpatrol.fleet.infrastructure.DeviceBindingMapper;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.fleet.infrastructure.DockMapper;
import com.smartpatrol.mqtt.api.MqttPropertyDtos;
import com.smartpatrol.mqtt.application.MqttPropertyService;
import com.smartpatrol.plan.api.PlanDtos;
import com.smartpatrol.plan.application.PlanDjiTaskModelService;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.task.api.TaskExtraDtos;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskDispatchAudit;
import com.smartpatrol.task.infrastructure.TaskDispatchAuditMapper;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TaskWaylineService {
    private static final String ACTION_UPLOAD = "UPLOAD";
    private static final String ACTION_EXECUTE = "EXECUTE";
    private static final String ACTION_CANCEL = "CANCEL";
    private static final int MAX_NOTE_LENGTH = 240;

    private final TaskService taskService;
    private final TaskDispatchAuditMapper dispatchAuditMapper;
    private final MqttPropertyService mqttPropertyService;
    private final PlanDjiTaskModelService planDjiTaskModelService;
    private final DeviceMapper deviceMapper;
    private final DeviceBindingMapper bindingMapper;
    private final DockMapper dockMapper;
    private final ObjectMapper objectMapper;
    private final int defaultMinBattery;
    private final long idempotencySeconds;
    private final String uploadMethod;
    private final String executeMethod;
    private final String cancelMethod;

    public TaskWaylineService(
        TaskService taskService,
        TaskDispatchAuditMapper dispatchAuditMapper,
        MqttPropertyService mqttPropertyService,
        PlanDjiTaskModelService planDjiTaskModelService,
        DeviceMapper deviceMapper,
        DeviceBindingMapper bindingMapper,
        DockMapper dockMapper,
        ObjectMapper objectMapper,
        @Value("${task.wayline.min-battery:30}") int defaultMinBattery,
        @Value("${task.wayline.idempotency-seconds:60}") long idempotencySeconds,
        @Value("${mqtt.wayline.upload-method:wayline/upload}") String uploadMethod,
        @Value("${mqtt.wayline.execute-method:wayline/execute}") String executeMethod,
        @Value("${mqtt.wayline.cancel-method:wayline/cancel}") String cancelMethod
    ) {
        this.taskService = taskService;
        this.dispatchAuditMapper = dispatchAuditMapper;
        this.mqttPropertyService = mqttPropertyService;
        this.planDjiTaskModelService = planDjiTaskModelService;
        this.deviceMapper = deviceMapper;
        this.bindingMapper = bindingMapper;
        this.dockMapper = dockMapper;
        this.objectMapper = objectMapper;
        this.defaultMinBattery = Math.max(defaultMinBattery, 1);
        this.idempotencySeconds = Math.max(idempotencySeconds, 1);
        this.uploadMethod = uploadMethod;
        this.executeMethod = executeMethod;
        this.cancelMethod = cancelMethod;
    }

    public TaskExtraDtos.WaylineCommandResponse upload(Long taskId, TaskExtraDtos.WaylineUploadRequest request) {
        Task task = taskService.get(taskId);
        String requestId = normalizeRequestId(request == null ? null : request.requestId());
        TaskDispatchAudit existing = findIdempotent(taskId, requestId, ACTION_UPLOAD);
        if (existing != null) {
            return toWaylineResponse(existing);
        }
        String gatewaySn = resolveGatewaySn(task, request == null ? null : request.gatewaySn(),
            request == null ? null : request.requireDockOnline());
        Device device = loadDevice(task);
        runPrechecks(device, request == null ? null : request.requireOnline(), request == null ? null : request.minBattery());
        PlanDtos.DjiTaskModelResponse model = resolveModel(task, request == null ? null : request.version());
        Map<String, Object> payload = request != null && request.payload() != null && !request.payload().isEmpty()
            ? request.payload()
            : model.model();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("taskId", task.getId());
        data.put("planId", task.getPlanId());
        data.put("deviceId", task.getDeviceId());
        data.put("routeId", model.routeId());
        data.put("wayline", payload);
        if (request != null && request.resourceKey() != null && !request.resourceKey().isBlank()) {
            data.put("resourceKey", request.resourceKey().trim());
        }
        if (request != null && request.metadata() != null && !request.metadata().isEmpty()) {
            data.put("metadata", request.metadata());
        }
        data.put("precheck", buildPrecheck(request));
        MqttPropertyDtos.PropertySetResponse mqttResponse = mqttPropertyService.createRequest(gatewaySn, uploadMethod, data);
        TaskDispatchAudit audit = buildDispatchAudit(task, requestId, ACTION_UPLOAD, gatewaySn, mqttResponse, data,
            request == null ? null : request.note());
        dispatchAuditMapper.insert(audit);
        return toWaylineResponse(audit);
    }

    public TaskExtraDtos.WaylineCommandResponse execute(Long taskId, TaskExtraDtos.WaylineExecuteRequest request) {
        Task task = taskService.get(taskId);
        String requestId = normalizeRequestId(request == null ? null : request.requestId());
        TaskDispatchAudit existing = findIdempotent(taskId, requestId, ACTION_EXECUTE);
        if (existing != null) {
            return toWaylineResponse(existing);
        }
        String gatewaySn = resolveGatewaySn(task, request == null ? null : request.gatewaySn(),
            request == null ? null : request.requireDockOnline());
        Device device = loadDevice(task);
        runPrechecks(device, request == null ? null : request.requireOnline(), request == null ? null : request.minBattery());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("taskId", task.getId());
        data.put("planId", task.getPlanId());
        data.put("deviceId", task.getDeviceId());
        if (request != null && request.uploadRequestId() != null && !request.uploadRequestId().isBlank()) {
            data.put("uploadRequestId", request.uploadRequestId().trim());
        }
        if (request != null && request.uploadDispatchId() != null && !request.uploadDispatchId().isBlank()) {
            data.put("uploadDispatchId", request.uploadDispatchId().trim());
        }
        if (request != null && request.resourceKey() != null && !request.resourceKey().isBlank()) {
            data.put("resourceKey", request.resourceKey().trim());
        }
        if (request != null && request.metadata() != null && !request.metadata().isEmpty()) {
            data.put("metadata", request.metadata());
        }
        data.put("precheck", buildPrecheck(request));
        MqttPropertyDtos.PropertySetResponse mqttResponse = mqttPropertyService.createRequest(gatewaySn, executeMethod, data);
        TaskDispatchAudit audit = buildDispatchAudit(task, requestId, ACTION_EXECUTE, gatewaySn, mqttResponse, data,
            request == null ? null : request.note());
        dispatchAuditMapper.insert(audit);
        return toWaylineResponse(audit);
    }

    public TaskExtraDtos.WaylineCommandResponse cancel(Long taskId, TaskExtraDtos.WaylineCancelRequest request) {
        Task task = taskService.get(taskId);
        String requestId = normalizeRequestId(request == null ? null : request.requestId());
        TaskDispatchAudit existing = findIdempotent(taskId, requestId, ACTION_CANCEL);
        if (existing != null) {
            return toWaylineResponse(existing);
        }
        String gatewaySn = resolveGatewaySn(task, request == null ? null : request.gatewaySn(), null);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("taskId", task.getId());
        data.put("planId", task.getPlanId());
        data.put("deviceId", task.getDeviceId());
        MqttPropertyDtos.PropertySetResponse mqttResponse = mqttPropertyService.createRequest(gatewaySn, cancelMethod, data);
        TaskDispatchAudit audit = buildDispatchAudit(task, requestId, ACTION_CANCEL, gatewaySn, mqttResponse, data,
            request == null ? null : request.note());
        dispatchAuditMapper.insert(audit);
        return toWaylineResponse(audit);
    }

    public TaskExtraDtos.WaylineProgressResponse reportProgress(
        Long taskId,
        TaskExtraDtos.WaylineProgressRequest request
    ) {
        TaskExtraDtos.TaskStatusReportResponse report = taskService.reportStatus(
            taskId,
            new TaskExtraDtos.TaskStatusReportRequest(
                "DJI",
                request == null ? null : request.status(),
                request == null ? null : request.stage(),
                request == null ? null : request.message(),
                request == null ? null : request.reportedAt()
            )
        );
        return new TaskExtraDtos.WaylineProgressResponse(
            report.previousStatus(),
            report.mappedStatus(),
            report.updated(),
            request == null ? null : request.progress(),
            report.timestamp()
        );
    }

    private TaskDispatchAudit buildDispatchAudit(
        Task task,
        String requestId,
        String action,
        String gatewaySn,
        MqttPropertyDtos.PropertySetResponse response,
        Map<String, Object> data,
        String note
    ) {
        TaskDispatchAudit audit = new TaskDispatchAudit();
        audit.setTaskId(task.getId());
        audit.setPlanId(task.getPlanId());
        audit.setDeviceId(task.getDeviceId());
        audit.setRequestId(requestId);
        audit.setAction(action);
        audit.setGatewaySn(gatewaySn);
        audit.setMqttCommandId(response.commandId());
        audit.setTid(response.tid());
        audit.setBid(response.bid());
        audit.setStatus(response.status());
        audit.setRetryCount(0);
        audit.setPayload(writePayload(data));
        audit.setMessage(trimNote(note));
        audit.setDispatchedAt(response.sentAt());
        return audit;
    }

    private TaskExtraDtos.WaylineCommandResponse toWaylineResponse(TaskDispatchAudit audit) {
        return new TaskExtraDtos.WaylineCommandResponse(
            audit.getId() == null ? null : audit.getId().toString(),
            audit.getRequestId(),
            audit.getAction(),
            audit.getGatewaySn(),
            audit.getMqttCommandId(),
            audit.getTid(),
            audit.getBid(),
            audit.getStatus(),
            audit.getDispatchedAt(),
            readPayload(audit.getPayload())
        );
    }

    private TaskDispatchAudit findIdempotent(Long taskId, String requestId, String action) {
        if (requestId != null) {
            TaskDispatchAudit existing = dispatchAuditMapper.selectOne(
                new LambdaQueryWrapper<TaskDispatchAudit>()
                    .eq(TaskDispatchAudit::getTaskId, taskId)
                    .eq(TaskDispatchAudit::getRequestId, requestId)
                    .orderByDesc(TaskDispatchAudit::getDispatchedAt)
                    .last("limit 1")
            );
            if (existing != null) {
                return existing;
            }
        }
        Instant cutoff = Instant.now().minusSeconds(idempotencySeconds);
        return dispatchAuditMapper.selectOne(
            new LambdaQueryWrapper<TaskDispatchAudit>()
                .eq(TaskDispatchAudit::getTaskId, taskId)
                .eq(TaskDispatchAudit::getAction, action)
                .eq(TaskDispatchAudit::getStatus, "SENT")
                .ge(TaskDispatchAudit::getDispatchedAt, cutoff)
                .orderByDesc(TaskDispatchAudit::getDispatchedAt)
                .last("limit 1")
        );
    }

    private String resolveGatewaySn(Task task, String gatewaySnOverride, Boolean requireDockOnline) {
        if (gatewaySnOverride != null && !gatewaySnOverride.isBlank()) {
            return gatewaySnOverride.trim();
        }
        if (task.getDeviceId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Task deviceId required", task.getId());
        }
        DeviceBinding binding = bindingMapper.selectOne(
            new LambdaQueryWrapper<DeviceBinding>()
                .eq(DeviceBinding::getDeviceId, task.getDeviceId())
                .eq(DeviceBinding::getStatus, "BOUND")
                .orderByDesc(DeviceBinding::getBoundAt)
                .last("limit 1")
        );
        if (binding == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Device binding not found", task.getDeviceId());
        }
        DockSite dock = dockMapper.selectById(binding.getDockId());
        if (dock == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Dock not found", binding.getDockId());
        }
        boolean requireOnline = requireDockOnline == null || requireDockOnline;
        if (requireOnline && dock.getStatus() != DockStatus.ONLINE) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Dock offline", dock.getStatus().name());
        }
        if (dock.getCode() == null || dock.getCode().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Dock code required for gatewaySn", dock.getId());
        }
        return dock.getCode().trim();
    }

    private Device loadDevice(Task task) {
        if (task.getDeviceId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Task deviceId required", task.getId());
        }
        Device device = deviceMapper.selectById(task.getDeviceId());
        if (device == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Device not found", task.getDeviceId());
        }
        return device;
    }

    private void runPrechecks(Device device, Boolean requireOnline, Integer minBattery) {
        boolean mustOnline = requireOnline == null || requireOnline;
        if (mustOnline && device.getStatus() != DeviceStatus.ONLINE) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Device offline", device.getStatus().name());
        }
        int threshold = minBattery == null ? defaultMinBattery : Math.max(minBattery, 1);
        Integer battery = device.getBatteryLevel();
        if (battery != null && battery < threshold) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Battery too low", battery);
        }
    }

    private Map<String, Object> buildPrecheck(TaskExtraDtos.WaylineUploadRequest request) {
        int minBattery = request == null || request.minBattery() == null
            ? defaultMinBattery
            : Math.max(request.minBattery(), 1);
        boolean requireOnline = request == null || request.requireOnline() == null || request.requireOnline();
        boolean requireDockOnline = request == null || request.requireDockOnline() == null || request.requireDockOnline();
        return Map.of(
            "minBattery", minBattery,
            "requireOnline", requireOnline,
            "requireDockOnline", requireDockOnline
        );
    }

    private Map<String, Object> buildPrecheck(TaskExtraDtos.WaylineExecuteRequest request) {
        int minBattery = request == null || request.minBattery() == null
            ? defaultMinBattery
            : Math.max(request.minBattery(), 1);
        boolean requireOnline = request == null || request.requireOnline() == null || request.requireOnline();
        boolean requireDockOnline = request == null || request.requireDockOnline() == null || request.requireDockOnline();
        return Map.of(
            "minBattery", minBattery,
            "requireOnline", requireOnline,
            "requireDockOnline", requireDockOnline
        );
    }

    private PlanDtos.DjiTaskModelResponse resolveModel(Task task, String version) {
        if (task.getPlanId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "PlanId required for task", task.getId());
        }
        return planDjiTaskModelService.build(task.getPlanId(), version);
    }

    private String normalizeRequestId(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return requestId.trim();
    }

    private String writePayload(Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid payload", ex.getMessage());
        }
    }

    private Map<String, Object> readPayload(String payload) {
        if (payload == null || payload.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(payload, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid payload", ex.getMessage());
        }
    }

    private String trimNote(String note) {
        if (note == null) {
            return null;
        }
        String trimmed = note.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() <= MAX_NOTE_LENGTH) {
            return trimmed;
        }
        return trimmed.substring(0, MAX_NOTE_LENGTH);
    }
}
