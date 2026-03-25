package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttDebugSession;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttDebugSessionMapper extends BaseMapper<MqttDebugSession> {
}
