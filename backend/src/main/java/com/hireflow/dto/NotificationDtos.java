package com.hireflow.dto;

import com.hireflow.domain.NotificationType;
import java.time.Instant;

public final class NotificationDtos {

    private NotificationDtos() { }

    public record NotificationResponse(Long id, NotificationType type, String title, String message, String link,
                                       String referenceType, Long referenceId, boolean read, Instant createdAt) { }

    public record UnreadCount(long count) { }

    public record ReadAllResponse(int updated) { }
}
