package com.smartpatrol.personnel.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum PilotAssignmentStatus implements IEnum<String> {
    ASSIGNED,
    COMPLETED,
    CANCELLED;

    @Override
    public String getValue() {
        return name();
    }
}
