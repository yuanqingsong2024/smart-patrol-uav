package com.smartpatrol.auth.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.auth.domain.AuthAccount;
import com.smartpatrol.auth.domain.AuthUser;
import com.smartpatrol.auth.infrastructure.AuthAccountMapper;
import com.smartpatrol.shared.auth.PasswordHasher;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.system.application.SystemPermissionTemplates;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final AuthAccountMapper accountMapper;
    private final PasswordHasher passwordHasher;

    public AuthService(AuthAccountMapper accountMapper, PasswordHasher passwordHasher) {
        this.accountMapper = accountMapper;
        this.passwordHasher = passwordHasher;
    }

    public AuthUser authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid credentials", null);
        }
        AuthAccount account = accountMapper.selectOne(
            new LambdaQueryWrapper<AuthAccount>()
                .eq(AuthAccount::getUsername, username.trim())
                .last("limit 1")
        );
        if (account == null || !account.isEnabled() || !verifyPassword(account, password)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid credentials", null);
        }
        return new AuthUser(String.valueOf(account.getId()), account.displayNameOrUsername());
    }

    public AuthUser getUser(String userId) {
        AuthAccount account = getAccountById(userId);
        return new AuthUser(String.valueOf(account.getId()), account.displayNameOrUsername());
    }

    public List<String> getPermissions(String userId) {
        AuthAccount account = getAccountById(userId);
        List<String> raw = splitPermissions(account.getPermissions());
        if (raw.isEmpty() && account.getRoleCode() != null && !account.getRoleCode().isBlank()) {
            raw = List.of("template:" + account.getRoleCode().trim());
        }
        return SystemPermissionTemplates.expand(raw);
    }

    public List<String> getRoles(String userId) {
        AuthAccount account = getAccountById(userId);
        if (account.getRoleCode() == null || account.getRoleCode().isBlank()) {
            return List.of();
        }
        return List.of(account.getRoleCode().trim());
    }

    public void updatePassword(String userId, String oldPassword, String newPassword) {
        if (userId == null || userId.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "userId required", null);
        }
        AuthAccount account = getAccountById(userId);
        if (oldPassword == null || !verifyPassword(account, oldPassword)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid credentials", null);
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "newPassword required", null);
        }
        account.setPassword(passwordHasher.hash(newPassword));
        accountMapper.updateById(account);
    }

    public void updateDisplayName(String userId, String displayName) {
        if (userId == null || userId.isBlank() || displayName == null || displayName.isBlank()) {
            return;
        }
        AuthAccount account = getAccountById(userId);
        account.setDisplayName(displayName);
        accountMapper.updateById(account);
    }

    private AuthAccount getAccountById(String userId) {
        Long id = parseId(userId);
        AuthAccount account = id == null ? null : accountMapper.selectById(id);
        if (account == null && userId != null && !userId.isBlank()) {
            account = accountMapper.selectOne(
                new LambdaQueryWrapper<AuthAccount>()
                    .eq(AuthAccount::getUsername, userId.trim())
                    .last("limit 1")
            );
        }
        if (account == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "User not found", null);
        }
        return account;
    }

    private Long parseId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private List<String> splitPermissions(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(part -> !part.isBlank())
            .collect(Collectors.toList());
    }

    private boolean verifyPassword(AuthAccount account, String rawPassword) {
        String storedPassword = account == null ? null : account.getPassword();
        if (storedPassword == null || rawPassword == null) {
            return false;
        }
        if (passwordHasher.isHashed(storedPassword)) {
            return passwordHasher.matches(rawPassword, storedPassword);
        }
        if (!Objects.equals(storedPassword, rawPassword)) {
            return false;
        }
        account.setPassword(passwordHasher.hash(rawPassword));
        accountMapper.updateById(account);
        return true;
    }
}
