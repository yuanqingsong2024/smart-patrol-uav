package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.DeviceIssue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class IssueDtos {
    public record CreateIssueRequest(
        @NotBlank String targetType,
        @NotNull Long targetId,
        @NotBlank String title,
        String level,
        String description
    ) {}

    public record IssueResponse(
        Long id,
        String targetType,
        Long targetId,
        String title,
        String level,
        String status,
        String description,
        Instant reportedAt
    ) {
        public static IssueResponse from(DeviceIssue issue) {
            return new IssueResponse(
                issue.getId(),
                issue.getTargetType(),
                issue.getTargetId(),
                issue.getTitle(),
                issue.getLevel(),
                issue.getStatus(),
                issue.getDescription(),
                issue.getReportedAt()
            );
        }
    }
}
