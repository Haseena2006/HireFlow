package com.hireflow.service;

import com.hireflow.dto.AuditLogDtos.AuditLogResponse;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.security.UserPrincipal;
import org.springframework.data.domain.Pageable;

public interface AuditLogService {

    void record(UserPrincipal actor, String action, String entityType, Long entityId, String summary);

    void record(Long actorId, String actorEmail, String actorRole, String action, String entityType,
                Long entityId, String summary);

    PageResponse<AuditLogResponse> list(String q, String entityType, String action, Pageable pageable);
}
