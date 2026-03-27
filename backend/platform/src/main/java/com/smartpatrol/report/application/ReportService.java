package com.smartpatrol.report.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceAsset;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.fleet.infrastructure.DeviceAssetMapper;
import com.smartpatrol.fleet.infrastructure.DeviceIssueMapper;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.mqtt.domain.MqttHmsAlert;
import com.smartpatrol.mqtt.infrastructure.MqttHmsAlertMapper;
import com.smartpatrol.personnel.domain.Pilot;
import com.smartpatrol.personnel.domain.PilotAssignment;
import com.smartpatrol.personnel.infrastructure.PilotAssignmentMapper;
import com.smartpatrol.personnel.infrastructure.PilotMapper;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.infrastructure.PlanMapper;
import com.smartpatrol.report.api.ReportDtos;
import com.smartpatrol.report.domain.ReportInspection;
import com.smartpatrol.report.infrastructure.ReportInspectionMapper;
import com.smartpatrol.route.domain.RouteEntity;
import com.smartpatrol.route.infrastructure.RouteMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.system.domain.Project;
import com.smartpatrol.system.infrastructure.ProjectMapper;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskStatus;
import com.smartpatrol.task.infrastructure.TaskMapper;
import com.smartpatrol.telemetry.domain.TelemetryRecord;
import com.smartpatrol.telemetry.infrastructure.TelemetryMapper;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final TaskMapper taskMapper;
    private final DeviceIssueMapper issueMapper;
    private final MqttHmsAlertMapper hmsAlertMapper;
    private final PilotAssignmentMapper assignmentMapper;
    private final PilotMapper pilotMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceAssetMapper deviceAssetMapper;
    private final PlanMapper planMapper;
    private final RouteMapper routeMapper;
    private final ProjectMapper projectMapper;
    private final ReportInspectionMapper inspectionMapper;
    private final TelemetryMapper telemetryMapper;
    private final ObjectMapper objectMapper;
    private final ReportProperties reportProperties;
    private final Map<String, CacheEntry<?>> cache = new ConcurrentHashMap<>();

    public ReportService(
        TaskMapper taskMapper,
        DeviceIssueMapper issueMapper,
        MqttHmsAlertMapper hmsAlertMapper,
        PilotAssignmentMapper assignmentMapper,
        PilotMapper pilotMapper,
        DeviceMapper deviceMapper,
        DeviceAssetMapper deviceAssetMapper,
        PlanMapper planMapper,
        RouteMapper routeMapper,
        ProjectMapper projectMapper,
        ReportInspectionMapper inspectionMapper,
        TelemetryMapper telemetryMapper,
        ObjectMapper objectMapper,
        ReportProperties reportProperties
    ) {
        this.taskMapper = taskMapper;
        this.issueMapper = issueMapper;
        this.hmsAlertMapper = hmsAlertMapper;
        this.assignmentMapper = assignmentMapper;
        this.pilotMapper = pilotMapper;
        this.deviceMapper = deviceMapper;
        this.deviceAssetMapper = deviceAssetMapper;
        this.planMapper = planMapper;
        this.routeMapper = routeMapper;
        this.projectMapper = projectMapper;
        this.inspectionMapper = inspectionMapper;
        this.telemetryMapper = telemetryMapper;
        this.objectMapper = objectMapper;
        this.reportProperties = reportProperties;
    }

    public ReportDtos.SummaryResponse summary(Instant startAt, Instant endAt, String timeRange, Long projectId, Long orgId) {
        TimeWindow window = resolveWindow(startAt, endAt, timeRange, projectId, orgId);
        return cached("summary", window, () -> {
            List<Task> tasks = loadTasks(window);
            long taskCount = tasks.size();
            long completed = tasks.stream().filter(task -> task.getStatus() == TaskStatus.COMPLETED).count();
            long flightCount = completed;
            long flightTime = tasks.stream().mapToLong(this::durationMinutes).sum();
            double flightDistance = roundDistance(sumDistanceKm(loadTelemetry(window)));
            double completionRate = taskCount == 0 ? 0 : (double) completed / (double) taskCount;

            Set<Long> filteredDeviceIds = window.filteredDeviceIds();
            List<DeviceIssue> issues = issueMapper.selectList(
                new LambdaQueryWrapper<DeviceIssue>()
                    .ge(DeviceIssue::getReportedAt, window.start())
                    .le(DeviceIssue::getReportedAt, window.end())
            ).stream()
                .filter(issue -> matchesIssueScope(issue, filteredDeviceIds))
                .collect(Collectors.toList());
            long issueCount = issues.size();
            Set<String> gatewaySns = loadGatewaySns(filteredDeviceIds);
            long hmsCount = hmsAlertMapper.selectList(
                new LambdaQueryWrapper<MqttHmsAlert>()
                    .ge(MqttHmsAlert::getReportedAt, window.start())
                    .le(MqttHmsAlert::getReportedAt, window.end())
            ).stream()
                .filter(alert -> !window.scopeFiltered() || gatewaySns.contains(alert.getGatewaySn()))
                .count();
            long alertCount = issueCount + hmsCount;
            long deviceExceptionCount = issues.stream()
                .filter(issue -> "DEVICE".equalsIgnoreCase(issue.getTargetType()))
                .count();

            return new ReportDtos.SummaryResponse(
                flightCount,
                flightTime,
                flightDistance,
                taskCount,
                completionRate,
                alertCount,
                deviceExceptionCount
            );
        });
    }

    public List<ReportDtos.TaskStatusResponse> taskStatus(Instant startAt, Instant endAt, String timeRange, Long projectId, Long orgId) {
        TimeWindow window = resolveWindow(startAt, endAt, timeRange, projectId, orgId);
        return cached("taskStatus", window, () -> {
            List<Task> tasks = loadTasks(window);
            Map<String, Long> counts = new HashMap<>();
            for (TaskStatus status : TaskStatus.values()) {
                counts.put(status.name(), 0L);
            }
            for (Task task : tasks) {
                TaskStatus status = task.getStatus();
                String key = status == null ? "UNKNOWN" : status.name();
                counts.put(key, counts.getOrDefault(key, 0L) + 1);
            }
            return counts.entrySet().stream()
                .map(entry -> new ReportDtos.TaskStatusResponse(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(ReportDtos.TaskStatusResponse::status))
                .collect(Collectors.toList());
        });
    }

    public List<ReportDtos.TrendPoint> flightTrends(
        String metric,
        Instant startAt,
        Instant endAt,
        String bucket,
        String timeRange,
        Long projectId,
        Long orgId
    ) {
        TimeWindow window = resolveWindow(startAt, endAt, timeRange, projectId, orgId);
        String resolvedMetric = normalizeMetric(metric);
        String bucketType = bucket == null || bucket.isBlank() ? "day" : bucket.trim().toLowerCase(Locale.ROOT);
        String cacheKey = String.join("|", "flightTrends", resolvedMetric, bucketType);
        return cached(cacheKey, window, () -> {
            List<Task> tasks = loadTasks(window);
            Map<String, Double> values = initBuckets(window, bucketType);
            for (Task task : tasks) {
                Instant anchor = task.getStartedAt() == null ? task.getCreatedAt() : task.getStartedAt();
                if (anchor == null) {
                    continue;
                }
                String key = formatBucket(anchor, bucketType);
                if (!values.containsKey(key)) {
                    continue;
                }
                double current = values.getOrDefault(key, 0D);
                double delta = switch (resolvedMetric) {
                    case "flighttime" -> durationMinutes(task);
                    case "flightcount" -> 1L;
                    default -> 0L;
                };
                values.put(key, current + delta);
            }
            if ("flightdistance".equals(resolvedMetric)) {
                accumulateDistanceByBucket(values, loadTelemetry(window), bucketType);
            }
            return values.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new ReportDtos.TrendPoint(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
        });
    }

    public List<ReportDtos.RankResponse> pilotRank(String metric, Instant startAt, Instant endAt, String timeRange, Long projectId, Long orgId) {
        TimeWindow window = resolveWindow(startAt, endAt, timeRange, projectId, orgId);
        String resolvedMetric = normalizeMetric(metric);
        String cacheKey = String.join("|", "pilotRank", resolvedMetric);
        return cached(cacheKey, window, () -> {
            Set<Long> taskIds = window.filteredTaskIds();
            List<PilotAssignment> assignments = assignmentMapper.selectList(
                new LambdaQueryWrapper<PilotAssignment>()
                    .ge(PilotAssignment::getStartAt, window.start())
                    .le(PilotAssignment::getStartAt, window.end())
            );
            Map<Long, Map<Long, Long>> byPilot = new HashMap<>();
            for (PilotAssignment assignment : assignments) {
                if (assignment.getPilotId() == null) {
                    continue;
                }
                if (assignment.getTaskId() == null || !taskIds.contains(assignment.getTaskId())) {
                    continue;
                }
                long pilotId = assignment.getPilotId();
                long taskKey = assignment.getTaskId() == null ? assignment.getId() : assignment.getTaskId();
                Map<Long, Long> taskMap = byPilot.computeIfAbsent(pilotId, key -> new HashMap<>());
                long delta = resolvedMetric.equals("flighttime")
                    ? durationMinutes(assignment.getStartAt(), assignment.getEndAt())
                    : 1L;
                taskMap.merge(taskKey, delta, Math::max);
            }
            Map<Long, Long> counters = new HashMap<>();
            for (Map.Entry<Long, Map<Long, Long>> entry : byPilot.entrySet()) {
                counters.put(entry.getKey(), entry.getValue().values().stream().mapToLong(Long::longValue).sum());
            }
            Map<Long, Pilot> pilots = loadPilots(counters.keySet());
            return counters.entrySet().stream()
                .map(entry -> new ReportDtos.RankResponse(
                    entry.getKey(),
                    pilots.get(entry.getKey()) == null ? "未知飞手" : pilots.get(entry.getKey()).getName(),
                    entry.getValue()
                ))
                .sorted(Comparator.comparingLong(ReportDtos.RankResponse::value).reversed())
                .collect(Collectors.toList());
        });
    }

    public List<ReportDtos.RankResponse> deviceExceptionRank(Instant startAt, Instant endAt, String timeRange, Long projectId, Long orgId) {
        TimeWindow window = resolveWindow(startAt, endAt, timeRange, projectId, orgId);
        return cached("deviceExceptionRank", window, () -> {
            Set<Long> deviceIds = window.filteredDeviceIds();
            List<DeviceIssue> issues = issueMapper.selectList(
                new LambdaQueryWrapper<DeviceIssue>()
                    .eq(DeviceIssue::getTargetType, "DEVICE")
                    .ge(DeviceIssue::getReportedAt, window.start())
                    .le(DeviceIssue::getReportedAt, window.end())
            );
            Map<Long, Long> counters = new HashMap<>();
            for (DeviceIssue issue : issues) {
                if (issue.getTargetId() == null) {
                    continue;
                }
                if (!deviceIds.contains(issue.getTargetId())) {
                    continue;
                }
                counters.put(issue.getTargetId(), counters.getOrDefault(issue.getTargetId(), 0L) + 1);
            }
            Map<Long, Device> devices = loadDevices(counters.keySet());
            return counters.entrySet().stream()
                .map(entry -> new ReportDtos.RankResponse(
                    entry.getKey(),
                    resolveDeviceName(devices.get(entry.getKey()), entry.getKey()),
                    entry.getValue()
                ))
                .sorted(Comparator.comparingLong(ReportDtos.RankResponse::value).reversed())
                .collect(Collectors.toList());
        });
    }

    @Transactional
    public ReportInspection createInspection(ReportDtos.InspectionCreateRequest request) {
        if (request == null || request.taskId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "taskId required", null);
        }
        Task task = taskMapper.selectById(request.taskId());
        if (task == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "task not found", request.taskId());
        }
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("flightTime", durationMinutes(task));
        metrics.put("flightDistance", roundDistance(sumDistanceKm(loadTelemetryByTask(task.getId()))));
        metrics.put("alerts", 0);
        String metricsJson = toJson(metrics);

        ReportInspection report = new ReportInspection();
        report.setTaskId(task.getId());
        report.setDeviceId(task.getDeviceId());
        report.setTitle(request.title() == null || request.title().isBlank() ? "巡检报告" : request.title());
        report.setSummary("任务状态：" + (task.getStatus() == null ? "UNKNOWN" : task.getStatus().name()));
        report.setMetrics(metricsJson);
        report.setTemplateCode(resolveTemplateCode(request.templateCode()));
        report.setSignature(generateSignature());
        report.setFileUrl(null);
        report.setPreviewUrl(null);
        inspectionMapper.insert(report);
        return report;
    }

    public ReportInspection getInspection(Long id) {
        ReportInspection report = inspectionMapper.selectById(id);
        if (report == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "report not found", id);
        }
        return report;
    }

    public Page<ReportInspection> pageInspections(long page, long size) {
        Page<ReportInspection> result = new Page<>(page <= 0 ? 1 : page, size <= 0 ? 20 : size);
        inspectionMapper.selectPage(result, new LambdaQueryWrapper<ReportInspection>().orderByDesc(ReportInspection::getCreatedAt));
        return result;
    }

    public Map<String, Object> parseMetrics(String raw) {
        if (raw == null || raw.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "invalid metrics json", ex.getMessage());
        }
    }

    private List<Task> loadTasks(TimeWindow window) {
        List<Task> tasks = taskMapper.selectList(
            new LambdaQueryWrapper<Task>()
                .ge(Task::getCreatedAt, window.start())
                .le(Task::getCreatedAt, window.end())
        );
        if (window.projectId() == null && window.orgId() == null) {
            return tasks;
        }
        if (tasks.isEmpty()) {
            return tasks;
        }
        Map<Long, Long> routeIdByPlanId = loadRouteIdByPlanId(tasks);
        Map<Long, Long> projectIdByPlanId = loadProjectIdByPlanId(routeIdByPlanId);
        Set<Long> matchedPlanIds = projectIdByPlanId.entrySet().stream()
            .filter(entry -> matchesProjectScope(entry.getValue(), window.projectId(), window.orgId()))
            .map(Map.Entry::getKey)
            .collect(Collectors.toSet());
        return tasks.stream()
            .filter(task -> task.getPlanId() != null && matchedPlanIds.contains(task.getPlanId()))
            .collect(Collectors.toList());
    }

    private List<TelemetryRecord> loadTelemetry(TimeWindow window) {
        List<TelemetryRecord> records = telemetryMapper.selectList(
            new LambdaQueryWrapper<TelemetryRecord>()
                .isNotNull(TelemetryRecord::getTaskId)
                .isNotNull(TelemetryRecord::getLatitude)
                .isNotNull(TelemetryRecord::getLongitude)
                .isNotNull(TelemetryRecord::getRecordedAt)
                .ge(TelemetryRecord::getRecordedAt, window.start())
                .le(TelemetryRecord::getRecordedAt, window.end())
                .orderByAsc(TelemetryRecord::getTaskId)
                .orderByAsc(TelemetryRecord::getRecordedAt)
                .orderByAsc(TelemetryRecord::getCreatedAt)
        );
        if (!window.scopeFiltered()) {
            return records;
        }
        return records.stream()
            .filter(record -> record.getTaskId() != null && window.filteredTaskIds().contains(record.getTaskId()))
            .collect(Collectors.toList());
    }

    private List<TelemetryRecord> loadTelemetryByTask(Long taskId) {
        if (taskId == null) {
            return List.of();
        }
        return telemetryMapper.selectList(
            new LambdaQueryWrapper<TelemetryRecord>()
                .eq(TelemetryRecord::getTaskId, taskId)
                .isNotNull(TelemetryRecord::getLatitude)
                .isNotNull(TelemetryRecord::getLongitude)
                .isNotNull(TelemetryRecord::getRecordedAt)
                .orderByAsc(TelemetryRecord::getRecordedAt)
                .orderByAsc(TelemetryRecord::getCreatedAt)
        );
    }

    private TimeWindow resolveWindow(Instant startAt, Instant endAt, String timeRange, Long projectId, Long orgId) {
        Instant end = endAt == null ? Instant.now() : endAt;
        Instant start = startAt == null ? end.minus(Duration.ofDays(resolveRangeDays(timeRange))) : startAt;
        if (end.isBefore(start)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "endAt before startAt", endAt == null ? null : endAt.toString());
        }
        List<Task> filteredTasks = loadTasksByScope(start, end, projectId, orgId);
        Set<Long> taskIds = filteredTasks.stream().map(Task::getId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> deviceIds = filteredTasks.stream().map(Task::getDeviceId).filter(Objects::nonNull).collect(Collectors.toSet());
        return new TimeWindow(start, end, projectId, orgId, projectId != null || orgId != null, taskIds, deviceIds);
    }

    private List<Task> loadTasksByScope(Instant start, Instant end, Long projectId, Long orgId) {
        List<Task> tasks = taskMapper.selectList(
            new LambdaQueryWrapper<Task>()
                .ge(Task::getCreatedAt, start)
                .le(Task::getCreatedAt, end)
        );
        if (projectId == null && orgId == null) {
            return tasks;
        }
        if (tasks.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> routeIdByPlanId = loadRouteIdByPlanId(tasks);
        Map<Long, Long> projectIdByPlanId = loadProjectIdByPlanId(routeIdByPlanId);
        return tasks.stream()
            .filter(task -> task.getPlanId() != null)
            .filter(task -> matchesProjectScope(projectIdByPlanId.get(task.getPlanId()), projectId, orgId))
            .collect(Collectors.toList());
    }

    private Map<Long, Long> loadRouteIdByPlanId(List<Task> tasks) {
        Set<Long> planIds = tasks.stream().map(Task::getPlanId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (planIds.isEmpty()) {
            return Map.of();
        }
        return planMapper.selectBatchIds(planIds).stream()
            .filter(plan -> plan.getId() != null && plan.getRouteId() != null)
            .collect(Collectors.toMap(Plan::getId, Plan::getRouteId));
    }

    private Map<Long, Long> loadProjectIdByPlanId(Map<Long, Long> routeIdByPlanId) {
        if (routeIdByPlanId.isEmpty()) {
            return Map.of();
        }
        Set<Long> routeIds = routeIdByPlanId.values().stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (routeIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> projectIdByRouteId = routeMapper.selectBatchIds(routeIds).stream()
            .filter(route -> route.getId() != null && route.getProjectId() != null && !route.getProjectId().isBlank())
            .collect(Collectors.toMap(RouteEntity::getId, route -> Long.parseLong(route.getProjectId())));
        Map<Long, Long> result = new HashMap<>();
        for (Map.Entry<Long, Long> entry : routeIdByPlanId.entrySet()) {
            Long projectId = projectIdByRouteId.get(entry.getValue());
            if (projectId != null) {
                result.put(entry.getKey(), projectId);
            }
        }
        return result;
    }

    private boolean matchesProjectScope(Long taskProjectId, Long projectId, Long orgId) {
        if (taskProjectId == null) {
            return false;
        }
        if (projectId != null && !projectId.equals(taskProjectId)) {
            return false;
        }
        if (orgId == null) {
            return true;
        }
        Project project = projectMapper.selectById(taskProjectId);
        return project != null && orgId.equals(project.getOrgId());
    }

    private boolean matchesIssueScope(DeviceIssue issue, Set<Long> filteredDeviceIds) {
        if (filteredDeviceIds == null) {
            return true;
        }
        if (!"DEVICE".equalsIgnoreCase(issue.getTargetType()) || issue.getTargetId() == null) {
            return false;
        }
        return filteredDeviceIds.contains(issue.getTargetId());
    }

    private Set<String> loadGatewaySns(Set<Long> filteredDeviceIds) {
        if (filteredDeviceIds == null) {
            return Set.of();
        }
        Map<Long, Device> devices = loadDevices(filteredDeviceIds);
        Set<String> deviceSns = devices.values().stream()
            .map(Device::getSerialNumber)
            .filter(sn -> sn != null && !sn.isBlank())
            .collect(Collectors.toSet());
        if (deviceSns.isEmpty()) {
            return Set.of();
        }
        return deviceAssetMapper.selectList(
            new LambdaQueryWrapper<DeviceAsset>()
                .in(DeviceAsset::getDeviceSn, deviceSns)
        ).stream()
            .map(DeviceAsset::getGatewaySn)
            .filter(sn -> sn != null && !sn.isBlank())
            .collect(Collectors.toSet());
    }

    private String normalizeMetric(String metric) {
        if (metric == null || metric.isBlank()) {
            return "flightcount";
        }
        return metric.trim().toLowerCase(Locale.ROOT);
    }

    private int resolveRangeDays(String timeRange) {
        if (timeRange == null || timeRange.isBlank()) {
            return Math.max(1, reportProperties.getDefaultWindowDays());
        }
        return switch (timeRange.trim().toLowerCase(Locale.ROOT)) {
            case "day" -> 1;
            case "week" -> 7;
            case "month" -> 30;
            default -> Math.max(1, reportProperties.getDefaultWindowDays());
        };
    }

    private Map<String, Double> initBuckets(TimeWindow window, String bucketType) {
        Map<String, Double> values = new HashMap<>();
        LocalDate cursor = LocalDate.ofInstant(window.start(), ZoneId.systemDefault());
        LocalDate end = LocalDate.ofInstant(window.end(), ZoneId.systemDefault());
        if ("month".equals(bucketType)) {
            LocalDate monthCursor = LocalDate.of(cursor.getYear(), cursor.getMonth(), 1);
            LocalDate monthEnd = LocalDate.of(end.getYear(), end.getMonth(), 1);
            while (!monthCursor.isAfter(monthEnd)) {
                values.put(formatBucket(monthCursor, bucketType), 0D);
                monthCursor = monthCursor.plusMonths(1);
            }
            return values;
        }
        while (!cursor.isAfter(end)) {
            values.put(formatBucket(cursor, bucketType), 0D);
            cursor = cursor.plusDays(1);
        }
        return values;
    }

    private String formatBucket(Instant instant, String bucketType) {
        if (instant == null) {
            return "unknown";
        }
        LocalDate date = LocalDate.ofInstant(instant, ZoneId.systemDefault());
        return formatBucket(date, bucketType);
    }

    private String formatBucket(LocalDate date, String bucketType) {
        if ("month".equals(bucketType)) {
            return date.format(MONTH_FORMAT);
        }
        return date.format(DATE_FORMAT);
    }

    private long durationMinutes(Task task) {
        return durationMinutes(task == null ? null : task.getStartedAt(), task == null ? null : task.getCompletedAt());
    }

    private long durationMinutes(Instant start, Instant end) {
        if (start == null || end == null || end.isBefore(start)) {
            return 0L;
        }
        return Duration.between(start, end).toMinutes();
    }

    private void accumulateDistanceByBucket(Map<String, Double> values, List<TelemetryRecord> records, String bucketType) {
        if (values == null || values.isEmpty() || records == null || records.isEmpty()) {
            return;
        }
        TelemetryRecord previous = null;
        for (TelemetryRecord current : records) {
            if (previous == null || !Objects.equals(previous.getTaskId(), current.getTaskId())) {
                previous = current;
                continue;
            }
            if (!isReasonableGap(previous, current)) {
                previous = current;
                continue;
            }
            String key = formatBucket(current.getRecordedAt(), bucketType);
            if (values.containsKey(key)) {
                values.put(key, values.getOrDefault(key, 0D) + haversineKm(previous, current));
            }
            previous = current;
        }
        values.replaceAll((key, value) -> roundDistance(value));
    }

    private double sumDistanceKm(List<TelemetryRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0D;
        }
        double total = 0D;
        TelemetryRecord previous = null;
        for (TelemetryRecord current : records) {
            if (previous == null || !Objects.equals(previous.getTaskId(), current.getTaskId())) {
                previous = current;
                continue;
            }
            if (isReasonableGap(previous, current)) {
                total += haversineKm(previous, current);
            }
            previous = current;
        }
        return total;
    }

    private boolean isReasonableGap(TelemetryRecord previous, TelemetryRecord current) {
        if (previous.getRecordedAt() == null || current.getRecordedAt() == null) {
            return false;
        }
        long seconds = ChronoUnit.SECONDS.between(previous.getRecordedAt(), current.getRecordedAt());
        return seconds > 0 && seconds < 6 * 3600;
    }

    private double haversineKm(TelemetryRecord from, TelemetryRecord to) {
        if (from.getLatitude() == null || from.getLongitude() == null || to.getLatitude() == null || to.getLongitude() == null) {
            return 0D;
        }
        double earthRadius = 6371D;
        double latDistance = Math.toRadians(to.getLatitude() - from.getLatitude());
        double lngDistance = Math.toRadians(to.getLongitude() - from.getLongitude());
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
            + Math.cos(Math.toRadians(from.getLatitude()))
            * Math.cos(Math.toRadians(to.getLatitude()))
            * Math.sin(lngDistance / 2) * Math.sin(lngDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }

    private double roundDistance(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private Map<Long, Pilot> loadPilots(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return pilotMapper.selectBatchIds(ids).stream()
            .collect(Collectors.toMap(Pilot::getId, pilot -> pilot));
    }

    private Map<Long, Device> loadDevices(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return deviceMapper.selectBatchIds(ids).stream()
            .collect(Collectors.toMap(Device::getId, device -> device));
    }

    private String resolveDeviceName(Device device, Long id) {
        if (device == null) {
            return id == null ? "未知设备" : "设备#" + id;
        }
        if (device.getName() != null && !device.getName().isBlank()) {
            return device.getName();
        }
        if (device.getSerialNumber() != null && !device.getSerialNumber().isBlank()) {
            return device.getSerialNumber();
        }
        return "设备#" + device.getId();
    }

    private String toJson(Map<String, Object> metrics) {
        if (metrics == null || metrics.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(metrics);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "encode metrics failed", ex.getMessage());
        }
    }

    private String resolveTemplateCode(String code) {
        if (code == null || code.isBlank()) {
            return "default";
        }
        return code.trim();
    }

    private String generateSignature() {
        return UUID.randomUUID().toString();
    }

    @SuppressWarnings("unchecked")
    private <T> T cached(String prefix, TimeWindow window, Supplier<T> supplier) {
        if (!reportProperties.isCacheEnabled()) {
            return supplier.get();
        }
        String key = prefix + "|" + window.start().toString() + "|" + window.end().toString() + "|" + window.projectId() + "|" + window.orgId();
        CacheEntry<T> entry = (CacheEntry<T>) cache.get(key);
        Instant now = Instant.now();
        if (entry != null && !entry.isExpired(now)) {
            return entry.value;
        }
        T value = supplier.get();
        cache.put(key, new CacheEntry<>(value, now.plusSeconds(reportProperties.getCacheTtlSeconds())));
        return value;
    }

    private static final class CacheEntry<T> {
        private final T value;
        private final Instant expiresAt;

        private CacheEntry(T value, Instant expiresAt) {
            this.value = value;
            this.expiresAt = expiresAt;
        }

        private boolean isExpired(Instant now) {
            return expiresAt == null || now.isAfter(expiresAt);
        }
    }

    private record TimeWindow(Instant start, Instant end, Long projectId, Long orgId, boolean scopeFiltered, Set<Long> filteredTaskIds, Set<Long> filteredDeviceIds) {}
}
