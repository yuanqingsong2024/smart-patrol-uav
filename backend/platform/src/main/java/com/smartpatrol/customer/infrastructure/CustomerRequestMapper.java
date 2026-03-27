package com.smartpatrol.customer.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.customer.domain.CustomerRequest;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CustomerRequestMapper extends BaseMapper<CustomerRequest> {
}
