package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.DeviceAsset;
import java.time.Instant;

public class DeviceAssetDtos {
    public record DeviceAssetResponse(
        Long id,
        String gatewaySn,
        String deviceSn,
        String deviceRole,
        String domain,
        Integer productType,
        Integer productSubType,
        String channelIndex,
        String thingVersion,
        String deviceSecret,
        String nonce,
        Instant lastSeenAt
    ) {
        public static DeviceAssetResponse from(DeviceAsset asset) {
            return new DeviceAssetResponse(
                asset.getId(),
                asset.getGatewaySn(),
                asset.getDeviceSn(),
                asset.getDeviceRole(),
                asset.getDomain(),
                asset.getProductType(),
                asset.getProductSubType(),
                asset.getChannelIndex(),
                asset.getThingVersion(),
                asset.getDeviceSecret(),
                asset.getNonce(),
                asset.getLastSeenAt()
            );
        }
    }
}
