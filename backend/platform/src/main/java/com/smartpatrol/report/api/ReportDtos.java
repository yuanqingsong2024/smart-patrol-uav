package com.smartpatrol.report.api;

import com.smartpatrol.report.domain.ReportInspection;
import java.time.Instant;
import java.util.Map;

public class ReportDtos {
    public record SummaryResponse(
        long flightCount,
        long flightTime,
        double flightDistance,
        long taskCount,
        double taskCompletionRate,
        long alertCount,
        long deviceExceptionCount
    ) {}

    public record TrendPoint(
        String timestamp,
        double value
    ) {}

    public record TaskStatusResponse(
        String status,
        long count
    ) {}

    public record RankResponse(
        Long id,
        String name,
        long value
    ) {}

    public record InspectionCreateRequest(
        Long taskId,
        String title,
        String templateCode
    ) {}

    public record InspectionResponse(
        Long reportId,
        Long taskId,
        Long deviceId,
        String title,
        String summary,
        Map<String, Object> metrics,
        String templateCode,
        String signature,
        String fileUrl,
        String previewUrl,
        Instant createdAt
    ) {
        public static InspectionResponse from(ReportInspection report, Map<String, Object> metrics) {
            return new InspectionResponse(
                report.getId(),
                report.getTaskId(),
                report.getDeviceId(),
                report.getTitle(),
                report.getSummary(),
                metrics,
                report.getTemplateCode(),
                report.getSignature(),
                report.getFileUrl(),
                report.getPreviewUrl(),
                report.getCreatedAt()
            );
        }
    }
}
