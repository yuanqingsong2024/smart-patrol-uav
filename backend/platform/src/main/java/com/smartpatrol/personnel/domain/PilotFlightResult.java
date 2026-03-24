package com.smartpatrol.personnel.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum PilotFlightResult implements IEnum<String> {
    COMPLETED,
    FAILED,
    CANCELED;

    @Override
    public String getValue() {
        return name();
    }
}
