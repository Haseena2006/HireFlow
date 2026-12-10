package com.hireflow.service;

import com.hireflow.domain.NotificationType;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.NotificationDtos.NotificationResponse;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    /** Stores a notification. When dedupeKey is non-null the same key is only stored once per user. */
    void notifyUser(Long userId, NotificationType type, String title, String message, String link,
                    String referenceType, Long referenceId, String dedupeKey);

    PageResponse<NotificationResponse> list(Long userId, boolean unreadOnly, Pageable pageable);
    long unreadCount(Long userId);
    void markRead(Long userId, Long notificationId);
    int markAllRead(Long userId);
}
