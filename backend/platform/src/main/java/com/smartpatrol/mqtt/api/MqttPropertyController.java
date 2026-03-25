package com.smartpatrol.mqtt.api;

import com.smartpatrol.mqtt.application.MqttPropertyService;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mqtt")
public class MqttPropertyController {
    private final MqttPropertyService mqttPropertyService;

    public MqttPropertyController(MqttPropertyService mqttPropertyService) {
        this.mqttPropertyService = mqttPropertyService;
    }

    @PostMapping("/ingest")
    public ApiResponse<MqttPropertyDtos.IngestResponse> ingest(
        @Valid @RequestBody MqttPropertyDtos.IngestRequest request
    ) {
        return ApiResponse.ok(mqttPropertyService.ingest(request));
    }

    @PostMapping("/property/set")
    public ApiResponse<MqttPropertyDtos.PropertySetResponse> createPropertySet(
        @Valid @RequestBody MqttPropertyDtos.PropertySetRequest request
    ) {
        return ApiResponse.ok(mqttPropertyService.createPropertySet(request));
    }

    @PostMapping("/requests")
    public ApiResponse<MqttPropertyDtos.PropertySetResponse> createRequest(
        @Valid @RequestBody MqttPropertyDtos.RequestCommand request
    ) {
        return ApiResponse.ok(mqttPropertyService.createRequest(
            request.gatewaySn(),
            request.method(),
            request.data()
        ));
    }

    @PostMapping("/services")
    public ApiResponse<MqttPropertyDtos.PropertySetResponse> createServiceCommand(
        @Valid @RequestBody MqttPropertyDtos.ServiceCommandRequest request
    ) {
        return ApiResponse.ok(mqttPropertyService.createServiceCommand(request));
    }

    @GetMapping("/property/events")
    public ApiResponse<List<MqttPropertyDtos.PropertyEventResponse>> events(
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String messageType,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listEvents(deviceSn, gatewaySn, messageType, limit));
    }

    @GetMapping("/property/commands")
    public ApiResponse<List<MqttPropertyDtos.PropertyCommandResponse>> commands(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listCommands(gatewaySn, status, limit));
    }

    @GetMapping("/aircraft/snapshots")
    public ApiResponse<List<MqttPropertyDtos.AircraftSnapshotResponse>> aircraftSnapshots(
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listAircraftSnapshots(deviceSn, gatewaySn, limit));
    }

    @GetMapping("/rc/snapshots")
    public ApiResponse<List<MqttPropertyDtos.RcSnapshotResponse>> rcSnapshots(
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listRcSnapshots(deviceSn, gatewaySn, limit));
    }

    @GetMapping("/dock/configs")
    public ApiResponse<List<MqttPropertyDtos.DockConfigResponse>> dockConfigs(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listDockConfigs(gatewaySn, limit));
    }

    @GetMapping("/dock/command-events")
    public ApiResponse<List<MqttPropertyDtos.DockCommandEventResponse>> dockCommandEvents(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String method,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listDockCommandEvents(gatewaySn, method, limit));
    }

    @GetMapping("/flysafe/licenses")
    public ApiResponse<List<MqttPropertyDtos.FlysafeLicenseResponse>> flysafeLicenses(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) Integer licenseId,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFlysafeLicenses(gatewaySn, deviceSn, licenseId, limit));
    }

    @GetMapping("/flysafe/audits")
    public ApiResponse<List<MqttPropertyDtos.FlysafeAuditResponse>> flysafeAudits(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String method,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFlysafeAudits(gatewaySn, method, status, limit));
    }

    @GetMapping("/flysafe/versions")
    public ApiResponse<List<MqttPropertyDtos.FlysafeVersionResponse>> flysafeVersions(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) Integer deviceModelDomain,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFlysafeVersions(gatewaySn, deviceModelDomain, limit));
    }

    @GetMapping("/airsense/events")
    public ApiResponse<List<MqttPropertyDtos.AirsenseEventResponse>> airsenseEvents(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String icao,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listAirsenseEvents(gatewaySn, icao, limit));
    }

    @GetMapping("/hms/alerts")
    public ApiResponse<List<MqttPropertyDtos.HmsAlertResponse>> hmsAlerts(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String code,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listHmsAlerts(gatewaySn, code, status, limit));
    }

    @PostMapping("/hms/alerts/{id}/ack")
    public ApiResponse<MqttPropertyDtos.HmsAlertResponse> acknowledgeHmsAlert(@org.springframework.web.bind.annotation.PathVariable Long id) {
        return ApiResponse.ok(mqttPropertyService.acknowledgeHmsAlert(id));
    }

    @PostMapping("/hms/alerts/{id}/close")
    public ApiResponse<MqttPropertyDtos.HmsAlertResponse> closeHmsAlert(@org.springframework.web.bind.annotation.PathVariable Long id) {
        return ApiResponse.ok(mqttPropertyService.closeHmsAlert(id));
    }

    @GetMapping("/flight-areas/files")
    public ApiResponse<List<MqttPropertyDtos.FlightAreaFileResponse>> flightAreaFiles(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String checksum,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFlightAreaFiles(gatewaySn, name, checksum, limit));
    }

    @GetMapping("/flight-areas/syncs")
    public ApiResponse<List<MqttPropertyDtos.FlightAreaSyncResponse>> flightAreaSyncs(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFlightAreaSyncs(gatewaySn, status, limit));
    }

    @GetMapping("/flight-areas/drone-locations")
    public ApiResponse<List<MqttPropertyDtos.FlightAreaDroneLocationResponse>> flightAreaDroneLocations(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String areaId,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFlightAreaDroneLocations(gatewaySn, areaId, limit));
    }

    @GetMapping("/debug/audits")
    public ApiResponse<List<MqttPropertyDtos.DebugAuditResponse>> debugAudits(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String method,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listDebugAudits(gatewaySn, method, status, limit));
    }

    @GetMapping("/debug/sessions")
    public ApiResponse<List<MqttPropertyDtos.DebugSessionResponse>> debugSessions(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listDebugSessions(gatewaySn, status, limit));
    }

    @GetMapping("/firmware/tasks")
    public ApiResponse<List<MqttPropertyDtos.FirmwareTaskResponse>> firmwareTasks(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFirmwareTasks(gatewaySn, status, limit));
    }

    @GetMapping("/logs/files")
    public ApiResponse<List<MqttPropertyDtos.FileUploadLogResponse>> fileUploadLogs(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) Integer module,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFileUploadLogs(gatewaySn, deviceSn, module, limit));
    }

    @GetMapping("/logs/progress")
    public ApiResponse<List<MqttPropertyDtos.FileUploadProgressResponse>> fileUploadProgress(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) Integer module,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listFileUploadProgress(gatewaySn, deviceSn, module, limit));
    }

    @PostMapping("/fileupload/start")
    public ApiResponse<MqttPropertyDtos.DockFileUploadResponse> requestDockFileUpload(
        @Valid @RequestBody MqttPropertyDtos.DockFileUploadRequest request
    ) {
        return ApiResponse.ok(mqttPropertyService.requestDockFileUpload(request));
    }

    @PostMapping("/fileupload/retry")
    public ApiResponse<MqttPropertyDtos.DockFileUploadRetryResponse> retryDockFileUpload(
        @Valid @RequestBody MqttPropertyDtos.DockFileUploadRetryRequest request
    ) {
        return ApiResponse.ok(mqttPropertyService.retryDockFileUploads(request));
    }

    @GetMapping("/custom-data")
    public ApiResponse<List<MqttPropertyDtos.CustomDataResponse>> customData(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String source,
        @RequestParam(required = false) String direction,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listCustomData(gatewaySn, source, direction, limit));
    }

    @GetMapping("/logs/objects")
    public ApiResponse<List<MqttPropertyDtos.LogFileResponse>> logFiles(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) Integer module,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Boolean includeExpired,
        @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.ok(mqttPropertyService.listLogFiles(gatewaySn, deviceSn, module, status, includeExpired, limit));
    }

    @PostMapping("/logs/download")
    public ApiResponse<MqttPropertyDtos.LogDownloadResponse> requestLogDownload(
        @Valid @RequestBody MqttPropertyDtos.LogDownloadRequest request,
        HttpServletRequest httpRequest
    ) {
        return ApiResponse.ok(mqttPropertyService.requestLogDownload(request, httpRequest));
    }
}
