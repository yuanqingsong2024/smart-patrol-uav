package com.smartpatrol.media.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.smartpatrol.media.infrastructure.MediaAssetMapper;
import com.smartpatrol.media.infrastructure.MediaUploadSessionMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MediaServiceSummaryTest {
    @Mock
    private MediaAssetMapper assetMapper;
    @Mock
    private MediaUploadSessionMapper sessionMapper;
    @Mock
    private MediaStorageService storageService;

    private MediaService mediaService;

    @BeforeEach
    void setUp() {
        mediaService = new MediaService(
            assetMapper,
            sessionMapper,
            storageService,
            "callback-secret",
            "preview-secret",
            900,
            600,
            300
        );
    }

    @Test
    void getSummaryShouldReturnAggregatedTotalBytes() {
        when(assetMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(2L, 5L);
        when(assetMapper.selectObjs(any(QueryWrapper.class))).thenReturn(List.of(3145728L));

        MediaSummary summary = mediaService.getSummary();

        assertEquals(2L, summary.activeStreams());
        assertEquals(5L, summary.recordings());
        assertEquals(3145728L, summary.totalBytes());
    }
}
