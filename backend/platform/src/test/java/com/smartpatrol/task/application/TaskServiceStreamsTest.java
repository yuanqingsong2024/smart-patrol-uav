package com.smartpatrol.task.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.infrastructure.DeviceAssetMapper;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.live.api.LiveDtos;
import com.smartpatrol.live.application.LiveService;
import com.smartpatrol.mqtt.infrastructure.MqttFlightAreaDroneLocationMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlightAreaFileMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlysafeLicenseMapper;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskStatus;
import com.smartpatrol.task.infrastructure.StreamHeartbeatMapper;
import com.smartpatrol.task.infrastructure.TaskAiEventMapper;
import com.smartpatrol.task.infrastructure.TaskCommandAuditMapper;
import com.smartpatrol.task.infrastructure.TaskMapper;
import com.smartpatrol.task.infrastructure.TaskStatusAuditMapper;
import com.smartpatrol.task.infrastructure.TaskStatusReportMapper;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskServiceStreamsTest {
    @Mock
    private TaskMapper taskMapper;
    @Mock
    private TaskCommandAuditMapper commandAuditMapper;
    @Mock
    private StreamHeartbeatMapper streamHeartbeatMapper;
    @Mock
    private TaskAiEventMapper taskAiEventMapper;
    @Mock
    private TaskStatusReportMapper taskStatusReportMapper;
    @Mock
    private TaskStatusAuditMapper taskStatusAuditMapper;
    @Mock
    private DeviceMapper deviceMapper;
    @Mock
    private DeviceAssetMapper deviceAssetMapper;
    @Mock
    private MqttFlysafeLicenseMapper flysafeLicenseMapper;
    @Mock
    private MqttFlightAreaFileMapper flightAreaFileMapper;
    @Mock
    private MqttFlightAreaDroneLocationMapper flightAreaDroneLocationMapper;
    @Mock
    private TaskWebSocketBroadcaster broadcaster;
    @Mock
    private LiveService liveService;

    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskService(
            taskMapper,
            commandAuditMapper,
            streamHeartbeatMapper,
            taskAiEventMapper,
            taskStatusReportMapper,
            taskStatusAuditMapper,
            deviceMapper,
            deviceAssetMapper,
            flysafeLicenseMapper,
            flightAreaFileMapper,
            flightAreaDroneLocationMapper,
            broadcaster,
            liveService,
            "",
            "",
            600,
            2,
            20,
            300,
            0.95,
            0.05,
            false,
            true,
            false,
            true,
            false,
            300
        );
    }

    @Test
    void streamsShouldFallbackToLiveSessionUrlWhenStreamBaseUrlMissing() {
        Task task = runningTask();
        when(taskMapper.selectById(1L)).thenReturn(task);
        when(streamHeartbeatMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(liveService.list(null, 1L, 9L)).thenReturn(List.of(
            new LiveDtos.LiveSessionResponse(
                "session-airport",
                "airport",
                "dock-01",
                1L,
                9L,
                "hls",
                "HD",
                "main",
                "1920x1080",
                4000,
                30,
                "wide",
                "ACTIVE",
                "http://localhost:8080/live/airport.m3u8",
                Instant.now().plusSeconds(600),
                Instant.now(),
                120
            )
        ));

        var streams = taskService.streams(1L);

        assertEquals(2, streams.size());
        assertEquals("http://localhost:8080/live/airport.m3u8", streams.get(0).url());
        assertNull(streams.get(1).url());
    }

    @Test
    void streamsShouldPreferSignedUrlWhenStreamBaseUrlConfigured() {
        Task task = runningTask();
        when(taskMapper.selectById(1L)).thenReturn(task);
        when(streamHeartbeatMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        TaskService configuredTaskService = new TaskService(
            taskMapper,
            commandAuditMapper,
            streamHeartbeatMapper,
            taskAiEventMapper,
            taskStatusReportMapper,
            taskStatusAuditMapper,
            deviceMapper,
            deviceAssetMapper,
            flysafeLicenseMapper,
            flightAreaFileMapper,
            flightAreaDroneLocationMapper,
            broadcaster,
            liveService,
            "http://stream.example.com",
            "",
            600,
            2,
            20,
            300,
            0.95,
            0.05,
            false,
            true,
            false,
            true,
            false,
            300
        );

        var streams = configuredTaskService.streams(1L);

        assertEquals(2, streams.size());
        assertEquals("http://stream.example.com/live/airport?taskId=1&expires=", streams.get(0).url().substring(0, 56));
        assertEquals("http://stream.example.com/live/uav?taskId=1&expires=", streams.get(1).url().substring(0, 52));
    }

    private Task runningTask() {
        Task task = new Task();
        task.setId(1L);
        task.setName("巡检任务");
        task.setStatus(TaskStatus.RUNNING);
        task.setDeviceId(9L);
        return task;
    }
}
