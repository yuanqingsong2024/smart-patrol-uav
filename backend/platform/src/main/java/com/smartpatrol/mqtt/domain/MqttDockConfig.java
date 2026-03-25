package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_dock_config")
public class MqttDockConfig extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("app_id")
    private String appId;

    @TableField("app_key")
    private String appKey;

    @TableField("app_license")
    private String appLicense;

    @TableField("ntp_server_host")
    private String ntpServerHost;

    @TableField("ntp_server_port")
    private Integer ntpServerPort;

    @TableField("ntp_fallback_used")
    private Boolean ntpFallbackUsed;

    @TableField("reported_at")
    private Instant reportedAt;

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public String getAppLicense() {
        return appLicense;
    }

    public void setAppLicense(String appLicense) {
        this.appLicense = appLicense;
    }

    public String getNtpServerHost() {
        return ntpServerHost;
    }

    public void setNtpServerHost(String ntpServerHost) {
        this.ntpServerHost = ntpServerHost;
    }

    public Integer getNtpServerPort() {
        return ntpServerPort;
    }

    public void setNtpServerPort(Integer ntpServerPort) {
        this.ntpServerPort = ntpServerPort;
    }

    public Boolean getNtpFallbackUsed() {
        return ntpFallbackUsed;
    }

    public void setNtpFallbackUsed(Boolean ntpFallbackUsed) {
        this.ntpFallbackUsed = ntpFallbackUsed;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
