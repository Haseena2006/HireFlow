package com.hireflow.dto;

import java.time.Instant;

public final class AuditLogDtos {

    private AuditLogDtos() { }

    public record AuditLogResponse(
            Long id,
            Long actorId,
            String actorEmail,
            String actorRole,
            String action,
            String entityType,
            Long entityId,
            String summary,
            Instant createdAt) { }
}
