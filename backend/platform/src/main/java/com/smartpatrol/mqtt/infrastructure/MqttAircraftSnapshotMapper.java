package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttAircraftSnapshot;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttAircraftSnapshotMapper extends BaseMapper<MqttAircraftSnapshot> {
}
