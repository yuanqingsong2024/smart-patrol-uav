package com.smartpatrol.mqtt.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.mqtt.domain.MqttLogFile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MqttLogFileMapper extends BaseMapper<MqttLogFile> {
}
