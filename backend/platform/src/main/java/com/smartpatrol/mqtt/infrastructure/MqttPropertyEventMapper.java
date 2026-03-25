package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttPropertyEvent;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttPropertyEventMapper extends BaseMapper<MqttPropertyEvent> {
}
