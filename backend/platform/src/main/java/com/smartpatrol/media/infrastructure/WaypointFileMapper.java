package com.smartpatrol.media.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.media.domain.WaypointFile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WaypointFileMapper extends BaseMapper<WaypointFile> {
}
