package com.smartpatrol.algorithm.api;

import com.smartpatrol.algorithm.domain.AlgorithmInstance;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceHealth;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceHealthLog;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceStatus;
import com.smartpatrol.algorithm.domain.AlgorithmLibrary;
import com.smartpatrol.algorithm.domain.AlgorithmLibraryStatus;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AlgorithmDtos {
    public record LibraryResponse(
        Long id,
        Long libraryId,
        String name,
        String vendor,
        String version,
        AlgorithmLibraryStatus status,
        List<String> dependencies,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static LibraryResponse from(AlgorithmLibrary library) {
            return new LibraryResponse(
                library.getId(),
                library.getId(),
                library.getName(),
                library.getVendor(),
                library.getVersion(),
                library.getStatus(),
                splitList(library.getDependencies()),
                library.getCreatedAt(),
                library.getUpdatedAt()
            );
        }
    }

    public record InstanceResponse(
        Long id,
        Long instanceId,
        Long libraryId,
        String name,
        AlgorithmInstanceStatus status,
        String projectId,
        String regionId,
        String version,
        Integer trafficPercent,
        Map<String, Object> params,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static InstanceResponse from(AlgorithmInstance instance, Map<String, Object> params) {
            return new InstanceResponse(
                instance.getId(),
                instance.getId(),
                instance.getLibraryId(),
                instance.getName(),
                instance.getStatus(),
                instance.getProjectId(),
                instance.getRegionId(),
                instance.getVersion(),
                instance.getTrafficPercent(),
                params,
                instance.getCreatedAt(),
                instance.getUpdatedAt()
            );
        }
    }

    public record CreateLibraryRequest(
        @NotBlank String name,
        String vendor,
        String version,
        String status,
        List<String> dependencies
    ) {}

    public record UpdateLibraryRequest(
        String name,
        String vendor,
        String version,
        String status,
        List<String> dependencies
    ) {}

    public record CreateInstanceRequest(
        @NotNull Long libraryId,
        @NotBlank String name,
        String status,
        String projectId,
        String regionId,
        Map<String, Object> params,
        Integer trafficPercent
    ) {}

    public record UpdateInstanceRequest(
        String name,
        String status,
        String projectId,
        String regionId,
        Long libraryId
    ) {}

    public record UpdateConfigRequest(
        Map<String, Object> params,
        Integer trafficPercent,
        String version
    ) {}

    public record HealthResponse(
        Long instanceId,
        String status,
        String alertLevel,
        String alertReason,
        Instant lastHeartbeat,
        String message,
        Instant updatedAt
    ) {
        public static HealthResponse from(
            AlgorithmInstanceHealth health,
            String alertLevel,
            String alertReason
        ) {
            return new HealthResponse(
                health == null ? null : health.getInstanceId(),
                health == null ? null : health.getStatus(),
                alertLevel,
                alertReason,
                health == null ? null : health.getLastHeartbeat(),
                health == null ? null : health.getMessage(),
                health == null ? null : health.getUpdatedAt()
            );
        }
    }

    public record HeartbeatRequest(
        String status,
        String message
    ) {}

    public record HealthLogResponse(
        Long id,
        Long instanceId,
        String status,
        String message,
        Instant heartbeatAt,
        Instant createdAt
    ) {
        public static HealthLogResponse from(AlgorithmInstanceHealthLog log) {
            return new HealthLogResponse(
                log.getId(),
                log.getInstanceId(),
                log.getStatus(),
                log.getMessage(),
                log.getHeartbeatAt(),
                log.getCreatedAt()
            );
        }
    }

    public record AlertRequest(
        String level,
        String reason
    ) {}

    public record AlertTemplateResponse(
        String code,
        String name,
        String level,
        String reason
    ) {}

    public record AlertTemplateRequest(
        String code,
        String name,
        String level,
        String reason,
        String status
    ) {}

    private static List<String> splitList(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .collect(Collectors.toList());
    }
}
