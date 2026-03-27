package com.smartpatrol.audit.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "audit.logs")
public class AuditLogProperties {
    private int retentionDays = 180;
    private boolean maskIp = true;
    private int loginFailureThreshold = 5;
    private int loginFailureWindowMinutes = 10;
    private boolean alertOnLoginFailure = true;

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

    public boolean isMaskIp() {
        return maskIp;
    }

    public void setMaskIp(boolean maskIp) {
        this.maskIp = maskIp;
    }

    public int getLoginFailureThreshold() {
        return loginFailureThreshold;
    }

    public void setLoginFailureThreshold(int loginFailureThreshold) {
        this.loginFailureThreshold = loginFailureThreshold;
    }

    public int getLoginFailureWindowMinutes() {
        return loginFailureWindowMinutes;
    }

    public void setLoginFailureWindowMinutes(int loginFailureWindowMinutes) {
        this.loginFailureWindowMinutes = loginFailureWindowMinutes;
    }

    public boolean isAlertOnLoginFailure() {
        return alertOnLoginFailure;
    }

    public void setAlertOnLoginFailure(boolean alertOnLoginFailure) {
        this.alertOnLoginFailure = alertOnLoginFailure;
    }
}
