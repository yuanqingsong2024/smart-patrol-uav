package com.smartpatrol.system.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum ProjectStatus implements IEnum<String> {
    ACTIVE,
    INACTIVE;

    @Override
    public String getValue() {
        return name();
    }
}
