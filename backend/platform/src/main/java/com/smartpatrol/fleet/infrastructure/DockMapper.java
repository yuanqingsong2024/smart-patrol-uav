package com.smartpatrol.fleet.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.fleet.domain.DockSite;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DockMapper extends BaseMapper<DockSite> {
}
