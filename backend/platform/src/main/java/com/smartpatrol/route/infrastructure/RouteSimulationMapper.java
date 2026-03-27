package com.smartpatrol.route.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.route.domain.RouteSimulation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RouteSimulationMapper extends BaseMapper<RouteSimulation> {
}
