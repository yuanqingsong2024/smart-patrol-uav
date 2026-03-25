package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttAirsenseEvent;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttAirsenseEventMapper extends BaseMapper<MqttAirsenseEvent> {
}
