package com.smartpatrol.mqtt.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.fleet.application.DeviceAssetService;
import com.smartpatrol.fleet.application.DeviceService;
import com.smartpatrol.fleet.application.OrganizationBindingService;
import com.smartpatrol.fleet.api.OrganizationBindingDtos;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceAsset;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.fleet.domain.DeviceStatus;
import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.fleet.domain.DockStatus;
import com.smartpatrol.fleet.infrastructure.DeviceIssueMapper;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.fleet.infrastructure.DockMapper;
import com.smartpatrol.dock.application.MultiDockService;
import com.smartpatrol.media.application.MediaStorageService;
import com.smartpatrol.media.domain.MediaAsset;
import com.smartpatrol.media.domain.MediaStatus;
import com.smartpatrol.media.infrastructure.MediaAssetMapper;
import com.smartpatrol.mqtt.api.MqttPropertyDtos;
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
import com.smartpatrol.mqtt.domain.MqttLogDownloadAudit;
import com.smartpatrol.mqtt.domain.MqttLogFile;
import com.smartpatrol.mqtt.domain.MqttPropertyCommand;
import com.smartpatrol.mqtt.domain.MqttPropertyEvent;
import com.smartpatrol.mqtt.domain.MqttRcSnapshot;
import com.smartpatrol.mqtt.infrastructure.MqttAircraftSnapshotMapper;
import com.smartpatrol.mqtt.infrastructure.MqttAirsenseEventMapper;
import com.smartpatrol.mqtt.infrastructure.MqttCustomDataMapper;
import com.smartpatrol.mqtt.infrastructure.MqttDebugAuditMapper;
import com.smartpatrol.mqtt.infrastructure.MqttDebugSessionMapper;
import com.smartpatrol.mqtt.infrastructure.MqttDockCommandEventMapper;
import com.smartpatrol.mqtt.infrastructure.MqttDockConfigMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFileUploadLogMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFileUploadProgressMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFirmwareTaskMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlysafeAuditMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlysafeLicenseMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlysafeVersionMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlightAreaDroneLocationMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlightAreaFileMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlightAreaSyncMapper;
import com.smartpatrol.mqtt.infrastructure.MqttHmsAlertMapper;
import com.smartpatrol.mqtt.infrastructure.MqttRcSnapshotMapper;
import com.smartpatrol.mqtt.infrastructure.MqttLogDownloadAuditMapper;
import com.smartpatrol.mqtt.infrastructure.MqttLogFileMapper;
import com.smartpatrol.mqtt.infrastructure.MqttPropertyCommandMapper;
import com.smartpatrol.mqtt.infrastructure.MqttPropertyEventMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskStatus;
import com.smartpatrol.task.infrastructure.TaskMapper;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MqttPropertyService {
    private static final int DEFAULT_EVENT_LIMIT = 200;
    private static final int DEFAULT_COMMAND_LIMIT = 200;
    private static final int DEFAULT_SNAPSHOT_LIMIT = 200;
    private static final List<String> DOCK_SERVICE_METHODS = List.of(
        "cover_force_close",
        "debug_mode_open",
        "debug_mode_close",
        "supplement_light_open",
        "supplement_light_close",
        "battery_maintenance_switch",
        "air_conditioner_mode_switch",
        "alarm_state_switch",
        "battery_store_mode_switch",
        "device_reboot",
        "drone_open",
        "drone_close",
        "device_format",
        "drone_format",
        "cover_open",
        "cover_close",
        "charge_open",
        "charge_close",
        "sdr_workmode_switch",
        "putter_open",
        "putter_close",
        "flight_areas_update",
        "unlock_license_switch",
        "unlock_license_update",
        "unlock_license_list",
        "ota_create",
        "fileupload_list",
        "fileupload_start",
        "fileupload_update",
        "custom_data_transmission_to_psdk",
        "custom_data_transmission_to_esdk"
    );

    private final ObjectMapper objectMapper;
    private final DeviceMapper deviceMapper;
    private final DockMapper dockMapper;
    private final MultiDockService multiDockService;
    private final DeviceService deviceService;
    private final DeviceAssetService assetService;
    private final OrganizationBindingService bindingService;
    private final MqttPropertyEventMapper eventMapper;
    private final MqttPropertyCommandMapper commandMapper;
    private final MqttAircraftSnapshotMapper snapshotMapper;
    private final MqttRcSnapshotMapper rcSnapshotMapper;
    private final MqttAirsenseEventMapper airsenseEventMapper;
    private final MqttDockConfigMapper dockConfigMapper;
    private final MqttDockCommandEventMapper dockCommandEventMapper;
    private final MqttDebugAuditMapper debugAuditMapper;
    private final MqttDebugSessionMapper debugSessionMapper;
    private final MqttFlysafeAuditMapper flysafeAuditMapper;
    private final MqttFlysafeLicenseMapper flysafeLicenseMapper;
    private final MqttFlysafeVersionMapper flysafeVersionMapper;
    private final MqttHmsAlertMapper hmsAlertMapper;
    private final MqttFlightAreaFileMapper flightAreaFileMapper;
    private final MqttFlightAreaSyncMapper flightAreaSyncMapper;
    private final MqttFlightAreaDroneLocationMapper flightAreaDroneLocationMapper;
    private final MqttFirmwareTaskMapper firmwareTaskMapper;
    private final MqttFileUploadLogMapper fileUploadLogMapper;
    private final MqttFileUploadProgressMapper fileUploadProgressMapper;
    private final MqttCustomDataMapper customDataMapper;
    private final MqttLogFileMapper logFileMapper;
    private final MqttLogDownloadAuditMapper logDownloadAuditMapper;
    private final MediaAssetMapper mediaAssetMapper;
    private final MediaStorageService mediaStorageService;
    private final DeviceIssueMapper issueMapper;
    private final TaskMapper taskMapper;
    private final TaskWebSocketBroadcaster broadcaster;
    private final boolean autoRetry;
    private final int maxRetries;
    private final long commandTimeoutSeconds;
    private final int commandMaxConcurrency;
    private final long commandSlaMs;
    private final String ntpFallbackHost;
    private final int ntpFallbackPort;
    private final long flysafeAlertSuppressionSeconds;
    private final long airsenseAlertSuppressionSeconds;
    private final int airsenseWarningThreshold;
    private final long hmsAlertSuppressionSeconds;
    private final String hmsMessageMapPath;
    private volatile Map<String, String> hmsMessageMap;
    private final boolean debugPermissionEnabled;
    private final String debugPermission;
    private final long debugAutoCloseSeconds;
    private final int firmwareMinBatteryPercent;
    private final double firmwareMinTemperature;
    private final double firmwareMaxTemperature;
    private final boolean firmwareRequireHttps;
    private final java.util.Set<String> firmwareAllowedDomains;
    private final String firmwareWindowStart;
    private final String firmwareWindowEnd;
    private final boolean firmwareAvoidRunningTask;
    private final int firmwareRetryMax;
    private final boolean firmwareForbidRollback;
    private final int logRetentionDays;
    private final boolean logRedactEnabled;
    private final int logRedactSuffix;
    private final String logDownloadBaseUrl;
    private final long logInterruptThresholdSeconds;
    private final String fileUploadBucket;
    private final String fileUploadEndpoint;
    private final String fileUploadProvider;
    private final String fileUploadAccessKeyId;
    private final String fileUploadAccessKeySecret;
    private final String fileUploadSessionToken;
    private final Set<Integer> fileUploadMediaModules;
    private final String fileUploadMediaType;
    private final int fileUploadRetryMax;
    private final long fileUploadRetryIdleSeconds;
    private final boolean customDataSignatureRequired;
    private final String customDataSignatureSecret;
    private final long customDataSignatureSkewSeconds;
    private final long customDataRateLimitWindowSeconds;
    private final int customDataRateLimitMax;
    private final Set<String> customDataAllowedFormats;
    private final boolean customDataVersionRequired;
    private final Set<String> customDataAllowedVersions;
    private final Set<String> customDataVersionFields;
    private final boolean customDataInboundValidate;
    private final ConcurrentHashMap<String, RateBucket> customDataRateBuckets = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RetryState> fileUploadRetryStates = new ConcurrentHashMap<>();

    public MqttPropertyService(
        ObjectMapper objectMapper,
        DeviceMapper deviceMapper,
        DockMapper dockMapper,
        MultiDockService multiDockService,
        DeviceService deviceService,
        DeviceAssetService assetService,
        MqttPropertyEventMapper eventMapper,
        MqttPropertyCommandMapper commandMapper,
        MqttAircraftSnapshotMapper snapshotMapper,
        MqttRcSnapshotMapper rcSnapshotMapper,
        MqttAirsenseEventMapper airsenseEventMapper,
        MqttDockConfigMapper dockConfigMapper,
        MqttDockCommandEventMapper dockCommandEventMapper,
        MqttDebugAuditMapper debugAuditMapper,
        MqttDebugSessionMapper debugSessionMapper,
        MqttFlysafeAuditMapper flysafeAuditMapper,
        MqttFlysafeLicenseMapper flysafeLicenseMapper,
        MqttFlysafeVersionMapper flysafeVersionMapper,
        MqttHmsAlertMapper hmsAlertMapper,
        MqttFlightAreaFileMapper flightAreaFileMapper,
        MqttFlightAreaSyncMapper flightAreaSyncMapper,
        MqttFlightAreaDroneLocationMapper flightAreaDroneLocationMapper,
        MqttFirmwareTaskMapper firmwareTaskMapper,
        MqttFileUploadLogMapper fileUploadLogMapper,
        MqttFileUploadProgressMapper fileUploadProgressMapper,
        MqttCustomDataMapper customDataMapper,
        MqttLogFileMapper logFileMapper,
        MqttLogDownloadAuditMapper logDownloadAuditMapper,
        MediaAssetMapper mediaAssetMapper,
        MediaStorageService mediaStorageService,
        DeviceIssueMapper issueMapper,
        TaskMapper taskMapper,
        TaskWebSocketBroadcaster broadcaster,
        OrganizationBindingService bindingService,
        @Value("${mqtt.property.auto-retry:true}") boolean autoRetry,
        @Value("${mqtt.property.max-retries:2}") int maxRetries,
        @Value("${mqtt.command.timeout-seconds:60}") long commandTimeoutSeconds,
        @Value("${mqtt.command.max-concurrency:1}") int commandMaxConcurrency,
        @Value("${mqtt.command.sla-ms:30000}") long commandSlaMs,
        @Value("${mqtt.ntp.fallback-host:pool.ntp.org}") String ntpFallbackHost,
        @Value("${mqtt.ntp.fallback-port:123}") int ntpFallbackPort,
        @Value("${mqtt.flysafe.alert.suppression-seconds:900}") long flysafeAlertSuppressionSeconds,
        @Value("${mqtt.airsense.alert.suppression-seconds:60}") long airsenseAlertSuppressionSeconds,
        @Value("${mqtt.airsense.warning-threshold:3}") int airsenseWarningThreshold,
        @Value("${mqtt.hms.alert.suppression-seconds:300}") long hmsAlertSuppressionSeconds,
        @Value("${mqtt.hms.message-map-path:}") String hmsMessageMapPath,
        @Value("${mqtt.debug.permission-enabled:false}") boolean debugPermissionEnabled,
        @Value("${mqtt.debug.permission:dock:debug}") String debugPermission,
        @Value("${mqtt.debug.auto-close-seconds:900}") long debugAutoCloseSeconds,
        @Value("${mqtt.firmware.precheck.min-battery-percent:30}") int firmwareMinBatteryPercent,
        @Value("${mqtt.firmware.precheck.min-temperature:-10}") double firmwareMinTemperature,
        @Value("${mqtt.firmware.precheck.max-temperature:60}") double firmwareMaxTemperature,
        @Value("${mqtt.firmware.require-https:true}") boolean firmwareRequireHttps,
        @Value("${mqtt.firmware.allowed-domains:}") String firmwareAllowedDomains,
        @Value("${mqtt.firmware.window-start:}") String firmwareWindowStart,
        @Value("${mqtt.firmware.window-end:}") String firmwareWindowEnd,
        @Value("${mqtt.firmware.avoid-running-task:true}") boolean firmwareAvoidRunningTask,
        @Value("${mqtt.firmware.retry.max:1}") int firmwareRetryMax,
        @Value("${mqtt.firmware.forbid-rollback:true}") boolean firmwareForbidRollback,
        @Value("${mqtt.log.retention-days:30}") int logRetentionDays,
        @Value("${mqtt.log.redact-enabled:true}") boolean logRedactEnabled,
        @Value("${mqtt.log.redact-visible-suffix:16}") int logRedactSuffix,
        @Value("${mqtt.log.download.base-url:}") String logDownloadBaseUrl,
        @Value("${mqtt.log.interrupt-threshold-seconds:600}") long logInterruptThresholdSeconds,
        @Value("${mqtt.fileupload.bucket:}") String fileUploadBucket,
        @Value("${mqtt.fileupload.endpoint:}") String fileUploadEndpoint,
        @Value("${mqtt.fileupload.provider:minio}") String fileUploadProvider,
        @Value("${mqtt.fileupload.access-key-id:}") String fileUploadAccessKeyId,
        @Value("${mqtt.fileupload.access-key-secret:}") String fileUploadAccessKeySecret,
        @Value("${mqtt.fileupload.session-token:}") String fileUploadSessionToken,
        @Value("${mqtt.fileupload.media-modules:0}") String fileUploadMediaModules,
        @Value("${mqtt.fileupload.media-type:DOCK_MEDIA}") String fileUploadMediaType,
        @Value("${mqtt.fileupload.retry.max:2}") int fileUploadRetryMax,
        @Value("${mqtt.fileupload.retry.idle-seconds:600}") long fileUploadRetryIdleSeconds,
        @Value("${mqtt.custom-data.signature-required:false}") boolean customDataSignatureRequired,
        @Value("${mqtt.custom-data.signature-secret:}") String customDataSignatureSecret,
        @Value("${mqtt.custom-data.signature-skew-seconds:300}") long customDataSignatureSkewSeconds,
        @Value("${mqtt.custom-data.rate-limit.window-seconds:60}") long customDataRateLimitWindowSeconds,
        @Value("${mqtt.custom-data.rate-limit.max:30}") int customDataRateLimitMax,
        @Value("${mqtt.custom-data.allowed-formats:plain,json,base64}") String customDataAllowedFormats,
        @Value("${mqtt.custom-data.version-required:false}") boolean customDataVersionRequired,
        @Value("${mqtt.custom-data.allowed-versions:}") String customDataAllowedVersions,
        @Value("${mqtt.custom-data.version-fields:version,protocol_version}") String customDataVersionFields,
        @Value("${mqtt.custom-data.inbound-validate:true}") boolean customDataInboundValidate
    ) {
        this.objectMapper = objectMapper;
        this.deviceMapper = deviceMapper;
        this.dockMapper = dockMapper;
        this.multiDockService = multiDockService;
        this.deviceService = deviceService;
        this.assetService = assetService;
        this.bindingService = bindingService;
        this.eventMapper = eventMapper;
        this.commandMapper = commandMapper;
        this.snapshotMapper = snapshotMapper;
        this.rcSnapshotMapper = rcSnapshotMapper;
        this.airsenseEventMapper = airsenseEventMapper;
        this.dockConfigMapper = dockConfigMapper;
        this.dockCommandEventMapper = dockCommandEventMapper;
        this.debugAuditMapper = debugAuditMapper;
        this.debugSessionMapper = debugSessionMapper;
        this.flysafeAuditMapper = flysafeAuditMapper;
        this.flysafeLicenseMapper = flysafeLicenseMapper;
        this.flysafeVersionMapper = flysafeVersionMapper;
        this.hmsAlertMapper = hmsAlertMapper;
        this.flightAreaFileMapper = flightAreaFileMapper;
        this.flightAreaSyncMapper = flightAreaSyncMapper;
        this.flightAreaDroneLocationMapper = flightAreaDroneLocationMapper;
        this.firmwareTaskMapper = firmwareTaskMapper;
        this.fileUploadLogMapper = fileUploadLogMapper;
        this.fileUploadProgressMapper = fileUploadProgressMapper;
        this.customDataMapper = customDataMapper;
        this.logFileMapper = logFileMapper;
        this.logDownloadAuditMapper = logDownloadAuditMapper;
        this.mediaAssetMapper = mediaAssetMapper;
        this.mediaStorageService = mediaStorageService;
        this.issueMapper = issueMapper;
        this.taskMapper = taskMapper;
        this.broadcaster = broadcaster;
        this.autoRetry = autoRetry;
        this.maxRetries = Math.max(maxRetries, 0);
        this.commandTimeoutSeconds = Math.max(commandTimeoutSeconds, 5);
        this.commandMaxConcurrency = Math.max(commandMaxConcurrency, 0);
        this.commandSlaMs = Math.max(commandSlaMs, 1000);
        this.ntpFallbackHost = ntpFallbackHost == null ? "" : ntpFallbackHost.trim();
        this.ntpFallbackPort = ntpFallbackPort <= 0 ? 123 : ntpFallbackPort;
        this.flysafeAlertSuppressionSeconds = Math.max(flysafeAlertSuppressionSeconds, 60);
        this.airsenseAlertSuppressionSeconds = Math.max(airsenseAlertSuppressionSeconds, 10);
        this.airsenseWarningThreshold = Math.max(airsenseWarningThreshold, 1);
        this.hmsAlertSuppressionSeconds = Math.max(hmsAlertSuppressionSeconds, 30);
        this.hmsMessageMapPath = hmsMessageMapPath == null ? "" : hmsMessageMapPath.trim();
        this.debugPermissionEnabled = debugPermissionEnabled;
        this.debugPermission = debugPermission == null ? "" : debugPermission.trim();
        this.debugAutoCloseSeconds = Math.max(debugAutoCloseSeconds, 60);
        this.firmwareMinBatteryPercent = Math.max(firmwareMinBatteryPercent, 0);
        this.firmwareMinTemperature = firmwareMinTemperature;
        this.firmwareMaxTemperature = firmwareMaxTemperature;
        this.firmwareRequireHttps = firmwareRequireHttps;
        this.firmwareAllowedDomains = parseDomainSet(firmwareAllowedDomains);
        this.firmwareWindowStart = firmwareWindowStart == null ? "" : firmwareWindowStart.trim();
        this.firmwareWindowEnd = firmwareWindowEnd == null ? "" : firmwareWindowEnd.trim();
        this.firmwareAvoidRunningTask = firmwareAvoidRunningTask;
        this.firmwareRetryMax = Math.max(firmwareRetryMax, 0);
        this.firmwareForbidRollback = firmwareForbidRollback;
        this.logRetentionDays = Math.max(logRetentionDays, 0);
        this.logRedactEnabled = logRedactEnabled;
        this.logRedactSuffix = Math.max(logRedactSuffix, 4);
        this.logDownloadBaseUrl = logDownloadBaseUrl == null ? "" : logDownloadBaseUrl.trim();
        this.logInterruptThresholdSeconds = Math.max(logInterruptThresholdSeconds, 60);
        this.fileUploadBucket = fileUploadBucket == null ? "" : fileUploadBucket.trim();
        this.fileUploadEndpoint = fileUploadEndpoint == null ? "" : fileUploadEndpoint.trim();
        this.fileUploadProvider = fileUploadProvider == null ? "minio" : fileUploadProvider.trim();
        this.fileUploadAccessKeyId = fileUploadAccessKeyId == null ? "" : fileUploadAccessKeyId.trim();
        this.fileUploadAccessKeySecret = fileUploadAccessKeySecret == null ? "" : fileUploadAccessKeySecret.trim();
        this.fileUploadSessionToken = fileUploadSessionToken == null ? "" : fileUploadSessionToken.trim();
        Set<Integer> mediaModules = parseIntegerSet(fileUploadMediaModules);
        this.fileUploadMediaModules = mediaModules.isEmpty() ? Set.of(0) : mediaModules;
        this.fileUploadMediaType = fileUploadMediaType == null || fileUploadMediaType.isBlank()
            ? "DOCK_MEDIA"
            : fileUploadMediaType.trim().toUpperCase();
        this.fileUploadRetryMax = Math.max(fileUploadRetryMax, 0);
        this.fileUploadRetryIdleSeconds = Math.max(fileUploadRetryIdleSeconds, 60);
        this.customDataSignatureRequired = customDataSignatureRequired;
        this.customDataSignatureSecret = customDataSignatureSecret == null ? "" : customDataSignatureSecret.trim();
        this.customDataSignatureSkewSeconds = Math.max(customDataSignatureSkewSeconds, 30);
        this.customDataRateLimitWindowSeconds = Math.max(customDataRateLimitWindowSeconds, 10);
        this.customDataRateLimitMax = Math.max(customDataRateLimitMax, 1);
        Set<String> formats = parseTokenSet(customDataAllowedFormats);
        this.customDataAllowedFormats = formats.isEmpty() ? Set.of("plain", "json", "base64") : formats;
        this.customDataVersionRequired = customDataVersionRequired;
        this.customDataAllowedVersions = parseTokenSet(customDataAllowedVersions);
        Set<String> versionFields = parseTokenSet(customDataVersionFields);
        this.customDataVersionFields = versionFields.isEmpty() ? Set.of("version", "protocol_version") : versionFields;
        this.customDataInboundValidate = customDataInboundValidate;
    }

    @Transactional
    public MqttPropertyDtos.IngestResponse ingest(MqttPropertyDtos.IngestRequest request) {
        if (request == null || request.topic() == null || request.topic().isBlank() || request.payload() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "topic and payload required", null);
        }
        TopicInfo topicInfo = parseTopic(request.topic());
        Map<String, Object> payload = request.payload();
        String gateway = getString(payload, "gateway");
        String tid = getString(payload, "tid");
        String bid = getString(payload, "bid");
        Instant reportedAt = resolveTimestamp(payload, request.receivedAt());
        String gatewaySn = gateway == null ? topicInfo.gatewaySn() : gateway;
        String deviceSn = topicInfo.deviceSn();

        MqttPropertyEvent event = new MqttPropertyEvent();
        event.setTopic(request.topic());
        event.setMessageType(topicInfo.messageType());
        event.setDeviceSn(deviceSn);
        event.setGatewaySn(gatewaySn);
        event.setTid(tid);
        event.setBid(bid);
        event.setPayload(writePayload(payload));
        event.setReportedAt(reportedAt);
        eventMapper.insert(event);

        if ("osd".equals(topicInfo.messageType()) || "state".equals(topicInfo.messageType())) {
            handlePropertyReport(deviceSn, gatewaySn, payload, reportedAt);
        } else if ("status".equals(topicInfo.messageType())) {
            handleGatewayStatus(gatewaySn, payload, reportedAt);
        } else if ("property_set_reply".equals(topicInfo.messageType())) {
            handlePropertySetReply(gatewaySn, payload, reportedAt);
        } else if ("services_reply".equals(topicInfo.messageType())) {
            handleServiceReply(gatewaySn, payload, reportedAt);
        } else if ("requests_reply".equals(topicInfo.messageType())) {
            handleRequestsReply(gatewaySn, payload, reportedAt);
        } else if ("events".equals(topicInfo.messageType())) {
            handleDockEvent(gatewaySn, payload, reportedAt);
        }

        return new MqttPropertyDtos.IngestResponse(
            topicInfo.messageType(),
            deviceSn,
            gatewaySn,
            reportedAt,
            "OK"
        );
    }

    @Transactional
    public MqttPropertyDtos.PropertySetResponse createPropertySet(MqttPropertyDtos.PropertySetRequest request) {
        if (request == null || request.gatewaySn() == null || request.gatewaySn().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "gatewaySn required", null);
        }
        if (request.properties() == null || request.properties().isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "properties required", null);
        }
        String tid = request.tid() == null || request.tid().isBlank()
            ? UUID.randomUUID().toString()
            : request.tid();
        String bid = request.bid() == null || request.bid().isBlank()
            ? UUID.randomUUID().toString()
            : request.bid();
        Instant now = Instant.now();
        Map<String, Object> payload = Map.of(
            "tid", tid,
            "bid", bid,
            "timestamp", now.toEpochMilli(),
            "data", request.properties()
        );
        String topic = buildPropertySetTopic(request.gatewaySn());

        MqttPropertyCommand command = new MqttPropertyCommand();
        command.setGatewaySn(request.gatewaySn());
        command.setTopic(topic);
        command.setTid(tid);
        command.setBid(bid);
        command.setPayload(writePayload(payload));
        command.setStatus("SENT");
        command.setRetryCount(0);
        command.setLastSentAt(now);
        commandMapper.insert(command);

        return new MqttPropertyDtos.PropertySetResponse(
            command.getId(),
            topic,
            tid,
            bid,
            payload,
            command.getStatus(),
            now
        );
    }

    @Transactional
    public MqttPropertyDtos.PropertySetResponse createServiceCommand(MqttPropertyDtos.ServiceCommandRequest request) {
        if (request == null || request.gatewaySn() == null || request.gatewaySn().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "gatewaySn required", null);
        }
        if (request.method() == null || request.method().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "method required", null);
        }
        String method = request.method().trim();
        if (!DOCK_SERVICE_METHODS.contains(method)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "unsupported method", method);
        }
        enforceDebugPermission(method);
        Map<String, Object> data = request.data() == null ? Map.of() : request.data();
        validateServiceCommand(method, data);
        if ("ota_create".equals(method)) {
            enforceFirmwarePreconditions(request.gatewaySn(), data);
        }
        if (isCustomDataCommand(method)) {
            enforceCustomDataSecurity(request.gatewaySn(), method, data);
        }
        enforceServicePreconditions(request.gatewaySn(), method);
        if (request.tid() != null && !request.tid().isBlank()) {
            MqttPropertyCommand existing = commandMapper.selectOne(
                new LambdaQueryWrapper<MqttPropertyCommand>().eq(MqttPropertyCommand::getTid, request.tid()).last("limit 1")
            );
            if (existing != null) {
                return toCommandResponse(existing);
            }
        }
        String tid = request.tid() == null || request.tid().isBlank()
            ? UUID.randomUUID().toString()
            : request.tid();
        String bid = request.bid() == null || request.bid().isBlank()
            ? UUID.randomUUID().toString()
            : request.bid();
        Instant now = Instant.now();
        Map<String, Object> payload = Map.of(
            "tid", tid,
            "bid", bid,
            "timestamp", now.toEpochMilli(),
            "method", method,
            "data", data
        );
        String topic = buildServicesTopic(request.gatewaySn());
        boolean queued = false;
        if (commandMaxConcurrency > 0) {
            long inFlight = countInFlightCommands(request.gatewaySn());
            if (inFlight >= commandMaxConcurrency) {
                queued = true;
            }
        }
        MqttPropertyCommand command = new MqttPropertyCommand();
        command.setGatewaySn(request.gatewaySn());
        command.setTopic(topic);
        command.setTid(tid);
        command.setBid(bid);
        command.setPayload(writePayload(payload));
        command.setStatus(queued ? "QUEUED" : "SENT");
        command.setRetryCount(0);
        command.setLastSentAt(queued ? null : now);
        commandMapper.insert(command);
        recordDebugAuditIfNeeded(command, method, data, request.gatewaySn(), now);
        if ("ota_create".equals(method)) {
            recordFirmwareTask(request.gatewaySn(), tid, bid, data, command.getStatus(), now);
        }
        if (isCustomDataCommand(method)) {
            recordCustomDataFromCommand(request.gatewaySn(), method, data, tid, bid, now);
        }
        if (isFlysafeCommand(method)) {
            recordFlysafeAudit(
                request.gatewaySn(),
                method,
                tid,
                bid,
                data,
                command.getStatus(),
                now
            );
        }
        return new MqttPropertyDtos.PropertySetResponse(
            command.getId(),
            topic,
            tid,
            bid,
            payload,
            command.getStatus(),
            now
        );
    }

    @Transactional
    public MqttPropertyDtos.DockFileUploadResponse requestDockFileUpload(MqttPropertyDtos.DockFileUploadRequest request) {
        if (request == null || request.gatewaySn() == null || request.gatewaySn().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "gatewaySn required", null);
        }
        if (request.files() == null || request.files().isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "files required", null);
        }
        ensureFileUploadConfig();
        int module = resolveFileUploadModule(request.module());
        List<Map<String, Object>> filesPayload = new ArrayList<>();
        List<MqttPropertyDtos.DockFileUploadItemResponse> responses = new ArrayList<>();
        for (MqttPropertyDtos.DockFileUploadItemRequest item : request.files()) {
            if (item == null) {
                continue;
            }
            String resolvedName = item.fileName() == null || item.fileName().isBlank()
                ? extractNameFromObjectKey(item.objectKey())
                : mediaStorageService.sanitizeFileName(item.fileName());
            String objectKey = item.objectKey() == null || item.objectKey().isBlank()
                ? mediaStorageService.buildObjectKey(resolvedName)
                : item.objectKey().trim();
            MediaAsset asset = upsertDockMediaAsset(
                objectKey,
                resolvedName,
                item.size(),
                item.fingerprint(),
                request.projectId(),
                request.taskId(),
                request.mediaType()
            );
            Map<String, Object> listEntry = new java.util.HashMap<>();
            listEntry.put("name", resolvedName);
            if (item.size() != null) {
                listEntry.put("size", item.size());
            }
            if (item.fingerprint() != null && !item.fingerprint().isBlank()) {
                listEntry.put("fingerprint", item.fingerprint().trim());
            }
            Map<String, Object> fileEntry = new java.util.HashMap<>();
            fileEntry.put("object_key", objectKey);
            fileEntry.put("module", module);
            fileEntry.put("list", List.of(listEntry));
            filesPayload.add(fileEntry);
            responses.add(new MqttPropertyDtos.DockFileUploadItemResponse(
                asset == null ? null : asset.getId(),
                resolvedName,
                objectKey,
                item.size()
            ));
        }
        Map<String, Object> credentials = new java.util.HashMap<>();
        credentials.put("access_key_id", fileUploadAccessKeyId);
        credentials.put("access_key_secret", fileUploadAccessKeySecret);
        if (fileUploadSessionToken != null && !fileUploadSessionToken.isBlank()) {
            credentials.put("session_token", fileUploadSessionToken);
        }
        Map<String, Object> params = Map.of("files", filesPayload);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("bucket", fileUploadBucket);
        data.put("endpoint", fileUploadEndpoint);
        data.put("provider", fileUploadProvider);
        data.put("credentials", credentials);
        data.put("params", params);
        MqttPropertyDtos.PropertySetResponse command = createServiceCommand(
            new MqttPropertyDtos.ServiceCommandRequest(request.gatewaySn(), "fileupload_start", data, null, null)
        );
        return new MqttPropertyDtos.DockFileUploadResponse(
            request.gatewaySn(),
            command.tid(),
            command.bid(),
            command.status(),
            responses
        );
    }

    @Transactional
    public MqttPropertyDtos.DockFileUploadRetryResponse retryDockFileUploads(MqttPropertyDtos.DockFileUploadRetryRequest request) {
        if (request == null || request.gatewaySn() == null || request.gatewaySn().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "gatewaySn required", null);
        }
        ensureFileUploadConfig();
        int module = resolveFileUploadModule(request.module());
        int limit = request.limit() == null ? 20 : Math.min(Math.max(request.limit(), 1), 50);
        long idleSeconds = request.idleSeconds() == null ? fileUploadRetryIdleSeconds : Math.max(request.idleSeconds(), 60);
        Page<MqttFileUploadProgress> page = new Page<>(1, limit * 5L);
        LambdaQueryWrapper<MqttFileUploadProgress> wrapper = new LambdaQueryWrapper<MqttFileUploadProgress>()
            .eq(MqttFileUploadProgress::getGatewaySn, request.gatewaySn())
            .eq(MqttFileUploadProgress::getModule, module)
            .orderByDesc(MqttFileUploadProgress::getReportedAt);
        fileUploadProgressMapper.selectPage(page, wrapper);
        Map<String, MqttFileUploadProgress> latestByKey = new java.util.LinkedHashMap<>();
        for (MqttFileUploadProgress record : page.getRecords()) {
            if (record == null || record.getObjectKey() == null || record.getObjectKey().isBlank()) {
                continue;
            }
            latestByKey.putIfAbsent(record.getObjectKey(), record);
            if (latestByKey.size() >= limit) {
                break;
            }
        }
        Instant cutoff = Instant.now().minusSeconds(idleSeconds);
        List<MqttFileUploadProgress> toRetry = new ArrayList<>();
        int skipped = 0;
        for (MqttFileUploadProgress record : latestByKey.values()) {
            if (record == null || record.getObjectKey() == null) {
                skipped += 1;
                continue;
            }
            if (isUploadCompleted(record)) {
                skipped += 1;
                continue;
            }
            if (!shouldRetry(record, cutoff)) {
                skipped += 1;
                continue;
            }
            RetryState state = fileUploadRetryStates.get(record.getObjectKey());
            int count = state == null ? 0 : state.count();
            if (count >= fileUploadRetryMax) {
                skipped += 1;
                continue;
            }
            toRetry.add(record);
        }
        if (toRetry.isEmpty()) {
            return new MqttPropertyDtos.DockFileUploadRetryResponse(
                request.gatewaySn(),
                null,
                null,
                0,
                skipped,
                List.of()
            );
        }
        List<Map<String, Object>> filesPayload = new ArrayList<>();
        List<String> objectKeys = new ArrayList<>();
        for (MqttFileUploadProgress record : toRetry) {
            String objectKey = record.getObjectKey();
            String name = extractNameFromObjectKey(objectKey);
            Map<String, Object> listEntry = new java.util.HashMap<>();
            listEntry.put("name", name);
            if (record.getSize() != null) {
                listEntry.put("size", record.getSize());
            }
            if (record.getFingerprint() != null && !record.getFingerprint().isBlank()) {
                listEntry.put("fingerprint", record.getFingerprint());
            }
            Map<String, Object> fileEntry = new java.util.HashMap<>();
            fileEntry.put("object_key", objectKey);
            fileEntry.put("module", module);
            fileEntry.put("list", List.of(listEntry));
            filesPayload.add(fileEntry);
            objectKeys.add(objectKey);
        }
        Map<String, Object> credentials = new java.util.HashMap<>();
        credentials.put("access_key_id", fileUploadAccessKeyId);
        credentials.put("access_key_secret", fileUploadAccessKeySecret);
        if (fileUploadSessionToken != null && !fileUploadSessionToken.isBlank()) {
            credentials.put("session_token", fileUploadSessionToken);
        }
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("bucket", fileUploadBucket);
        data.put("endpoint", fileUploadEndpoint);
        data.put("provider", fileUploadProvider);
        data.put("credentials", credentials);
        data.put("params", Map.of("files", filesPayload));
        MqttPropertyDtos.PropertySetResponse command = createServiceCommand(
            new MqttPropertyDtos.ServiceCommandRequest(request.gatewaySn(), "fileupload_start", data, null, null)
        );
        Instant now = Instant.now();
        for (String key : objectKeys) {
            RetryState state = fileUploadRetryStates.get(key);
            int count = state == null ? 0 : state.count();
            fileUploadRetryStates.put(key, new RetryState(count + 1, now));
        }
        return new MqttPropertyDtos.DockFileUploadRetryResponse(
            request.gatewaySn(),
            command.tid(),
            command.bid(),
            objectKeys.size(),
            skipped,
            objectKeys
        );
    }

    @Transactional
    public MqttPropertyDtos.PropertySetResponse createRequest(String gatewaySn, String method, Map<String, Object> data) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "gatewaySn required", null);
        }
        if (method == null || method.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "method required", null);
        }
        if (data == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "data required", null);
        }
        String tid = UUID.randomUUID().toString();
        String bid = UUID.randomUUID().toString();
        Instant now = Instant.now();
        Map<String, Object> payload = Map.of(
            "tid", tid,
            "bid", bid,
            "timestamp", now.toEpochMilli(),
            "method", method,
            "data", data
        );
        String topic = buildRequestsTopic(gatewaySn);
        MqttPropertyCommand command = new MqttPropertyCommand();
        command.setGatewaySn(gatewaySn);
        command.setTopic(topic);
        command.setTid(tid);
        command.setBid(bid);
        command.setPayload(writePayload(payload));
        command.setStatus("SENT");
        command.setRetryCount(0);
        command.setLastSentAt(now);
        commandMapper.insert(command);
        return new MqttPropertyDtos.PropertySetResponse(
            command.getId(),
            topic,
            tid,
            bid,
            payload,
            command.getStatus(),
            now
        );
    }

    public List<MqttPropertyDtos.PropertyEventResponse> listEvents(String deviceSn, String gatewaySn, String messageType, Integer limit) {
        int size = limit == null ? DEFAULT_EVENT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_EVENT_LIMIT);
        Page<MqttPropertyEvent> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttPropertyEvent> wrapper = new LambdaQueryWrapper<>();
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(MqttPropertyEvent::getDeviceSn, deviceSn);
        }
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttPropertyEvent::getGatewaySn, gatewaySn);
        }
        if (messageType != null && !messageType.isBlank()) {
            wrapper.eq(MqttPropertyEvent::getMessageType, messageType);
        }
        wrapper.orderByDesc(MqttPropertyEvent::getReportedAt)
            .orderByDesc(MqttPropertyEvent::getCreatedAt);
        eventMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.PropertyEventResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.PropertyCommandResponse> listCommands(String gatewaySn, String status, Integer limit) {
        checkCommandTimeouts();
        checkDebugSessionTimeouts();
        int size = limit == null ? DEFAULT_COMMAND_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_COMMAND_LIMIT);
        Page<MqttPropertyCommand> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttPropertyCommand> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttPropertyCommand::getGatewaySn, gatewaySn);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttPropertyCommand::getStatus, status.toUpperCase());
        }
        wrapper.orderByDesc(MqttPropertyCommand::getLastSentAt)
            .orderByDesc(MqttPropertyCommand::getCreatedAt);
        commandMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.PropertyCommandResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.AircraftSnapshotResponse> listAircraftSnapshots(String deviceSn, String gatewaySn, Integer limit) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttAircraftSnapshot> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttAircraftSnapshot> wrapper = new LambdaQueryWrapper<>();
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(MqttAircraftSnapshot::getDeviceSn, deviceSn);
        }
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttAircraftSnapshot::getGatewaySn, gatewaySn);
        }
        wrapper.orderByDesc(MqttAircraftSnapshot::getReportedAt)
            .orderByDesc(MqttAircraftSnapshot::getCreatedAt);
        snapshotMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.AircraftSnapshotResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.RcSnapshotResponse> listRcSnapshots(String deviceSn, String gatewaySn, Integer limit) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttRcSnapshot> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttRcSnapshot> wrapper = new LambdaQueryWrapper<>();
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(MqttRcSnapshot::getDeviceSn, deviceSn);
        }
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttRcSnapshot::getGatewaySn, gatewaySn);
        }
        wrapper.orderByDesc(MqttRcSnapshot::getReportedAt)
            .orderByDesc(MqttRcSnapshot::getCreatedAt);
        rcSnapshotMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.RcSnapshotResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.DockConfigResponse> listDockConfigs(String gatewaySn, Integer limit) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttDockConfig> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttDockConfig> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttDockConfig::getGatewaySn, gatewaySn);
        }
        wrapper.orderByDesc(MqttDockConfig::getReportedAt)
            .orderByDesc(MqttDockConfig::getCreatedAt);
        dockConfigMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.DockConfigResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.DockCommandEventResponse> listDockCommandEvents(String gatewaySn, String method, Integer limit) {
        checkCommandTimeouts();
        checkDebugSessionTimeouts();
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttDockCommandEvent> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttDockCommandEvent> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttDockCommandEvent::getGatewaySn, gatewaySn);
        }
        if (method != null && !method.isBlank()) {
            wrapper.eq(MqttDockCommandEvent::getMethod, method);
        }
        wrapper.orderByDesc(MqttDockCommandEvent::getReportedAt)
            .orderByDesc(MqttDockCommandEvent::getCreatedAt);
        dockCommandEventMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.DockCommandEventResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FlysafeLicenseResponse> listFlysafeLicenses(
        String gatewaySn,
        String deviceSn,
        Integer licenseId,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttFlysafeLicense> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFlysafeLicense> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFlysafeLicense::getGatewaySn, gatewaySn);
        }
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(MqttFlysafeLicense::getDeviceSn, deviceSn);
        }
        if (licenseId != null) {
            wrapper.eq(MqttFlysafeLicense::getLicenseId, licenseId);
        }
        if (licenseId != null) {
            wrapper.orderByAsc(MqttFlysafeLicense::getDeviceModelDomain)
                .orderByDesc(MqttFlysafeLicense::getReportedAt)
                .orderByDesc(MqttFlysafeLicense::getCreatedAt);
        } else {
            wrapper.orderByDesc(MqttFlysafeLicense::getReportedAt)
                .orderByDesc(MqttFlysafeLicense::getCreatedAt);
        }
        flysafeLicenseMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FlysafeLicenseResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FlysafeAuditResponse> listFlysafeAudits(
        String gatewaySn,
        String method,
        String status,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttFlysafeAudit> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFlysafeAudit> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFlysafeAudit::getGatewaySn, gatewaySn);
        }
        if (method != null && !method.isBlank()) {
            wrapper.eq(MqttFlysafeAudit::getMethod, method);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttFlysafeAudit::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(MqttFlysafeAudit::getReportedAt)
            .orderByDesc(MqttFlysafeAudit::getCreatedAt);
        flysafeAuditMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FlysafeAuditResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FlysafeVersionResponse> listFlysafeVersions(
        String gatewaySn,
        Integer deviceModelDomain,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttFlysafeVersion> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFlysafeVersion> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFlysafeVersion::getGatewaySn, gatewaySn);
        }
        if (deviceModelDomain != null) {
            wrapper.eq(MqttFlysafeVersion::getDeviceModelDomain, deviceModelDomain);
        }
        wrapper.orderByDesc(MqttFlysafeVersion::getReportedAt)
            .orderByDesc(MqttFlysafeVersion::getCreatedAt);
        flysafeVersionMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FlysafeVersionResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.AirsenseEventResponse> listAirsenseEvents(
        String gatewaySn,
        String icao,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttAirsenseEvent> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttAirsenseEvent> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttAirsenseEvent::getGatewaySn, gatewaySn);
        }
        if (icao != null && !icao.isBlank()) {
            wrapper.eq(MqttAirsenseEvent::getIcao, icao);
        }
        wrapper.orderByDesc(MqttAirsenseEvent::getReportedAt)
            .orderByDesc(MqttAirsenseEvent::getCreatedAt);
        airsenseEventMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.AirsenseEventResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.HmsAlertResponse> listHmsAlerts(
        String gatewaySn,
        String code,
        String status,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttHmsAlert> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttHmsAlert> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttHmsAlert::getGatewaySn, gatewaySn);
        }
        if (code != null && !code.isBlank()) {
            wrapper.eq(MqttHmsAlert::getCode, code);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttHmsAlert::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(MqttHmsAlert::getReportedAt)
            .orderByDesc(MqttHmsAlert::getCreatedAt);
        hmsAlertMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.HmsAlertResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    @Transactional
    public MqttPropertyDtos.HmsAlertResponse acknowledgeHmsAlert(Long id) {
        MqttHmsAlert alert = hmsAlertMapper.selectById(id);
        if (alert == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "HMS alert not found", String.valueOf(id));
        }
        alert.setStatus("ACKED");
        if (alert.getClearedAt() == null) {
            alert.setClearedAt(Instant.now());
        }
        hmsAlertMapper.updateById(alert);
        return MqttPropertyDtos.HmsAlertResponse.from(alert);
    }

    @Transactional
    public MqttPropertyDtos.HmsAlertResponse closeHmsAlert(Long id) {
        MqttHmsAlert alert = hmsAlertMapper.selectById(id);
        if (alert == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "HMS alert not found", String.valueOf(id));
        }
        alert.setStatus("CLOSED");
        alert.setClearedAt(Instant.now());
        hmsAlertMapper.updateById(alert);
        return MqttPropertyDtos.HmsAlertResponse.from(alert);
    }

    public List<MqttPropertyDtos.FlightAreaFileResponse> listFlightAreaFiles(
        String gatewaySn,
        String name,
        String checksum,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttFlightAreaFile> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFlightAreaFile> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFlightAreaFile::getGatewaySn, gatewaySn);
        }
        if (name != null && !name.isBlank()) {
            wrapper.eq(MqttFlightAreaFile::getName, name);
        }
        if (checksum != null && !checksum.isBlank()) {
            wrapper.eq(MqttFlightAreaFile::getChecksum, checksum);
        }
        wrapper.orderByDesc(MqttFlightAreaFile::getReportedAt)
            .orderByDesc(MqttFlightAreaFile::getCreatedAt);
        flightAreaFileMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FlightAreaFileResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FlightAreaSyncResponse> listFlightAreaSyncs(
        String gatewaySn,
        String status,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttFlightAreaSync> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFlightAreaSync> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFlightAreaSync::getGatewaySn, gatewaySn);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttFlightAreaSync::getStatus, status.trim().toLowerCase());
        }
        wrapper.orderByDesc(MqttFlightAreaSync::getReportedAt)
            .orderByDesc(MqttFlightAreaSync::getCreatedAt);
        flightAreaSyncMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FlightAreaSyncResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FlightAreaDroneLocationResponse> listFlightAreaDroneLocations(
        String gatewaySn,
        String areaId,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttFlightAreaDroneLocation> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFlightAreaDroneLocation> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFlightAreaDroneLocation::getGatewaySn, gatewaySn);
        }
        if (areaId != null && !areaId.isBlank()) {
            wrapper.eq(MqttFlightAreaDroneLocation::getAreaId, areaId);
        }
        wrapper.orderByDesc(MqttFlightAreaDroneLocation::getReportedAt)
            .orderByDesc(MqttFlightAreaDroneLocation::getCreatedAt);
        flightAreaDroneLocationMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FlightAreaDroneLocationResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.DebugAuditResponse> listDebugAudits(
        String gatewaySn,
        String method,
        String status,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttDebugAudit> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttDebugAudit> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttDebugAudit::getGatewaySn, gatewaySn);
        }
        if (method != null && !method.isBlank()) {
            wrapper.eq(MqttDebugAudit::getMethod, method);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttDebugAudit::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(MqttDebugAudit::getReportedAt)
            .orderByDesc(MqttDebugAudit::getCreatedAt);
        debugAuditMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.DebugAuditResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.DebugSessionResponse> listDebugSessions(
        String gatewaySn,
        String status,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_SNAPSHOT_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_SNAPSHOT_LIMIT);
        Page<MqttDebugSession> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttDebugSession> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttDebugSession::getGatewaySn, gatewaySn);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttDebugSession::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(MqttDebugSession::getOpenedAt)
            .orderByDesc(MqttDebugSession::getCreatedAt);
        debugSessionMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.DebugSessionResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FirmwareTaskResponse> listFirmwareTasks(
        String gatewaySn,
        String status,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_COMMAND_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_COMMAND_LIMIT);
        Page<MqttFirmwareTask> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFirmwareTask> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFirmwareTask::getGatewaySn, gatewaySn);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttFirmwareTask::getStatus, status.trim().toLowerCase());
        }
        wrapper.orderByDesc(MqttFirmwareTask::getReportedAt)
            .orderByDesc(MqttFirmwareTask::getCreatedAt);
        firmwareTaskMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FirmwareTaskResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FileUploadLogResponse> listFileUploadLogs(
        String gatewaySn,
        String deviceSn,
        Integer module,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_COMMAND_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_COMMAND_LIMIT);
        Page<MqttFileUploadLog> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFileUploadLog> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFileUploadLog::getGatewaySn, gatewaySn);
        }
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(MqttFileUploadLog::getDeviceSn, deviceSn);
        }
        if (module != null) {
            wrapper.eq(MqttFileUploadLog::getModule, module);
        }
        wrapper.orderByDesc(MqttFileUploadLog::getReportedAt)
            .orderByDesc(MqttFileUploadLog::getCreatedAt);
        fileUploadLogMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.FileUploadLogResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.FileUploadProgressResponse> listFileUploadProgress(
        String gatewaySn,
        String deviceSn,
        Integer module,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_COMMAND_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_COMMAND_LIMIT);
        Page<MqttFileUploadProgress> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttFileUploadProgress> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttFileUploadProgress::getGatewaySn, gatewaySn);
        }
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(MqttFileUploadProgress::getDeviceSn, deviceSn);
        }
        if (module != null) {
            wrapper.eq(MqttFileUploadProgress::getModule, module);
        }
        wrapper.orderByDesc(MqttFileUploadProgress::getReportedAt)
            .orderByDesc(MqttFileUploadProgress::getCreatedAt);
        fileUploadProgressMapper.selectPage(page, wrapper);
        boolean canViewSensitive = canViewSensitiveLogs();
        return page.getRecords().stream()
            .map(record -> {
                if (!logRedactEnabled || canViewSensitive) {
                    return MqttPropertyDtos.FileUploadProgressResponse.from(record);
                }
                return new MqttPropertyDtos.FileUploadProgressResponse(
                    record.getId(),
                    record.getGatewaySn(),
                    record.getDeviceSn(),
                    record.getModule(),
                    maskSensitiveValue(record.getObjectKey()),
                    maskSensitiveValue(record.getFingerprint()),
                    record.getSize(),
                    record.getProgress(),
                    record.getStatus(),
                    record.getResult(),
                    record.getUploadRate(),
                    record.getFinishTime(),
                    record.getCurrentStep(),
                    record.getTotalStep(),
                    record.getTid(),
                    record.getReportedAt()
                );
            })
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.CustomDataResponse> listCustomData(
        String gatewaySn,
        String source,
        String direction,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_COMMAND_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_COMMAND_LIMIT);
        Page<MqttCustomData> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttCustomData> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttCustomData::getGatewaySn, gatewaySn);
        }
        if (source != null && !source.isBlank()) {
            wrapper.eq(MqttCustomData::getSource, source.trim().toUpperCase());
        }
        if (direction != null && !direction.isBlank()) {
            wrapper.eq(MqttCustomData::getDirection, direction.trim().toUpperCase());
        }
        wrapper.orderByDesc(MqttCustomData::getReportedAt)
            .orderByDesc(MqttCustomData::getCreatedAt);
        customDataMapper.selectPage(page, wrapper);
        return page.getRecords().stream()
            .map(MqttPropertyDtos.CustomDataResponse::from)
            .collect(java.util.stream.Collectors.toList());
    }

    public List<MqttPropertyDtos.LogFileResponse> listLogFiles(
        String gatewaySn,
        String deviceSn,
        Integer module,
        String status,
        Boolean includeExpired,
        Integer limit
    ) {
        int size = limit == null ? DEFAULT_COMMAND_LIMIT : Math.min(Math.max(limit, 1), DEFAULT_COMMAND_LIMIT);
        Page<MqttLogFile> page = new Page<>(1, size);
        LambdaQueryWrapper<MqttLogFile> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(MqttLogFile::getGatewaySn, gatewaySn);
        }
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(MqttLogFile::getDeviceSn, deviceSn);
        }
        if (module != null) {
            wrapper.eq(MqttLogFile::getModule, module);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(MqttLogFile::getStatus, status.trim().toLowerCase());
        }
        if (includeExpired == null || !includeExpired) {
            wrapper.and(query -> query.isNull(MqttLogFile::getExpiresAt)
                .or()
                .ge(MqttLogFile::getExpiresAt, Instant.now()));
        }
        wrapper.orderByDesc(MqttLogFile::getReportedAt)
            .orderByDesc(MqttLogFile::getCreatedAt);
        logFileMapper.selectPage(page, wrapper);
        boolean canViewSensitive = canViewSensitiveLogs();
        return page.getRecords().stream()
            .map(file -> {
                String derivedStatus = deriveLogFileStatus(file);
                if (!logRedactEnabled || canViewSensitive) {
                    return new MqttPropertyDtos.LogFileResponse(
                        file.getId(),
                        file.getGatewaySn(),
                        file.getDeviceSn(),
                        file.getModule(),
                        file.getObjectKey(),
                        file.getFingerprint(),
                        file.getSize(),
                        file.getProgress(),
                        derivedStatus,
                        file.getCompletedAt(),
                        file.getExpiresAt(),
                        file.getTid(),
                        file.getReportedAt()
                    );
                }
                return new MqttPropertyDtos.LogFileResponse(
                    file.getId(),
                    file.getGatewaySn(),
                    file.getDeviceSn(),
                    file.getModule(),
                    maskSensitiveValue(file.getObjectKey()),
                    maskSensitiveValue(file.getFingerprint()),
                    file.getSize(),
                    file.getProgress(),
                    derivedStatus,
                    file.getCompletedAt(),
                    file.getExpiresAt(),
                    file.getTid(),
                    file.getReportedAt()
                );
            })
            .collect(java.util.stream.Collectors.toList());
    }

    @Transactional
    public MqttPropertyDtos.LogDownloadResponse requestLogDownload(
        MqttPropertyDtos.LogDownloadRequest request,
        HttpServletRequest httpRequest
    ) {
        if (request == null || (request.logFileId() == null && (request.objectKey() == null || request.objectKey().isBlank()))) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "logFileId or objectKey required", null);
        }
        enforceLogDownloadPermission();
        MqttLogFile file = findLogFile(request);
        if (file == null) {
            recordLogDownloadAudit(null, null, request.objectKey(), "DENIED", "NOT_FOUND", httpRequest);
            throw new ApiException(ErrorCode.NOT_FOUND, "log file not found", null);
        }
        if (file.getExpiresAt() != null && file.getExpiresAt().isBefore(Instant.now())) {
            recordLogDownloadAudit(file.getGatewaySn(), file.getDeviceSn(), file.getObjectKey(), "DENIED", "EXPIRED", httpRequest);
            throw new ApiException(ErrorCode.INVALID_STATE, "log file expired", file.getObjectKey());
        }
        recordLogDownloadAudit(file.getGatewaySn(), file.getDeviceSn(), file.getObjectKey(), "ALLOWED", null, httpRequest);
        String url = buildLogDownloadUrl(file.getObjectKey());
        return new MqttPropertyDtos.LogDownloadResponse(
            file.getId(),
            file.getObjectKey(),
            url,
            file.getExpiresAt()
        );
    }

    private void handlePropertyReport(String deviceSn, String gatewaySn, Map<String, Object> payload, Instant reportedAt) {
        Object rawData = payload.get("data");
        Map<String, Object> data = asMap(rawData);
        if (data.isEmpty()) {
            return;
        }
        String subDeviceSn = getStringPath(data, "sub_device.device_sn");
        Integer subDeviceOnline = getIntegerPath(data, "sub_device.device_online_status");
        Integer dockMode = getIntegerPath(data, "mode_code");
        Integer batteryFromDock = getIntegerPath(data, "drone_charge_state.capacity_percent");
        Integer alarmState = getIntegerPath(data, "alarm_state");

        String targetDeviceSn = subDeviceSn == null ? deviceSn : subDeviceSn;
        Integer batteryLevel = batteryFromDock;
        if (batteryLevel == null) {
            batteryLevel = getIntegerPath(data, "battery.capacity_percent");
        }
        if (batteryLevel == null) {
            batteryLevel = getIntegerPath(data, "battery.batteries[0].capacity_percent");
        }

        MqttAircraftSnapshot snapshot = buildAircraftSnapshot(targetDeviceSn, gatewaySn, data, reportedAt);
        if (snapshot != null) {
            snapshotMapper.insert(snapshot);
            if (batteryLevel == null) {
                batteryLevel = snapshot.getBatteryPercent();
            }
        }
        MqttRcSnapshot rcSnapshot = buildRcSnapshot(targetDeviceSn, gatewaySn, data, reportedAt);
        if (rcSnapshot != null) {
            rcSnapshotMapper.insert(rcSnapshot);
            if (batteryLevel == null) {
                batteryLevel = rcSnapshot.getCapacityPercent();
            }
        }

        if (targetDeviceSn != null) {
            Device device = findDeviceBySn(targetDeviceSn);
            if (device != null) {
                DeviceStatus status = null;
                if (subDeviceOnline != null) {
                    status = subDeviceOnline == 1 ? DeviceStatus.ONLINE : DeviceStatus.OFFLINE;
                }
                if (status == null && (snapshot != null || rcSnapshot != null)) {
                    status = DeviceStatus.ONLINE;
                }
                String health = alarmState != null && alarmState > 0 ? "WARN" : null;
                deviceService.heartbeat(device.getId(), new com.smartpatrol.fleet.api.DeviceDtos.DeviceHeartbeatRequest(
                    status == null ? null : status == DeviceStatus.ONLINE,
                    status,
                    batteryLevel,
                    health,
                    reportedAt
                ));
            }
        }

        if (dockMode != null || gatewaySn != null) {
            updateDockStatusByCode(gatewaySn, DockStatus.ONLINE);
        }
    }

    private MqttAircraftSnapshot buildAircraftSnapshot(
        String deviceSn,
        String gatewaySn,
        Map<String, Object> data,
        Instant reportedAt
    ) {
        if (deviceSn == null || deviceSn.isBlank()) {
            return null;
        }
        Double latitude = getDoublePath(data, "latitude");
        Double longitude = getDoublePath(data, "longitude");
        Double height = getDoublePath(data, "height");
        Double elevation = getDoublePath(data, "elevation");
        Double horizontalSpeed = getDoublePath(data, "horizontal_speed");
        Double verticalSpeed = getDoublePath(data, "vertical_speed");
        Double heading = getDoublePath(data, "attitude_head");
        Integer batteryPercent = getIntegerPath(data, "battery.capacity_percent");
        Integer remainFlightTime = getIntegerPath(data, "battery.remain_flight_time");
        Double totalFlightTime = getDoublePath(data, "total_flight_time");
        Double totalFlightDistance = getDoublePath(data, "total_flight_distance");
        Integer modeCode = getIntegerPath(data, "mode_code");
        Integer modeCodeReason = getIntegerPath(data, "mode_code_reason");
        Double homeDistance = getDoublePath(data, "home_distance");
        Double windSpeed = getDoublePath(data, "wind_speed");
        Integer windDirection = getIntegerPath(data, "wind_direction");
        String trackId = getStringPath(data, "track_id");
        String firmwareVersion = getStringPath(data, "firmware_version");

        boolean hasTelemetry = latitude != null || longitude != null || height != null || elevation != null
            || horizontalSpeed != null || verticalSpeed != null || heading != null;
        boolean hasFlightStats = batteryPercent != null || remainFlightTime != null || totalFlightTime != null
            || totalFlightDistance != null || trackId != null;
        if (!hasTelemetry && !hasFlightStats) {
            return null;
        }

        MqttAircraftSnapshot snapshot = new MqttAircraftSnapshot();
        snapshot.setDeviceSn(deviceSn);
        snapshot.setGatewaySn(gatewaySn);
        snapshot.setReportedAt(reportedAt);
        snapshot.setLatitude(latitude);
        snapshot.setLongitude(longitude);
        snapshot.setHeight(height);
        snapshot.setElevation(elevation);
        snapshot.setHorizontalSpeed(horizontalSpeed);
        snapshot.setVerticalSpeed(verticalSpeed);
        snapshot.setBatteryPercent(batteryPercent);
        snapshot.setRemainFlightTime(remainFlightTime);
        snapshot.setTotalFlightTime(totalFlightTime);
        snapshot.setTotalFlightDistance(totalFlightDistance);
        snapshot.setModeCode(modeCode);
        snapshot.setModeCodeReason(modeCodeReason);
        snapshot.setHomeDistance(homeDistance);
        snapshot.setWindSpeed(windSpeed);
        snapshot.setWindDirection(windDirection);
        snapshot.setHeading(heading);
        snapshot.setTrackId(trackId);
        snapshot.setFirmwareVersion(firmwareVersion);
        return snapshot;
    }

    private MqttRcSnapshot buildRcSnapshot(
        String deviceSn,
        String gatewaySn,
        Map<String, Object> data,
        Instant reportedAt
    ) {
        if (deviceSn == null || deviceSn.isBlank()) {
            return null;
        }
        boolean rcIndicator = data.containsKey("capacity_percent")
            || data.containsKey("live_status")
            || data.containsKey("live_capacity")
            || data.containsKey("wireless_link");
        if (!rcIndicator) {
            return null;
        }
        Integer capacityPercent = getIntegerPath(data, "capacity_percent");
        Double latitude = getDoublePath(data, "latitude");
        Double longitude = getDoublePath(data, "longitude");
        Double height = getDoublePath(data, "height");
        String firmwareVersion = getStringPath(data, "firmware_version");
        String liveStatus = writePayloadValue(data.get("live_status"));
        String wirelessLink = writePayloadValue(data.get("wireless_link"));
        String liveCapacity = writePayloadValue(data.get("live_capacity"));

        boolean hasCore = capacityPercent != null || latitude != null || longitude != null || height != null
            || firmwareVersion != null || liveStatus != null || wirelessLink != null || liveCapacity != null;
        if (!hasCore) {
            return null;
        }
        MqttRcSnapshot snapshot = new MqttRcSnapshot();
        snapshot.setDeviceSn(deviceSn);
        snapshot.setGatewaySn(gatewaySn);
        snapshot.setReportedAt(reportedAt);
        snapshot.setCapacityPercent(capacityPercent);
        snapshot.setLatitude(latitude);
        snapshot.setLongitude(longitude);
        snapshot.setHeight(height);
        snapshot.setFirmwareVersion(firmwareVersion);
        snapshot.setLiveStatus(liveStatus);
        snapshot.setWirelessLink(wirelessLink);
        snapshot.setLiveCapacity(liveCapacity);
        return snapshot;
    }

    private void handleGatewayStatus(String gatewaySn, Map<String, Object> payload, Instant reportedAt) {
        String method = getString(payload, "method");
        if (method != null && !"update_topo".equals(method)) {
            return;
        }
        if (gatewaySn != null) {
            updateDockStatusByCode(gatewaySn, DockStatus.ONLINE);
        }
        Map<String, Object> data = asMap(payload.get("data"));
        syncDeviceAssets(gatewaySn, data, reportedAt);
        Object subDevices = data.get("sub_devices");
        if (!(subDevices instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) subDevices;
        for (Object item : list) {
            Map<String, Object> sub = asMap(item);
            String sn = getString(sub, "sn");
            if (sn == null) {
                continue;
            }
            Device device = findDeviceBySn(sn);
            if (device != null) {
                deviceService.heartbeat(device.getId(), new com.smartpatrol.fleet.api.DeviceDtos.DeviceHeartbeatRequest(
                    true,
                    DeviceStatus.ONLINE,
                    null,
                    null,
                    reportedAt
                ));
            }
        }
    }

    private void syncDeviceAssets(String gatewaySn, Map<String, Object> data, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        DeviceAsset gatewayAsset = new DeviceAsset();
        gatewayAsset.setGatewaySn(gatewaySn);
        gatewayAsset.setDeviceSn(gatewaySn);
        gatewayAsset.setDeviceRole("GATEWAY");
        gatewayAsset.setDomain(getString(data, "domain"));
        gatewayAsset.setProductType(getIntegerPath(data, "type"));
        gatewayAsset.setProductSubType(getIntegerPath(data, "sub_type"));
        gatewayAsset.setThingVersion(getString(data, "thing_version"));
        gatewayAsset.setDeviceSecret(getString(data, "device_secret"));
        gatewayAsset.setNonce(getString(data, "nonce"));
        gatewayAsset.setLastSeenAt(reportedAt);
        assetService.upsert(gatewayAsset);

        Object subDevices = data.get("sub_devices");
        if (!(subDevices instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) subDevices;
        for (Object item : list) {
            Map<String, Object> sub = asMap(item);
            String sn = getString(sub, "sn");
            if (sn == null) {
                continue;
            }
            DeviceAsset asset = new DeviceAsset();
            asset.setGatewaySn(gatewaySn);
            asset.setDeviceSn(sn);
            asset.setDeviceRole("SUB");
            asset.setDomain(getString(sub, "domain"));
            asset.setProductType(getIntegerPath(sub, "type"));
            asset.setProductSubType(getIntegerPath(sub, "sub_type"));
            asset.setChannelIndex(getString(sub, "index"));
            asset.setThingVersion(getString(sub, "thing_version"));
            asset.setDeviceSecret(getString(sub, "device_secret"));
            asset.setNonce(getString(sub, "nonce"));
            asset.setLastSeenAt(reportedAt);
            assetService.upsert(asset);
        }
    }

    private void handlePropertySetReply(String gatewaySn, Map<String, Object> payload, Instant reportedAt) {
        String tid = getString(payload, "tid");
        if (tid == null || tid.isBlank()) {
            return;
        }
        MqttPropertyCommand command = commandMapper.selectOne(
            new LambdaQueryWrapper<MqttPropertyCommand>().eq(MqttPropertyCommand::getTid, tid).last("limit 1")
        );
        if (command == null) {
            return;
        }
        Integer result = extractResult(asMap(payload.get("data")));
        command.setLastResult(result);
        command.setLastStatus("property_set_reply");
        command.setAckedAt(reportedAt);
        applyLatencyAndSla(command, reportedAt);
        if (result != null && result != 0) {
            command.setFailureReason(buildFailureReason(result, null, "FAILED"));
        }
        if (result != null && result == 0) {
            command.setStatus("ACK");
            commandMapper.updateById(command);
            return;
        }
        if (autoRetry && command.getRetryCount() != null && command.getRetryCount() < maxRetries) {
            command.setRetryCount(command.getRetryCount() + 1);
            command.setStatus("RETRY");
            command.setLastSentAt(Instant.now());
            commandMapper.updateById(command);
            return;
        }
        command.setStatus("FAILED");
        commandMapper.updateById(command);
    }

    private void handleRequestsReply(String gatewaySn, Map<String, Object> payload, Instant reportedAt) {
        String tid = getString(payload, "tid");
        String method = getString(payload, "method");
        Integer result = extractResult(asMap(payload.get("data")));
        if (tid != null && !tid.isBlank()) {
            MqttPropertyCommand command = commandMapper.selectOne(
                new LambdaQueryWrapper<MqttPropertyCommand>().eq(MqttPropertyCommand::getTid, tid).last("limit 1")
            );
            if (command != null) {
                command.setLastResult(result);
                if (method != null && !method.isBlank()) {
                    command.setLastStatus(method);
                }
                command.setAckedAt(reportedAt);
                applyLatencyAndSla(command, reportedAt);
                command.setStatus(result != null && result == 0 ? "ACK" : "FAILED");
                if (result != null && result != 0) {
                    command.setFailureReason(buildFailureReason(result, method, "FAILED"));
                }
                commandMapper.updateById(command);
            }
        }
        if (method == null || method.isBlank()) {
            return;
        }
        Map<String, Object> data = asMap(payload.get("data"));
        Map<String, Object> output = asMap(data.get("output"));
        if ("airport_bind_status".equals(method)) {
            handleBindStatusReply(gatewaySn, output, reportedAt);
        } else if ("airport_organization_bind".equals(method)) {
            handleOrganizationBindReply(tid, output, reportedAt);
        } else if ("config".equals(method)) {
            handleDockConfigReply(gatewaySn, data, reportedAt);
        } else if ("flight_areas_get".equals(method) && result != null && result == 0) {
            handleFlightAreasGetReply(gatewaySn, output, reportedAt);
        }
    }

    private void handleServiceReply(String gatewaySn, Map<String, Object> payload, Instant reportedAt) {
        String tid = getString(payload, "tid");
        String method = getString(payload, "method");
        if (tid == null || tid.isBlank()) {
            return;
        }
        MqttPropertyCommand command = commandMapper.selectOne(
            new LambdaQueryWrapper<MqttPropertyCommand>().eq(MqttPropertyCommand::getTid, tid).last("limit 1")
        );
        if (command == null) {
            return;
        }
        Map<String, Object> data = asMap(payload.get("data"));
        Integer result = extractResult(data);
        String status = extractStatus(data);
        boolean finalStatus = (status != null && isFinalStatus(status)) || (status == null && result != null);
        applyCommandUpdate(command, result, status, reportedAt, finalStatus);
        commandMapper.updateById(command);
        if (isFlysafeCommand(method)) {
            updateFlysafeAuditOnReply(command, method, result, status, reportedAt);
        }
        if (isDebugCommand(method)) {
            updateDebugAuditOnReply(command, method, result, status, reportedAt);
            handleDebugSessionReply(command, method, result, status, reportedAt);
        }
        if ("ota_create".equals(method)) {
            if (isRollbackCommand(command)) {
                updateRollbackStatusOnReply(command, status, result, reportedAt);
                if (finalStatus) {
                    dispatchQueuedCommands(gatewaySn);
                }
                return;
            }
            updateFirmwareTaskOnReply(command, result, status, reportedAt);
            if (finalStatus && isFailureStatus(command.getStatus(), result)) {
                if (shouldRetryFirmwareCommand(command)) {
                    markFirmwareCommandRetry(command, reportedAt);
                    commandMapper.updateById(command);
                    markFirmwareTaskRetry(command.getTid(), reportedAt);
                    return;
                }
                attemptFirmwareRollback(command, reportedAt);
                commandMapper.updateById(command);
                return;
            }
        }
        if ("unlock_license_list".equals(method) && result != null && result == 0) {
            handleUnlockLicenseListReply(gatewaySn, data, reportedAt);
        } else if ("unlock_license_switch".equals(method) && result != null && result == 0) {
            handleUnlockLicenseSwitchReply(gatewaySn, tid, reportedAt);
        } else if ("fileupload_list".equals(method) && result != null && result == 0) {
            handleFileUploadListReply(gatewaySn, tid, data, reportedAt);
        }
        if (finalStatus) {
            dispatchQueuedCommands(gatewaySn);
        }
    }

    private void handleDockEvent(String gatewaySn, Map<String, Object> payload, Instant reportedAt) {
        String method = getString(payload, "method");
        if (method == null || method.isBlank()) {
            return;
        }
        String tid = getString(payload, "tid");
        String bid = getString(payload, "bid");
        Object rawData = payload.get("data");
        Map<String, Object> data = asMap(rawData);
        Integer result = extractResult(data);
        Map<String, Object> output = asMap(data.get("output"));
        String status = getString(output, "status");
        Integer percent = getIntegerPath(output, "progress.percent");
        String stepKey = getStringPath(output, "progress.step_key");

        MqttDockCommandEvent event = new MqttDockCommandEvent();
        event.setGatewaySn(gatewaySn);
        event.setMethod(method);
        event.setTid(tid);
        event.setBid(bid);
        event.setResult(result);
        event.setStatus(status);
        event.setProgressPercent(percent);
        event.setStepKey(stepKey);
        event.setOutput(writePayloadValue(output));
        event.setReportedAt(reportedAt);
        dockCommandEventMapper.insert(event);

        if ("airsense_warning".equals(method)) {
            handleAirsenseWarning(gatewaySn, rawData, reportedAt);
        } else if ("hms".equals(method)) {
            handleHmsEvent(gatewaySn, data, reportedAt);
        } else if ("flight_areas_sync_progress".equals(method)) {
            handleFlightAreasSyncProgress(gatewaySn, data, reportedAt);
        } else if ("flight_areas_drone_location".equals(method)) {
            handleFlightAreasDroneLocation(gatewaySn, data, reportedAt);
        } else if ("ota_progress".equals(method)) {
            handleFirmwareProgress(gatewaySn, tid, bid, result, output, reportedAt);
        } else if ("fileupload_progress".equals(method)) {
            handleFileUploadProgress(gatewaySn, tid, data, reportedAt);
        } else if ("custom_data_transmission_from_psdk".equals(method)
            || "custom_data_transmission_from_esdk".equals(method)) {
            handleCustomDataEvent(gatewaySn, method, data, tid, bid, reportedAt);
        }

        if (tid == null || tid.isBlank()) {
            return;
        }
        MqttPropertyCommand command = commandMapper.selectOne(
            new LambdaQueryWrapper<MqttPropertyCommand>().eq(MqttPropertyCommand::getTid, tid).last("limit 1")
        );
        if (command == null) {
            return;
        }
        if (result != null) {
            command.setLastResult(result);
        }
        if (status != null || result != null) {
            boolean finalStatus = status != null && isFinalStatus(status);
            applyCommandUpdate(command, result, status, reportedAt, finalStatus);
        }
        commandMapper.updateById(command);
        if (status != null && isFinalStatus(status)) {
            dispatchQueuedCommands(gatewaySn);
        }
    }

    private void handleDockConfigReply(String gatewaySn, Map<String, Object> data, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return;
        }
        String host = getString(data, "ntp_server_host");
        Integer port = getIntegerPath(data, "ntp_server_port");
        boolean fallbackUsed = false;
        if (host == null || host.isBlank()) {
            MqttDockConfig last = loadLastDockConfig(gatewaySn);
            if (last != null && last.getNtpServerHost() != null && !last.getNtpServerHost().isBlank()) {
                host = last.getNtpServerHost();
            } else {
                host = ntpFallbackHost;
                fallbackUsed = true;
            }
        }
        if (port == null || port <= 0) {
            MqttDockConfig last = loadLastDockConfig(gatewaySn);
            if (last != null && last.getNtpServerPort() != null && last.getNtpServerPort() > 0) {
                port = last.getNtpServerPort();
            } else {
                port = ntpFallbackPort;
                fallbackUsed = true;
            }
        }
        MqttDockConfig config = new MqttDockConfig();
        config.setGatewaySn(gatewaySn);
        config.setAppId(getString(data, "app_id"));
        config.setAppKey(getString(data, "app_key"));
        config.setAppLicense(getString(data, "app_license"));
        config.setNtpServerHost(host);
        config.setNtpServerPort(port);
        config.setNtpFallbackUsed(fallbackUsed);
        config.setReportedAt(reportedAt);
        dockConfigMapper.insert(config);
    }

    private void handleAirsenseWarning(String gatewaySn, Object data, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null) {
            return;
        }
        if (!(data instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) data;
        Instant now = reportedAt == null ? Instant.now() : reportedAt;
        for (Object item : list) {
            Map<String, Object> entry = asMap(item);
            String icao = getString(entry, "icao");
            Integer warningLevel = getIntegerPath(entry, "warning_level");
            if (icao != null && warningLevel != null) {
                Instant cutoff = now.minusSeconds(airsenseAlertSuppressionSeconds);
                MqttAirsenseEvent existing = airsenseEventMapper.selectOne(
                    new LambdaQueryWrapper<MqttAirsenseEvent>()
                        .eq(MqttAirsenseEvent::getGatewaySn, gatewaySn)
                        .eq(MqttAirsenseEvent::getIcao, icao)
                        .eq(MqttAirsenseEvent::getWarningLevel, warningLevel)
                        .ge(MqttAirsenseEvent::getReportedAt, cutoff)
                        .orderByDesc(MqttAirsenseEvent::getReportedAt)
                        .last("limit 1")
                );
                if (existing != null) {
                    continue;
                }
            }
            MqttAirsenseEvent event = new MqttAirsenseEvent();
            event.setGatewaySn(gatewaySn);
            event.setIcao(icao);
            event.setWarningLevel(warningLevel);
            event.setLatitude(getDoublePath(entry, "latitude"));
            event.setLongitude(getDoublePath(entry, "longitude"));
            event.setAltitude(getIntegerPath(entry, "altitude"));
            event.setAltitudeType(getIntegerPath(entry, "altitude_type"));
            event.setHeading(getDoublePath(entry, "heading"));
            event.setRelativeAltitude(getIntegerPath(entry, "relative_altitude"));
            event.setVertTrend(getIntegerPath(entry, "vert_trend"));
            event.setDistance(getIntegerPath(entry, "distance"));
            event.setPayload(writePayloadValue(entry));
            event.setReportedAt(reportedAt);
            airsenseEventMapper.insert(event);
            if (warningLevel != null && warningLevel >= airsenseWarningThreshold) {
                String level = warningLevel >= 4 ? "critical" : warningLevel >= 3 ? "warning" : "info";
                broadcaster.broadcast("alert.stream", Map.of(
                    "id", "airsense-" + event.getId(),
                    "level", level,
                    "message", "AirSense 告警：" + (icao == null ? "未知航班" : icao),
                    "timestamp", now.toString(),
                    "gatewaySn", gatewaySn,
                    "icao", icao,
                    "warningLevel", warningLevel
                ));
            }
        }
    }

    private void handleHmsEvent(String gatewaySn, Map<String, Object> data, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        Object listObj = data.get("list");
        if (!(listObj instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) listObj;
        Instant now = reportedAt == null ? Instant.now() : reportedAt;
        if (list.isEmpty()) {
            clearHmsAlerts(gatewaySn, now, java.util.Collections.emptySet());
            return;
        }
        java.util.Set<String> activeKeys = new java.util.HashSet<>();
        for (Object item : list) {
            Map<String, Object> entry = asMap(item);
            String code = getString(entry, "code");
            String deviceType = getString(entry, "device_type");
            Integer inTheSky = getIntegerPath(entry, "in_the_sky");
            Integer level = getIntegerPath(entry, "level");
            Integer module = getIntegerPath(entry, "module");
            Integer imminent = getIntegerPath(entry, "imminent");
            Map<String, Object> args = asMap(entry.get("args"));
            if (code == null || code.isBlank()) {
                continue;
            }
            String key = buildHmsKey(code, deviceType, inTheSky);
            activeKeys.add(key);
            MqttHmsAlert existing = hmsAlertMapper.selectOne(
                new LambdaQueryWrapper<MqttHmsAlert>()
                    .eq(MqttHmsAlert::getGatewaySn, gatewaySn)
                    .eq(MqttHmsAlert::getCode, code)
                    .eq(MqttHmsAlert::getDeviceType, deviceType)
                    .eq(MqttHmsAlert::getInTheSky, inTheSky)
                    .last("limit 1")
            );
            boolean shouldBroadcast = existing == null
                || existing.getReportedAt() == null
                || existing.getReportedAt().isBefore(now.minusSeconds(hmsAlertSuppressionSeconds));
            String messageKey = buildHmsMessageKey(deviceType, code, inTheSky);
            SeverityInfo severityInfo = resolveHmsSeverity(level, inTheSky, imminent);
            MqttHmsAlert alert = existing == null ? new MqttHmsAlert() : existing;
            alert.setGatewaySn(gatewaySn);
            alert.setCode(code);
            alert.setDeviceType(deviceType);
            alert.setInTheSky(inTheSky);
            alert.setLevel(level);
            alert.setModule(module);
            alert.setImminent(imminent);
            alert.setArgs(writePayloadValue(args));
            alert.setMessageKey(messageKey);
            alert.setMessage(resolveHmsMessage(messageKey));
            alert.setSeverity(severityInfo.severity());
            alert.setEscalated(severityInfo.escalated());
            alert.setStatus("OPEN");
            alert.setReportedAt(now);
            alert.setClearedAt(null);
            if (existing == null) {
                hmsAlertMapper.insert(alert);
            } else {
                hmsAlertMapper.updateById(alert);
            }
            if (shouldBroadcast) {
                broadcaster.broadcast("alert.stream", Map.of(
                    "id", "hms-" + alert.getId(),
                    "level", severityInfo.severity(),
                    "message", alert.getMessage() == null ? alert.getMessageKey() : alert.getMessage(),
                    "timestamp", now.toString(),
                    "gatewaySn", gatewaySn,
                    "code", code,
                    "deviceType", deviceType,
                    "inTheSky", inTheSky
                ));
            }
        }
        clearHmsAlerts(gatewaySn, now, activeKeys);
    }

    private void handleFlightAreasGetReply(String gatewaySn, Map<String, Object> output, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank() || output == null || output.isEmpty()) {
            return;
        }
        Object filesObj = output.get("files");
        if (!(filesObj instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> files = (List<Object>) filesObj;
        for (Object item : files) {
            Map<String, Object> fileMap = asMap(item);
            String name = getString(fileMap, "name");
            String checksum = getString(fileMap, "checksum");
            String url = getString(fileMap, "url");
            Integer size = getIntegerPath(fileMap, "size");
            boolean valid = isValidSha256(checksum);
            MqttFlightAreaFile existing = flightAreaFileMapper.selectOne(
                new LambdaQueryWrapper<MqttFlightAreaFile>()
                    .eq(MqttFlightAreaFile::getGatewaySn, gatewaySn)
                    .eq(MqttFlightAreaFile::getChecksum, checksum)
                    .last("limit 1")
            );
            MqttFlightAreaFile file = existing == null ? new MqttFlightAreaFile() : existing;
            file.setGatewaySn(gatewaySn);
            file.setName(name);
            file.setChecksum(checksum);
            file.setUrl(url);
            file.setSize(size);
            file.setValid(valid);
            file.setVersionHash(checksum);
            if (file.getStatus() == null || file.getStatus().isBlank()) {
                file.setStatus(valid ? "AVAILABLE" : "INVALID");
            }
            file.setReportedAt(reportedAt);
            if (existing == null) {
                flightAreaFileMapper.insert(file);
            } else {
                flightAreaFileMapper.updateById(file);
            }
        }
    }

    private void handleFlightAreasSyncProgress(String gatewaySn, Map<String, Object> data, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        String status = getString(data, "status");
        Integer reason = getIntegerPath(data, "reason");
        Map<String, Object> file = asMap(data.get("file"));
        String name = getString(file, "name");
        String checksum = getString(file, "checksum");

        MqttFlightAreaSync sync = new MqttFlightAreaSync();
        sync.setGatewaySn(gatewaySn);
        sync.setStatus(status == null ? null : status.toLowerCase());
        sync.setReason(reason);
        sync.setFileName(name);
        sync.setChecksum(checksum);
        sync.setReportedAt(reportedAt);
        flightAreaSyncMapper.insert(sync);

        if (checksum != null && !checksum.isBlank()) {
            MqttFlightAreaFile existing = flightAreaFileMapper.selectOne(
                new LambdaQueryWrapper<MqttFlightAreaFile>()
                    .eq(MqttFlightAreaFile::getGatewaySn, gatewaySn)
                    .eq(MqttFlightAreaFile::getChecksum, checksum)
                    .last("limit 1")
            );
            MqttFlightAreaFile fileRecord = existing == null ? new MqttFlightAreaFile() : existing;
            fileRecord.setGatewaySn(gatewaySn);
            fileRecord.setName(name);
            fileRecord.setChecksum(checksum);
            fileRecord.setVersionHash(checksum);
            fileRecord.setValid(isValidSha256(checksum));
            fileRecord.setReportedAt(reportedAt);
            fileRecord.setStatus(mapFlightAreaStatus(status));
            if (existing == null) {
                flightAreaFileMapper.insert(fileRecord);
            } else {
                flightAreaFileMapper.updateById(fileRecord);
            }
        }
    }

    private void handleFlightAreasDroneLocation(String gatewaySn, Map<String, Object> data, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        Object listObj = data.get("drone_locations");
        if (!(listObj instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) listObj;
        Instant now = reportedAt == null ? Instant.now() : reportedAt;
        for (Object item : list) {
            Map<String, Object> entry = asMap(item);
            String areaId = getString(entry, "area_id");
            Boolean isInArea = getBoolean(entry, "is_in_area");
            MqttFlightAreaDroneLocation location = new MqttFlightAreaDroneLocation();
            location.setGatewaySn(gatewaySn);
            location.setAreaId(areaId);
            location.setAreaDistance(getDoublePath(entry, "area_distance"));
            location.setIsInArea(isInArea);
            location.setReportedAt(reportedAt);
            flightAreaDroneLocationMapper.insert(location);
            if (Boolean.TRUE.equals(isInArea)) {
                broadcaster.broadcast("alert.stream", Map.of(
                    "id", "flight-area-" + location.getId(),
                    "level", "warning",
                    "message", "飞行器进入自定义飞行区边界",
                    "timestamp", now.toString(),
                    "gatewaySn", gatewaySn,
                    "areaId", areaId
                ));
            }
        }
    }

    private void handleFirmwareProgress(
        String gatewaySn,
        String tid,
        String bid,
        Integer result,
        Map<String, Object> output,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || tid == null || tid.isBlank()) {
            return;
        }
        MqttFirmwareTask task = findFirmwareTask(tid);
        boolean rollbackProgress = false;
        if (task == null) {
            task = findFirmwareTaskByRollbackTid(tid);
            rollbackProgress = task != null;
        }
        boolean isNew = false;
        if (task == null) {
            task = new MqttFirmwareTask();
            task.setGatewaySn(gatewaySn);
            task.setTid(tid);
            task.setBid(bid);
            isNew = true;
        }
        if (rollbackProgress) {
            updateRollbackStatusFromProgress(task, tid, output, reportedAt);
            return;
        }
        task.setResult(result);
        task.setStatus(normalizeTaskStatus(getString(output, "status")));
        task.setProgressPercent(getIntegerPath(output, "progress.percent"));
        task.setStepKey(getStringPath(output, "progress.step_key"));
        task.setOutput(writePayloadValue(output));
        task.setReportedAt(reportedAt);
        if (isNew) {
            firmwareTaskMapper.insert(task);
        } else {
            firmwareTaskMapper.updateById(task);
        }
        updateRollbackStatusFromProgress(task, tid, output, reportedAt);
    }

    private void handleFileUploadListReply(
        String gatewaySn,
        String tid,
        Map<String, Object> data,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        Object filesObj = data.get("files");
        if (!(filesObj instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> files = (List<Object>) filesObj;
        for (Object fileItem : files) {
            Map<String, Object> entry = asMap(fileItem);
            String deviceSn = getString(entry, "device_sn");
            Integer module = getIntegerPath(entry, "module");
            Integer result = getIntegerPath(entry, "result");
            Object listObj = entry.get("list");
            if (!(listObj instanceof List)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            List<Object> list = (List<Object>) listObj;
            for (Object item : list) {
                Map<String, Object> logEntry = asMap(item);
                MqttFileUploadLog log = new MqttFileUploadLog();
                log.setGatewaySn(gatewaySn);
                log.setDeviceSn(deviceSn);
                log.setModule(module);
                log.setResult(result);
                log.setBootIndex(getIntegerPath(logEntry, "boot_index"));
                log.setStartTime(toInstantFlexible(logEntry.get("start_time")));
                log.setEndTime(toInstantFlexible(logEntry.get("end_time")));
                log.setSize(getIntegerPath(logEntry, "size"));
                log.setTid(tid);
                log.setReportedAt(reportedAt);
                fileUploadLogMapper.insert(log);
            }
        }
    }

    private void handleFileUploadProgress(
        String gatewaySn,
        String tid,
        Map<String, Object> data,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        Integer result = extractResult(data);
        Map<String, Object> output = asMap(data.get("output"));
        Map<String, Object> ext = asMap(output.get("ext"));
        Object filesObj = ext.get("files");
        if (!(filesObj instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> files = (List<Object>) filesObj;
        for (Object fileItem : files) {
            Map<String, Object> entry = asMap(fileItem);
            Map<String, Object> progress = asMap(entry.get("progress"));
            MqttFileUploadProgress record = new MqttFileUploadProgress();
            record.setGatewaySn(gatewaySn);
            record.setDeviceSn(getString(entry, "device_sn"));
            record.setModule(getIntegerPath(entry, "module"));
            record.setObjectKey(getString(entry, "key"));
            record.setFingerprint(getString(entry, "fingerprint"));
            record.setSize(getIntegerPath(entry, "size"));
            record.setProgress(getIntegerPath(progress, "progress"));
            record.setStatus(getString(progress, "status"));
            record.setResult(result == null ? getIntegerPath(progress, "result") : result);
            record.setUploadRate(getIntegerPath(progress, "upload_rate"));
            record.setFinishTime(toInstantFlexible(progress.get("finish_time")));
            record.setCurrentStep(getIntegerPath(progress, "current_step"));
            record.setTotalStep(getIntegerPath(progress, "total_step"));
            record.setTid(tid);
            record.setReportedAt(reportedAt);
            fileUploadProgressMapper.insert(record);
            upsertDockMediaFromProgress(record);
            if (isUploadCompleted(record)) {
                upsertLogFileFromProgress(record);
            }
        }
    }

    private void handleCustomDataEvent(
        String gatewaySn,
        String method,
        Map<String, Object> data,
        String tid,
        String bid,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null) {
            return;
        }
        String value = getString(data, "value");
        if (value == null) {
            return;
        }
        if (customDataInboundValidate) {
            try {
                validateCustomDataValue(method, value, false);
            } catch (ApiException ex) {
                return;
            }
        }
        MqttCustomData record = new MqttCustomData();
        record.setGatewaySn(gatewaySn);
        record.setSource(resolveCustomDataSource(method));
        record.setDirection("FROM");
        record.setValue(value);
        record.setTid(tid);
        record.setBid(bid);
        record.setReportedAt(reportedAt);
        customDataMapper.insert(record);
    }

    private void recordFirmwareTask(
        String gatewaySn,
        String tid,
        String bid,
        Map<String, Object> data,
        String status,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || tid == null || tid.isBlank()) {
            return;
        }
        MqttFirmwareTask task = findFirmwareTask(tid);
        boolean isNew = task == null;
        if (task == null) {
            task = new MqttFirmwareTask();
            task.setGatewaySn(gatewaySn);
            task.setTid(tid);
            task.setBid(bid);
        }
        task.setStatus(normalizeTaskStatus(status));
        task.setPayload(writePayloadValue(data));
        Map<String, Object> rollbackPayload = extractRollbackPayload(data);
        if (rollbackPayload != null && !rollbackPayload.isEmpty()) {
            task.setRollbackPayload(writePayloadValue(rollbackPayload));
        }
        task.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        if (isNew) {
            firmwareTaskMapper.insert(task);
        } else {
            firmwareTaskMapper.updateById(task);
        }
    }

    private void updateFirmwareTaskOnReply(
        MqttPropertyCommand command,
        Integer result,
        String status,
        Instant reportedAt
    ) {
        if (command == null || command.getTid() == null || command.getTid().isBlank()) {
            return;
        }
        MqttFirmwareTask task = findFirmwareTask(command.getTid());
        boolean isNew = task == null;
        if (task == null) {
            task = new MqttFirmwareTask();
            task.setGatewaySn(command.getGatewaySn());
            task.setTid(command.getTid());
            task.setBid(command.getBid());
        }
        task.setResult(result);
        task.setStatus(normalizeTaskStatus(status));
        if (task.getPayload() == null && command.getPayload() != null) {
            Map<String, Object> payload = parsePayload(command.getPayload());
            task.setPayload(writePayloadValue(asMap(payload.get("data"))));
        }
        task.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        if (isNew) {
            firmwareTaskMapper.insert(task);
        } else {
            firmwareTaskMapper.updateById(task);
        }
    }

    private MqttFirmwareTask findFirmwareTask(String tid) {
        if (tid == null || tid.isBlank()) {
            return null;
        }
        return firmwareTaskMapper.selectOne(
            new LambdaQueryWrapper<MqttFirmwareTask>().eq(MqttFirmwareTask::getTid, tid).last("limit 1")
        );
    }

    private MqttFirmwareTask findFirmwareTaskByRollbackTid(String rollbackTid) {
        if (rollbackTid == null || rollbackTid.isBlank()) {
            return null;
        }
        return firmwareTaskMapper.selectOne(
            new LambdaQueryWrapper<MqttFirmwareTask>().eq(MqttFirmwareTask::getRollbackTid, rollbackTid).last("limit 1")
        );
    }

    private String normalizeTaskStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return status.trim().toLowerCase();
    }

    private void recordCustomDataFromCommand(
        String gatewaySn,
        String method,
        Map<String, Object> data,
        String tid,
        String bid,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null) {
            return;
        }
        String value = getString(data, "value");
        if (value == null) {
            return;
        }
        MqttCustomData record = new MqttCustomData();
        record.setGatewaySn(gatewaySn);
        record.setSource(resolveCustomDataSource(method));
        record.setDirection("TO");
        record.setValue(value);
        record.setTid(tid);
        record.setBid(bid);
        record.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        customDataMapper.insert(record);
    }

    private boolean isCustomDataCommand(String method) {
        return "custom_data_transmission_to_psdk".equals(method)
            || "custom_data_transmission_to_esdk".equals(method);
    }

    private String resolveCustomDataSource(String method) {
        if (method == null) {
            return "UNKNOWN";
        }
        if (method.contains("psdk")) {
            return "PSDK";
        }
        if (method.contains("esdk")) {
            return "ESDK";
        }
        return "UNKNOWN";
    }

    private void enforceCustomDataSecurity(String gatewaySn, String method, Map<String, Object> data) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return;
        }
        if (customDataRateLimitMax > 0) {
            String key = gatewaySn + ":" + method;
            long now = Instant.now().getEpochSecond();
            RateBucket bucket = customDataRateBuckets.compute(key, (k, existing) -> {
                if (existing == null || now - existing.windowStartSec >= customDataRateLimitWindowSeconds) {
                    return new RateBucket(now, 1);
                }
                existing.count += 1;
                return existing;
            });
            if (bucket != null && bucket.count > customDataRateLimitMax) {
                throw new ApiException(ErrorCode.RATE_LIMITED, "custom data rate limited", gatewaySn);
            }
        }
        if (!customDataSignatureRequired) {
            return;
        }
        if (customDataSignatureSecret.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "custom data signature secret missing", gatewaySn);
        }
        String value = getString(data, "value");
        String signature = getString(data, "signature");
        Object tsObj = data.get("timestamp");
        if (value == null || signature == null || tsObj == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "signature/timestamp required", method);
        }
        Long tsSeconds = toEpochSeconds(tsObj);
        if (tsSeconds == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "timestamp invalid", method);
        }
        long now = Instant.now().getEpochSecond();
        if (Math.abs(now - tsSeconds) > customDataSignatureSkewSeconds) {
            throw new ApiException(ErrorCode.FORBIDDEN, "timestamp expired", method);
        }
        String expected = signCustomData(value, tsSeconds);
        if (expected == null || !expected.equalsIgnoreCase(signature)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "signature mismatch", method);
        }
    }

    private void validateCustomDataValue(String method, String value, boolean outbound) {
        if (value == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "value required", method);
        }
        if (value.length() > 256) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "value length must be <= 256", method);
        }
        String trimmed = value.trim();
        boolean looksJson = trimmed.startsWith("{") || trimmed.startsWith("[");
        Object parsed = null;
        if (!customDataAllowedFormats.isEmpty()) {
            if (looksJson) {
                if (!customDataAllowedFormats.contains("json")) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "json not allowed", method);
                }
                parsed = parseJsonValue(value);
            } else if (isBase64Value(trimmed)) {
                if (!customDataAllowedFormats.contains("base64")) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "base64 not allowed", method);
                }
            } else if (!customDataAllowedFormats.contains("plain")) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "plain text not allowed", method);
            }
        } else if (looksJson) {
            parsed = parseJsonValue(value);
        }
        if (customDataVersionRequired || !customDataAllowedVersions.isEmpty()) {
            if (parsed == null && looksJson) {
                parsed = parseJsonValue(value);
            }
            String version = extractCustomDataVersion(parsed);
            if ((version == null || version.isBlank()) && customDataVersionRequired) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "protocol version required", method);
            }
            if (version != null && !version.isBlank() && !customDataAllowedVersions.isEmpty()) {
                String normalized = version.trim().toLowerCase();
                if (!customDataAllowedVersions.contains(normalized)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "protocol version not allowed", version);
                }
            }
        }
    }

    private Object parseJsonValue(String value) {
        try {
            return objectMapper.readValue(value, Object.class);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "json parse failed", null);
        }
    }

    private String extractCustomDataVersion(Object parsed) {
        if (!(parsed instanceof Map<?, ?>)) {
            return null;
        }
        Map<String, Object> map = asMap(parsed);
        for (String field : customDataVersionFields) {
            if (map.containsKey(field)) {
                Object raw = map.get(field);
                return raw == null ? null : String.valueOf(raw);
            }
        }
        return null;
    }

    private boolean isBase64Value(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            Base64.getDecoder().decode(value);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private Long toEpochSeconds(Object value) {
        if (value instanceof Number) {
            long raw = ((Number) value).longValue();
            return raw > 100000000000L ? raw / 1000 : raw;
        }
        if (value instanceof String) {
            try {
                long raw = Long.parseLong((String) value);
                return raw > 100000000000L ? raw / 1000 : raw;
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String signCustomData(String value, long timestampSeconds) {
        if (customDataSignatureSecret.isBlank()) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(customDataSignatureSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String payload = value + ":" + timestampSeconds;
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : hash) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception ex) {
            return null;
        }
    }

    private void handleUnlockLicenseListReply(String gatewaySn, Map<String, Object> data, Instant reportedAt) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        Integer deviceModelDomain = getIntegerPath(data, "device_model_domain");
        Boolean consistence = getBoolean(data, "consistence");
        Object licenses = data.get("licenses");
        if (!(licenses instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) licenses;
        List<MqttFlysafeLicense> captured = new ArrayList<>();
        Instant now = reportedAt == null ? Instant.now() : reportedAt;
        for (Object item : list) {
            Map<String, Object> licenseMap = asMap(item);
            Map<String, Object> common = asMap(licenseMap.get("common_fields"));
            Integer licenseId = getIntegerPath(common, "license_id");
            if (licenseId == null) {
                continue;
            }
            MqttFlysafeLicense license = new MqttFlysafeLicense();
            license.setGatewaySn(gatewaySn);
            license.setDeviceSn(getString(common, "device_sn"));
            license.setLicenseId(licenseId);
            license.setName(getString(common, "name"));
            license.setLicenseType(getIntegerPath(common, "type"));
            license.setGroupId(getIntegerPath(common, "group_id"));
            license.setUserId(getString(common, "user_id"));
            license.setBeginTime(toInstantSeconds(common.get("begin_time")));
            license.setEndTime(toInstantSeconds(common.get("end_time")));
            license.setUserOnly(getBoolean(common, "user_only"));
            license.setEnabled(getBoolean(common, "enabled"));
            license.setDeviceModelDomain(deviceModelDomain);
            license.setConsistence(consistence);
            license.setDetail(writePayloadValue(licenseMap));
            license.setReportedAt(reportedAt);
            upsertFlysafeLicense(license);
            captured.add(license);
            maybeTriggerFlysafeLicenseAlert(gatewaySn, license, now);
        }
        if (Boolean.FALSE.equals(consistence)) {
            createDockIssue(
                gatewaySn,
                "FLYSAFE_INCONSISTENT",
                "critical",
                "禁飞区规则与平台不一致，请尽快同步。",
                now
            );
        }
        upsertFlysafeVersion(gatewaySn, deviceModelDomain, captured, reportedAt);
    }

    private void handleUnlockLicenseSwitchReply(String gatewaySn, String tid, Instant reportedAt) {
        if (tid == null || tid.isBlank()) {
            return;
        }
        MqttPropertyCommand command = commandMapper.selectOne(
            new LambdaQueryWrapper<MqttPropertyCommand>().eq(MqttPropertyCommand::getTid, tid).last("limit 1")
        );
        if (command == null || command.getPayload() == null) {
            return;
        }
        Map<String, Object> payload = parsePayload(command.getPayload());
        Map<String, Object> data = asMap(payload.get("data"));
        Integer licenseId = getIntegerPath(data, "license_id");
        Boolean enable = getBoolean(data, "enable");
        Integer deviceModelDomain = getIntegerPath(data, "device_model_domain");
        if (licenseId == null || enable == null) {
            return;
        }
        LambdaQueryWrapper<MqttFlysafeLicense> wrapper = new LambdaQueryWrapper<MqttFlysafeLicense>()
            .eq(MqttFlysafeLicense::getGatewaySn, gatewaySn)
            .eq(MqttFlysafeLicense::getLicenseId, licenseId);
        if (deviceModelDomain != null) {
            wrapper.eq(MqttFlysafeLicense::getDeviceModelDomain, deviceModelDomain);
        }
        List<MqttFlysafeLicense> existingList = flysafeLicenseMapper.selectList(wrapper);
        if (existingList.isEmpty()) {
            return;
        }
        for (MqttFlysafeLicense existing : existingList) {
            existing.setEnabled(enable);
            existing.setReportedAt(reportedAt);
            flysafeLicenseMapper.updateById(existing);
        }
    }

    private void upsertFlysafeLicense(MqttFlysafeLicense license) {
        if (license == null || license.getGatewaySn() == null || license.getLicenseId() == null) {
            return;
        }
        LambdaQueryWrapper<MqttFlysafeLicense> wrapper = new LambdaQueryWrapper<MqttFlysafeLicense>()
            .eq(MqttFlysafeLicense::getGatewaySn, license.getGatewaySn())
            .eq(MqttFlysafeLicense::getLicenseId, license.getLicenseId());
        if (license.getDeviceModelDomain() != null) {
            wrapper.eq(MqttFlysafeLicense::getDeviceModelDomain, license.getDeviceModelDomain());
        }
        MqttFlysafeLicense existing = flysafeLicenseMapper.selectOne(wrapper.last("limit 1"));
        if (existing == null) {
            flysafeLicenseMapper.insert(license);
            return;
        }
        license.setId(existing.getId());
        flysafeLicenseMapper.updateById(mergeFlysafeLicense(existing, license));
    }

    private MqttFlysafeLicense mergeFlysafeLicense(MqttFlysafeLicense existing, MqttFlysafeLicense incoming) {
        if (incoming.getDeviceSn() != null) {
            existing.setDeviceSn(incoming.getDeviceSn());
        }
        if (incoming.getName() != null) {
            existing.setName(incoming.getName());
        }
        if (incoming.getLicenseType() != null) {
            existing.setLicenseType(incoming.getLicenseType());
        }
        if (incoming.getGroupId() != null) {
            existing.setGroupId(incoming.getGroupId());
        }
        if (incoming.getUserId() != null) {
            existing.setUserId(incoming.getUserId());
        }
        if (incoming.getBeginTime() != null) {
            existing.setBeginTime(incoming.getBeginTime());
        }
        if (incoming.getEndTime() != null) {
            existing.setEndTime(incoming.getEndTime());
        }
        if (incoming.getUserOnly() != null) {
            existing.setUserOnly(incoming.getUserOnly());
        }
        if (incoming.getEnabled() != null) {
            existing.setEnabled(incoming.getEnabled());
        }
        if (incoming.getDeviceModelDomain() != null) {
            existing.setDeviceModelDomain(incoming.getDeviceModelDomain());
        }
        if (incoming.getConsistence() != null) {
            existing.setConsistence(incoming.getConsistence());
        }
        if (incoming.getDetail() != null) {
            existing.setDetail(incoming.getDetail());
        }
        if (incoming.getReportedAt() != null) {
            existing.setReportedAt(incoming.getReportedAt());
        }
        return existing;
    }

    private boolean isFlysafeCommand(String method) {
        return method != null && method.startsWith("unlock_license_");
    }

    private void recordFlysafeAudit(
        String gatewaySn,
        String method,
        String tid,
        String bid,
        Map<String, Object> data,
        String status,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || tid == null || tid.isBlank()) {
            return;
        }
        MqttFlysafeAudit existing = flysafeAuditMapper.selectOne(
            new LambdaQueryWrapper<MqttFlysafeAudit>().eq(MqttFlysafeAudit::getTid, tid).last("limit 1")
        );
        if (existing != null) {
            return;
        }
        Map<String, Object> payload = data == null
            ? Map.of("method", method)
            : Map.of("method", method, "data", data);
        MqttFlysafeAudit audit = new MqttFlysafeAudit();
        audit.setGatewaySn(gatewaySn);
        audit.setMethod(method);
        audit.setTid(tid);
        audit.setBid(bid);
        audit.setPayload(writePayloadValue(payload));
        audit.setStatus(status == null ? "SENT" : status.toUpperCase());
        audit.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        flysafeAuditMapper.insert(audit);
    }

    private void updateFlysafeAuditOnReply(
        MqttPropertyCommand command,
        String method,
        Integer result,
        String status,
        Instant reportedAt
    ) {
        if (command == null || command.getTid() == null || command.getTid().isBlank()) {
            return;
        }
        String resolvedStatus = resolveFlysafeAuditStatus(status, result);
        MqttFlysafeAudit audit = flysafeAuditMapper.selectOne(
            new LambdaQueryWrapper<MqttFlysafeAudit>().eq(MqttFlysafeAudit::getTid, command.getTid()).last("limit 1")
        );
        if (audit == null) {
            audit = new MqttFlysafeAudit();
            audit.setGatewaySn(command.getGatewaySn());
            audit.setMethod(method);
            audit.setTid(command.getTid());
            audit.setBid(command.getBid());
            audit.setStatus(resolvedStatus == null ? "REPLY" : resolvedStatus);
            audit.setResult(result);
            audit.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
            flysafeAuditMapper.insert(audit);
            return;
        }
        if (method != null && !method.isBlank()) {
            audit.setMethod(method);
        }
        if (resolvedStatus != null) {
            audit.setStatus(resolvedStatus);
        }
        if (result != null) {
            audit.setResult(result);
        }
        audit.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        flysafeAuditMapper.updateById(audit);
    }

    private String resolveFlysafeAuditStatus(String status, Integer result) {
        String normalized = normalizeCommandStatus(status);
        if (normalized != null) {
            return normalized;
        }
        if (result != null) {
            return result == 0 ? "EXECUTED" : "FAILED";
        }
        return null;
    }

    private void maybeTriggerFlysafeLicenseAlert(String gatewaySn, MqttFlysafeLicense license, Instant now) {
        if (license == null || license.getLicenseId() == null) {
            return;
        }
        if (!Boolean.TRUE.equals(license.getEnabled())) {
            return;
        }
        Instant endTime = license.getEndTime();
        if (endTime == null) {
            return;
        }
        Instant compare = now == null ? Instant.now() : now;
        if (!endTime.isBefore(compare)) {
            return;
        }
        String title = "FLYSAFE_LICENSE_EXPIRED_" + license.getLicenseId();
        String description = "解禁证书已过期，请检查授权有效期。";
        createDockIssue(gatewaySn, title, "warning", description, compare);
    }

    private void createDockIssue(
        String gatewaySn,
        String title,
        String level,
        String description,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return;
        }
        DockSite dock = dockMapper.selectOne(
            new LambdaQueryWrapper<DockSite>().eq(DockSite::getCode, gatewaySn).last("limit 1")
        );
        if (dock == null || dock.getId() == null) {
            return;
        }
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(flysafeAlertSuppressionSeconds);
        DeviceIssue existing = issueMapper.selectOne(
            new LambdaQueryWrapper<DeviceIssue>()
                .eq(DeviceIssue::getTargetType, "DOCK")
                .eq(DeviceIssue::getTargetId, dock.getId())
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
        issue.setTargetType("DOCK");
        issue.setTargetId(dock.getId());
        issue.setTitle(title);
        issue.setLevel(level == null || level.isBlank() ? "warning" : level);
        issue.setStatus("OPEN");
        issue.setDescription(description);
        issue.setReportedAt(reportedAt == null ? now : reportedAt);
        issueMapper.insert(issue);
        String alertId = issue.getId() == null ? "flysafe-" + gatewaySn + "-" + title : "flysafe-" + issue.getId();
        Instant alertTime = issue.getReportedAt() == null ? now : issue.getReportedAt();
        broadcaster.broadcast("alert.stream", Map.of(
            "id", alertId,
            "level", issue.getLevel(),
            "message", description == null || description.isBlank() ? title : description,
            "timestamp", alertTime.toString(),
            "dockId", dock.getId(),
            "gatewaySn", gatewaySn
        ));
    }

    private void upsertFlysafeVersion(
        String gatewaySn,
        Integer deviceModelDomain,
        List<MqttFlysafeLicense> licenses,
        Instant reportedAt
    ) {
        if (gatewaySn == null || gatewaySn.isBlank() || deviceModelDomain == null) {
            return;
        }
        String versionHash = computeFlysafeVersionHash(licenses);
        int licenseCount = licenses == null ? 0 : licenses.size();
        MqttFlysafeVersion existing = flysafeVersionMapper.selectOne(
            new LambdaQueryWrapper<MqttFlysafeVersion>()
                .eq(MqttFlysafeVersion::getGatewaySn, gatewaySn)
                .eq(MqttFlysafeVersion::getDeviceModelDomain, deviceModelDomain)
                .last("limit 1")
        );
        if (existing == null) {
            MqttFlysafeVersion version = new MqttFlysafeVersion();
            version.setGatewaySn(gatewaySn);
            version.setDeviceModelDomain(deviceModelDomain);
            version.setVersionHash(versionHash);
            version.setLicenseCount(licenseCount);
            version.setReportedAt(reportedAt);
            flysafeVersionMapper.insert(version);
            return;
        }
        existing.setVersionHash(versionHash);
        existing.setLicenseCount(licenseCount);
        existing.setReportedAt(reportedAt);
        flysafeVersionMapper.updateById(existing);
    }

    private String computeFlysafeVersionHash(List<MqttFlysafeLicense> licenses) {
        List<String> tokens = new ArrayList<>();
        if (licenses != null) {
            for (MqttFlysafeLicense license : licenses) {
                if (license == null || license.getLicenseId() == null) {
                    continue;
                }
                long begin = toEpochSeconds(license.getBeginTime());
                long end = toEpochSeconds(license.getEndTime());
                boolean enabled = Boolean.TRUE.equals(license.getEnabled());
                tokens.add(license.getLicenseId() + "|" + enabled + "|" + begin + "|" + end);
            }
        }
        tokens.sort(String::compareTo);
        String payload = String.join(";", tokens);
        return sha256(payload);
    }

    private long toEpochSeconds(Instant value) {
        return value == null ? 0L : value.getEpochSecond();
    }

    private String sha256(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(payload == null ? new byte[0] : payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String part = Integer.toHexString(b & 0xff);
                if (part.length() == 1) {
                    hex.append('0');
                }
                hex.append(part);
            }
            return hex.toString();
        } catch (Exception ex) {
            return null;
        }
    }

    private String buildHmsKey(String code, String deviceType, Integer inTheSky) {
        String normalizedCode = code == null ? "" : code.trim();
        String normalizedType = deviceType == null ? "" : deviceType.trim();
        String sky = inTheSky == null ? "" : String.valueOf(inTheSky);
        return normalizedCode + "|" + normalizedType + "|" + sky;
    }

    private String buildHmsMessageKey(String deviceType, String code, Integer inTheSky) {
        String normalizedCode = code == null ? "" : code.trim();
        if (normalizedCode.isEmpty()) {
            return null;
        }
        Integer domain = parseDeviceDomain(deviceType);
        if (domain != null && domain == 0) {
            return "dock_tip_" + normalizedCode;
        }
        if (inTheSky != null && inTheSky == 1) {
            return "fpv_tip_" + normalizedCode + "_in_the_sky";
        }
        return "fpv_tip_" + normalizedCode;
    }

    private void clearHmsAlerts(String gatewaySn, Instant now, java.util.Set<String> activeKeys) {
        List<MqttHmsAlert> openAlerts = hmsAlertMapper.selectList(
            new LambdaQueryWrapper<MqttHmsAlert>()
                .eq(MqttHmsAlert::getGatewaySn, gatewaySn)
                .eq(MqttHmsAlert::getStatus, "OPEN")
        );
        for (MqttHmsAlert alert : openAlerts) {
            String key = buildHmsKey(alert.getCode(), alert.getDeviceType(), alert.getInTheSky());
            if (activeKeys == null || activeKeys.isEmpty() || !activeKeys.contains(key)) {
                alert.setStatus("CLEARED");
                alert.setClearedAt(now);
                hmsAlertMapper.updateById(alert);
            }
        }
    }

    private Integer parseDeviceDomain(String deviceType) {
        if (deviceType == null || deviceType.isBlank()) {
            return null;
        }
        String[] parts = deviceType.split("-");
        if (parts.length == 0) {
            return null;
        }
        try {
            return Integer.parseInt(parts[0]);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String mapHmsLevel(Integer level) {
        if (level == null) {
            return "info";
        }
        if (level >= 2) {
            return "warning";
        }
        if (level == 1) {
            return "info";
        }
        return "info";
    }

    private SeverityInfo resolveHmsSeverity(Integer level, Integer inTheSky, Integer imminent) {
        String base = mapHmsLevel(level);
        boolean escalated = false;
        String severity = base;
        if (inTheSky != null && inTheSky == 1 && "warning".equals(base)) {
            severity = "critical";
            escalated = true;
        }
        if (imminent != null && imminent == 1 && !"critical".equals(severity)) {
            severity = "critical";
            escalated = true;
        }
        return new SeverityInfo(severity, escalated);
    }

    private String resolveHmsMessage(String messageKey) {
        if (messageKey == null || messageKey.isBlank()) {
            return null;
        }
        Map<String, String> map = loadHmsMessageMap();
        if (map == null || map.isEmpty()) {
            return messageKey;
        }
        return map.getOrDefault(messageKey, messageKey);
    }

    private Map<String, String> loadHmsMessageMap() {
        if (hmsMessageMap != null) {
            return hmsMessageMap;
        }
        if (hmsMessageMapPath == null || hmsMessageMapPath.isBlank()) {
            hmsMessageMap = Map.of();
            return hmsMessageMap;
        }
        Path path = Paths.get(hmsMessageMapPath);
        if (!Files.exists(path)) {
            hmsMessageMap = Map.of();
            return hmsMessageMap;
        }
        try {
            Map<String, String> map = objectMapper.readValue(path.toFile(), Map.class);
            hmsMessageMap = map == null ? Map.of() : map;
            return hmsMessageMap;
        } catch (Exception ex) {
            hmsMessageMap = Map.of();
            return hmsMessageMap;
        }
    }

    private boolean isValidSha256(String checksum) {
        if (checksum == null || checksum.isBlank()) {
            return false;
        }
        String value = checksum.startsWith("sha256:") ? checksum.substring(7) : checksum;
        if (value.length() != 64) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) {
                return false;
            }
        }
        return true;
    }

    private boolean isValidMd5(String checksum) {
        if (checksum == null || checksum.isBlank()) {
            return false;
        }
        String value = checksum.trim();
        if (value.length() != 32) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) {
                return false;
            }
        }
        return true;
    }

    private void validateFirmwareFileSource(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return;
        }
        try {
            java.net.URI uri = java.net.URI.create(fileUrl.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (firmwareRequireHttps && (scheme == null || !"https".equalsIgnoreCase(scheme))) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "file_url must be https", fileUrl);
            }
            if (host == null || host.isBlank()) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "file_url host required", fileUrl);
            }
            if (!firmwareAllowedDomains.isEmpty() && !firmwareAllowedDomains.contains(host.toLowerCase())) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "file_url host not allowed", host);
            }
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "file_url invalid", fileUrl);
        }
    }

    private Set<String> parseDomainSet(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        String[] parts = raw.split(",");
        Set<String> result = new HashSet<>();
        for (String part : parts) {
            String value = part == null ? "" : part.trim().toLowerCase();
            if (!value.isBlank()) {
                result.add(value);
            }
        }
        return result;
    }

    private Set<String> parseTokenSet(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        String[] parts = raw.split(",");
        Set<String> result = new HashSet<>();
        for (String part : parts) {
            String value = part == null ? "" : part.trim().toLowerCase();
            if (!value.isBlank()) {
                result.add(value);
            }
        }
        return result;
    }

    private Set<Integer> parseIntegerSet(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        String[] parts = raw.split(",");
        Set<Integer> result = new HashSet<>();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            try {
                result.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException ignored) {
                // ignore invalid
            }
        }
        return result;
    }

    private String mapFlightAreaStatus(String status) {
        if (status == null || status.isBlank()) {
            return "UNKNOWN";
        }
        String value = status.trim().toLowerCase();
        return switch (value) {
            case "synchronized" -> "ACTIVE";
            case "synchronizing" -> "SYNCING";
            case "wait_sync" -> "PENDING";
            case "fail", "switch_fail" -> "FAILED";
            default -> value.toUpperCase();
        };
    }

    private record SeverityInfo(String severity, boolean escalated) {}

    private record RetryState(int count, Instant lastRetryAt) {}

    private static final class RateBucket {
        private final long windowStartSec;
        private int count;

        private RateBucket(long windowStartSec, int count) {
            this.windowStartSec = windowStartSec;
            this.count = count;
        }
    }

    private boolean isDebugCommand(String method) {
        return method != null && ("debug_mode_open".equals(method) || "debug_mode_close".equals(method));
    }

    private void enforceDebugPermission(String method) {
        if (!isDebugCommand(method) || !debugPermissionEnabled) {
            return;
        }
        if (debugPermission == null || debugPermission.isBlank()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Debug permission required", method);
        }
        StpUtil.checkPermission(debugPermission);
    }

    private void recordDebugAuditIfNeeded(
        MqttPropertyCommand command,
        String method,
        Map<String, Object> data,
        String gatewaySn,
        Instant reportedAt
    ) {
        if (command == null || !isDebugCommand(method)) {
            return;
        }
        String operator = resolveOperator();
        MqttDebugAudit audit = new MqttDebugAudit();
        audit.setGatewaySn(gatewaySn);
        audit.setMethod(method);
        audit.setTid(command.getTid());
        audit.setBid(command.getBid());
        audit.setOperator(operator);
        audit.setPayload(writePayloadValue(data));
        audit.setStatus(command.getStatus());
        audit.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        debugAuditMapper.insert(audit);
    }

    private void updateDebugAuditOnReply(
        MqttPropertyCommand command,
        String method,
        Integer result,
        String status,
        Instant reportedAt
    ) {
        if (command == null || !isDebugCommand(method)) {
            return;
        }
        MqttDebugAudit audit = debugAuditMapper.selectOne(
            new LambdaQueryWrapper<MqttDebugAudit>().eq(MqttDebugAudit::getTid, command.getTid()).last("limit 1")
        );
        if (audit == null) {
            audit = new MqttDebugAudit();
            audit.setGatewaySn(command.getGatewaySn());
            audit.setMethod(method);
            audit.setTid(command.getTid());
            audit.setBid(command.getBid());
            audit.setOperator(resolveOperator());
            audit.setPayload(command.getPayload());
        }
        audit.setResult(result);
        String resolved = normalizeCommandStatus(status);
        audit.setStatus(resolved == null ? command.getStatus() : resolved);
        audit.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        if (audit.getId() == null) {
            debugAuditMapper.insert(audit);
        } else {
            debugAuditMapper.updateById(audit);
        }
    }

    private void updateDebugAuditOnTimeout(MqttPropertyCommand command, Instant now) {
        if (command == null || command.getPayload() == null) {
            return;
        }
        Map<String, Object> payload = parsePayload(command.getPayload());
        String method = getString(payload, "method");
        if (!isDebugCommand(method)) {
            return;
        }
        MqttDebugAudit audit = debugAuditMapper.selectOne(
            new LambdaQueryWrapper<MqttDebugAudit>().eq(MqttDebugAudit::getTid, command.getTid()).last("limit 1")
        );
        if (audit == null) {
            audit = new MqttDebugAudit();
            audit.setGatewaySn(command.getGatewaySn());
            audit.setMethod(method);
            audit.setTid(command.getTid());
            audit.setBid(command.getBid());
            audit.setOperator(resolveOperator());
            audit.setPayload(command.getPayload());
        }
        audit.setStatus("TIMEOUT");
        audit.setReportedAt(now == null ? Instant.now() : now);
        if (audit.getId() == null) {
            debugAuditMapper.insert(audit);
        } else {
            debugAuditMapper.updateById(audit);
        }
    }

    private void handleDebugSessionReply(
        MqttPropertyCommand command,
        String method,
        Integer result,
        String status,
        Instant reportedAt
    ) {
        if (command == null || command.getGatewaySn() == null || !isDebugCommand(method)) {
            return;
        }
        if (result != null && result != 0) {
            return;
        }
        if (status != null && !isFinalStatus(status)) {
            return;
        }
        if ("debug_mode_open".equals(method)) {
            openDebugSession(command.getGatewaySn(), command.getTid(), reportedAt);
        } else if ("debug_mode_close".equals(method)) {
            closeDebugSession(command.getGatewaySn(), reportedAt);
        }
    }

    private void openDebugSession(String gatewaySn, String tid, Instant reportedAt) {
        Instant now = reportedAt == null ? Instant.now() : reportedAt;
        Instant expiresAt = now.plusSeconds(debugAutoCloseSeconds);
        MqttDebugSession existing = debugSessionMapper.selectOne(
            new LambdaQueryWrapper<MqttDebugSession>()
                .eq(MqttDebugSession::getGatewaySn, gatewaySn)
                .eq(MqttDebugSession::getStatus, "OPEN")
                .last("limit 1")
        );
        MqttDebugSession session = existing == null ? new MqttDebugSession() : existing;
        session.setGatewaySn(gatewaySn);
        session.setStatus("OPEN");
        session.setOpenedAt(now);
        session.setExpiresAt(expiresAt);
        session.setClosedAt(null);
        session.setLastTid(tid);
        if (existing == null) {
            debugSessionMapper.insert(session);
        } else {
            debugSessionMapper.updateById(session);
        }
    }

    private void closeDebugSession(String gatewaySn, Instant reportedAt) {
        MqttDebugSession existing = debugSessionMapper.selectOne(
            new LambdaQueryWrapper<MqttDebugSession>()
                .eq(MqttDebugSession::getGatewaySn, gatewaySn)
                .eq(MqttDebugSession::getStatus, "OPEN")
                .orderByDesc(MqttDebugSession::getOpenedAt)
                .last("limit 1")
        );
        if (existing == null) {
            return;
        }
        existing.setStatus("CLOSED");
        existing.setClosedAt(reportedAt == null ? Instant.now() : reportedAt);
        debugSessionMapper.updateById(existing);
    }

    private void checkDebugSessionTimeouts() {
        Instant now = Instant.now();
        List<MqttDebugSession> expiredSessions = debugSessionMapper.selectList(
            new LambdaQueryWrapper<MqttDebugSession>()
                .eq(MqttDebugSession::getStatus, "OPEN")
                .le(MqttDebugSession::getExpiresAt, now)
        );
        if (expiredSessions.isEmpty()) {
            return;
        }
        for (MqttDebugSession session : expiredSessions) {
            session.setStatus("EXPIRED");
            debugSessionMapper.updateById(session);
            createSystemDebugCloseCommand(session.getGatewaySn(), now);
        }
    }

    private void createSystemDebugCloseCommand(String gatewaySn, Instant now) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return;
        }
        String tid = UUID.randomUUID().toString();
        String bid = UUID.randomUUID().toString();
        Map<String, Object> payload = Map.of(
            "tid", tid,
            "bid", bid,
            "timestamp", now.toEpochMilli(),
            "method", "debug_mode_close",
            "data", Map.of()
        );
        String topic = buildServicesTopic(gatewaySn);
        boolean queued = false;
        if (commandMaxConcurrency > 0) {
            long inFlight = countInFlightCommands(gatewaySn);
            if (inFlight >= commandMaxConcurrency) {
                queued = true;
            }
        }
        MqttPropertyCommand command = new MqttPropertyCommand();
        command.setGatewaySn(gatewaySn);
        command.setTopic(topic);
        command.setTid(tid);
        command.setBid(bid);
        command.setPayload(writePayload(payload));
        command.setStatus(queued ? "QUEUED" : "SENT");
        command.setRetryCount(0);
        command.setLastSentAt(queued ? null : now);
        commandMapper.insert(command);
        MqttDebugAudit audit = new MqttDebugAudit();
        audit.setGatewaySn(gatewaySn);
        audit.setMethod("debug_mode_close");
        audit.setTid(tid);
        audit.setBid(bid);
        audit.setOperator("SYSTEM_AUTO");
        audit.setPayload(writePayloadValue(Map.of("reason", "AUTO_TIMEOUT")));
        audit.setStatus(command.getStatus());
        audit.setReportedAt(now);
        debugAuditMapper.insert(audit);
    }

    private String resolveOperator() {
        try {
            if (StpUtil.isLogin()) {
                return StpUtil.getLoginIdAsString();
            }
        } catch (Exception ignored) {
            // ignore auth context issues
        }
        return "SYSTEM";
    }

    private Instant toInstantSeconds(Object value) {
        if (value instanceof Number) {
            return Instant.ofEpochSecond(((Number) value).longValue());
        }
        if (value instanceof String) {
            String str = (String) value;
            try {
                return Instant.ofEpochSecond(Long.parseLong(str));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Instant toInstantFlexible(Object value) {
        if (value instanceof Number) {
            long raw = ((Number) value).longValue();
            return raw > 100000000000L ? Instant.ofEpochMilli(raw) : Instant.ofEpochSecond(raw);
        }
        if (value instanceof String) {
            String str = (String) value;
            try {
                long raw = Long.parseLong(str);
                return raw > 100000000000L ? Instant.ofEpochMilli(raw) : Instant.ofEpochSecond(raw);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private MqttDockConfig loadLastDockConfig(String gatewaySn) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return null;
        }
        Page<MqttDockConfig> page = new Page<>(1, 1);
        dockConfigMapper.selectPage(
            page,
            new LambdaQueryWrapper<MqttDockConfig>()
                .eq(MqttDockConfig::getGatewaySn, gatewaySn)
                .orderByDesc(MqttDockConfig::getReportedAt)
                .orderByDesc(MqttDockConfig::getCreatedAt)
        );
        return page.getRecords().isEmpty() ? null : page.getRecords().get(0);
    }

    private void applyCommandUpdate(
        MqttPropertyCommand command,
        Integer result,
        String rawStatus,
        Instant reportedAt,
        boolean finalStatus
    ) {
        if (command == null) {
            return;
        }
        if (result != null) {
            command.setLastResult(result);
        }
        if (rawStatus != null && !rawStatus.isBlank()) {
            command.setLastStatus(rawStatus);
        }
        String normalizedStatus = rawStatus == null ? null : normalizeCommandStatus(rawStatus);
        if (normalizedStatus != null) {
            command.setStatus(normalizedStatus);
        } else if (result != null) {
            command.setStatus(result == 0 ? "ACK" : "FAILED");
        }
        if (finalStatus) {
            command.setAckedAt(reportedAt);
            applyLatencyAndSla(command, reportedAt);
            if (isFailureStatus(command.getStatus(), result)) {
                command.setFailureReason(buildFailureReason(result, rawStatus, command.getStatus()));
            }
        }
    }

    private void applyLatencyAndSla(MqttPropertyCommand command, Instant reportedAt) {
        if (command == null || command.getLastSentAt() == null || reportedAt == null) {
            return;
        }
        long latency = Duration.between(command.getLastSentAt(), reportedAt).toMillis();
        if (latency < 0) {
            latency = 0;
        }
        command.setLatencyMs(latency);
        command.setSlaStatus(latency > commandSlaMs ? "BREACHED" : "OK");
    }

    private boolean isFailureStatus(String status, Integer result) {
        if (status != null) {
            return "FAILED".equals(status)
                || "REJECTED".equals(status)
                || "CANCELLED".equals(status)
                || "TIMEOUT".equals(status);
        }
        return result != null && result != 0;
    }

    private String buildFailureReason(Integer result, String rawStatus, String normalizedStatus) {
        if (result != null && result != 0) {
            return "RESULT_" + result;
        }
        if (normalizedStatus != null && !normalizedStatus.isBlank()) {
            return normalizedStatus;
        }
        if (rawStatus != null && !rawStatus.isBlank()) {
            return rawStatus;
        }
        return null;
    }

    private long countInFlightCommands(String gatewaySn) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return 0;
        }
        return commandMapper.selectCount(
            new LambdaQueryWrapper<MqttPropertyCommand>()
                .eq(MqttPropertyCommand::getGatewaySn, gatewaySn)
                .eq(MqttPropertyCommand::getTopic, buildServicesTopic(gatewaySn))
                .isNull(MqttPropertyCommand::getAckedAt)
                .in(MqttPropertyCommand::getStatus, "SENT", "IN_PROGRESS", "RETRY", "PAUSED")
        );
    }

    private void dispatchQueuedCommands(String gatewaySn) {
        if (commandMaxConcurrency <= 0 || gatewaySn == null || gatewaySn.isBlank()) {
            return;
        }
        long inFlight = countInFlightCommands(gatewaySn);
        int capacity = commandMaxConcurrency - (int) inFlight;
        if (capacity <= 0) {
            return;
        }
        Page<MqttPropertyCommand> page = new Page<>(1, capacity);
        LambdaQueryWrapper<MqttPropertyCommand> wrapper = new LambdaQueryWrapper<MqttPropertyCommand>()
            .eq(MqttPropertyCommand::getGatewaySn, gatewaySn)
            .eq(MqttPropertyCommand::getTopic, buildServicesTopic(gatewaySn))
            .eq(MqttPropertyCommand::getStatus, "QUEUED")
            .orderByAsc(MqttPropertyCommand::getCreatedAt);
        commandMapper.selectPage(page, wrapper);
        if (page.getRecords().isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (MqttPropertyCommand command : page.getRecords()) {
            command.setStatus("SENT");
            command.setLastSentAt(now);
            commandMapper.updateById(command);
        }
    }

    private void validateServiceCommand(String method, Map<String, Object> data) {
        Map<String, Object> payload = data == null ? Map.of() : data;
        boolean hasData = !payload.isEmpty();
        switch (method) {
            case "battery_maintenance_switch" -> {
                Integer action = getIntegerPath(payload, "action");
                if (action == null || (action != 0 && action != 1)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "action required (0/1)", method);
                }
            }
            case "air_conditioner_mode_switch" -> {
                Integer action = getIntegerPath(payload, "action");
                if (action == null || action < 0 || action > 3) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "action required (0-3)", method);
                }
            }
            case "alarm_state_switch" -> {
                Integer action = getIntegerPath(payload, "action");
                if (action == null || (action != 0 && action != 1)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "action required (0/1)", method);
                }
            }
            case "battery_store_mode_switch" -> {
                Integer action = getIntegerPath(payload, "action");
                if (action == null || (action != 1 && action != 2)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "action required (1/2)", method);
                }
            }
            case "sdr_workmode_switch" -> {
                Integer linkWorkmode = getIntegerPath(payload, "link_workmode");
                if (linkWorkmode == null || (linkWorkmode != 0 && linkWorkmode != 1)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "link_workmode required (0/1)", method);
                }
            }
            case "unlock_license_switch" -> {
                Integer licenseId = getIntegerPath(payload, "license_id");
                Boolean enable = getBoolean(payload, "enable");
                if (licenseId == null) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "license_id required", method);
                }
                if (enable == null) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "enable required", method);
                }
            }
            case "unlock_license_update" -> {
                if (payload.isEmpty()) {
                    return;
                }
                Map<String, Object> file = asMap(payload.get("file"));
                if (file.isEmpty()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "file required", method);
                }
                String url = getString(file, "url");
                String fingerprint = getString(file, "fingerprint");
                if (url == null || url.isBlank() || fingerprint == null || fingerprint.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "file.url and file.fingerprint required", method);
                }
            }
            case "unlock_license_list" -> {
                Integer domain = getIntegerPath(payload, "device_model_domain");
                if (domain == null || (domain != 0 && domain != 3)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "device_model_domain required (0/3)", method);
                }
            }
            case "flight_areas_update" -> {
                if (hasData) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "data not required for method", method);
                }
            }
            case "ota_create" -> {
                validateOtaDevices(method, payload.get("devices"));
                Map<String, Object> rollback = extractRollbackPayload(payload);
                if (rollback != null && rollback.get("devices") instanceof List) {
                    validateOtaDevices(method, rollback.get("devices"));
                }
            }
            case "fileupload_list" -> {
                if (payload.isEmpty()) {
                    return;
                }
                Object moduleListObj = payload.get("module_list");
                if (!(moduleListObj instanceof List)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "module_list required", method);
                }
                @SuppressWarnings("unchecked")
                List<Object> moduleList = (List<Object>) moduleListObj;
                if (moduleList.isEmpty()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "module_list required", method);
                }
                for (Object module : moduleList) {
                    Integer value = toIntegerValue(module);
                    if (value == null || (value != 0 && value != 3)) {
                        throw new ApiException(ErrorCode.INVALID_PARAM, "module_list supports 0/3", method);
                    }
                }
            }
            case "fileupload_start" -> {
                String bucket = getString(payload, "bucket");
                String endpoint = getString(payload, "endpoint");
                String provider = getString(payload, "provider");
                Map<String, Object> credentials = asMap(payload.get("credentials"));
                if (bucket == null || bucket.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "bucket required", method);
                }
                if (endpoint == null || endpoint.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "endpoint required", method);
                }
                if (provider == null || provider.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "provider required", method);
                }
                if (credentials.isEmpty()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "credentials required", method);
                }
                String accessKeyId = getString(credentials, "access_key_id");
                String accessKeySecret = getString(credentials, "access_key_secret");
                if (accessKeyId == null || accessKeyId.isBlank() || accessKeySecret == null || accessKeySecret.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "credentials.access_key_id/access_key_secret required", method);
                }
                Map<String, Object> params = asMap(payload.get("params"));
                Object filesObj = params.get("files");
                if (!(filesObj instanceof List)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "params.files required", method);
                }
                @SuppressWarnings("unchecked")
                List<Object> files = (List<Object>) filesObj;
                if (files.isEmpty()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "params.files required", method);
                }
                for (Object fileItem : files) {
                    Map<String, Object> file = asMap(fileItem);
                    String objectKey = getString(file, "object_key");
                    Integer module = toIntegerValue(file.get("module"));
                    Object listObj = file.get("list");
                    if (objectKey == null || objectKey.isBlank()) {
                        throw new ApiException(ErrorCode.INVALID_PARAM, "object_key required", method);
                    }
                    if (module == null || (module != 0 && module != 3)) {
                        throw new ApiException(ErrorCode.INVALID_PARAM, "module required (0/3)", method);
                    }
                    if (!(listObj instanceof List)) {
                        throw new ApiException(ErrorCode.INVALID_PARAM, "list required", method);
                    }
                    @SuppressWarnings("unchecked")
                    List<Object> logList = (List<Object>) listObj;
                    if (logList.isEmpty()) {
                        throw new ApiException(ErrorCode.INVALID_PARAM, "list required", method);
                    }
                }
            }
            case "fileupload_update" -> {
                String status = getString(payload, "status");
                if (status == null || status.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "status required", method);
                }
                Object moduleListObj = payload.get("module_list");
                if (moduleListObj == null) {
                    return;
                }
                if (!(moduleListObj instanceof List)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "module_list required", method);
                }
                @SuppressWarnings("unchecked")
                List<Object> moduleList = (List<Object>) moduleListObj;
                for (Object module : moduleList) {
                    Integer value = toIntegerValue(module);
                    if (value == null || (value != 0 && value != 3)) {
                        throw new ApiException(ErrorCode.INVALID_PARAM, "module_list supports 0/3", method);
                    }
                }
            }
            case "custom_data_transmission_to_psdk", "custom_data_transmission_to_esdk" -> {
                String value = getString(payload, "value");
                if (value == null || value.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "value required", method);
                }
                if (value.length() > 256) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "value length must be <= 256", method);
                }
                validateCustomDataValue(method, value, true);
            }
            default -> {
                if (hasData) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "data not required for method", method);
                }
            }
        }
    }

    private void validateOtaDevices(String method, Object devicesObj) {
        if (!(devicesObj instanceof List)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "devices required", method);
        }
        @SuppressWarnings("unchecked")
        List<Object> devices = (List<Object>) devicesObj;
        if (devices.isEmpty()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "devices required", method);
        }
        for (Object item : devices) {
            Map<String, Object> device = asMap(item);
            String sn = getString(device, "sn");
            String version = getString(device, "product_version");
            Integer upgradeType = getIntegerPath(device, "firmware_upgrade_type");
            if (sn == null || sn.isBlank()) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "device sn required", method);
            }
            if (version == null || version.isBlank()) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "product_version required", method);
            }
            if (upgradeType == null || (upgradeType != 2 && upgradeType != 3)) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "firmware_upgrade_type required (2/3)", method);
            }
            String fileUrl = getString(device, "file_url");
            String md5 = getString(device, "md5");
            String fileName = getString(device, "file_name");
            Integer fileSize = getIntegerPath(device, "file_size");
            if (fileUrl != null && !fileUrl.isBlank()) {
                if (md5 == null || md5.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "md5 required when file_url provided", method);
                }
                if (!isValidMd5(md5)) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "md5 invalid", method);
                }
                if (fileSize == null || fileSize <= 0) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "file_size required", method);
                }
                if (fileName == null || fileName.isBlank()) {
                    throw new ApiException(ErrorCode.INVALID_PARAM, "file_name required", method);
                }
                validateFirmwareFileSource(fileUrl);
            }
        }
    }

    private void enforceServicePreconditions(String gatewaySn, String method) {
        if ("cover_force_close".equals(method)) {
            Integer droneInDock = findDockDroneInDock(gatewaySn);
            if (droneInDock != null && droneInDock == 1) {
                throw new ApiException(ErrorCode.INVALID_STATE, "drone_in_dock=1, refuse cover_force_close", gatewaySn);
            }
        }
    }

    private void enforceFirmwarePreconditions(String gatewaySn, Map<String, Object> data) {
        if (gatewaySn == null || gatewaySn.isBlank() || data == null || data.isEmpty()) {
            return;
        }
        if (isRollbackData(data)) {
            return;
        }
        if (!isWithinFirmwareWindow()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "firmware upgrade window closed", gatewaySn);
        }
        Double temperature = resolveDockTemperature(gatewaySn);
        if (temperature != null && !isTemperatureWithinRange(temperature)) {
            throw new ApiException(
                ErrorCode.INVALID_STATE,
                "dock temperature out of range",
                String.format("temperature=%.1f", temperature)
            );
        }
        Object devicesObj = data.get("devices");
        if (!(devicesObj instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> devices = (List<Object>) devicesObj;
        enforceFirmwareRollbackRules(devices);
        for (Object item : devices) {
            Map<String, Object> device = asMap(item);
            String sn = getString(device, "sn");
            if (sn == null || sn.isBlank()) {
                continue;
            }
            Device target = findDeviceBySn(sn);
            if (target == null) {
                continue;
            }
            if (target.getStatus() != null && target.getStatus() != DeviceStatus.ONLINE) {
                throw new ApiException(ErrorCode.INVALID_STATE, "device offline", sn);
            }
            Integer battery = target.getBatteryLevel();
            if (battery != null && battery < firmwareMinBatteryPercent) {
                throw new ApiException(ErrorCode.INVALID_STATE, "battery too low", sn);
            }
            if (firmwareAvoidRunningTask && target.getId() != null) {
                boolean running = hasRunningTask(target.getId());
                if (running) {
                    throw new ApiException(ErrorCode.INVALID_STATE, "task running, upgrade avoided", sn);
                }
            }
        }
    }

    private boolean hasRunningTask(Long deviceId) {
        if (deviceId == null) {
            return false;
        }
        Long count = taskMapper.selectCount(
            new LambdaQueryWrapper<Task>()
                .eq(Task::getDeviceId, deviceId)
                .eq(Task::getStatus, TaskStatus.RUNNING)
        );
        return count != null && count > 0;
    }

    private void enforceFirmwareRollbackRules(List<Object> devices) {
        if (!firmwareForbidRollback || devices == null || devices.isEmpty()) {
            return;
        }
        for (Object item : devices) {
            Map<String, Object> device = asMap(item);
            String sn = getString(device, "sn");
            String targetVersion = getString(device, "product_version");
            if (sn == null || sn.isBlank() || targetVersion == null || targetVersion.isBlank()) {
                continue;
            }
            String currentVersion = resolveDeviceFirmwareVersion(sn);
            if (currentVersion == null || currentVersion.isBlank()) {
                continue;
            }
            int compare = compareVersionStrings(targetVersion, currentVersion);
            if (compare < 0) {
                throw new ApiException(ErrorCode.INVALID_STATE, "firmware rollback forbidden", sn);
            }
        }
    }

    private String resolveDeviceFirmwareVersion(String deviceSn) {
        if (deviceSn == null || deviceSn.isBlank()) {
            return null;
        }
        MqttAircraftSnapshot aircraft = snapshotMapper.selectOne(
            new LambdaQueryWrapper<MqttAircraftSnapshot>()
                .eq(MqttAircraftSnapshot::getDeviceSn, deviceSn)
                .orderByDesc(MqttAircraftSnapshot::getReportedAt)
                .last("limit 1")
        );
        if (aircraft != null && aircraft.getFirmwareVersion() != null && !aircraft.getFirmwareVersion().isBlank()) {
            return aircraft.getFirmwareVersion();
        }
        MqttRcSnapshot rc = rcSnapshotMapper.selectOne(
            new LambdaQueryWrapper<MqttRcSnapshot>()
                .eq(MqttRcSnapshot::getDeviceSn, deviceSn)
                .orderByDesc(MqttRcSnapshot::getReportedAt)
                .last("limit 1")
        );
        if (rc != null && rc.getFirmwareVersion() != null && !rc.getFirmwareVersion().isBlank()) {
            return rc.getFirmwareVersion();
        }
        return null;
    }

    private int compareVersionStrings(String target, String current) {
        List<Integer> targetParts = parseVersionParts(target);
        List<Integer> currentParts = parseVersionParts(current);
        int max = Math.max(targetParts.size(), currentParts.size());
        for (int i = 0; i < max; i++) {
            int left = i < targetParts.size() ? targetParts.get(i) : 0;
            int right = i < currentParts.size() ? currentParts.get(i) : 0;
            if (left != right) {
                return Integer.compare(left, right);
            }
        }
        return 0;
    }

    private List<Integer> parseVersionParts(String version) {
        if (version == null || version.isBlank()) {
            return List.of();
        }
        List<Integer> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < version.length(); i++) {
            char c = version.charAt(i);
            if (c >= '0' && c <= '9') {
                current.append(c);
            } else {
                appendVersionPart(parts, current);
            }
        }
        appendVersionPart(parts, current);
        return parts;
    }

    private void appendVersionPart(List<Integer> parts, StringBuilder current) {
        if (current.length() == 0) {
            return;
        }
        try {
            parts.add(Integer.parseInt(current.toString()));
        } catch (NumberFormatException ignored) {
            parts.add(0);
        } finally {
            current.setLength(0);
        }
    }

    private boolean shouldRetryFirmwareCommand(MqttPropertyCommand command) {
        if (command == null || firmwareRetryMax <= 0) {
            return false;
        }
        Integer count = command.getRetryCount();
        int retries = count == null ? 0 : count;
        return retries < firmwareRetryMax;
    }

    private void markFirmwareCommandRetry(MqttPropertyCommand command, Instant reportedAt) {
        if (command == null) {
            return;
        }
        int retries = command.getRetryCount() == null ? 0 : command.getRetryCount();
        command.setRetryCount(retries + 1);
        command.setStatus("RETRY");
        command.setLastSentAt(reportedAt == null ? Instant.now() : reportedAt);
    }

    private void markFirmwareTaskRetry(String tid, Instant reportedAt) {
        if (tid == null || tid.isBlank()) {
            return;
        }
        MqttFirmwareTask task = findFirmwareTask(tid);
        if (task == null) {
            return;
        }
        task.setStatus("retry");
        task.setReportedAt(reportedAt == null ? Instant.now() : reportedAt);
        firmwareTaskMapper.updateById(task);
    }

    private void attemptFirmwareRollback(MqttPropertyCommand command, Instant reportedAt) {
        if (command == null || command.getTid() == null || command.getTid().isBlank()) {
            return;
        }
        MqttFirmwareTask task = findFirmwareTask(command.getTid());
        if (task == null) {
            return;
        }
        if (task.getRollbackStatus() != null && !task.getRollbackStatus().isBlank()) {
            return;
        }
        if (firmwareForbidRollback) {
            task.setRollbackStatus("SKIPPED_FORBIDDEN");
            task.setRollbackAt(reportedAt == null ? Instant.now() : reportedAt);
            firmwareTaskMapper.updateById(task);
            return;
        }
        Map<String, Object> rollbackPayload = null;
        if (task.getRollbackPayload() != null && !task.getRollbackPayload().isBlank()) {
            rollbackPayload = parsePayload(task.getRollbackPayload());
        }
        if (rollbackPayload == null || rollbackPayload.isEmpty()) {
            Map<String, Object> payload = parsePayload(command.getPayload());
            rollbackPayload = extractRollbackPayload(asMap(payload.get("data")));
        }
        if (rollbackPayload == null || rollbackPayload.isEmpty()) {
            task.setRollbackStatus("SKIPPED_MISSING");
            task.setRollbackAt(reportedAt == null ? Instant.now() : reportedAt);
            firmwareTaskMapper.updateById(task);
            return;
        }
        rollbackPayload.put("rollback", true);
        if (task.getRollbackPayload() == null) {
            task.setRollbackPayload(writePayloadValue(rollbackPayload));
        }
        MqttPropertyCommand rollbackCommand = createRollbackCommand(command.getGatewaySn(), rollbackPayload);
        if (rollbackCommand == null) {
            task.setRollbackStatus("FAILED_TO_SEND");
            task.setRollbackAt(reportedAt == null ? Instant.now() : reportedAt);
            firmwareTaskMapper.updateById(task);
            return;
        }
        task.setRollbackTid(rollbackCommand.getTid());
        task.setRollbackStatus(rollbackCommand.getStatus());
        task.setRollbackAt(rollbackCommand.getLastSentAt() == null ? Instant.now() : rollbackCommand.getLastSentAt());
        firmwareTaskMapper.updateById(task);
    }

    private void updateRollbackStatusOnReply(
        MqttPropertyCommand command,
        String status,
        Integer result,
        Instant reportedAt
    ) {
        if (command == null || command.getTid() == null || command.getTid().isBlank()) {
            return;
        }
        MqttFirmwareTask task = findFirmwareTaskByRollbackTid(command.getTid());
        if (task == null) {
            return;
        }
        String normalized = normalizeTaskStatus(status);
        if (normalized == null && result != null) {
            normalized = result == 0 ? "ok" : "failed";
        }
        task.setRollbackStatus(normalized);
        task.setRollbackAt(reportedAt == null ? Instant.now() : reportedAt);
        firmwareTaskMapper.updateById(task);
    }

    private void updateRollbackStatusFromProgress(
        MqttFirmwareTask task,
        String tid,
        Map<String, Object> output,
        Instant reportedAt
    ) {
        if (task == null || task.getRollbackTid() == null || task.getRollbackTid().isBlank()) {
            return;
        }
        if (tid == null || !tid.equals(task.getRollbackTid())) {
            return;
        }
        String status = normalizeTaskStatus(getString(output, "status"));
        if (status == null) {
            return;
        }
        task.setRollbackStatus(status);
        task.setRollbackAt(reportedAt == null ? Instant.now() : reportedAt);
        firmwareTaskMapper.updateById(task);
    }

    private boolean isRollbackData(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return false;
        }
        Boolean flag = getBoolean(data, "rollback");
        return Boolean.TRUE.equals(flag);
    }

    private boolean isRollbackCommand(MqttPropertyCommand command) {
        if (command == null || command.getPayload() == null) {
            return false;
        }
        Map<String, Object> payload = parsePayload(command.getPayload());
        Map<String, Object> data = asMap(payload.get("data"));
        return isRollbackData(data);
    }

    private MqttPropertyCommand createRollbackCommand(String gatewaySn, Map<String, Object> rollbackData) {
        if (gatewaySn == null || gatewaySn.isBlank() || rollbackData == null || rollbackData.isEmpty()) {
            return null;
        }
        validateServiceCommand("ota_create", rollbackData);
        String tid = UUID.randomUUID().toString();
        String bid = UUID.randomUUID().toString();
        Instant now = Instant.now();
        Map<String, Object> payload = Map.of(
            "tid", tid,
            "bid", bid,
            "timestamp", now.toEpochMilli(),
            "method", "ota_create",
            "data", rollbackData
        );
        String topic = buildServicesTopic(gatewaySn);
        boolean queued = false;
        if (commandMaxConcurrency > 0) {
            long inFlight = countInFlightCommands(gatewaySn);
            if (inFlight >= commandMaxConcurrency) {
                queued = true;
            }
        }
        MqttPropertyCommand command = new MqttPropertyCommand();
        command.setGatewaySn(gatewaySn);
        command.setTopic(topic);
        command.setTid(tid);
        command.setBid(bid);
        command.setPayload(writePayload(payload));
        command.setStatus(queued ? "QUEUED" : "SENT");
        command.setRetryCount(0);
        command.setLastSentAt(queued ? null : now);
        commandMapper.insert(command);
        return command;
    }

    private Map<String, Object> extractRollbackPayload(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        Map<String, Object> rollback = asMap(data.get("rollback"));
        if (!rollback.isEmpty() && rollback.get("devices") instanceof List) {
            return rollback;
        }
        Object listObj = data.get("rollback_devices");
        if (listObj instanceof List) {
            return new java.util.HashMap<>(Map.of("devices", listObj));
        }
        return null;
    }

    private boolean isUploadCompleted(MqttFileUploadProgress record) {
        if (record == null) {
            return false;
        }
        Integer progress = record.getProgress();
        Integer result = record.getResult();
        String status = record.getStatus();
        if (progress != null && progress >= 100) {
            return true;
        }
        if (status != null && "ok".equalsIgnoreCase(status)) {
            return true;
        }
        return result != null && result == 0 && record.getFinishTime() != null;
    }

    private boolean isUploadFailed(MqttFileUploadProgress record) {
        if (record == null) {
            return false;
        }
        Integer result = record.getResult();
        String status = record.getStatus();
        if (result != null && result != 0) {
            return true;
        }
        if (status == null) {
            return false;
        }
        String value = status.trim().toLowerCase();
        return value.contains("fail") || value.contains("error");
    }

    private boolean shouldRetry(MqttFileUploadProgress record, Instant cutoff) {
        if (record == null) {
            return false;
        }
        if (isUploadFailed(record)) {
            return true;
        }
        Instant reportedAt = record.getReportedAt();
        return reportedAt != null && reportedAt.isBefore(cutoff);
    }

    private MediaStatus resolveMediaStatus(MqttFileUploadProgress record) {
        if (record == null) {
            return MediaStatus.UPLOADING;
        }
        if (isUploadFailed(record)) {
            return MediaStatus.FAILED;
        }
        if (isUploadCompleted(record)) {
            return MediaStatus.AVAILABLE;
        }
        return MediaStatus.UPLOADING;
    }

    private void upsertDockMediaFromProgress(MqttFileUploadProgress record) {
        if (record == null || record.getObjectKey() == null || record.getObjectKey().isBlank()) {
            return;
        }
        if (record.getModule() == null || !fileUploadMediaModules.contains(record.getModule())) {
            return;
        }
        String objectKey = record.getObjectKey();
        MediaAsset asset = mediaAssetMapper.selectOne(
            new LambdaQueryWrapper<MediaAsset>()
                .eq(MediaAsset::getObjectKey, objectKey)
                .orderByDesc(MediaAsset::getCreatedAt)
                .last("limit 1")
        );
        String name = extractNameFromObjectKey(objectKey);
        MediaStatus status = resolveMediaStatus(record);
        boolean created = false;
        if (asset == null) {
            asset = new MediaAsset();
            asset.setObjectKey(objectKey);
            asset.setBucket(fileUploadBucket);
            asset.setName(name);
            asset.setType(fileUploadMediaType);
            asset.setSource("DOCK");
            asset.setStatus(MediaStatus.UPLOADING);
            created = true;
        }
        if (asset.getName() == null || asset.getName().isBlank()) {
            asset.setName(name);
        }
        if (asset.getBucket() == null || asset.getBucket().isBlank()) {
            asset.setBucket(fileUploadBucket);
        }
        if (asset.getType() == null || asset.getType().isBlank()) {
            asset.setType(fileUploadMediaType);
        }
        if (asset.getSource() == null || asset.getSource().isBlank()) {
            asset.setSource("DOCK");
        }
        if (record.getSize() != null && asset.getSize() == null) {
            asset.setSize(record.getSize().longValue());
        }
        if (record.getFingerprint() != null && (asset.getChecksum() == null || asset.getChecksum().isBlank())) {
            asset.setChecksum(record.getFingerprint());
        }
        asset.setStatus(status);
        if (created) {
            mediaAssetMapper.insert(asset);
        } else {
            mediaAssetMapper.updateById(asset);
        }
        if (status == MediaStatus.AVAILABLE) {
            fileUploadRetryStates.remove(objectKey);
        }
    }

    private MediaAsset upsertDockMediaAsset(
        String objectKey,
        String name,
        Long size,
        String fingerprint,
        String projectId,
        Long taskId,
        String mediaType
    ) {
        if (objectKey == null || objectKey.isBlank()) {
            return null;
        }
        MediaAsset asset = mediaAssetMapper.selectOne(
            new LambdaQueryWrapper<MediaAsset>()
                .eq(MediaAsset::getObjectKey, objectKey)
                .orderByDesc(MediaAsset::getCreatedAt)
                .last("limit 1")
        );
        boolean created = false;
        if (asset == null) {
            asset = new MediaAsset();
            asset.setObjectKey(objectKey);
            asset.setStatus(MediaStatus.UPLOADING);
            created = true;
        }
        asset.setBucket(fileUploadBucket);
        if (name != null && !name.isBlank()) {
            asset.setName(name);
        }
        String resolvedType = mediaType == null || mediaType.isBlank()
            ? fileUploadMediaType
            : mediaType.trim().toUpperCase();
        asset.setType(resolvedType);
        asset.setSource("DOCK");
        if (projectId != null && !projectId.isBlank()) {
            asset.setProjectId(projectId.trim());
        }
        if (taskId != null) {
            asset.setTaskId(taskId);
        }
        if (size != null && size >= 0) {
            asset.setSize(size);
        }
        if (fingerprint != null && !fingerprint.isBlank()) {
            asset.setChecksum(fingerprint.trim());
        }
        if (created) {
            mediaAssetMapper.insert(asset);
        } else {
            mediaAssetMapper.updateById(asset);
        }
        return asset;
    }

    private void ensureFileUploadConfig() {
        if (fileUploadBucket == null || fileUploadBucket.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "fileupload bucket not configured", null);
        }
        if (fileUploadEndpoint == null || fileUploadEndpoint.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "fileupload endpoint not configured", null);
        }
        if (fileUploadAccessKeyId == null || fileUploadAccessKeyId.isBlank()
            || fileUploadAccessKeySecret == null || fileUploadAccessKeySecret.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_STATE, "fileupload credentials not configured", null);
        }
    }

    private int resolveFileUploadModule(Integer module) {
        int value = module == null ? 0 : module;
        if (value != 0 && value != 3) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "module required (0/3)", String.valueOf(value));
        }
        return value;
    }

    private String extractNameFromObjectKey(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return "file";
        }
        String normalized = objectKey.replace("\\\\", "/");
        int idx = normalized.lastIndexOf('/');
        String name = idx >= 0 ? normalized.substring(idx + 1) : normalized;
        return name.isBlank() ? "file" : name;
    }

    private void upsertLogFileFromProgress(MqttFileUploadProgress record) {
        if (record == null || record.getGatewaySn() == null || record.getGatewaySn().isBlank()) {
            return;
        }
        String objectKey = record.getObjectKey();
        if (objectKey == null || objectKey.isBlank()) {
            return;
        }
        MqttLogFile existing = logFileMapper.selectOne(
            new LambdaQueryWrapper<MqttLogFile>()
                .eq(MqttLogFile::getGatewaySn, record.getGatewaySn())
                .eq(MqttLogFile::getObjectKey, objectKey)
                .last("limit 1")
        );
        MqttLogFile file = existing == null ? new MqttLogFile() : existing;
        file.setGatewaySn(record.getGatewaySn());
        file.setDeviceSn(record.getDeviceSn());
        file.setModule(record.getModule());
        file.setObjectKey(objectKey);
        file.setFingerprint(record.getFingerprint());
        file.setSize(record.getSize());
        file.setProgress(record.getProgress());
        file.setStatus(normalizeTaskStatus(record.getStatus()));
        file.setCompletedAt(record.getFinishTime() == null ? record.getReportedAt() : record.getFinishTime());
        file.setTid(record.getTid());
        file.setReportedAt(record.getReportedAt());
        if (logRetentionDays > 0 && record.getReportedAt() != null) {
            file.setExpiresAt(record.getReportedAt().plus(Duration.ofDays(logRetentionDays)));
        }
        if (existing == null) {
            logFileMapper.insert(file);
        } else {
            logFileMapper.updateById(file);
        }
    }

    private boolean canViewSensitiveLogs() {
        if (!logRedactEnabled) {
            return true;
        }
        try {
            return StpUtil.isLogin() && StpUtil.hasPermission("log.download");
        } catch (Exception ignored) {
            return false;
        }
    }

    private String deriveLogFileStatus(MqttLogFile file) {
        if (file == null) {
            return null;
        }
        String status = file.getStatus();
        Integer progress = file.getProgress();
        Instant lastAt = file.getReportedAt();
        if (progress != null && progress >= 100) {
            return "completed";
        }
        if (status != null && ("ok".equalsIgnoreCase(status) || "completed".equalsIgnoreCase(status))) {
            return "completed";
        }
        if (lastAt != null) {
            Instant cutoff = Instant.now().minusSeconds(logInterruptThresholdSeconds);
            if (lastAt.isBefore(cutoff)) {
                return "interrupted";
            }
        }
        return status == null || status.isBlank() ? "in_progress" : status;
    }

    private void enforceLogDownloadPermission() {
        try {
            StpUtil.checkPermission("log.download");
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.FORBIDDEN, "log download forbidden", null);
        }
    }

    private String maskSensitiveValue(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        int visible = logRedactSuffix;
        String trimmed = value.trim();
        if (trimmed.length() <= visible) {
            return "***";
        }
        return "***" + trimmed.substring(trimmed.length() - visible);
    }

    private MqttLogFile findLogFile(MqttPropertyDtos.LogDownloadRequest request) {
        if (request == null) {
            return null;
        }
        if (request.logFileId() != null) {
            return logFileMapper.selectById(request.logFileId());
        }
        String objectKey = request.objectKey();
        if (objectKey == null || objectKey.isBlank()) {
            return null;
        }
        return logFileMapper.selectOne(
            new LambdaQueryWrapper<MqttLogFile>()
                .eq(MqttLogFile::getObjectKey, objectKey.trim())
                .last("limit 1")
        );
    }

    private String buildLogDownloadUrl(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return null;
        }
        if (logDownloadBaseUrl.isBlank()) {
            return null;
        }
        String base = logDownloadBaseUrl.endsWith("/") ? logDownloadBaseUrl.substring(0, logDownloadBaseUrl.length() - 1) : logDownloadBaseUrl;
        String key = objectKey.startsWith("/") ? objectKey.substring(1) : objectKey;
        return base + "/" + key;
    }

    private void recordLogDownloadAudit(
        String gatewaySn,
        String deviceSn,
        String objectKey,
        String status,
        String reason,
        HttpServletRequest httpRequest
    ) {
        MqttLogDownloadAudit audit = new MqttLogDownloadAudit();
        audit.setGatewaySn(gatewaySn);
        audit.setDeviceSn(deviceSn);
        audit.setObjectKey(objectKey);
        audit.setStatus(status);
        audit.setReason(reason);
        audit.setRequestedAt(Instant.now());
        audit.setOperator(resolveOperator());
        if (httpRequest != null) {
            audit.setRemoteIp(httpRequest.getRemoteAddr());
        }
        logDownloadAuditMapper.insert(audit);
    }

    private boolean isWithinFirmwareWindow() {
        if (firmwareWindowStart.isBlank() || firmwareWindowEnd.isBlank()) {
            return true;
        }
        LocalTime start = parseLocalTimeSafe(firmwareWindowStart);
        LocalTime end = parseLocalTimeSafe(firmwareWindowEnd);
        if (start == null || end == null) {
            return true;
        }
        LocalTime now = LocalTime.now(ZoneId.systemDefault());
        if (start.equals(end)) {
            return true;
        }
        if (start.isBefore(end)) {
            return !now.isBefore(start) && !now.isAfter(end);
        }
        return !now.isAfter(end) || !now.isBefore(start);
    }

    private LocalTime parseLocalTimeSafe(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalTime.parse(value.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private Double resolveDockTemperature(String gatewaySn) {
        Map<String, Object> data = loadLatestDockEventData(gatewaySn);
        if (data == null || data.isEmpty()) {
            return null;
        }
        Double cabin = getDoublePath(data, "temperature");
        if (isValidTemperatureValue(cabin)) {
            return cabin;
        }
        Double environment = getDoublePath(data, "environment_temperature");
        if (isValidTemperatureValue(environment)) {
            return environment;
        }
        Double batteryTemp = getDoublePath(data, "battery.batteries[0].temperature");
        if (isValidTemperatureValue(batteryTemp)) {
            return batteryTemp;
        }
        return null;
    }

    private boolean isValidTemperatureValue(Double value) {
        if (value == null) {
            return false;
        }
        if (value >= 32767) {
            return false;
        }
        return value > -100 && value < 200;
    }

    private boolean isTemperatureWithinRange(Double value) {
        if (value == null) {
            return true;
        }
        return value >= firmwareMinTemperature && value <= firmwareMaxTemperature;
    }

    private Map<String, Object> loadLatestDockEventData(String gatewaySn) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return Map.of();
        }
        Page<MqttPropertyEvent> page = new Page<>(1, 1);
        eventMapper.selectPage(
            page,
            new LambdaQueryWrapper<MqttPropertyEvent>()
                .eq(MqttPropertyEvent::getGatewaySn, gatewaySn)
                .in(MqttPropertyEvent::getMessageType, "osd", "state")
                .orderByDesc(MqttPropertyEvent::getReportedAt)
        );
        if (page.getRecords().isEmpty()) {
            return Map.of();
        }
        MqttPropertyEvent event = page.getRecords().get(0);
        Map<String, Object> payload = parsePayload(event.getPayload());
        return asMap(payload.get("data"));
    }

    private Integer findDockDroneInDock(String gatewaySn) {
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return null;
        }
        Page<MqttPropertyEvent> page = new Page<>(1, 1);
        eventMapper.selectPage(
            page,
            new LambdaQueryWrapper<MqttPropertyEvent>()
                .eq(MqttPropertyEvent::getGatewaySn, gatewaySn)
                .in(MqttPropertyEvent::getMessageType, "osd", "state")
                .orderByDesc(MqttPropertyEvent::getReportedAt)
        );
        if (page.getRecords().isEmpty()) {
            return null;
        }
        MqttPropertyEvent event = page.getRecords().get(0);
        Map<String, Object> payload = parsePayload(event.getPayload());
        Map<String, Object> data = asMap(payload.get("data"));
        return getIntegerPath(data, "drone_in_dock");
    }

    private void checkCommandTimeouts() {
        if (commandTimeoutSeconds <= 0) {
            return;
        }
        Instant cutoff = Instant.now().minusSeconds(commandTimeoutSeconds);
        Page<MqttPropertyCommand> page = new Page<>(1, DEFAULT_COMMAND_LIMIT);
        LambdaQueryWrapper<MqttPropertyCommand> wrapper = new LambdaQueryWrapper<MqttPropertyCommand>()
            .isNull(MqttPropertyCommand::getAckedAt)
            .le(MqttPropertyCommand::getLastSentAt, cutoff)
            .in(MqttPropertyCommand::getStatus, "SENT", "IN_PROGRESS", "PAUSED", "RETRY");
        commandMapper.selectPage(page, wrapper);
        if (page.getRecords().isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (MqttPropertyCommand command : page.getRecords()) {
            command.setStatus("TIMEOUT");
            command.setLastStatus("timeout");
            command.setFailureReason("TIMEOUT");
            command.setAckedAt(now);
            applyLatencyAndSla(command, now);
            commandMapper.updateById(command);
            updateDebugAuditOnTimeout(command, now);
            dispatchQueuedCommands(command.getGatewaySn());
        }
    }

    private void handleBindStatusReply(String gatewaySn, Map<String, Object> output, Instant reportedAt) {
        Object bindStatus = output.get("bind_status");
        if (!(bindStatus instanceof List)) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) bindStatus;
        for (Object item : list) {
            Map<String, Object> itemMap = asMap(item);
            OrganizationBindingDtos.BindingStatusItem statusItem = new OrganizationBindingDtos.BindingStatusItem(
                getString(itemMap, "sn"),
                getBoolean(itemMap, "is_device_bind_organization"),
                getString(itemMap, "organization_id"),
                getString(itemMap, "organization_name"),
                getString(itemMap, "device_callsign")
            );
            bindingService.upsertBinding(statusItem, gatewaySn, reportedAt);
        }
    }

    private void handleOrganizationBindReply(String tid, Map<String, Object> output, Instant reportedAt) {
        if (tid == null || tid.isBlank()) {
            return;
        }
        MqttPropertyCommand command = commandMapper.selectOne(
            new LambdaQueryWrapper<MqttPropertyCommand>().eq(MqttPropertyCommand::getTid, tid).last("limit 1")
        );
        if (command == null) {
            return;
        }
        Map<String, Object> payload = parsePayload(command.getPayload());
        List<Map<String, Object>> bindDevices = extractBindDevices(payload);
        List<String> failed = extractBindErrors(output);
        for (Map<String, Object> device : bindDevices) {
            String sn = getString(device, "sn");
            String organizationId = getString(device, "organization_id");
            String organizationName = null;
            String deviceCallsign = getString(device, "device_callsign");
            String bindingCode = getString(device, "device_binding_code");
            if (sn == null || organizationId == null) {
                continue;
            }
            boolean success = failed == null || !failed.contains(sn);
            OrganizationBindingDtos.BindingStatusItem item = new OrganizationBindingDtos.BindingStatusItem(
                sn,
                success,
                organizationId,
                organizationName,
                deviceCallsign
            );
            bindingService.upsertBinding(item, command.getGatewaySn(), reportedAt);
            if (success && bindingCode != null) {
                bindingService.markCodeUsed(sn, bindingCode);
            }
        }
    }

    private Integer extractResult(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        Object direct = data.get("result");
        if (direct instanceof Number) {
            return ((Number) direct).intValue();
        }
        if (direct instanceof String) {
            try {
                return Integer.parseInt((String) direct);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            Map<String, Object> value = asMap(entry.getValue());
            Object result = value.get("result");
            if (result instanceof Number) {
                return ((Number) result).intValue();
            }
        }
        return null;
    }

    private String extractStatus(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return null;
        }
        Map<String, Object> output = asMap(data.get("output"));
        return getString(output, "status");
    }

    private boolean isFinalStatus(String status) {
        if (status == null) {
            return false;
        }
        String normalized = status.trim().toLowerCase();
        return "ok".equals(normalized)
            || "failed".equals(normalized)
            || "canceled".equals(normalized)
            || "rejected".equals(normalized)
            || "timeout".equals(normalized);
    }

    private String normalizeCommandStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toLowerCase();
        return switch (normalized) {
            case "ok" -> "EXECUTED";
            case "failed" -> "FAILED";
            case "timeout" -> "TIMEOUT";
            case "rejected" -> "REJECTED";
            case "canceled" -> "CANCELLED";
            case "sent" -> "SENT";
            case "paused" -> "PAUSED";
            case "in_progress" -> "IN_PROGRESS";
            default -> status.toUpperCase();
        };
    }

    private Device findDeviceBySn(String sn) {
        if (sn == null || sn.isBlank()) {
            return null;
        }
        return deviceMapper.selectOne(
            new LambdaQueryWrapper<Device>().eq(Device::getSerialNumber, sn).last("limit 1")
        );
    }

    private void updateDockStatusByCode(String code, DockStatus status) {
        if (code == null || code.isBlank()) {
            return;
        }
        DockSite dock = dockMapper.selectOne(
            new LambdaQueryWrapper<DockSite>().eq(DockSite::getCode, code).last("limit 1")
        );
        if (dock == null) {
            return;
        }
        DockStatus resolvedStatus = status == null ? DockStatus.ONLINE : status;
        dock.setStatus(resolvedStatus);
        dockMapper.updateById(dock);
        multiDockService.updateDockStatus(
            dock.getId(),
            dock.getName(),
            resolvedStatus.name(),
            null,
            Instant.now()
        );
    }

    private Map<String, Object> asMap(Object value) {
        if (value instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) value;
            Map<String, Object> result = new java.util.HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    result.put(String.valueOf(entry.getKey()), entry.getValue());
                }
            }
            return result;
        }
        return java.util.Collections.emptyMap();
    }

    private String getString(Map<String, Object> map, String key) {
        if (map == null || key == null) {
            return null;
        }
        Object value = map.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private Boolean getBoolean(Map<String, Object> map, String key) {
        if (map == null || key == null) {
            return null;
        }
        Object value = map.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue() != 0;
        }
        if (value instanceof String) {
            return Boolean.parseBoolean((String) value);
        }
        return null;
    }

    private Integer toIntegerValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Integer getIntegerPath(Map<String, Object> map, String path) {
        Object value = getByPath(map, path);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            String str = (String) value;
            try {
                return Integer.parseInt(str);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Double getDoublePath(Map<String, Object> map, String path) {
        Object value = getByPath(map, path);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            String str = (String) value;
            try {
                return Double.parseDouble(str);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String getStringPath(Map<String, Object> map, String path) {
        Object value = getByPath(map, path);
        return value == null ? null : String.valueOf(value);
    }

    private Object getByPath(Map<String, Object> map, String path) {
        if (map == null || path == null || path.isBlank()) {
            return null;
        }
        String[] parts = path.split("\\.");
        Object current = map;
        for (String part : parts) {
            if (current == null) {
                return null;
            }
            if (part.endsWith("]")) {
                int idxStart = part.indexOf('[');
                String key = part.substring(0, idxStart);
                int idx = Integer.parseInt(part.substring(idxStart + 1, part.length() - 1));
                Map<String, Object> currentMap = asMap(current);
                Object listObj = currentMap.get(key);
                if (!(listObj instanceof List)) {
                    return null;
                }
                @SuppressWarnings("unchecked")
                List<Object> list = (List<Object>) listObj;
                if (list.size() <= idx) {
                    return null;
                }
                current = list.get(idx);
            } else if (current instanceof Map<?, ?>) {
                current = ((Map<?, ?>) current).get(part);
            } else {
                return null;
            }
        }
        return current;
    }

    private Instant resolveTimestamp(Map<String, Object> payload, Instant fallback) {
        Object ts = payload.get("timestamp");
        if (ts instanceof Number) {
            return Instant.ofEpochMilli(((Number) ts).longValue());
        }
        if (ts instanceof String) {
            String str = (String) ts;
            try {
                return Instant.ofEpochMilli(Long.parseLong(str));
            } catch (NumberFormatException ignored) {
                return fallback == null ? Instant.now() : fallback;
            }
        }
        return fallback == null ? Instant.now() : fallback;
    }

    private String writePayload(Map<String, Object> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            return String.valueOf(payload);
        }
    }

    private String writePayloadValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }

    private MqttPropertyDtos.PropertySetResponse toCommandResponse(MqttPropertyCommand command) {
        if (command == null) {
            return null;
        }
        Map<String, Object> payload = parsePayload(command.getPayload());
        Map<String, Object> fallback = Map.of(
            "tid", command.getTid(),
            "bid", command.getBid()
        );
        Map<String, Object> finalPayload = payload.isEmpty() ? fallback : payload;
        return new MqttPropertyDtos.PropertySetResponse(
            command.getId(),
            command.getTopic(),
            command.getTid(),
            command.getBid(),
            finalPayload,
            command.getStatus(),
            command.getLastSentAt()
        );
    }

    private Map<String, Object> parsePayload(String payload) {
        if (payload == null || payload.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(payload, Map.class);
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private TopicInfo parseTopic(String topic) {
        String trimmed = topic == null ? "" : topic.trim();
        String[] parts = trimmed.split("/");
        if (parts.length < 3) {
            return new TopicInfo(trimmed, null, null, "unknown");
        }
        String root = parts[0];
        String section = parts.length > 1 ? parts[1] : null;
        String sn = parts.length > 2 ? parts[2] : null;
        if ("thing".equals(root) && "product".equals(section) && parts.length >= 4) {
            String type = parts[3];
            if ("osd".equals(type)
                || "state".equals(type)
                || "services".equals(type)
                || "services_reply".equals(type)
                || "events".equals(type)
                || "events_reply".equals(type)
                || "status".equals(type)) {
                return new TopicInfo(trimmed, sn, sn, type);
            }
            if ("requests".equals(type)) {
                return new TopicInfo(trimmed, null, sn, "requests");
            }
            if ("requests_reply".equals(type)) {
                return new TopicInfo(trimmed, null, sn, "requests_reply");
            }
            if ("property".equals(type) && parts.length >= 5) {
                String action = parts[4];
                if ("set".equals(action)) {
                    return new TopicInfo(trimmed, null, sn, "property_set");
                }
                if ("set_reply".equals(action)) {
                    return new TopicInfo(trimmed, null, sn, "property_set_reply");
                }
            }
        }
        if ("sys".equals(root) && "product".equals(section) && parts.length >= 4) {
            String type = parts[3];
            if ("status".equals(type)) {
                return new TopicInfo(trimmed, null, sn, "status");
            }
        }
        return new TopicInfo(trimmed, sn, sn, "unknown");
    }

    private String buildPropertySetTopic(String gatewaySn) {
        return "thing/product/" + gatewaySn + "/property/set";
    }

    private String buildRequestsTopic(String gatewaySn) {
        return "thing/product/" + gatewaySn + "/requests";
    }

    private String buildServicesTopic(String gatewaySn) {
        return "thing/product/" + gatewaySn + "/services";
    }

    private List<Map<String, Object>> extractBindDevices(Map<String, Object> payload) {
        Map<String, Object> data = asMap(payload.get("data"));
        Object devices = data.get("bind_devices");
        if (!(devices instanceof List)) {
            return List.of();
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> list = (List<Map<String, Object>>) devices;
        return list;
    }

    private List<String> extractBindErrors(Map<String, Object> output) {
        Object errInfos = output.get("err_infos");
        if (!(errInfos instanceof List)) {
            return List.of();
        }
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) errInfos;
        List<String> failed = new ArrayList<>();
        for (Object item : list) {
            Map<String, Object> info = asMap(item);
            String sn = getString(info, "sn");
            Integer err = getIntegerPath(info, "err_code");
            if (sn != null && err != null && err != 0) {
                failed.add(sn);
            }
        }
        return failed;
    }

    private record TopicInfo(String topic, String deviceSn, String gatewaySn, String messageType) {}
}
