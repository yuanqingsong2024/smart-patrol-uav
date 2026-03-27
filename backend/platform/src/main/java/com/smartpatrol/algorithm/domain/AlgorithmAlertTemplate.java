package com.smartpatrol.algorithm.domain;

import com.baomidou.mybatisplus.annotation.TableName;
import com.smartpatrol.shared.domain.BaseEntity;

@TableName("algorithm_alert_template")
public class AlgorithmAlertTemplate extends BaseEntity {
    private String code;

    private String name;

    private String level;

    private String reason;

    private String status;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
