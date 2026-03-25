package com.smartpatrol.mqtt.api;

import com.smartpatrol.mqtt.domain.MqttAircraftSnapshot;
import com.smartpatrol.mqtt.domain.MqttAirsenseEvent;
import com.smartpatrol.mqtt.domain.MqttCustomData;
import com.smartpatrol.mqtt.domain.MqttDebugAudit;
import com.smartpatrol.mqtt.domain.MqttDebugSession;
import com.smartpatrol.mqtt.domain.MqttDockCommandEvent;
import com.smartpatrol.mqtt.domain.MqttDockConfig;
import com.smartpatrol.mqtt.domain.MqttFileUploadLog;
import com.smartpatrol.mqtt.domain.MqttFileUploadProgress;
import com.smartpatrol.mqtt.domain.MqttFirmwareTask;
import com.smartpatrol.mqtt.domain.MqttFlysafeAudit;
import com.smartpatrol.mqtt.domain.MqttFlysafeLicense;
import com.smartpatrol.mqtt.domain.MqttFlysafeVersion;
import com.smartpatrol.mqtt.domain.MqttFlightAreaDroneLocation;
import com.smartpatrol.mqtt.domain.MqttFlightAreaFile;
import com.smartpatrol.mqtt.domain.MqttFlightAreaSync;
import com.smartpatrol.mqtt.domain.MqttHmsAlert;
import com.smartpatrol.mqtt.domain.MqttLogFile;
import com.smartpatrol.mqtt.domain.MqttPropertyCommand;
import com.smartpatrol.mqtt.domain.MqttPropertyEvent;
import com.smartpatrol.mqtt.domain.MqttRcSnapshot;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;

public class MqttPropertyDtos {
    public record IngestRequest(
        @NotBlank String topic,
        @NotNull Map<String, Object> payload,
        Instant receivedAt
    ) {}

    public record IngestResponse(
        String messageType,
        String deviceSn,
        String gatewaySn,
        Instant reportedAt,
        String status
    ) {}

    public record PropertySetRequest(
        @NotBlank String gatewaySn,
        @NotNull Map<String, Object> properties,
        String tid,
        String bid
    ) {}

    public record RequestCommand(
        @NotBlank String gatewaySn,
        @NotBlank String method,
        @NotNull Map<String, Object> data,
        String tid,
        String bid
    ) {}

    public record ServiceCommandRequest(
        @NotBlank String gatewaySn,
        @NotBlank String method,
        Map<String, Object> data,
        String tid,
        String bid
    ) {}

    public record PropertySetResponse(
        Long commandId,
        String topic,
        String tid,
        String bid,
        Map<String, Object> payload,
        String status,
        Instant sentAt
    ) {}

    public record PropertyEventResponse(
        Long id,
        String topic,
        String messageType,
        String deviceSn,
        String gatewaySn,
        String tid,
        String bid,
        String payload,
        Instant reportedAt
    ) {
        public static PropertyEventResponse from(MqttPropertyEvent event) {
            return new PropertyEventResponse(
                event.getId(),
                event.getTopic(),
                event.getMessageType(),
                event.getDeviceSn(),
                event.getGatewaySn(),
                event.getTid(),
                event.getBid(),
                event.getPayload(),
                event.getReportedAt()
            );
        }
    }

    public record PropertyCommandResponse(
        Long id,
        String gatewaySn,
        String topic,
        String tid,
        String bid,
        String payload,
        String status,
        Integer retryCount,
        Instant lastSentAt,
        Instant ackedAt,
        Integer lastResult,
        String lastStatus,
        String failureReason,
        Long latencyMs,
        String slaStatus
    ) {
        public static PropertyCommandResponse from(MqttPropertyCommand command) {
            return new PropertyCommandResponse(
                command.getId(),
                command.getGatewaySn(),
                command.getTopic(),
                command.getTid(),
                command.getBid(),
                command.getPayload(),
                command.getStatus(),
                command.getRetryCount(),
                command.getLastSentAt(),
                command.getAckedAt(),
                command.getLastResult(),
                command.getLastStatus(),
                command.getFailureReason(),
                command.getLatencyMs(),
                command.getSlaStatus()
            );
        }
    }

    public record AircraftSnapshotResponse(
        Long id,
        String deviceSn,
        String gatewaySn,
        Instant reportedAt,
        Double latitude,
        Double longitude,
        Double height,
        Double elevation,
        Double horizontalSpeed,
        Double verticalSpeed,
        Integer batteryPercent,
        Integer remainFlightTime,
        Double totalFlightTime,
        Double totalFlightDistance,
        Integer modeCode,
        Integer modeCodeReason,
        Double homeDistance,
        Double windSpeed,
        Integer windDirection,
        Double heading,
        String trackId,
        String firmwareVersion
    ) {
        public static AircraftSnapshotResponse from(MqttAircraftSnapshot snapshot) {
            return new AircraftSnapshotResponse(
                snapshot.getId(),
                snapshot.getDeviceSn(),
                snapshot.getGatewaySn(),
                snapshot.getReportedAt(),
                snapshot.getLatitude(),
                snapshot.getLongitude(),
                snapshot.getHeight(),
                snapshot.getElevation(),
                snapshot.getHorizontalSpeed(),
                snapshot.getVerticalSpeed(),
                snapshot.getBatteryPercent(),
                snapshot.getRemainFlightTime(),
                snapshot.getTotalFlightTime(),
                snapshot.getTotalFlightDistance(),
                snapshot.getModeCode(),
                snapshot.getModeCodeReason(),
                snapshot.getHomeDistance(),
                snapshot.getWindSpeed(),
                snapshot.getWindDirection(),
                snapshot.getHeading(),
                snapshot.getTrackId(),
                snapshot.getFirmwareVersion()
            );
        }
    }

    public record RcSnapshotResponse(
        Long id,
        String deviceSn,
        String gatewaySn,
        Instant reportedAt,
        Integer capacityPercent,
        Double latitude,
        Double longitude,
        Double height,
        String firmwareVersion,
        String liveStatus,
        String wirelessLink,
        String liveCapacity
    ) {
        public static RcSnapshotResponse from(MqttRcSnapshot snapshot) {
            return new RcSnapshotResponse(
                snapshot.getId(),
                snapshot.getDeviceSn(),
                snapshot.getGatewaySn(),
                snapshot.getReportedAt(),
                snapshot.getCapacityPercent(),
                snapshot.getLatitude(),
                snapshot.getLongitude(),
                snapshot.getHeight(),
                snapshot.getFirmwareVersion(),
                snapshot.getLiveStatus(),
                snapshot.getWirelessLink(),
                snapshot.getLiveCapacity()
            );
        }
    }

    public record DockConfigResponse(
        Long id,
        String gatewaySn,
        String appId,
        String appKey,
        String appLicense,
        String ntpServerHost,
        Integer ntpServerPort,
        Boolean ntpFallbackUsed,
        Instant reportedAt
    ) {
        public static DockConfigResponse from(MqttDockConfig config) {
            return new DockConfigResponse(
                config.getId(),
                config.getGatewaySn(),
                config.getAppId(),
                config.getAppKey(),
                config.getAppLicense(),
                config.getNtpServerHost(),
                config.getNtpServerPort(),
                config.getNtpFallbackUsed(),
                config.getReportedAt()
            );
        }
    }

    public record DockCommandEventResponse(
        Long id,
        String gatewaySn,
        String method,
        String tid,
        String bid,
        Integer result,
        String status,
        Integer progressPercent,
        String stepKey,
        String output,
        Instant reportedAt
    ) {
        public static DockCommandEventResponse from(MqttDockCommandEvent event) {
            return new DockCommandEventResponse(
                event.getId(),
                event.getGatewaySn(),
                event.getMethod(),
                event.getTid(),
                event.getBid(),
                event.getResult(),
                event.getStatus(),
                event.getProgressPercent(),
                event.getStepKey(),
                event.getOutput(),
                event.getReportedAt()
            );
        }
    }

    public record FlysafeLicenseResponse(
        Long id,
        String gatewaySn,
        String deviceSn,
        Integer licenseId,
        String name,
        Integer licenseType,
        Integer groupId,
        String userId,
        Instant beginTime,
        Instant endTime,
        Boolean userOnly,
        Boolean enabled,
        Integer deviceModelDomain,
        Boolean consistence,
        String detail,
        Instant reportedAt
    ) {
        public static FlysafeLicenseResponse from(MqttFlysafeLicense license) {
            return new FlysafeLicenseResponse(
                license.getId(),
                license.getGatewaySn(),
                license.getDeviceSn(),
                license.getLicenseId(),
                license.getName(),
                license.getLicenseType(),
                license.getGroupId(),
                license.getUserId(),
                license.getBeginTime(),
                license.getEndTime(),
                license.getUserOnly(),
                license.getEnabled(),
                license.getDeviceModelDomain(),
                license.getConsistence(),
                license.getDetail(),
                license.getReportedAt()
            );
        }
    }

    public record FlysafeAuditResponse(
        Long id,
        String gatewaySn,
        String method,
        String tid,
        String bid,
        String payload,
        String status,
        Integer result,
        Instant reportedAt
    ) {
        public static FlysafeAuditResponse from(MqttFlysafeAudit audit) {
            return new FlysafeAuditResponse(
                audit.getId(),
                audit.getGatewaySn(),
                audit.getMethod(),
                audit.getTid(),
                audit.getBid(),
                audit.getPayload(),
                audit.getStatus(),
                audit.getResult(),
                audit.getReportedAt()
            );
        }
    }

    public record FlysafeVersionResponse(
        Long id,
        String gatewaySn,
        Integer deviceModelDomain,
        String versionHash,
        Integer licenseCount,
        Instant reportedAt
    ) {
        public static FlysafeVersionResponse from(MqttFlysafeVersion version) {
            return new FlysafeVersionResponse(
                version.getId(),
                version.getGatewaySn(),
                version.getDeviceModelDomain(),
                version.getVersionHash(),
                version.getLicenseCount(),
                version.getReportedAt()
            );
        }
    }

    public record AirsenseEventResponse(
        Long id,
        String gatewaySn,
        String icao,
        Integer warningLevel,
        Double latitude,
        Double longitude,
        Integer altitude,
        Integer altitudeType,
        Double heading,
        Integer relativeAltitude,
        Integer vertTrend,
        Integer distance,
        String payload,
        Instant reportedAt
    ) {
        public static AirsenseEventResponse from(MqttAirsenseEvent event) {
            return new AirsenseEventResponse(
                event.getId(),
                event.getGatewaySn(),
                event.getIcao(),
                event.getWarningLevel(),
                event.getLatitude(),
                event.getLongitude(),
                event.getAltitude(),
                event.getAltitudeType(),
                event.getHeading(),
                event.getRelativeAltitude(),
                event.getVertTrend(),
                event.getDistance(),
                event.getPayload(),
                event.getReportedAt()
            );
        }
    }

    public record HmsAlertResponse(
        Long id,
        String gatewaySn,
        String code,
        Integer level,
        Integer module,
        Integer inTheSky,
        String deviceType,
        Integer imminent,
        String args,
        String messageKey,
        String message,
        String severity,
        Boolean escalated,
        String status,
        Instant reportedAt,
        Instant clearedAt
    ) {
        public static HmsAlertResponse from(MqttHmsAlert alert) {
            return new HmsAlertResponse(
                alert.getId(),
                alert.getGatewaySn(),
                alert.getCode(),
                alert.getLevel(),
                alert.getModule(),
                alert.getInTheSky(),
                alert.getDeviceType(),
                alert.getImminent(),
                alert.getArgs(),
                alert.getMessageKey(),
                alert.getMessage(),
                alert.getSeverity(),
                alert.getEscalated(),
                alert.getStatus(),
                alert.getReportedAt(),
                alert.getClearedAt()
            );
        }
    }

    public record FlightAreaFileResponse(
        Long id,
        String gatewaySn,
        String name,
        String checksum,
        String url,
        Integer size,
        Boolean valid,
        String status,
        String versionHash,
        Instant reportedAt
    ) {
        public static FlightAreaFileResponse from(MqttFlightAreaFile file) {
            return new FlightAreaFileResponse(
                file.getId(),
                file.getGatewaySn(),
                file.getName(),
                file.getChecksum(),
                file.getUrl(),
                file.getSize(),
                file.getValid(),
                file.getStatus(),
                file.getVersionHash(),
                file.getReportedAt()
            );
        }
    }

    public record FlightAreaSyncResponse(
        Long id,
        String gatewaySn,
        String status,
        Integer reason,
        String fileName,
        String checksum,
        Instant reportedAt
    ) {
        public static FlightAreaSyncResponse from(MqttFlightAreaSync sync) {
            return new FlightAreaSyncResponse(
                sync.getId(),
                sync.getGatewaySn(),
                sync.getStatus(),
                sync.getReason(),
                sync.getFileName(),
                sync.getChecksum(),
                sync.getReportedAt()
            );
        }
    }

    public record FlightAreaDroneLocationResponse(
        Long id,
        String gatewaySn,
        String areaId,
        Double areaDistance,
        Boolean isInArea,
        Instant reportedAt
    ) {
        public static FlightAreaDroneLocationResponse from(MqttFlightAreaDroneLocation location) {
            return new FlightAreaDroneLocationResponse(
                location.getId(),
                location.getGatewaySn(),
                location.getAreaId(),
                location.getAreaDistance(),
                location.getIsInArea(),
                location.getReportedAt()
            );
        }
    }

    public record DebugAuditResponse(
        Long id,
        String gatewaySn,
        String method,
        String tid,
        String bid,
        String operator,
        String payload,
        String status,
        Integer result,
        Instant reportedAt
    ) {
        public static DebugAuditResponse from(MqttDebugAudit audit) {
            return new DebugAuditResponse(
                audit.getId(),
                audit.getGatewaySn(),
                audit.getMethod(),
                audit.getTid(),
                audit.getBid(),
                audit.getOperator(),
                audit.getPayload(),
                audit.getStatus(),
                audit.getResult(),
                audit.getReportedAt()
            );
        }
    }

    public record DebugSessionResponse(
        Long id,
        String gatewaySn,
        String status,
        Instant openedAt,
        Instant expiresAt,
        Instant closedAt,
        String lastTid
    ) {
        public static DebugSessionResponse from(MqttDebugSession session) {
            return new DebugSessionResponse(
                session.getId(),
                session.getGatewaySn(),
                session.getStatus(),
                session.getOpenedAt(),
                session.getExpiresAt(),
                session.getClosedAt(),
                session.getLastTid()
            );
        }
    }

    public record FirmwareTaskResponse(
        Long id,
        String gatewaySn,
        String tid,
        String bid,
        String status,
        Integer result,
        Integer progressPercent,
        String stepKey,
        String payload,
        String output,
        String rollbackPayload,
        String rollbackTid,
        String rollbackStatus,
        Instant rollbackAt,
        Instant reportedAt
    ) {
        public static FirmwareTaskResponse from(MqttFirmwareTask task) {
            return new FirmwareTaskResponse(
                task.getId(),
                task.getGatewaySn(),
                task.getTid(),
                task.getBid(),
                task.getStatus(),
                task.getResult(),
                task.getProgressPercent(),
                task.getStepKey(),
                task.getPayload(),
                task.getOutput(),
                task.getRollbackPayload(),
                task.getRollbackTid(),
                task.getRollbackStatus(),
                task.getRollbackAt(),
                task.getReportedAt()
            );
        }
    }

    public record FileUploadLogResponse(
        Long id,
        String gatewaySn,
        String deviceSn,
        Integer module,
        Integer bootIndex,
        Instant startTime,
        Instant endTime,
        Integer size,
        Integer result,
        String tid,
        Instant reportedAt
    ) {
        public static FileUploadLogResponse from(MqttFileUploadLog log) {
            return new FileUploadLogResponse(
                log.getId(),
                log.getGatewaySn(),
                log.getDeviceSn(),
                log.getModule(),
                log.getBootIndex(),
                log.getStartTime(),
                log.getEndTime(),
                log.getSize(),
                log.getResult(),
                log.getTid(),
                log.getReportedAt()
            );
        }
    }

    public record FileUploadProgressResponse(
        Long id,
        String gatewaySn,
        String deviceSn,
        Integer module,
        String objectKey,
        String fingerprint,
        Integer size,
        Integer progress,
        String status,
        Integer result,
        Integer uploadRate,
        Instant finishTime,
        Integer currentStep,
        Integer totalStep,
        String tid,
        Instant reportedAt
    ) {
        public static FileUploadProgressResponse from(MqttFileUploadProgress progress) {
            return new FileUploadProgressResponse(
                progress.getId(),
                progress.getGatewaySn(),
                progress.getDeviceSn(),
                progress.getModule(),
                progress.getObjectKey(),
                progress.getFingerprint(),
                progress.getSize(),
                progress.getProgress(),
                progress.getStatus(),
                progress.getResult(),
                progress.getUploadRate(),
                progress.getFinishTime(),
                progress.getCurrentStep(),
                progress.getTotalStep(),
                progress.getTid(),
                progress.getReportedAt()
            );
        }
    }

    public record DockFileUploadItemRequest(
        String fileName,
        Long size,
        String fingerprint,
        String objectKey
    ) {}

    public record DockFileUploadRequest(
        @NotBlank String gatewaySn,
        Integer module,
        String projectId,
        Long taskId,
        String mediaType,
        java.util.List<DockFileUploadItemRequest> files
    ) {}

    public record DockFileUploadItemResponse(
        Long mediaId,
        String fileName,
        String objectKey,
        Long size
    ) {}

    public record DockFileUploadResponse(
        String gatewaySn,
        String tid,
        String bid,
        String status,
        java.util.List<DockFileUploadItemResponse> files
    ) {}

    public record DockFileUploadRetryRequest(
        @NotBlank String gatewaySn,
        Integer module,
        Integer limit,
        Long idleSeconds
    ) {}

    public record DockFileUploadRetryResponse(
        String gatewaySn,
        String tid,
        String bid,
        int requested,
        int skipped,
        java.util.List<String> objectKeys
    ) {}

    public record CustomDataResponse(
        Long id,
        String gatewaySn,
        String source,
        String direction,
        String value,
        String tid,
        String bid,
        Instant reportedAt
    ) {
        public static CustomDataResponse from(MqttCustomData data) {
            return new CustomDataResponse(
                data.getId(),
                data.getGatewaySn(),
                data.getSource(),
                data.getDirection(),
                data.getValue(),
                data.getTid(),
                data.getBid(),
                data.getReportedAt()
            );
        }
    }

    public record LogFileResponse(
        Long id,
        String gatewaySn,
        String deviceSn,
        Integer module,
        String objectKey,
        String fingerprint,
        Integer size,
        Integer progress,
        String status,
        Instant completedAt,
        Instant expiresAt,
        String tid,
        Instant reportedAt
    ) {
        public static LogFileResponse from(MqttLogFile file) {
            return new LogFileResponse(
                file.getId(),
                file.getGatewaySn(),
                file.getDeviceSn(),
                file.getModule(),
                file.getObjectKey(),
                file.getFingerprint(),
                file.getSize(),
                file.getProgress(),
                file.getStatus(),
                file.getCompletedAt(),
                file.getExpiresAt(),
                file.getTid(),
                file.getReportedAt()
            );
        }
    }

    public record LogDownloadRequest(
        Long logFileId,
        String objectKey
    ) {}

    public record LogDownloadResponse(
        Long logFileId,
        String objectKey,
        String downloadUrl,
        Instant expiresAt
    ) {}
}
