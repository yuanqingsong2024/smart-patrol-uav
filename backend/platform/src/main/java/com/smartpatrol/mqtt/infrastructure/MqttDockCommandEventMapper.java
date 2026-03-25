package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttDockCommandEvent;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttDockCommandEventMapper extends BaseMapper<MqttDockCommandEvent> {
}
