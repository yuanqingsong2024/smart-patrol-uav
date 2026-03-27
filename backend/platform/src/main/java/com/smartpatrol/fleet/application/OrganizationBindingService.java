package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.fleet.api.OrganizationBindingDtos;
import com.smartpatrol.fleet.domain.DeviceBindingCode;
import com.smartpatrol.fleet.domain.DeviceOrganizationBinding;
import com.smartpatrol.fleet.infrastructure.DeviceBindingCodeMapper;
import com.smartpatrol.fleet.infrastructure.DeviceOrganizationBindingMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationBindingService {
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_USED = "USED";
    private static final String STATUS_EXPIRED = "EXPIRED";

    private final DeviceBindingCodeMapper codeMapper;
    private final DeviceOrganizationBindingMapper bindingMapper;
    private final long defaultCodeTtlSeconds;

    public OrganizationBindingService(
        DeviceBindingCodeMapper codeMapper,
        DeviceOrganizationBindingMapper bindingMapper,
        @Value("${device.binding-code.ttl-seconds:600}") long defaultCodeTtlSeconds
    ) {
        this.codeMapper = codeMapper;
        this.bindingMapper = bindingMapper;
        this.defaultCodeTtlSeconds = Math.max(defaultCodeTtlSeconds, 60);
    }

    @Transactional
    public DeviceBindingCode generateCode(OrganizationBindingDtos.GenerateCodeRequest request) {
        if (request == null || request.deviceSn() == null || request.deviceSn().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "deviceSn required", null);
        }
        long ttl = request.ttlSeconds() == null ? defaultCodeTtlSeconds : Math.max(request.ttlSeconds(), 60);
        Instant expiresAt = Instant.now().plusSeconds(ttl);
        DeviceBindingCode code = new DeviceBindingCode();
        code.setDeviceSn(request.deviceSn().trim());
        code.setBindingCode(generateCodeValue());
        code.setStatus(STATUS_ACTIVE);
        code.setExpiresAt(expiresAt);
        codeMapper.insert(code);
        return code;
    }

    public List<DeviceBindingCode> listCodes(String deviceSn, String status, Integer limit) {
        int size = limit == null ? 100 : Math.min(Math.max(limit, 1), 200);
        Page<DeviceBindingCode> page = new Page<>(1, size);
        LambdaQueryWrapper<DeviceBindingCode> wrapper = new LambdaQueryWrapper<>();
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(DeviceBindingCode::getDeviceSn, deviceSn.trim());
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(DeviceBindingCode::getStatus, status.trim().toUpperCase());
        }
        wrapper.orderByDesc(DeviceBindingCode::getCreatedAt);
        codeMapper.selectPage(page, wrapper);
        List<DeviceBindingCode> records = page.getRecords();
        expireIfNeeded(records);
        return records;
    }

    public List<DeviceOrganizationBinding> listBindings(String deviceSn, String organizationId, String gatewaySn) {
        LambdaQueryWrapper<DeviceOrganizationBinding> wrapper = new LambdaQueryWrapper<>();
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(DeviceOrganizationBinding::getDeviceSn, deviceSn.trim());
        }
        if (organizationId != null && !organizationId.isBlank()) {
            wrapper.eq(DeviceOrganizationBinding::getOrganizationId, organizationId.trim());
        }
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(DeviceOrganizationBinding::getGatewaySn, gatewaySn.trim());
        }
        wrapper.orderByDesc(DeviceOrganizationBinding::getLastReportedAt)
            .orderByDesc(DeviceOrganizationBinding::getCreatedAt);
        return bindingMapper.selectList(wrapper);
    }

    @Transactional
    public void upsertBinding(OrganizationBindingDtos.BindingStatusItem item, String gatewaySn, Instant reportedAt) {
        if (item == null || item.sn() == null || item.sn().isBlank()) {
            return;
        }
        DeviceOrganizationBinding existing = bindingMapper.selectOne(
            new LambdaQueryWrapper<DeviceOrganizationBinding>()
                .eq(DeviceOrganizationBinding::getDeviceSn, item.sn())
                .eq(DeviceOrganizationBinding::getOrganizationId, item.organizationId())
                .last("limit 1")
        );
        if (existing == null) {
            existing = new DeviceOrganizationBinding();
            existing.setDeviceSn(item.sn());
            existing.setOrganizationId(item.organizationId());
        }
        existing.setGatewaySn(gatewaySn);
        existing.setOrganizationName(item.organizationName());
        existing.setDeviceCallsign(item.deviceCallsign());
        existing.setBound(item.isDeviceBindOrganization());
        existing.setLastReportedAt(reportedAt);
        if (existing.getId() == null) {
            bindingMapper.insert(existing);
        } else {
            bindingMapper.updateById(existing);
        }
    }

    @Transactional
    public void markCodeUsed(String deviceSn, String bindingCode) {
        if (deviceSn == null || deviceSn.isBlank() || bindingCode == null || bindingCode.isBlank()) {
            return;
        }
        DeviceBindingCode code = codeMapper.selectOne(
            new LambdaQueryWrapper<DeviceBindingCode>()
                .eq(DeviceBindingCode::getDeviceSn, deviceSn)
                .eq(DeviceBindingCode::getBindingCode, bindingCode)
                .last("limit 1")
        );
        if (code == null) {
            return;
        }
        code.setStatus(STATUS_USED);
        codeMapper.updateById(code);
    }

    private void expireIfNeeded(List<DeviceBindingCode> codes) {
        Instant now = Instant.now();
        List<DeviceBindingCode> expired = codes.stream()
            .filter(code -> code.getExpiresAt() != null && now.isAfter(code.getExpiresAt()))
            .filter(code -> STATUS_ACTIVE.equals(code.getStatus()))
            .collect(Collectors.toList());
        if (expired.isEmpty()) {
            return;
        }
        for (DeviceBindingCode code : expired) {
            code.setStatus(STATUS_EXPIRED);
            codeMapper.updateById(code);
        }
    }

    private String generateCodeValue() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}
