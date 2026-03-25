package com.smartpatrol.task.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.task.api.TaskExtraDtos;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.infrastructure.TaskMapper;
import com.smartpatrol.telemetry.domain.TelemetryRecord;
import com.smartpatrol.telemetry.infrastructure.TelemetryMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class TaskTrackService {
    private static final int DEFAULT_LIMIT = 1000;
    private static final int MAX_LIMIT = 5000;
    private static final int DEFAULT_REPLAY_STEP_SECONDS = 5;

    private final TaskMapper taskMapper;
    private final TelemetryMapper telemetryMapper;

    public TaskTrackService(TaskMapper taskMapper, TelemetryMapper telemetryMapper) {
        this.taskMapper = taskMapper;
        this.telemetryMapper = telemetryMapper;
    }

    public TaskExtraDtos.TaskTrackResponse track(
        Long taskId,
        Instant startAt,
        Instant endAt,
        Integer limit,
        Integer stepSeconds
    ) {
        Task task = getTask(taskId);
        int resolvedLimit = clampLimit(limit);
        int totalPoints = countRecords(taskId, startAt, endAt);
        List<TelemetryRecord> records = loadRecords(taskId, startAt, endAt, resolvedLimit);
        List<TelemetryRecord> sampled = sample(records, stepSeconds);
        return new TaskExtraDtos.TaskTrackResponse(
            task.getId(),
            totalPoints,
            sampled.size(),
            stepSeconds,
            startAt,
            endAt,
            toPoints(sampled)
        );
    }

    public TaskExtraDtos.TaskReplayResponse replay(
        Long taskId,
        Instant startAt,
        Instant endAt,
        Integer stepSeconds,
        Integer limit
    ) {
        Task task = getTask(taskId);
        int resolvedLimit = clampLimit(limit);
        int totalPoints = countRecords(taskId, startAt, endAt);
        int resolvedStep = stepSeconds == null || stepSeconds <= 0 ? DEFAULT_REPLAY_STEP_SECONDS : stepSeconds;
        List<TelemetryRecord> records = loadRecords(taskId, startAt, endAt, resolvedLimit);
        List<TelemetryRecord> sampled = sample(records, resolvedStep);
        return new TaskExtraDtos.TaskReplayResponse(
            task.getId(),
            totalPoints,
            sampled.size(),
            resolvedStep,
            startAt,
            endAt,
            toPoints(sampled)
        );
    }

    private Task getTask(Long taskId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Task not found", String.valueOf(taskId));
        }
        return task;
    }

    private int countRecords(Long taskId, Instant startAt, Instant endAt) {
        long count = telemetryMapper.selectCount(buildWrapper(taskId, startAt, endAt));
        return (int) Math.min(count, Integer.MAX_VALUE);
    }

    private List<TelemetryRecord> loadRecords(Long taskId, Instant startAt, Instant endAt, int limit) {
        LambdaQueryWrapper<TelemetryRecord> wrapper = buildWrapper(taskId, startAt, endAt);
        wrapper.orderByAsc(TelemetryRecord::getRecordedAt)
            .orderByAsc(TelemetryRecord::getCreatedAt)
            .last("limit " + limit);
        return telemetryMapper.selectList(wrapper);
    }

    private LambdaQueryWrapper<TelemetryRecord> buildWrapper(Long taskId, Instant startAt, Instant endAt) {
        LambdaQueryWrapper<TelemetryRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TelemetryRecord::getTaskId, taskId);
        if (startAt != null) {
            wrapper.ge(TelemetryRecord::getRecordedAt, startAt);
        }
        if (endAt != null) {
            wrapper.le(TelemetryRecord::getRecordedAt, endAt);
        }
        return wrapper;
    }

    private List<TelemetryRecord> sample(List<TelemetryRecord> records, Integer stepSeconds) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        if (stepSeconds == null || stepSeconds <= 0) {
            return records;
        }
        List<TelemetryRecord> sampled = new ArrayList<>();
        Instant last = null;
        for (TelemetryRecord record : records) {
            Instant timestamp = record.getRecordedAt();
            if (timestamp == null) {
                timestamp = record.getCreatedAt();
            }
            if (timestamp == null) {
                continue;
            }
            if (last == null || Duration.between(last, timestamp).getSeconds() >= stepSeconds) {
                sampled.add(record);
                last = timestamp;
            }
        }
        return sampled;
    }

    private List<TaskExtraDtos.TaskTrackPoint> toPoints(List<TelemetryRecord> records) {
        List<TaskExtraDtos.TaskTrackPoint> points = new ArrayList<>();
        for (TelemetryRecord record : records) {
            points.add(new TaskExtraDtos.TaskTrackPoint(
                record.getLatitude(),
                record.getLongitude(),
                record.getAltitude(),
                record.getBatteryLevel(),
                record.getRecordedAt() == null ? record.getCreatedAt() : record.getRecordedAt()
            ));
        }
        return points;
    }

    private int clampLimit(Integer limit) {
        int resolved = limit == null ? DEFAULT_LIMIT : limit;
        if (resolved <= 0) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "limit must be positive", resolved);
        }
        return Math.min(resolved, MAX_LIMIT);
    }
}
