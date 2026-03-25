package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttRcSnapshot;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttRcSnapshotMapper extends BaseMapper<MqttRcSnapshot> {
}
