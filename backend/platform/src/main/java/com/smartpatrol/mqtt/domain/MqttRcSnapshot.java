package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_rc_snapshot")
public class MqttRcSnapshot extends BaseEntity {
    @TableField("device_sn")
    private String deviceSn;

    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("reported_at")
    private Instant reportedAt;

    @TableField("capacity_percent")
    private Integer capacityPercent;

    private Double latitude;

    private Double longitude;

    private Double height;

    @TableField("firmware_version")
    private String firmwareVersion;

    @TableField("live_status")
    private String liveStatus;

    @TableField("wireless_link")
    private String wirelessLink;

    @TableField("live_capacity")
    private String liveCapacity;

    public String getDeviceSn() {
        return deviceSn;
    }

    public void setDeviceSn(String deviceSn) {
        this.deviceSn = deviceSn;
    }

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }

    public Integer getCapacityPercent() {
        return capacityPercent;
    }

    public void setCapacityPercent(Integer capacityPercent) {
        this.capacityPercent = capacityPercent;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public Double getHeight() {
        return height;
    }

    public void setHeight(Double height) {
        this.height = height;
    }

    public String getFirmwareVersion() {
        return firmwareVersion;
    }

    public void setFirmwareVersion(String firmwareVersion) {
        this.firmwareVersion = firmwareVersion;
    }

    public String getLiveStatus() {
        return liveStatus;
    }

    public void setLiveStatus(String liveStatus) {
        this.liveStatus = liveStatus;
    }

    public String getWirelessLink() {
        return wirelessLink;
    }

    public void setWirelessLink(String wirelessLink) {
        this.wirelessLink = wirelessLink;
    }

    public String getLiveCapacity() {
        return liveCapacity;
    }

    public void setLiveCapacity(String liveCapacity) {
        this.liveCapacity = liveCapacity;
    }
}
