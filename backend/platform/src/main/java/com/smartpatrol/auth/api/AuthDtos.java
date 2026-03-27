package com.smartpatrol.auth.api;

import com.smartpatrol.auth.domain.AuthUser;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public class AuthDtos {
    public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
    ) {}

    public record SessionResponse(
        String token,
        String tokenExpireAt,
        AuthUser user,
        List<String> permissions
    ) {}
}
