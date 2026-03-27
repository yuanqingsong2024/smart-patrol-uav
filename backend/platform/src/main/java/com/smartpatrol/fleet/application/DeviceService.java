package com.smartpatrol.fleet.application;

import com.smartpatrol.fleet.api.DeviceDtos;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.fleet.domain.DeviceStatus;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.fleet.infrastructure.DeviceIssueMapper;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DeviceService {
    private final DeviceMapper deviceMapper;
    private final DeviceIssueMapper issueMapper;
    private final TaskWebSocketBroadcaster broadcaster;
    private final int lowBatteryThreshold;
    private final long alertSuppressionSeconds;

    public DeviceService(
        DeviceMapper deviceMapper,
        DeviceIssueMapper issueMapper,
        TaskWebSocketBroadcaster broadcaster,
        @Value("${device.alert.low-battery-threshold:20}") int lowBatteryThreshold,
        @Value("${device.alert.suppression-seconds:900}") long alertSuppressionSeconds
    ) {
        this.deviceMapper = deviceMapper;
        this.issueMapper = issueMapper;
        this.broadcaster = broadcaster;
        this.lowBatteryThreshold = Math.max(lowBatteryThreshold, 1);
        this.alertSuppressionSeconds = Math.max(alertSuppressionSeconds, 60);
    }

    public List<Device> list(String status, String keyword) {
        LambdaQueryWrapper<Device> wrapper = buildWrapper(status, keyword);
        return deviceMapper.selectList(wrapper);
    }

    public IPage<Device> page(long page, long size, String status, String keyword) {
        Page<Device> pager = new Page<>(page, size);
        LambdaQueryWrapper<Device> wrapper = buildWrapper(status, keyword);
        return deviceMapper.selectPage(pager, wrapper);
    }

    public Device get(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Device not found", String.valueOf(id));
        }
        return device;
    }

    public Device create(DeviceDtos.CreateDeviceRequest request) {
        Device device = new Device();
        device.setSerialNumber(request.serialNumber());
        device.setName(request.name());
        device.setStatus(request.status() == null ? DeviceStatus.OFFLINE : request.status());
        device.setBatteryLevel(request.batteryLevel());
        deviceMapper.insert(device);
        return device;
    }

    public Device update(Long id, DeviceDtos.UpdateDeviceRequest request) {
        Device device = get(id);
        if (request.serialNumber() != null) {
            device.setSerialNumber(request.serialNumber());
        }
        if (request.name() != null) {
            device.setName(request.name());
        }
        if (request.status() != null) {
            device.setStatus(request.status());
        }
        if (request.batteryLevel() != null) {
            device.setBatteryLevel(request.batteryLevel());
        }
        deviceMapper.updateById(device);
        return device;
    }

    public Device updateStatus(Long id, DeviceDtos.UpdateDeviceStatusRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Status payload required", null);
        }
        if (request.status() == null
            && request.batteryLevel() == null
            && (request.healthStatus() == null || request.healthStatus().isBlank())
            && request.lastSeenAt() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "No status fields provided", null);
        }
        Device device = get(id);
        if (request.status() != null) {
            device.setStatus(request.status());
        }
        if (request.batteryLevel() != null) {
            device.setBatteryLevel(request.batteryLevel());
        }
        if (request.healthStatus() != null) {
            device.setHealthStatus(request.healthStatus().isBlank() ? null : request.healthStatus().trim());
        }
        if (request.lastSeenAt() != null) {
            device.setLastSeenAt(request.lastSeenAt());
        }
        deviceMapper.updateById(device);
        broadcastStatus(device);
        return device;
    }

    public Device heartbeat(Long id, DeviceDtos.DeviceHeartbeatRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Heartbeat payload required", null);
        }
        Device device = get(id);
        Instant reportedAt = request.reportedAt() == null ? Instant.now() : request.reportedAt();
        device.setLastSeenAt(reportedAt);
        if (request.status() != null) {
            device.setStatus(request.status());
        } else if (request.online() != null) {
            device.setStatus(Boolean.TRUE.equals(request.online()) ? DeviceStatus.ONLINE : DeviceStatus.OFFLINE);
        }
        if (request.batteryLevel() != null) {
            device.setBatteryLevel(request.batteryLevel());
        }
        if (request.healthStatus() != null) {
            device.setHealthStatus(request.healthStatus().isBlank() ? null : request.healthStatus().trim());
        }
        deviceMapper.updateById(device);
        broadcastStatus(device);
        maybeTriggerAlerts(device);
        return device;
    }

    public void delete(Long id) {
        get(id);
        deviceMapper.deleteById(id);
    }

    private LambdaQueryWrapper<Device> buildWrapper(String status, String keyword) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            try {
                wrapper.eq(Device::getStatus, DeviceStatus.valueOf(status));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid device status", status);
            }
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Device::getName, keyword)
                .or()
                .like(Device::getSerialNumber, keyword));
        }
        wrapper.orderByDesc(Device::getCreatedAt);
        return wrapper;
    }

    private void maybeTriggerAlerts(Device device) {
        if (device == null || device.getId() == null) {
            return;
        }
        if (device.getStatus() == DeviceStatus.OFFLINE) {
            createAlert(device, "DEVICE_OFFLINE", "HIGH", "设备离线，请检查电源与网络状态。");
        }
        Integer batteryLevel = device.getBatteryLevel();
        if (batteryLevel != null && batteryLevel <= lowBatteryThreshold) {
            createAlert(device, "LOW_BATTERY", "MEDIUM", "电量低于阈值，请及时处理。");
        }
        String health = device.getHealthStatus();
        if (health != null && !health.isBlank()) {
            String normalized = health.trim().toUpperCase();
            if (normalized.contains("ERROR") || normalized.contains("CRITICAL") || normalized.contains("FAIL")) {
                createAlert(device, "DEVICE_HEALTH", "HIGH", "健康状态异常，请检查设备。");
            } else if (normalized.contains("WARN")) {
                createAlert(device, "DEVICE_HEALTH", "MEDIUM", "设备健康状态告警。");
            }
        }
    }

    private void createAlert(Device device, String title, String level, String description) {
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(alertSuppressionSeconds);
        DeviceIssue existing = issueMapper.selectOne(
            new LambdaQueryWrapper<DeviceIssue>()
                .eq(DeviceIssue::getTargetType, "DEVICE")
                .eq(DeviceIssue::getTargetId, device.getId())
                .eq(DeviceIssue::getTitle, title)
                .eq(DeviceIssue::getStatus, "OPEN")
                .ge(DeviceIssue::getReportedAt, cutoff)
                .orderByDesc(DeviceIssue::getReportedAt)
                .last("limit 1")
        );
        if (existing != null) {
            return;
        }
        DeviceIssue issue = new DeviceIssue();
        issue.setTargetType("DEVICE");
        issue.setTargetId(device.getId());
        issue.setTitle(title);
        issue.setLevel(level);
        issue.setStatus("OPEN");
        issue.setDescription(description);
        issue.setReportedAt(now);
        issueMapper.insert(issue);
        broadcaster.broadcast("alert.device", Map.of(
            "id", issue.getId(),
            "deviceId", device.getId(),
            "title", title,
            "level", level,
            "message", description,
            "timestamp", now.toString()
        ));
    }

    private void broadcastStatus(Device device) {
        broadcaster.broadcast("device.status", DeviceDtos.DeviceResponse.from(device));
    }
}
