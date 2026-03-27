package com.smartpatrol.fleet.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.fleet.domain.Vendor;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface VendorMapper extends BaseMapper<Vendor> {
}
