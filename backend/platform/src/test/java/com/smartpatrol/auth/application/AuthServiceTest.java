package com.smartpatrol.auth.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.auth.domain.AuthAccount;
import com.smartpatrol.auth.infrastructure.AuthAccountMapper;
import com.smartpatrol.shared.auth.PasswordHasher;
import com.smartpatrol.shared.error.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AuthAccountMapper accountMapper;

    private PasswordHasher passwordHasher;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordHasher = new PasswordHasher();
        authService = new AuthService(accountMapper, passwordHasher);
    }

    @Test
    void authenticateShouldSupportHashedPassword() {
        AuthAccount account = enabledAccount();
        account.setPassword(passwordHasher.hash("admin123"));
        when(accountMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(account);

        var user = authService.authenticate("admin", "admin123");

        assertEquals("1", user.userId());
        verify(accountMapper, never()).updateById(any(AuthAccount.class));
    }

    @Test
    void authenticateShouldUpgradeLegacyPlaintextPassword() {
        AuthAccount account = enabledAccount();
        account.setPassword("admin123");
        when(accountMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(account);

        authService.authenticate("admin", "admin123");

        assertTrue(passwordHasher.isHashed(account.getPassword()));
        verify(accountMapper).updateById(account);
    }

    @Test
    void updatePasswordShouldStoreHashedPassword() {
        AuthAccount account = enabledAccount();
        account.setPassword("legacy-pass");
        when(accountMapper.selectById(1L)).thenReturn(account);

        authService.updatePassword("1", "legacy-pass", "next-pass");

        assertTrue(passwordHasher.isHashed(account.getPassword()));
        assertTrue(passwordHasher.matches("next-pass", account.getPassword()));
        verify(accountMapper, times(2)).updateById(account);
    }

    @Test
    void authenticateShouldRejectWrongPassword() {
        AuthAccount account = enabledAccount();
        account.setPassword(passwordHasher.hash("admin123"));
        when(accountMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(account);

        assertThrows(ApiException.class, () -> authService.authenticate("admin", "wrong"));
    }

    @Test
    void updatePasswordShouldRejectBlankNewPassword() {
        AuthAccount account = enabledAccount();
        account.setPassword("legacy-pass");
        when(accountMapper.selectById(1L)).thenReturn(account);

        assertThrows(ApiException.class, () -> authService.updatePassword("1", "legacy-pass", " "));
    }

    @Test
    void authenticateShouldRejectBlankUsername() {
        assertThrows(ApiException.class, () -> authService.authenticate(" ", "admin123"));
    }

    @Test
    void authenticateShouldRejectNullPassword() {
        assertThrows(ApiException.class, () -> authService.authenticate("admin", null));
    }

    private AuthAccount enabledAccount() {
        AuthAccount account = new AuthAccount();
        account.setId(1L);
        account.setUsername("admin");
        account.setStatus("ENABLED");
        account.setDisplayName("管理员");
        return account;
    }
}
