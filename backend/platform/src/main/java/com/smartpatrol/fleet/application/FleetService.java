package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceStatus;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import org.springframework.stereotype.Service;

@Service
public class FleetService {
    private final DeviceMapper deviceMapper;

    public FleetService(DeviceMapper deviceMapper) {
        this.deviceMapper = deviceMapper;
    }

    public FleetSummary getSummary() {
        long total = deviceMapper.selectCount(null);
        long online = deviceMapper.selectCount(
            new LambdaQueryWrapper<Device>().eq(Device::getStatus, DeviceStatus.ONLINE)
        );
        long offline = deviceMapper.selectCount(
            new LambdaQueryWrapper<Device>().eq(Device::getStatus, DeviceStatus.OFFLINE)
        );
        return new FleetSummary(total, online, offline);
    }
}
