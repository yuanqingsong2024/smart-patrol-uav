package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.api.DockDtos;
import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.fleet.domain.DockStatus;
import com.smartpatrol.fleet.infrastructure.DockMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DockService {
    private final DockMapper dockMapper;

    public DockService(DockMapper dockMapper) {
        this.dockMapper = dockMapper;
    }

    public List<DockSite> list(String status, String keyword) {
        LambdaQueryWrapper<DockSite> wrapper = buildWrapper(status, keyword);
        return dockMapper.selectList(wrapper);
    }

    public DockSite get(Long id) {
        DockSite dock = dockMapper.selectById(id);
        if (dock == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Dock not found", String.valueOf(id));
        }
        return dock;
    }

    public DockSite create(DockDtos.CreateDockRequest request) {
        DockSite dock = new DockSite();
        dock.setName(request.name());
        dock.setCode(request.code());
        dock.setStatus(request.status() == null ? DockStatus.OFFLINE : request.status());
        dock.setVendorId(request.vendorId());
        dock.setLocation(request.location());
        dock.setDescription(request.description());
        dockMapper.insert(dock);
        return dock;
    }

    public DockSite update(Long id, DockDtos.UpdateDockRequest request) {
        DockSite dock = get(id);
        if (request.name() != null) {
            dock.setName(request.name());
        }
        if (request.code() != null) {
            dock.setCode(request.code());
        }
        if (request.status() != null) {
            dock.setStatus(request.status());
        }
        if (request.vendorId() != null) {
            dock.setVendorId(request.vendorId());
        }
        if (request.location() != null) {
            dock.setLocation(request.location());
        }
        if (request.description() != null) {
            dock.setDescription(request.description());
        }
        dockMapper.updateById(dock);
        return dock;
    }

    public DockSite sync(DockDtos.DockSyncRequest request) {
        if (request == null || request.code() == null || request.code().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Dock code required", null);
        }
        DockSite dock = dockMapper.selectOne(
            new LambdaQueryWrapper<DockSite>()
                .eq(DockSite::getCode, request.code())
                .last("limit 1")
        );
        if (dock == null) {
            dock = new DockSite();
            dock.setCode(request.code());
        }
        if (request.name() != null) {
            dock.setName(request.name());
        }
        if (request.status() != null) {
            dock.setStatus(request.status());
        }
        if (request.vendorId() != null) {
            dock.setVendorId(request.vendorId());
        }
        if (request.location() != null) {
            dock.setLocation(request.location());
        }
        if (request.description() != null) {
            dock.setDescription(request.description());
        }
        if (dock.getId() == null) {
            dockMapper.insert(dock);
        } else {
            dockMapper.updateById(dock);
        }
        return dock;
    }

    public void delete(Long id) {
        get(id);
        dockMapper.deleteById(id);
    }

    private LambdaQueryWrapper<DockSite> buildWrapper(String status, String keyword) {
        LambdaQueryWrapper<DockSite> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            try {
                wrapper.eq(DockSite::getStatus, DockStatus.valueOf(status));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid dock status", status);
            }
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(DockSite::getName, keyword)
                .or()
                .like(DockSite::getCode, keyword));
        }
        wrapper.orderByDesc(DockSite::getCreatedAt);
        return wrapper;
    }
}
