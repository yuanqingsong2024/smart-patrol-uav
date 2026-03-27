package com.smartpatrol.media.infrastructure;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartpatrol.media.domain.MediaUploadSession;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MediaUploadSessionMapper extends BaseMapper<MediaUploadSession> {
}
