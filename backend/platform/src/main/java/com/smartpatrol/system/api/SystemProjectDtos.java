package com.smartpatrol.system.api;

import com.smartpatrol.system.domain.Organization;
import com.smartpatrol.system.domain.Project;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class SystemProjectDtos {
    public record OrgResponse(
        Long id,
        Long orgId,
        String name,
        String status,
        Long parentId,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static OrgResponse from(Organization org) {
            return new OrgResponse(
                org.getId(),
                org.getId(),
                org.getName(),
                normalize(org.getStatus() == null ? null : org.getStatus().name()),
                org.getParentId(),
                org.getCreatedAt(),
                org.getUpdatedAt()
            );
        }
    }

    public record ProjectResponse(
        Long id,
        Long projectId,
        Long orgId,
        String name,
        String status,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static ProjectResponse from(Project project) {
            return new ProjectResponse(
                project.getId(),
                project.getId(),
                project.getOrgId(),
                project.getName(),
                normalize(project.getStatus() == null ? null : project.getStatus().name()),
                project.getCreatedAt(),
                project.getUpdatedAt()
            );
        }
    }

    public record CreateOrgRequest(
        @NotBlank String name,
        String status,
        Long parentId
    ) {}

    public record UpdateOrgRequest(
        String name,
        String status,
        Long parentId
    ) {}

    public record CreateProjectRequest(
        @NotBlank String name,
        String status,
        Long orgId
    ) {}

    public record UpdateProjectRequest(
        String name,
        String status,
        Long orgId
    ) {}

    private static String normalize(String value) {
        return value == null ? null : value.toLowerCase();
    }
}
