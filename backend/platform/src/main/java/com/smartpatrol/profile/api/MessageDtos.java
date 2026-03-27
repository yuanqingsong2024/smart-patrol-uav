package com.smartpatrol.profile.api;

import com.smartpatrol.profile.domain.ProfileMessage;
import java.time.Instant;

public class MessageDtos {
    public record MessageResponse(
        Long id,
        Long messageId,
        String title,
        String content,
        String status,
        Instant createdAt
    ) {
        public static MessageResponse from(ProfileMessage message, String status) {
            return new MessageResponse(
                message.getId(),
                message.getId(),
                message.getTitle(),
                message.getContent(),
                status,
                message.getCreatedAt()
            );
        }
    }
}
