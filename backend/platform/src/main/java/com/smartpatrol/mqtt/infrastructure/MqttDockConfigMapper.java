package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttDockConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttDockConfigMapper extends BaseMapper<MqttDockConfig> {
}
