package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_aircraft_snapshot")
public class MqttAircraftSnapshot extends BaseEntity {
    @TableField("device_sn")
    private String deviceSn;

    @TableField("gateway_sn")
    private String gatewaySn;

    @TableField("reported_at")
    private Instant reportedAt;

    private Double latitude;

    private Double longitude;

    private Double height;

    private Double elevation;

    @TableField("horizontal_speed")
    private Double horizontalSpeed;

    @TableField("vertical_speed")
    private Double verticalSpeed;

    @TableField("battery_percent")
    private Integer batteryPercent;

    @TableField("remain_flight_time")
    private Integer remainFlightTime;

    @TableField("total_flight_time")
    private Double totalFlightTime;

    @TableField("total_flight_distance")
    private Double totalFlightDistance;

    @TableField("mode_code")
    private Integer modeCode;

    @TableField("mode_code_reason")
    private Integer modeCodeReason;

    @TableField("home_distance")
    private Double homeDistance;

    @TableField("wind_speed")
    private Double windSpeed;

    @TableField("wind_direction")
    private Integer windDirection;

    private Double heading;

    @TableField("track_id")
    private String trackId;

    @TableField("firmware_version")
    private String firmwareVersion;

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

    public Double getElevation() {
        return elevation;
    }

    public void setElevation(Double elevation) {
        this.elevation = elevation;
    }

    public Double getHorizontalSpeed() {
        return horizontalSpeed;
    }

    public void setHorizontalSpeed(Double horizontalSpeed) {
        this.horizontalSpeed = horizontalSpeed;
    }

    public Double getVerticalSpeed() {
        return verticalSpeed;
    }

    public void setVerticalSpeed(Double verticalSpeed) {
        this.verticalSpeed = verticalSpeed;
    }

    public Integer getBatteryPercent() {
        return batteryPercent;
    }

    public void setBatteryPercent(Integer batteryPercent) {
        this.batteryPercent = batteryPercent;
    }

    public Integer getRemainFlightTime() {
        return remainFlightTime;
    }

    public void setRemainFlightTime(Integer remainFlightTime) {
        this.remainFlightTime = remainFlightTime;
    }

    public Double getTotalFlightTime() {
        return totalFlightTime;
    }

    public void setTotalFlightTime(Double totalFlightTime) {
        this.totalFlightTime = totalFlightTime;
    }

    public Double getTotalFlightDistance() {
        return totalFlightDistance;
    }

    public void setTotalFlightDistance(Double totalFlightDistance) {
        this.totalFlightDistance = totalFlightDistance;
    }

    public Integer getModeCode() {
        return modeCode;
    }

    public void setModeCode(Integer modeCode) {
        this.modeCode = modeCode;
    }

    public Integer getModeCodeReason() {
        return modeCodeReason;
    }

    public void setModeCodeReason(Integer modeCodeReason) {
        this.modeCodeReason = modeCodeReason;
    }

    public Double getHomeDistance() {
        return homeDistance;
    }

    public void setHomeDistance(Double homeDistance) {
        this.homeDistance = homeDistance;
    }

    public Double getWindSpeed() {
        return windSpeed;
    }

    public void setWindSpeed(Double windSpeed) {
        this.windSpeed = windSpeed;
    }

    public Integer getWindDirection() {
        return windDirection;
    }

    public void setWindDirection(Integer windDirection) {
        this.windDirection = windDirection;
    }

    public Double getHeading() {
        return heading;
    }

    public void setHeading(Double heading) {
        this.heading = heading;
    }

    public String getTrackId() {
        return trackId;
    }

    public void setTrackId(String trackId) {
        this.trackId = trackId;
    }

    public String getFirmwareVersion() {
        return firmwareVersion;
    }

    public void setFirmwareVersion(String firmwareVersion) {
        this.firmwareVersion = firmwareVersion;
    }
}
