package com.smartpatrol.shared.auth;

import cn.dev33.satoken.stp.StpInterface;
import com.smartpatrol.auth.application.AuthService;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SaTokenPermissionProvider implements StpInterface {
    private final AuthService authService;

    public SaTokenPermissionProvider(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return authService.getPermissions(String.valueOf(loginId));
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return authService.getRoles(String.valueOf(loginId));
    }
}
