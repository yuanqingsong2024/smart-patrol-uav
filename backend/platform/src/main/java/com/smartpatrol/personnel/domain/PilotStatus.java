package com.smartpatrol.personnel.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum PilotStatus implements IEnum<String> {
    AVAILABLE,
    ASSIGNED,
    UNAVAILABLE;

    @Override
    public String getValue() {
        return name();
    }
}
