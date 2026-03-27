package com.smartpatrol.media.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.media.domain.MediaFingerprint;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MediaFingerprintMapper extends BaseMapper<MediaFingerprint> {
}
