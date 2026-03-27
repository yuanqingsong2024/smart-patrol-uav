package com.smartpatrol.auth.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;

@TableName("auth_account")
public class AuthAccount extends BaseEntity {
    private String username;

    @TableField("password")
    private String password;

    @TableField("display_name")
    private String displayName;

    private String status;

    @TableField("role_code")
    private String roleCode;

    private String permissions;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public String getPermissions() {
        return permissions;
    }

    public void setPermissions(String permissions) {
        this.permissions = permissions;
    }

    public boolean isEnabled() {
        return status == null || status.isBlank() || "ENABLED".equalsIgnoreCase(status);
    }

    public String displayNameOrUsername() {
        if (displayName == null || displayName.isBlank()) {
            return username;
        }
        return displayName;
    }
}
