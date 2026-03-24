package com.smartpatrol.system.api;

import com.smartpatrol.system.domain.Role;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class SystemRoleDtos {
    public record RoleResponse(
        Long id,
        Long roleId,
        String name,
        List<String> permissions,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static RoleResponse from(Role role) {
            return new RoleResponse(
                role.getId(),
                role.getId(),
                role.getName(),
                splitPermissions(role.getPermissions()),
                role.getCreatedAt(),
                role.getUpdatedAt()
            );
        }
    }

    public record RoleTemplateResponse(
        String code,
        String name,
        List<String> permissions,
        List<String> inherits
    ) {}

    public record CreateRoleRequest(
        @NotBlank String name,
        List<String> permissions
    ) {}

    public record UpdateRoleRequest(
        String name,
        List<String> permissions
    ) {}

    private static List<String> splitPermissions(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(part -> !part.isBlank())
            .collect(Collectors.toList());
    }
}
