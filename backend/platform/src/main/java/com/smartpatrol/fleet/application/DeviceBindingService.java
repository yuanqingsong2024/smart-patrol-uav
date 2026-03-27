package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.api.DeviceBindingDtos;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceBinding;
import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.fleet.infrastructure.DeviceBindingMapper;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.fleet.infrastructure.DockMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeviceBindingService {
    private static final String STATUS_BOUND = "BOUND";
    private static final String STATUS_UNBOUND = "UNBOUND";

    private final DeviceBindingMapper bindingMapper;
    private final DeviceMapper deviceMapper;
    private final DockMapper dockMapper;

    public DeviceBindingService(
        DeviceBindingMapper bindingMapper,
        DeviceMapper deviceMapper,
        DockMapper dockMapper
    ) {
        this.bindingMapper = bindingMapper;
        this.deviceMapper = deviceMapper;
        this.dockMapper = dockMapper;
    }

    public List<DeviceBinding> list(String status, Long deviceId, Long dockId) {
        LambdaQueryWrapper<DeviceBinding> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(DeviceBinding::getStatus, status.trim().toUpperCase());
        }
        if (deviceId != null) {
            wrapper.eq(DeviceBinding::getDeviceId, deviceId);
        }
        if (dockId != null) {
            wrapper.eq(DeviceBinding::getDockId, dockId);
        }
        wrapper.orderByDesc(DeviceBinding::getCreatedAt);
        return bindingMapper.selectList(wrapper);
    }

    @Transactional
    public DeviceBinding bind(DeviceBindingDtos.BindRequest request) {
        if (request == null || request.deviceId() == null || request.dockId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "deviceId and dockId required", null);
        }
        Device device = deviceMapper.selectById(request.deviceId());
        if (device == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Device not found", String.valueOf(request.deviceId()));
        }
        DockSite dock = dockMapper.selectById(request.dockId());
        if (dock == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Dock not found", String.valueOf(request.dockId()));
        }
        DeviceBinding existingByDevice = findActiveByDevice(request.deviceId());
        if (existingByDevice != null) {
            throw new ApiException(ErrorCode.CONFLICT, "Device already bound", String.valueOf(existingByDevice.getDockId()));
        }
        DeviceBinding existingByDock = findActiveByDock(request.dockId());
        if (existingByDock != null) {
            throw new ApiException(ErrorCode.CONFLICT, "Dock already bound", String.valueOf(existingByDock.getDeviceId()));
        }
        DeviceBinding binding = new DeviceBinding();
        binding.setDeviceId(request.deviceId());
        binding.setDockId(request.dockId());
        binding.setStatus(STATUS_BOUND);
        binding.setBoundAt(Instant.now());
        binding.setNote(request.note());
        bindingMapper.insert(binding);
        return binding;
    }

    @Transactional
    public DeviceBinding unbind(DeviceBindingDtos.UnbindRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Unbind request required", null);
        }
        DeviceBinding binding = null;
        if (request.bindingId() != null) {
            binding = bindingMapper.selectById(request.bindingId());
        } else if (request.deviceId() != null) {
            binding = findActiveByDevice(request.deviceId());
        } else if (request.dockId() != null) {
            binding = findActiveByDock(request.dockId());
        }
        if (binding == null || !STATUS_BOUND.equals(binding.getStatus())) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Active binding not found", null);
        }
        binding.setStatus(STATUS_UNBOUND);
        binding.setUnboundAt(Instant.now());
        if (request.note() != null) {
            binding.setNote(request.note());
        }
        bindingMapper.updateById(binding);
        return binding;
    }

    private DeviceBinding findActiveByDevice(Long deviceId) {
        return bindingMapper.selectOne(
            new LambdaQueryWrapper<DeviceBinding>()
                .eq(DeviceBinding::getDeviceId, deviceId)
                .eq(DeviceBinding::getStatus, STATUS_BOUND)
        );
    }

    private DeviceBinding findActiveByDock(Long dockId) {
        return bindingMapper.selectOne(
            new LambdaQueryWrapper<DeviceBinding>()
                .eq(DeviceBinding::getDockId, dockId)
                .eq(DeviceBinding::getStatus, STATUS_BOUND)
        );
    }
}
