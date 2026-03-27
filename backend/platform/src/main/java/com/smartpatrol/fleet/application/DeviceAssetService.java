package com.smartpatrol.fleet.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.fleet.domain.DeviceAsset;
import com.smartpatrol.fleet.infrastructure.DeviceAssetMapper;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeviceAssetService {
    private final DeviceAssetMapper assetMapper;

    public DeviceAssetService(DeviceAssetMapper assetMapper) {
        this.assetMapper = assetMapper;
    }

    public List<DeviceAsset> list(String gatewaySn, String deviceSn, String role) {
        LambdaQueryWrapper<DeviceAsset> wrapper = new LambdaQueryWrapper<>();
        if (gatewaySn != null && !gatewaySn.isBlank()) {
            wrapper.eq(DeviceAsset::getGatewaySn, gatewaySn);
        }
        if (deviceSn != null && !deviceSn.isBlank()) {
            wrapper.eq(DeviceAsset::getDeviceSn, deviceSn);
        }
        if (role != null && !role.isBlank()) {
            wrapper.eq(DeviceAsset::getDeviceRole, role.toUpperCase());
        }
        wrapper.orderByDesc(DeviceAsset::getLastSeenAt).orderByDesc(DeviceAsset::getCreatedAt);
        return assetMapper.selectList(wrapper);
    }

    @Transactional
    public void upsert(DeviceAsset asset) {
        if (asset == null || asset.getGatewaySn() == null || asset.getDeviceSn() == null) {
            return;
        }
        DeviceAsset existing = assetMapper.selectOne(
            new LambdaQueryWrapper<DeviceAsset>()
                .eq(DeviceAsset::getGatewaySn, asset.getGatewaySn())
                .eq(DeviceAsset::getDeviceSn, asset.getDeviceSn())
                .last("limit 1")
        );
        if (existing == null) {
            assetMapper.insert(asset);
            return;
        }
        asset.setId(existing.getId());
        assetMapper.updateById(merge(existing, asset));
    }

    private DeviceAsset merge(DeviceAsset existing, DeviceAsset incoming) {
        if (incoming.getDeviceRole() != null) {
            existing.setDeviceRole(incoming.getDeviceRole());
        }
        if (incoming.getDomain() != null) {
            existing.setDomain(incoming.getDomain());
        }
        if (incoming.getProductType() != null) {
            existing.setProductType(incoming.getProductType());
        }
        if (incoming.getProductSubType() != null) {
            existing.setProductSubType(incoming.getProductSubType());
        }
        if (incoming.getChannelIndex() != null) {
            existing.setChannelIndex(incoming.getChannelIndex());
        }
        if (incoming.getThingVersion() != null) {
            existing.setThingVersion(incoming.getThingVersion());
        }
        if (incoming.getDeviceSecret() != null) {
            existing.setDeviceSecret(incoming.getDeviceSecret());
        }
        if (incoming.getNonce() != null) {
            existing.setNonce(incoming.getNonce());
        }
        if (incoming.getLastSeenAt() != null) {
            existing.setLastSeenAt(incoming.getLastSeenAt());
        }
        return existing;
    }
}
