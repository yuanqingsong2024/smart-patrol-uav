package com.smartpatrol.personnel.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.personnel.domain.Pilot;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PilotMapper extends BaseMapper<Pilot> {
}
