package com.smartpatrol.mqtt.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("mqtt_airsense_event")
public class MqttAirsenseEvent extends BaseEntity {
    @TableField("gateway_sn")
    private String gatewaySn;

    private String icao;

    @TableField("warning_level")
    private Integer warningLevel;

    private Double latitude;

    private Double longitude;

    private Integer altitude;

    @TableField("altitude_type")
    private Integer altitudeType;

    private Double heading;

    @TableField("relative_altitude")
    private Integer relativeAltitude;

    @TableField("vert_trend")
    private Integer vertTrend;

    private Integer distance;

    private String payload;

    @TableField("reported_at")
    private Instant reportedAt;

    public String getGatewaySn() {
        return gatewaySn;
    }

    public void setGatewaySn(String gatewaySn) {
        this.gatewaySn = gatewaySn;
    }

    public String getIcao() {
        return icao;
    }

    public void setIcao(String icao) {
        this.icao = icao;
    }

    public Integer getWarningLevel() {
        return warningLevel;
    }

    public void setWarningLevel(Integer warningLevel) {
        this.warningLevel = warningLevel;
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

    public Integer getAltitude() {
        return altitude;
    }

    public void setAltitude(Integer altitude) {
        this.altitude = altitude;
    }

    public Integer getAltitudeType() {
        return altitudeType;
    }

    public void setAltitudeType(Integer altitudeType) {
        this.altitudeType = altitudeType;
    }

    public Double getHeading() {
        return heading;
    }

    public void setHeading(Double heading) {
        this.heading = heading;
    }

    public Integer getRelativeAltitude() {
        return relativeAltitude;
    }

    public void setRelativeAltitude(Integer relativeAltitude) {
        this.relativeAltitude = relativeAltitude;
    }

    public Integer getVertTrend() {
        return vertTrend;
    }

    public void setVertTrend(Integer vertTrend) {
        this.vertTrend = vertTrend;
    }

    public Integer getDistance() {
        return distance;
    }

    public void setDistance(Integer distance) {
        this.distance = distance;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public Instant getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(Instant reportedAt) {
        this.reportedAt = reportedAt;
    }
}
