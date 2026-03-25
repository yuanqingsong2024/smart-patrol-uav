package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttFlightAreaFile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttFlightAreaFileMapper extends BaseMapper<MqttFlightAreaFile> {
}
