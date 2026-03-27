package com.smartpatrol.dashboard.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.alert.application.AlertService;
import com.smartpatrol.alert.application.AlertSummary;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.fleet.domain.DeviceStatus;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.fleet.infrastructure.DeviceIssueMapper;
import com.smartpatrol.mqtt.domain.MqttHmsAlert;
import com.smartpatrol.mqtt.infrastructure.MqttHmsAlertMapper;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.domain.PlanStatus;
import com.smartpatrol.plan.infrastructure.PlanMapper;
import com.smartpatrol.personnel.domain.Pilot;
import com.smartpatrol.personnel.domain.PilotAssignment;
import com.smartpatrol.personnel.domain.PilotAssignmentStatus;
import com.smartpatrol.personnel.domain.PilotStatus;
import com.smartpatrol.personnel.infrastructure.PilotAssignmentMapper;
import com.smartpatrol.personnel.infrastructure.PilotMapper;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskStatus;
import com.smartpatrol.task.infrastructure.TaskMapper;
import com.smartpatrol.telemetry.domain.TelemetryRecord;
import com.smartpatrol.telemetry.infrastructure.TelemetryMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class OverviewService {
    private static final int DEFAULT_MAP_LIMIT = 200;
    private static final int MAX_MAP_LIMIT = 1000;
    private static final int DEFAULT_TREND_DAYS = 7;
    private static final int MAX_TREND_DAYS = 180;
    private static final int MAX_TREND_POINTS = 30;

    private final DeviceMapper deviceMapper;
    private final PlanMapper planMapper;
    private final TaskMapper taskMapper;
    private final TelemetryMapper telemetryMapper;
    private final PilotMapper pilotMapper;
    private final PilotAssignmentMapper pilotAssignmentMapper;
    private final DeviceIssueMapper deviceIssueMapper;
    private final MqttHmsAlertMapper hmsAlertMapper;
    private final AlertService alertService;
    private final DashboardProperties dashboardProperties;
    private final Map<String, CacheEntry<?>> cache = new ConcurrentHashMap<>();

    public OverviewService(
        DeviceMapper deviceMapper,
        PlanMapper planMapper,
        TaskMapper taskMapper,
        TelemetryMapper telemetryMapper,
        PilotMapper pilotMapper,
        PilotAssignmentMapper pilotAssignmentMapper,
        DeviceIssueMapper deviceIssueMapper,
        MqttHmsAlertMapper hmsAlertMapper,
        AlertService alertService,
        DashboardProperties dashboardProperties
    ) {
        this.deviceMapper = deviceMapper;
        this.planMapper = planMapper;
        this.taskMapper = taskMapper;
        this.telemetryMapper = telemetryMapper;
        this.pilotMapper = pilotMapper;
        this.pilotAssignmentMapper = pilotAssignmentMapper;
        this.deviceIssueMapper = deviceIssueMapper;
        this.hmsAlertMapper = hmsAlertMapper;
        this.alertService = alertService;
        this.dashboardProperties = dashboardProperties;
    }

    public OverviewMetrics getMetrics() {
        return cached("metrics", dashboardProperties.getMetricsCacheTtlSeconds(), () -> {
            long deviceTotal = deviceMapper.selectCount(null);
            long deviceOnline = deviceMapper.selectCount(
                new LambdaQueryWrapper<Device>().eq(Device::getStatus, DeviceStatus.ONLINE)
            );
            long deviceOffline = deviceMapper.selectCount(
                new LambdaQueryWrapper<Device>().eq(Device::getStatus, DeviceStatus.OFFLINE)
            );
            long pilotTotal = pilotMapper.selectCount(null);
            long pilotAssigned = pilotMapper.selectCount(
                new LambdaQueryWrapper<Pilot>().eq(Pilot::getStatus, PilotStatus.ASSIGNED)
            );
            long planTotal = planMapper.selectCount(null);
            long planSubmitted = planMapper.selectCount(
                new LambdaQueryWrapper<Plan>().eq(Plan::getStatus, PlanStatus.SUBMITTED)
            );
            long taskTotal = taskMapper.selectCount(null);
            long taskRunning = taskMapper.selectCount(
                new LambdaQueryWrapper<Task>().eq(Task::getStatus, TaskStatus.RUNNING)
            );
            long taskCompleted = taskMapper.selectCount(
                new LambdaQueryWrapper<Task>().eq(Task::getStatus, TaskStatus.COMPLETED)
            );
            AlertSummary alertSummary = alertService.getSummary();
            FlightSummary flightSummary = computeFlightSummary();
            return new OverviewMetrics(
                deviceTotal,
                deviceOnline,
                deviceOffline,
                pilotTotal,
                pilotAssigned,
                planTotal,
                planSubmitted,
                taskTotal,
                taskRunning,
                taskCompleted,
                alertSummary.open(),
                flightSummary.distanceKm(),
                flightSummary.hours()
            );
        });
    }

    public List<MapPoint> getMapPoints(Integer limit) {
        return getMapPointsInternal(limit, null);
    }

    public List<DeviceSummaryCard> getDeviceSummaryCards(Integer limit) {
        List<Device> devices = deviceMapper.selectList(null);
        Map<Long, Device> deviceMap = devices.stream()
            .filter(device -> device.getId() != null)
            .collect(Collectors.toMap(Device::getId, device -> device));
        List<MapPoint> points = getMapPointsInternal(limit == null ? 3 : limit, null);
        List<DeviceSummaryCard> cards = new ArrayList<>();
        int index = 1;
        for (MapPoint point : points.stream().limit(limit == null ? 3 : Math.max(limit, 1)).toList()) {
            Device device = point.deviceId() == null ? null : deviceMap.get(point.deviceId());
            cards.add(new DeviceSummaryCard(
                point.deviceId(),
                "设备信息 " + index++,
                point.deviceName(),
                device == null ? "-" : device.getSerialNumber(),
                point.status(),
                device == null ? null : device.getHealthStatus(),
                point.batteryLevel(),
                point.latitude(),
                point.longitude(),
                point.recordedAt(),
                device == null ? null : device.getLastSeenAt()
            ));
        }
        return cards;
    }

    public List<MapCluster> getMapClusters(
        Integer zoom,
        Double minLat,
        Double maxLat,
        Double minLng,
        Double maxLng,
        Integer limit
    ) {
        Bounds bounds = Bounds.from(minLat, maxLat, minLng, maxLng);
        List<MapPoint> points = getMapPointsInternal(limit, bounds);
        if (points.isEmpty()) {
            return List.of();
        }
        double step = resolveClusterStep(zoom);
        Map<String, ClusterAccumulator> clusters = new LinkedHashMap<>();
        for (MapPoint point : points) {
            if (point.latitude() == null || point.longitude() == null) {
                continue;
            }
            double lat = point.latitude();
            double lng = point.longitude();
            if (bounds != null && !bounds.contains(lat, lng)) {
                continue;
            }
            long latIndex = (long) Math.floor(lat / step);
            long lngIndex = (long) Math.floor(lng / step);
            String key = latIndex + ":" + lngIndex;
            clusters.computeIfAbsent(key, k -> new ClusterAccumulator(latIndex, lngIndex)).add(point);
        }
        int size = resolveMapLimit(limit);
        List<MapCluster> results = new ArrayList<>();
        for (ClusterAccumulator accumulator : clusters.values()) {
            results.add(accumulator.toCluster(step));
            if (results.size() >= size) {
                break;
            }
        }
        return results;
    }

    private List<MapPoint> getMapPointsInternal(Integer limit, Bounds bounds) {
        List<Device> devices = deviceMapper.selectList(null);
        if (devices.isEmpty()) {
            return List.of();
        }
        Set<Long> deviceIds = devices.stream()
            .map(Device::getId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        if (deviceIds.isEmpty()) {
            return List.of();
        }

        int size = resolveMapLimit(limit);
        Page<TelemetryRecord> page = new Page<>(1, size);
        LambdaQueryWrapper<TelemetryRecord> wrapper = new LambdaQueryWrapper<TelemetryRecord>()
            .in(TelemetryRecord::getDeviceId, deviceIds)
            .orderByDesc(TelemetryRecord::getRecordedAt);
        if (bounds != null && bounds.hasLatBounds()) {
            wrapper.ge(TelemetryRecord::getLatitude, bounds.minLat())
                .le(TelemetryRecord::getLatitude, bounds.maxLat());
        }
        if (bounds != null && bounds.hasLngBounds()) {
            wrapper.ge(TelemetryRecord::getLongitude, bounds.minLng())
                .le(TelemetryRecord::getLongitude, bounds.maxLng());
        }
        telemetryMapper.selectPage(page, wrapper);
        Map<Long, TelemetryRecord> latestByDevice = new LinkedHashMap<>();
        for (TelemetryRecord record : page.getRecords()) {
            if (record.getDeviceId() == null) {
                continue;
            }
            latestByDevice.putIfAbsent(record.getDeviceId(), record);
        }

        List<MapPoint> points = new ArrayList<>();
        for (Device device : devices) {
            TelemetryRecord record = latestByDevice.get(device.getId());
            points.add(new MapPoint(
                device.getId(),
                device.getName() == null || device.getName().isBlank()
                    ? device.getSerialNumber()
                    : device.getName(),
                device.getStatus() == null ? null : device.getStatus().name(),
                record == null ? null : record.getLatitude(),
                record == null ? null : record.getLongitude(),
                record == null ? null : record.getAltitude(),
                record == null ? null : record.getBatteryLevel(),
                record == null ? null : record.getRecordedAt()
            ));
        }
        return points;
    }

    public List<TrendPoint> getTrends(Integer days) {
        int finalDays = days == null ? DEFAULT_TREND_DAYS : Math.min(Math.max(days, 1), MAX_TREND_DAYS);
        int bucketSize = (int) Math.ceil((double) finalDays / MAX_TREND_POINTS);
        ZoneId zoneId = ZoneId.systemDefault();
        LocalDate endDate = LocalDate.now(zoneId);
        LocalDate startDate = endDate.minusDays(finalDays - 1L);
        Instant startInstant = startDate.atStartOfDay(zoneId).toInstant();

        List<Task> createdTasks = taskMapper.selectList(
            new LambdaQueryWrapper<Task>().ge(Task::getCreatedAt, startInstant)
        );
        List<Task> completedTasks = taskMapper.selectList(
            new LambdaQueryWrapper<Task>().ge(Task::getCompletedAt, startInstant)
        );

        int bucketCount = (int) Math.ceil((double) finalDays / bucketSize);
        long[] createdBuckets = new long[bucketCount];
        long[] completedBuckets = new long[bucketCount];

        for (Task task : createdTasks) {
            LocalDate date = task.getCreatedAt() == null ? null : task.getCreatedAt().atZone(zoneId).toLocalDate();
            int index = resolveBucketIndex(startDate, date, finalDays, bucketSize);
            if (index >= 0) {
                createdBuckets[index]++;
            }
        }

        for (Task task : completedTasks) {
            LocalDate date = task.getCompletedAt() == null ? null : task.getCompletedAt().atZone(zoneId).toLocalDate();
            int index = resolveBucketIndex(startDate, date, finalDays, bucketSize);
            if (index >= 0) {
                completedBuckets[index]++;
            }
        }

        List<TrendPoint> points = new ArrayList<>();
        for (int i = 0; i < bucketCount; i++) {
            LocalDate bucketStart = startDate.plusDays((long) i * bucketSize);
            points.add(new TrendPoint(bucketStart.toString(), createdBuckets[i], completedBuckets[i]));
        }
        return points;
    }

    public List<AlertFeedItem> getAlerts(Integer limit) {
        int finalLimit = limit == null ? 8 : Math.min(Math.max(limit, 1), 20);
        List<AlertFeedItem> items = new ArrayList<>();

        List<DeviceIssue> issues = deviceIssueMapper.selectList(
            new LambdaQueryWrapper<DeviceIssue>()
                .orderByDesc(DeviceIssue::getReportedAt)
                .orderByDesc(DeviceIssue::getCreatedAt)
                .last("limit " + finalLimit)
        );
        for (DeviceIssue issue : issues) {
            Instant timestamp = issue.getReportedAt() == null ? issue.getCreatedAt() : issue.getReportedAt();
            items.add(new AlertFeedItem(
                String.valueOf(issue.getId()),
                normalizeAlertLevel(issue.getLevel()),
                issue.getTitle() == null || issue.getTitle().isBlank() ? "设备告警" : issue.getTitle(),
                "issue",
                timestamp
            ));
        }

        List<MqttHmsAlert> hmsAlerts = hmsAlertMapper.selectList(
            new LambdaQueryWrapper<MqttHmsAlert>()
                .orderByDesc(MqttHmsAlert::getReportedAt)
                .last("limit " + finalLimit)
        );
        for (MqttHmsAlert alert : hmsAlerts) {
            items.add(new AlertFeedItem(
                alert.getCode() == null ? String.valueOf(alert.getId()) : alert.getCode(),
                normalizeAlertLevel(alert.getSeverity()),
                alert.getMessage() == null || alert.getMessage().isBlank() ? "HMS 告警" : alert.getMessage(),
                "hms",
                alert.getReportedAt()
            ));
        }

        return items.stream()
            .sorted(Comparator.comparing(AlertFeedItem::timestamp, Comparator.nullsLast(Comparator.reverseOrder())))
            .limit(finalLimit)
            .toList();
    }

    public WeatherSnapshot getWeather() {
        return new WeatherSnapshot(
            dashboardProperties.getWeatherIcon(),
            dashboardProperties.getWeatherMinTemperature(),
            dashboardProperties.getWeatherMaxTemperature(),
            dashboardProperties.getWeatherCondition()
        );
    }

    private FlightSummary computeFlightSummary() {
        List<TelemetryRecord> records = telemetryMapper.selectList(
            new LambdaQueryWrapper<TelemetryRecord>()
                .isNotNull(TelemetryRecord::getTaskId)
                .isNotNull(TelemetryRecord::getLatitude)
                .isNotNull(TelemetryRecord::getLongitude)
                .isNotNull(TelemetryRecord::getRecordedAt)
                .orderByAsc(TelemetryRecord::getTaskId)
                .orderByAsc(TelemetryRecord::getRecordedAt)
        );
        if (records.isEmpty()) {
            return new FlightSummary(0D, 0D);
        }

        double totalMeters = 0D;
        double totalHours = 0D;
        TelemetryRecord previous = null;
        for (TelemetryRecord current : records) {
            if (previous == null || !Objects.equals(previous.getTaskId(), current.getTaskId())) {
                previous = current;
                continue;
            }
            totalMeters += haversineMeters(previous, current);
            long seconds = ChronoUnit.SECONDS.between(previous.getRecordedAt(), current.getRecordedAt());
            if (seconds > 0 && seconds < 6 * 3600) {
                totalHours += seconds / 3600D;
            }
            previous = current;
        }
        return new FlightSummary(round(totalMeters / 1000D), round(totalHours));
    }

    private double haversineMeters(TelemetryRecord from, TelemetryRecord to) {
        if (from.getLatitude() == null || from.getLongitude() == null || to.getLatitude() == null || to.getLongitude() == null) {
            return 0D;
        }
        double earthRadius = 6371000D;
        double latDistance = Math.toRadians(to.getLatitude() - from.getLatitude());
        double lngDistance = Math.toRadians(to.getLongitude() - from.getLongitude());
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
            + Math.cos(Math.toRadians(from.getLatitude()))
            * Math.cos(Math.toRadians(to.getLatitude()))
            * Math.sin(lngDistance / 2) * Math.sin(lngDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }

    private double round(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private String normalizeAlertLevel(String level) {
        if (level == null || level.isBlank()) {
            return "info";
        }
        String normalized = level.trim().toLowerCase();
        if (normalized.contains("critical") || normalized.contains("fatal") || normalized.contains("high")) {
            return "critical";
        }
        if (normalized.contains("warn") || normalized.contains("medium")) {
            return "warning";
        }
        return "info";
    }

    private record FlightSummary(double distanceKm, double hours) {
    }

    private int resolveBucketIndex(LocalDate startDate, LocalDate date, int totalDays, int bucketSize) {
        if (date == null) {
            return -1;
        }
        long diff = java.time.temporal.ChronoUnit.DAYS.between(startDate, date);
        if (diff < 0 || diff >= totalDays) {
            return -1;
        }
        return (int) (diff / bucketSize);
    }

    private int resolveMapLimit(Integer limit) {
        return limit == null ? DEFAULT_MAP_LIMIT : Math.min(Math.max(limit, 1), MAX_MAP_LIMIT);
    }

    private double resolveClusterStep(Integer zoom) {
        if (zoom == null) {
            return 0.2;
        }
        if (zoom <= 6) {
            return 1.0;
        }
        if (zoom <= 8) {
            return 0.5;
        }
        if (zoom <= 10) {
            return 0.2;
        }
        if (zoom <= 12) {
            return 0.05;
        }
        if (zoom <= 14) {
            return 0.02;
        }
        return 0.005;
    }

    private static final class ClusterAccumulator {
        private final long latIndex;
        private final long lngIndex;
        private long total;
        private long online;
        private long offline;
        private long maintenance;

        private ClusterAccumulator(long latIndex, long lngIndex) {
            this.latIndex = latIndex;
            this.lngIndex = lngIndex;
        }

        private void add(MapPoint point) {
            total++;
            if ("ONLINE".equalsIgnoreCase(point.status())) {
                online++;
            } else if ("OFFLINE".equalsIgnoreCase(point.status())) {
                offline++;
            } else if ("MAINTENANCE".equalsIgnoreCase(point.status())) {
                maintenance++;
            }
        }

        private MapCluster toCluster(double step) {
            double centerLat = (latIndex + 0.5d) * step;
            double centerLng = (lngIndex + 0.5d) * step;
            return new MapCluster(centerLat, centerLng, total, online, offline, maintenance);
        }
    }

    private record Bounds(Double minLat, Double maxLat, Double minLng, Double maxLng) {
        private static Bounds from(Double minLat, Double maxLat, Double minLng, Double maxLng) {
            if (minLat == null && maxLat == null && minLng == null && maxLng == null) {
                return null;
            }
            Double resolvedMinLat = minLat;
            Double resolvedMaxLat = maxLat;
            if (minLat != null && maxLat != null && minLat > maxLat) {
                resolvedMinLat = maxLat;
                resolvedMaxLat = minLat;
            }
            Double resolvedMinLng = minLng;
            Double resolvedMaxLng = maxLng;
            if (minLng != null && maxLng != null && minLng > maxLng) {
                resolvedMinLng = maxLng;
                resolvedMaxLng = minLng;
            }
            return new Bounds(resolvedMinLat, resolvedMaxLat, resolvedMinLng, resolvedMaxLng);
        }

        private boolean hasLatBounds() {
            return minLat != null && maxLat != null;
        }

        private boolean hasLngBounds() {
            return minLng != null && maxLng != null;
        }

        private boolean contains(double lat, double lng) {
            if (hasLatBounds() && (lat < minLat || lat > maxLat)) {
                return false;
            }
            if (hasLngBounds() && (lng < minLng || lng > maxLng)) {
                return false;
            }
            return true;
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T cached(String key, int ttlSeconds, Supplier<T> supplier) {
        if (!dashboardProperties.isCacheEnabled() || ttlSeconds <= 0) {
            return supplier.get();
        }
        CacheEntry<T> entry = (CacheEntry<T>) cache.get(key);
        Instant now = Instant.now();
        if (entry != null && !entry.isExpired(now)) {
            return entry.value;
        }
        T value = supplier.get();
        cache.put(key, new CacheEntry<>(value, now.plusSeconds(ttlSeconds)));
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
}
