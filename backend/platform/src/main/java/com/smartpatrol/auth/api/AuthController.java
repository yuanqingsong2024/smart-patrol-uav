package com.smartpatrol.auth.api;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.audit.application.AuditLogService;
import com.smartpatrol.auth.application.AuthService;
import com.smartpatrol.auth.domain.AuthUser;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final AuditLogService auditLogService;

    public AuthController(AuthService authService, AuditLogService auditLogService) {
        this.authService = authService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthDtos.SessionResponse> login(
        @Valid @RequestBody AuthDtos.LoginRequest request,
        HttpServletRequest httpRequest
    ) {
        try {
            String ip = httpRequest == null ? null : httpRequest.getRemoteAddr();
            if (auditLogService.isLoginBlocked(request.username(), ip)) {
                recordLogin(request.username(), "FAILED", "login blocked", httpRequest);
                throw new ApiException(ErrorCode.RATE_LIMITED, "Too many login failures", request.username());
            }
            AuthUser user = authService.authenticate(request.username(), request.password());
            StpUtil.login(user.userId());
            List<String> permissions = authService.getPermissions(user.userId());
            String token = StpUtil.getTokenValue();
            long timeout = StpUtil.getTokenTimeout();
            String expireAt = timeout < 0
                ? null
                : OffsetDateTime.now().plusSeconds(timeout).toString();
            recordLogin(user.userId(), "SUCCESS", null, httpRequest);
            return ApiResponse.ok(new AuthDtos.SessionResponse(token, expireAt, user, permissions));
        } catch (ApiException ex) {
            recordLogin(request.username(), "FAILED", ex.getMessage(), httpRequest);
            throw ex;
        }
    }

    @PostMapping("/logout")
    @SaCheckLogin
    public ApiResponse<Void> logout(HttpServletRequest httpRequest) {
        String userId = StpUtil.getLoginIdAsString();
        StpUtil.logout();
        recordLogin(userId, "LOGOUT", null, httpRequest);
        return ApiResponse.ok(null);
    }

    @GetMapping("/me")
    @SaCheckLogin
    public ApiResponse<AuthDtos.SessionResponse> me() {
        String userId = StpUtil.getLoginIdAsString();
        AuthUser user = authService.getUser(userId);
        List<String> permissions = authService.getPermissions(userId);
        String token = StpUtil.getTokenValue();
        long timeout = StpUtil.getTokenTimeout();
        String expireAt = timeout < 0
            ? null
            : OffsetDateTime.now().plusSeconds(timeout).toString();
        return ApiResponse.ok(new AuthDtos.SessionResponse(token, expireAt, user, permissions));
    }

    private void recordLogin(String userId, String result, String reason, HttpServletRequest request) {
        try {
            auditLogService.recordLogin(
                userId,
                result,
                reason,
                request == null ? null : request.getRemoteAddr(),
                request == null ? null : request.getHeader("User-Agent")
            );
        } catch (Exception ignored) {
            // ignore audit failures
        }
    }
}
