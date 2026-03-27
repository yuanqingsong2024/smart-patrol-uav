package com.smartpatrol.profile.api;

import com.smartpatrol.profile.domain.ProfileUser;
import java.time.Instant;

public class ProfileDtos {
    public record ProfileResponse(
        Long id,
        String userId,
        String name,
        String email,
        String phone,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static ProfileResponse from(ProfileUser user) {
            return new ProfileResponse(
                user.getId(),
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getCreatedAt(),
                user.getUpdatedAt()
            );
        }
    }

    public record UpdateProfileRequest(
        String name,
        String email,
        String phone
    ) {}

    public record ChangePasswordRequest(
        String oldPassword,
        String newPassword
    ) {}
}
