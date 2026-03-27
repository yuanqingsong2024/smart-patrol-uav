package com.smartpatrol.profile.api;

import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.profile.application.MessageService;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/messages")
public class MessageController {
    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(required = false) Long page,
        @RequestParam(required = false) Long size,
        @RequestParam(required = false) String status
    ) {
        String userId = StpUtil.getLoginIdAsString();
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<MessageDtos.MessageResponse> response = PageResponse.from(
                messageService.page(userId, p, s, status)
            );
            return ApiResponse.ok(response);
        }
        List<MessageDtos.MessageResponse> messages = messageService.list(userId, status);
        return ApiResponse.ok(messages);
    }

    @GetMapping("/{id}")
    public ApiResponse<MessageDtos.MessageResponse> get(@PathVariable Long id) {
        String userId = StpUtil.getLoginIdAsString();
        return ApiResponse.ok(messageService.get(userId, id));
    }

    @PostMapping("/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable Long id) {
        String userId = StpUtil.getLoginIdAsString();
        messageService.markRead(userId, id);
        return ApiResponse.ok(null);
    }
}
