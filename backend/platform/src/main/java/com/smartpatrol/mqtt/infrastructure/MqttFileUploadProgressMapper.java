package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttFileUploadProgress;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttFileUploadProgressMapper extends BaseMapper<MqttFileUploadProgress> {
}
