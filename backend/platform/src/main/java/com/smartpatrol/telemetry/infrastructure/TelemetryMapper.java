package com.smartpatrol.telemetry.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.telemetry.domain.TelemetryRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TelemetryMapper extends BaseMapper<TelemetryRecord> {
}
