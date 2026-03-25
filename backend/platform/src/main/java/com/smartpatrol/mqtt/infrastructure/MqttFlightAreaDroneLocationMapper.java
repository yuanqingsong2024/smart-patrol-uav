package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttFlightAreaDroneLocation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttFlightAreaDroneLocationMapper extends BaseMapper<MqttFlightAreaDroneLocation> {
}
