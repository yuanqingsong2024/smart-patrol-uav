package com.smartpatrol.system.api;

import com.smartpatrol.system.domain.SystemUser;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class SystemUserDtos {
    public record UserResponse(
        Long id,
        Long userId,
        Long orgId,
        String name,
        String email,
        String phone,
        String status,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static UserResponse from(SystemUser user) {
            return new UserResponse(
                user.getId(),
                user.getId(),
                user.getOrgId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                normalize(user.getStatus() == null ? null : user.getStatus().name()),
                user.getCreatedAt(),
                user.getUpdatedAt()
            );
        }
    }

    public record CreateUserRequest(
        @NotBlank String name,
        Long orgId,
        String status,
        String email,
        String phone
    ) {}

    public record UpdateUserRequest(
        String name,
        Long orgId,
        String status,
        String email,
        String phone
    ) {}

    private static String normalize(String value) {
        return value == null ? null : value.toLowerCase();
    }
}
