package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttPropertyCommand;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttPropertyCommandMapper extends BaseMapper<MqttPropertyCommand> {
}
