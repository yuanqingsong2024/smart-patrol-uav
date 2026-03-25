package com.smartpatrol.dock.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartpatrol.dock.api.MultiDockDtos;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.infrastructure.TaskMapper;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MultiDockServiceTest {
    @Mock
    private TaskMapper taskMapper;
    @Mock
    private TaskWebSocketBroadcaster broadcaster;

    private MultiDockService multiDockService;

    @BeforeEach
    void setUp() {
        multiDockService = new MultiDockService(taskMapper, broadcaster, 2);
    }

    @Test
    void assignDockShouldRejectUnknownDockBecauseDefaultStateIsOffline() {
        Task task = new Task();
        task.setId(10L);
        when(taskMapper.selectById(10L)).thenReturn(task);

        ApiException exception = assertThrows(ApiException.class, () -> multiDockService.assignDock(
            new MultiDockDtos.DockAssignmentRequest(10L, 200L, null, false)
        ));

        assertEquals("Dock is not online", exception.getMessage());
        verify(broadcaster, never()).broadcast(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void updateDockStatusShouldAllowAssignmentAfterRealHeartbeat() {
        Task task = new Task();
        task.setId(11L);
        when(taskMapper.selectById(11L)).thenReturn(task);
        multiDockService.updateDockStatus(201L, "Dock-201", "ONLINE", 0, Instant.now());

        MultiDockDtos.DockAssignmentResponse response = multiDockService.assignDock(
            new MultiDockDtos.DockAssignmentRequest(11L, 201L, null, false)
        );

        assertEquals(11L, response.taskId());
        assertEquals(201L, response.dockId());
        assertEquals("ASSIGNED", response.status());
        verify(broadcaster).broadcast(org.mockito.ArgumentMatchers.eq("dock.assign"), org.mockito.ArgumentMatchers.anyMap());
    }
}
