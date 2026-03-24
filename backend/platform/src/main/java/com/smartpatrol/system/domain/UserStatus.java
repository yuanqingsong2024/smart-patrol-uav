package com.smartpatrol.system.domain;

import com.baomidou.mybatisplus.annotation.IEnum;

public enum UserStatus implements IEnum<String> {
    ENABLED,
    DISABLED;

    @Override
    public String getValue() {
        return name();
    }
}
