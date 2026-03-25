package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttFileUploadLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttFileUploadLogMapper extends BaseMapper<MqttFileUploadLog> {
}
