package com.smartpatrol.profile.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.profile.domain.ProfileMessageRead;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProfileMessageReadMapper extends BaseMapper<ProfileMessageRead> {
}
