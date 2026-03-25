package com.smartpatrol.task.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum TaskStatus implements IEnum<String> {
    CREATED,
    RUNNING,
    SUSPENDED,
    EMERGENCY,
    COMPLETED,
    CANCELLED,
    FAILED;

    @Override
    public String getValue() {
        return name();
    }
}
