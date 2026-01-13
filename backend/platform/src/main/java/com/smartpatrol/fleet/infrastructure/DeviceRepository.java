package com.smartpatrol.fleet.infrastructure;

import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DeviceRepository extends JpaRepository<Device, Long> {
    long countByStatus(DeviceStatus status);
}
