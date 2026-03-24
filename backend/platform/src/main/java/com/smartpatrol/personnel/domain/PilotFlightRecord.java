package com.smartpatrol.personnel.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;
import java.time.Instant;

@TableName("personnel_pilot_flight_record")
public class PilotFlightRecord extends BaseEntity {
    @TableField("pilot_id")
    private Long pilotId;

    @TableField("task_id")
    private Long taskId;

    @TableField("device_id")
    private Long deviceId;

    @TableField("route_id")
    private Long routeId;

    @TableField("start_at")
    private Instant startAt;

    @TableField("end_at")
    private Instant endAt;

    @TableField("flight_time_minutes")
    private Integer flightTimeMinutes;

    @TableField("flight_distance_km")
    private Double flightDistanceKm;

    private PilotFlightResult result = PilotFlightResult.COMPLETED;

    public Long getPilotId() {
        return pilotId;
    }

    public void setPilotId(Long pilotId) {
        this.pilotId = pilotId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Long getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(Long deviceId) {
        this.deviceId = deviceId;
    }

    public Long getRouteId() {
        return routeId;
    }

    public void setRouteId(Long routeId) {
        this.routeId = routeId;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public void setStartAt(Instant startAt) {
        this.startAt = startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public void setEndAt(Instant endAt) {
        this.endAt = endAt;
    }

    public Integer getFlightTimeMinutes() {
        return flightTimeMinutes;
    }

    public void setFlightTimeMinutes(Integer flightTimeMinutes) {
        this.flightTimeMinutes = flightTimeMinutes;
    }

    public Double getFlightDistanceKm() {
        return flightDistanceKm;
    }

    public void setFlightDistanceKm(Double flightDistanceKm) {
        this.flightDistanceKm = flightDistanceKm;
    }

    public PilotFlightResult getResult() {
        return result;
    }

    public void setResult(PilotFlightResult result) {
        this.result = result;
    }
}
