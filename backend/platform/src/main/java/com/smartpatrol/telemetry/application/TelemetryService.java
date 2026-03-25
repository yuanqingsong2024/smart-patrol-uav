package com.smartpatrol.telemetry.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import com.smartpatrol.telemetry.api.TelemetryDtos;
import com.smartpatrol.telemetry.domain.TelemetryRecord;
import com.smartpatrol.telemetry.infrastructure.TelemetryMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TelemetryService {
    private final TelemetryMapper telemetryMapper;
    private final TaskWebSocketBroadcaster broadcaster;
    private final long maxTimeSkewSeconds;

    public TelemetryService(
        TelemetryMapper telemetryMapper,
        TaskWebSocketBroadcaster broadcaster,
        @Value("${telemetry.max-time-skew-seconds:300}") long maxTimeSkewSeconds
    ) {
        this.telemetryMapper = telemetryMapper;
        this.broadcaster = broadcaster;
        this.maxTimeSkewSeconds = maxTimeSkewSeconds;
    }

    public TelemetrySummary getSummary() {
        return new TelemetrySummary(0, 0);
    }

    public Optional<TelemetryRecord> getLatest(Long taskId) {
        Page<TelemetryRecord> page = new Page<>(1, 1);
        telemetryMapper.selectPage(
            page,
            new LambdaQueryWrapper<TelemetryRecord>()
                .eq(TelemetryRecord::getTaskId, taskId)
                .orderByDesc(TelemetryRecord::getRecordedAt)
        );
        TelemetryRecord record = page.getRecords().isEmpty() ? null : page.getRecords().get(0);
        return Optional.ofNullable(record);
    }

    public List<TelemetryRecord> getTrack(Long taskId, Integer limit) {
        int size = limit == null || limit <= 0 ? 100 : limit;
        int finalSize = Math.min(size, 1000);
        Page<TelemetryRecord> page = new Page<>(1, finalSize);
        telemetryMapper.selectPage(
            page,
            new LambdaQueryWrapper<TelemetryRecord>()
                .eq(TelemetryRecord::getTaskId, taskId)
                .orderByDesc(TelemetryRecord::getRecordedAt)
        );
        List<TelemetryRecord> records = page.getRecords();
        Collections.reverse(records);
        return records;
    }

    public TelemetryRecord record(Long taskId, TelemetryDtos.CreateTelemetryRequest request) {
        TelemetryRecord record = new TelemetryRecord();
        record.setTaskId(taskId);
        record.setDeviceId(request.deviceId());
        record.setLatitude(request.latitude());
        record.setLongitude(request.longitude());
        record.setAltitude(request.altitude());
        record.setBatteryLevel(request.batteryLevel());
        record.setRecordedAt(resolveRecordedAt(request.recordedAt()));
        telemetryMapper.insert(record);
        TelemetryRecord saved = record;
        broadcaster.broadcast("telemetry.latest", TelemetryDtos.TelemetryResponse.from(saved));
        if (saved.getBatteryLevel() != null && saved.getBatteryLevel() <= 20) {
            Map<String, Object> alert = new HashMap<>();
            alert.put("id", "battery-" + saved.getId());
            alert.put("level", "warning");
            alert.put("message", "电量低于20%");
            alert.put("timestamp", saved.getRecordedAt() == null ? Instant.now().toString() : saved.getRecordedAt().toString());
            alert.put("deviceId", saved.getDeviceId());
            alert.put("taskId", saved.getTaskId());
            broadcaster.broadcast("alert.stream", alert);
        }
        return saved;
    }

    private Instant resolveRecordedAt(Instant reportedAt) {
        Instant now = Instant.now();
        if (reportedAt == null) {
            return now;
        }
        long skew = Math.abs(Duration.between(reportedAt, now).getSeconds());
        if (skew > maxTimeSkewSeconds) {
            return now;
        }
        return reportedAt;
    }
}
