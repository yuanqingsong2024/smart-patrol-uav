package com.smartpatrol.profile.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.profile.api.MessageDtos;
import com.smartpatrol.profile.domain.ProfileMessage;
import com.smartpatrol.profile.domain.ProfileMessageRead;
import com.smartpatrol.profile.infrastructure.ProfileMessageMapper;
import com.smartpatrol.profile.infrastructure.ProfileMessageReadMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final ProfileMessageMapper messageMapper;
    private final ProfileMessageReadMapper messageReadMapper;

    public MessageService(ProfileMessageMapper messageMapper, ProfileMessageReadMapper messageReadMapper) {
        this.messageMapper = messageMapper;
        this.messageReadMapper = messageReadMapper;
    }

    public com.baomidou.mybatisplus.core.metadata.IPage<MessageDtos.MessageResponse> page(
        String userId,
        long page,
        long size,
        String status
    ) {
        long resolvedPage = page <= 0 ? 1 : page;
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<ProfileMessage> pageResult = new Page<>(resolvedPage, resolvedSize);
        LambdaQueryWrapper<ProfileMessage> wrapper = buildMessageQuery(userId, status);
        if (wrapper == null) {
            return emptyPage(resolvedPage, resolvedSize);
        }
        wrapper.orderByDesc(ProfileMessage::getCreatedAt);
        messageMapper.selectPage(pageResult, wrapper);
        Set<Long> readIds = loadReadMessageIds(userId, collectIds(pageResult.getRecords()));
        return pageResult.convert(message -> MessageDtos.MessageResponse.from(message, resolveStatus(readIds, message.getId())));
    }

    public List<MessageDtos.MessageResponse> list(String userId, String status) {
        LambdaQueryWrapper<ProfileMessage> wrapper = buildMessageQuery(userId, status);
        if (wrapper == null) {
            return List.of();
        }
        wrapper.orderByDesc(ProfileMessage::getCreatedAt);
        List<ProfileMessage> messages = messageMapper.selectList(wrapper);
        Set<Long> readIds = loadReadMessageIds(userId, collectIds(messages));
        return messages.stream()
            .map(message -> MessageDtos.MessageResponse.from(message, resolveStatus(readIds, message.getId())))
            .collect(Collectors.toList());
    }

    public MessageDtos.MessageResponse get(String userId, Long messageId) {
        ProfileMessage message = messageMapper.selectById(messageId);
        if (message == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "message not found", messageId == null ? null : messageId.toString());
        }
        boolean read = hasRead(userId, messageId);
        return MessageDtos.MessageResponse.from(message, read ? "read" : "unread");
    }

    @Transactional
    public void markRead(String userId, Long messageId) {
        ProfileMessage message = messageMapper.selectById(messageId);
        if (message == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "message not found", messageId == null ? null : messageId.toString());
        }
        LambdaQueryWrapper<ProfileMessageRead> wrapper = new LambdaQueryWrapper<ProfileMessageRead>()
            .eq(ProfileMessageRead::getUserId, userId)
            .eq(ProfileMessageRead::getMessageId, messageId)
            .last("limit 1");
        ProfileMessageRead existing = messageReadMapper.selectOne(wrapper);
        if (existing == null) {
            ProfileMessageRead read = new ProfileMessageRead();
            read.setUserId(userId);
            read.setMessageId(messageId);
            read.setReadAt(Instant.now());
            messageReadMapper.insert(read);
            return;
        }
        existing.setReadAt(Instant.now());
        messageReadMapper.updateById(existing);
    }

    private LambdaQueryWrapper<ProfileMessage> buildMessageQuery(String userId, String status) {
        LambdaQueryWrapper<ProfileMessage> wrapper = new LambdaQueryWrapper<>();
        if (status == null || status.isBlank()) {
            return wrapper;
        }
        String normalized = status.trim().toLowerCase();
        if ("read".equals(normalized)) {
            Set<Long> readIds = loadReadMessageIds(userId, null);
            if (readIds.isEmpty()) {
                return null;
            }
            wrapper.in(ProfileMessage::getId, readIds);
            return wrapper;
        }
        if ("unread".equals(normalized)) {
            Set<Long> readIds = loadReadMessageIds(userId, null);
            if (!readIds.isEmpty()) {
                wrapper.notIn(ProfileMessage::getId, readIds);
            }
            return wrapper;
        }
        return wrapper;
    }

    private boolean hasRead(String userId, Long messageId) {
        if (messageId == null || userId == null || userId.isBlank()) {
            return false;
        }
        LambdaQueryWrapper<ProfileMessageRead> wrapper = new LambdaQueryWrapper<ProfileMessageRead>()
            .eq(ProfileMessageRead::getUserId, userId)
            .eq(ProfileMessageRead::getMessageId, messageId)
            .last("limit 1");
        return messageReadMapper.selectOne(wrapper) != null;
    }

    private Set<Long> loadReadMessageIds(String userId, Collection<Long> messageIds) {
        if (userId == null || userId.isBlank()) {
            return Set.of();
        }
        if (messageIds != null && messageIds.isEmpty()) {
            return Set.of();
        }
        LambdaQueryWrapper<ProfileMessageRead> wrapper = new LambdaQueryWrapper<ProfileMessageRead>()
            .eq(ProfileMessageRead::getUserId, userId);
        if (messageIds != null) {
            wrapper.in(ProfileMessageRead::getMessageId, messageIds);
        }
        return messageReadMapper.selectList(wrapper).stream()
            .map(ProfileMessageRead::getMessageId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());
    }

    private Set<Long> collectIds(List<ProfileMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return Set.of();
        }
        return messages.stream()
            .map(ProfileMessage::getId)
            .filter(id -> id != null)
            .collect(Collectors.toSet());
    }

    private String resolveStatus(Set<Long> readIds, Long messageId) {
        if (messageId == null) {
            return "unread";
        }
        return readIds.contains(messageId) ? "read" : "unread";
    }

    private com.baomidou.mybatisplus.core.metadata.IPage<MessageDtos.MessageResponse> emptyPage(long page, long size) {
        Page<MessageDtos.MessageResponse> empty = new Page<>(page, size);
        empty.setTotal(0);
        empty.setRecords(List.of());
        return empty;
    }
}
