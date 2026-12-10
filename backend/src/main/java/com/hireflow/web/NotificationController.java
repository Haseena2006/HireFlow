package com.hireflow.web;

import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.NotificationDtos.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.NotificationService;
import com.hireflow.util.PageUtil;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public PageResponse<NotificationResponse> list(@AuthenticationPrincipal UserPrincipal user,
                                                   @RequestParam(defaultValue = "false") boolean unread,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "10") int size) {
        return notificationService.list(user.getId(), unread,
                PageUtil.of(page, size, null, Set.of("createdAt"), "createdAt", Sort.Direction.DESC));
    }

    @GetMapping("/unread-count")
    public UnreadCount unreadCount(@AuthenticationPrincipal UserPrincipal user) {
        return new UnreadCount(notificationService.unreadCount(user.getId()));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        notificationService.markRead(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    public ReadAllResponse markAllRead(@AuthenticationPrincipal UserPrincipal user) {
        return new ReadAllResponse(notificationService.markAllRead(user.getId()));
    }
}
