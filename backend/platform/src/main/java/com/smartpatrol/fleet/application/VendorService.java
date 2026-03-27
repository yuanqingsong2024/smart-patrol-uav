package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.api.VendorDtos;
import com.smartpatrol.fleet.domain.Vendor;
import com.smartpatrol.fleet.domain.VendorStatus;
import com.smartpatrol.fleet.infrastructure.VendorMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class VendorService {
    private final VendorMapper vendorMapper;

    public VendorService(VendorMapper vendorMapper) {
        this.vendorMapper = vendorMapper;
    }

    public List<Vendor> list(String status, String keyword) {
        LambdaQueryWrapper<Vendor> wrapper = buildWrapper(status, keyword);
        return vendorMapper.selectList(wrapper);
    }

    public Vendor get(Long id) {
        Vendor vendor = vendorMapper.selectById(id);
        if (vendor == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Vendor not found", String.valueOf(id));
        }
        return vendor;
    }

    public Vendor create(VendorDtos.CreateVendorRequest request) {
        Vendor vendor = new Vendor();
        vendor.setName(request.name());
        vendor.setCode(request.code());
        vendor.setStatus(request.status() == null ? VendorStatus.ACTIVE : request.status());
        vendor.setContact(request.contact());
        vendor.setPhone(request.phone());
        vendor.setDescription(request.description());
        vendorMapper.insert(vendor);
        return vendor;
    }

    public Vendor update(Long id, VendorDtos.UpdateVendorRequest request) {
        Vendor vendor = get(id);
        if (request.name() != null) {
            vendor.setName(request.name());
        }
        if (request.code() != null) {
            vendor.setCode(request.code());
        }
        if (request.status() != null) {
            vendor.setStatus(request.status());
        }
        if (request.contact() != null) {
            vendor.setContact(request.contact());
        }
        if (request.phone() != null) {
            vendor.setPhone(request.phone());
        }
        if (request.description() != null) {
            vendor.setDescription(request.description());
        }
        vendorMapper.updateById(vendor);
        return vendor;
    }

    public void delete(Long id) {
        get(id);
        vendorMapper.deleteById(id);
    }

    private LambdaQueryWrapper<Vendor> buildWrapper(String status, String keyword) {
        LambdaQueryWrapper<Vendor> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            try {
                wrapper.eq(Vendor::getStatus, VendorStatus.valueOf(status));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid vendor status", status);
            }
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Vendor::getName, keyword)
                .or()
                .like(Vendor::getCode, keyword));
        }
        wrapper.orderByDesc(Vendor::getCreatedAt);
        return wrapper;
    }
}
