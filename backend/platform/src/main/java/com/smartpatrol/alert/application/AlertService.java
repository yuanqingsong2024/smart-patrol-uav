package com.smartpatrol.alert.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.alert.api.AlertDtos;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.fleet.infrastructure.DeviceIssueMapper;
import com.smartpatrol.fleet.infrastructure.DockMapper;
import com.smartpatrol.mqtt.domain.MqttHmsAlert;
import com.smartpatrol.mqtt.infrastructure.MqttHmsAlertMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class AlertService {
    private static final long DEFAULT_WINDOW_DAYS = 7L;

    private final DeviceIssueMapper issueMapper;
    private final MqttHmsAlertMapper hmsAlertMapper;
    private final DockMapper dockMapper;

    public AlertService(
        DeviceIssueMapper issueMapper,
        MqttHmsAlertMapper hmsAlertMapper,
        DockMapper dockMapper
    ) {
        this.issueMapper = issueMapper;
        this.hmsAlertMapper = hmsAlertMapper;
        this.dockMapper = dockMapper;
    }

    public AlertSummary getSummary() {
        long issueOpen = issueMapper.selectCount(
            new LambdaQueryWrapper<DeviceIssue>().eq(DeviceIssue::getStatus, "OPEN")
        );
        long issueAck = issueMapper.selectCount(
            new LambdaQueryWrapper<DeviceIssue>().eq(DeviceIssue::getStatus, "ACKED")
        );
        long issueClosed = issueMapper.selectCount(
            new LambdaQueryWrapper<DeviceIssue>().eq(DeviceIssue::getStatus, "CLOSED")
        );
        long hmsOpen = hmsAlertMapper.selectCount(
            new LambdaQueryWrapper<MqttHmsAlert>().eq(MqttHmsAlert::getStatus, "OPEN")
        );
        long hmsAck = hmsAlertMapper.selectCount(
            new LambdaQueryWrapper<MqttHmsAlert>().eq(MqttHmsAlert::getStatus, "ACKED")
        );
        long hmsClosed = hmsAlertMapper.selectCount(
            new LambdaQueryWrapper<MqttHmsAlert>().in(MqttHmsAlert::getStatus, "CLOSED", "CLEARED")
        );
        return new AlertSummary(issueOpen + hmsOpen, issueAck + hmsAck, issueClosed + hmsClosed);
    }

    public AlertDtos.AlertAggregateResponse aggregate(
        Instant from,
        Instant to,
        String bucket,
        String source,
        String targetType
    ) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minusSeconds(DEFAULT_WINDOW_DAYS * 24 * 3600) : from;
        String bucketValue = bucket == null || bucket.isBlank() ? "day" : bucket.trim().toLowerCase();
        String sourceValue = source == null || source.isBlank() ? "all" : source.trim().toLowerCase();
        ZoneId zoneId = ZoneId.systemDefault();

        List<AlertRecord> records = new ArrayList<>();
        if (!"hms".equals(sourceValue)) {
            records.addAll(loadIssueRecords(start, end, targetType));
        }
        if (!"issue".equals(sourceValue)) {
            records.addAll(loadHmsRecords(start, end));
        }

        Map<String, AlertDtos.AlertTargetAggregate> targetMap = new HashMap<>();
        Map<String, AlertTimeBucket> timeMap = new HashMap<>();
        Map<String, AlertDtos.AlertSourceAggregate> sourceMap = new HashMap<>();

        for (AlertRecord record : records) {
            String targetKey = record.targetType + "|" + (record.targetId == null ? "null" : record.targetId.toString());
            AlertDtos.AlertTargetAggregate targetAggregate = targetMap.get(targetKey);
            boolean isOpen = "OPEN".equals(record.status);
            if (targetAggregate == null) {
                targetAggregate = new AlertDtos.AlertTargetAggregate(
                    record.targetType,
                    record.targetId,
                    1L,
                    isOpen ? 1L : 0L,
                    record.timestamp
                );
            } else {
                targetAggregate = new AlertDtos.AlertTargetAggregate(
                    targetAggregate.targetType(),
                    targetAggregate.targetId(),
                    targetAggregate.total() + 1,
                    targetAggregate.open() + (isOpen ? 1 : 0),
                    latest(targetAggregate.latestAt(), record.timestamp)
                );
            }
            targetMap.put(targetKey, targetAggregate);

            String bucketKey = formatBucket(record.timestamp, bucketValue, zoneId);
            AlertTimeBucket timeAggregate = timeMap.get(bucketKey);
            if (timeAggregate == null) {
                timeAggregate = new AlertTimeBucket(bucketKey, 1L, isOpen ? 1L : 0L);
            } else {
                timeAggregate = new AlertTimeBucket(
                    bucketKey,
                    timeAggregate.total + 1,
                    timeAggregate.open + (isOpen ? 1 : 0)
                );
            }
            timeMap.put(bucketKey, timeAggregate);

            AlertDtos.AlertSourceAggregate sourceAggregate = sourceMap.get(record.source);
            if (sourceAggregate == null) {
                sourceAggregate = new AlertDtos.AlertSourceAggregate(record.source, 1L, isOpen ? 1L : 0L);
            } else {
                sourceAggregate = new AlertDtos.AlertSourceAggregate(
                    sourceAggregate.source(),
                    sourceAggregate.total() + 1,
                    sourceAggregate.open() + (isOpen ? 1 : 0)
                );
            }
            sourceMap.put(record.source, sourceAggregate);
        }

        List<AlertDtos.AlertTargetAggregate> targets = new ArrayList<>(targetMap.values());
        targets.sort(Comparator.comparingLong(AlertDtos.AlertTargetAggregate::total).reversed()
            .thenComparing(AlertDtos.AlertTargetAggregate::latestAt, Comparator.nullsLast(Comparator.reverseOrder())));

        List<AlertDtos.AlertTimeAggregate> times = new ArrayList<>();
        timeMap.values().stream()
            .sorted(Comparator.comparing(bucketItem -> bucketItem.bucket))
            .forEach(item -> times.add(new AlertDtos.AlertTimeAggregate(item.bucket, item.total, item.open)));

        List<AlertDtos.AlertSourceAggregate> sources = new ArrayList<>(sourceMap.values());
        sources.sort(Comparator.comparing(AlertDtos.AlertSourceAggregate::source));

        return new AlertDtos.AlertAggregateResponse(start, end, bucketValue, targets, times, sources);
    }

    private List<AlertRecord> loadIssueRecords(Instant from, Instant to, String targetType) {
        LambdaQueryWrapper<DeviceIssue> wrapper = new LambdaQueryWrapper<DeviceIssue>()
            .ge(DeviceIssue::getCreatedAt, from)
            .le(DeviceIssue::getCreatedAt, to);
        if (targetType != null && !targetType.isBlank()) {
            wrapper.eq(DeviceIssue::getTargetType, targetType.trim().toUpperCase());
        }
        List<DeviceIssue> issues = issueMapper.selectList(wrapper);
        List<AlertRecord> records = new ArrayList<>();
        for (DeviceIssue issue : issues) {
            Instant timestamp = issue.getReportedAt() == null ? issue.getCreatedAt() : issue.getReportedAt();
            if (timestamp == null || timestamp.isBefore(from) || timestamp.isAfter(to)) {
                continue;
            }
            records.add(new AlertRecord(
                "issue",
                issue.getTargetType(),
                issue.getTargetId(),
                normalizeStatus(issue.getStatus()),
                timestamp
            ));
        }
        return records;
    }

    private List<AlertRecord> loadHmsRecords(Instant from, Instant to) {
        LambdaQueryWrapper<MqttHmsAlert> wrapper = new LambdaQueryWrapper<MqttHmsAlert>()
            .ge(MqttHmsAlert::getReportedAt, from)
            .le(MqttHmsAlert::getReportedAt, to);
        List<MqttHmsAlert> alerts = hmsAlertMapper.selectList(wrapper);
        Map<String, Long> dockIdByCode = resolveDockIds(alerts);
        List<AlertRecord> records = new ArrayList<>();
        for (MqttHmsAlert alert : alerts) {
            Instant timestamp = alert.getReportedAt();
            if (timestamp == null || timestamp.isBefore(from) || timestamp.isAfter(to)) {
                continue;
            }
            Long dockId = dockIdByCode.get(alert.getGatewaySn());
            records.add(new AlertRecord(
                "hms",
                dockId == null ? "GATEWAY" : "DOCK",
                dockId,
                normalizeStatus(alert.getStatus()),
                timestamp
            ));
        }
        return records;
    }

    private Map<String, Long> resolveDockIds(List<MqttHmsAlert> alerts) {
        Set<String> codes = new HashSet<>();
        for (MqttHmsAlert alert : alerts) {
            if (alert.getGatewaySn() != null && !alert.getGatewaySn().isBlank()) {
                codes.add(alert.getGatewaySn());
            }
        }
        Map<String, Long> mapping = new HashMap<>();
        if (codes.isEmpty()) {
            return mapping;
        }
        List<DockSite> docks = dockMapper.selectList(
            new LambdaQueryWrapper<DockSite>().in(DockSite::getCode, codes)
        );
        for (DockSite dock : docks) {
            if (dock.getCode() != null && dock.getId() != null) {
                mapping.put(dock.getCode(), dock.getId());
            }
        }
        return mapping;
    }

    private String normalizeStatus(String status) {
        if (status == null) {
            return "OPEN";
        }
        return status.trim().toUpperCase();
    }

    private Instant latest(Instant a, Instant b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.isAfter(b) ? a : b;
    }

    private String formatBucket(Instant timestamp, String bucket, ZoneId zoneId) {
        if (timestamp == null) {
            return "unknown";
        }
        if ("hour".equals(bucket)) {
            LocalDateTime hour = LocalDateTime.ofInstant(timestamp, zoneId)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);
            return hour.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }
        LocalDate date = LocalDate.ofInstant(timestamp, zoneId);
        return date.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    private record AlertRecord(
        String source,
        String targetType,
        Long targetId,
        String status,
        Instant timestamp
    ) {}

    private static class AlertTimeBucket {
        private final String bucket;
        private final long total;
        private final long open;

        private AlertTimeBucket(String bucket, long total, long open) {
            this.bucket = bucket;
            this.total = total;
            this.open = open;
        }
    }
}
