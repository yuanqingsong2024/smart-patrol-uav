package com.smartpatrol.fleet.application;

import com.smartpatrol.fleet.domain.DeviceStatus;
import com.smartpatrol.fleet.infrastructure.DeviceRepository;
import org.springframework.stereotype.Service;

@Service
public class FleetService {
    private final DeviceRepository deviceRepository;

    public FleetService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    public FleetSummary getSummary() {
        long total = deviceRepository.count();
        long online = deviceRepository.countByStatus(DeviceStatus.ONLINE);
        long offline = deviceRepository.countByStatus(DeviceStatus.OFFLINE);
        return new FleetSummary(total, online, offline);
    }
}
