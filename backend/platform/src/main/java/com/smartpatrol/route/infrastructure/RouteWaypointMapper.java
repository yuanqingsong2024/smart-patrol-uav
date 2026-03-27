package com.smartpatrol.route.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.route.domain.RouteWaypoint;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RouteWaypointMapper extends BaseMapper<RouteWaypoint> {
}
