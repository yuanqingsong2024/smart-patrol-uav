package com.smartpatrol.audit.api;

import com.smartpatrol.audit.domain.LoginLog;
import com.smartpatrol.audit.domain.OperationLog;
import java.time.Instant;

public class AuditLogDtos {
    public record OperationLogResponse(
        Long id,
        String operatorId,
        String action,
        String targetId,
        String result,
        String message,
        String remoteIp,
        String userAgent,
        Instant createdAt
    ) {
        public static OperationLogResponse from(OperationLog log, String maskedIp) {
            return new OperationLogResponse(
                log.getId(),
                log.getOperatorId(),
                log.getAction(),
                log.getTargetId(),
                log.getResult(),
                log.getMessage(),
                maskedIp,
                log.getUserAgent(),
                log.getCreatedAt()
            );
        }
    }

    public record LoginLogResponse(
        Long id,
        String userId,
        String ip,
        String device,
        String result,
        String reason,
        Instant createdAt
    ) {
        public static LoginLogResponse from(LoginLog log, String maskedIp) {
            return new LoginLogResponse(
                log.getId(),
                log.getUserId(),
                maskedIp,
                log.getDevice(),
                log.getResult(),
                log.getReason(),
                log.getCreatedAt()
            );
        }
    }
}
