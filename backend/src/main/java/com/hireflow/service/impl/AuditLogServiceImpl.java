package com.hireflow.service.impl;

import com.hireflow.domain.AuditLog;
import com.hireflow.dto.AuditLogDtos.AuditLogResponse;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.repository.AuditLogRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.AuditLogService;
import com.hireflow.util.SpecUtil;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @Override
    @Transactional
    public void record(UserPrincipal actor, String action, String entityType, Long entityId, String summary) {
        if (actor == null) {
            record(null, null, null, action, entityType, entityId, summary);
            return;
        }
        record(actor.getId(), actor.getUsername(), actor.getRole().name(), action, entityType, entityId, summary);
    }

    @Override
    @Transactional
    public void record(Long actorId, String actorEmail, String actorRole, String action, String entityType,
                       Long entityId, String summary) {
        AuditLog entry = new AuditLog();
        if (actorId != null) {
            entry.setActor(userRepository.getReferenceById(actorId));
        }
        entry.setActorEmail(actorEmail);
        entry.setActorRole(actorRole);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setSummary(truncate(summary == null ? action : summary, 500));
        entry.setCreatedAt(clock.instant());
        auditLogRepository.save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> list(String q, String entityType, String action, Pageable pageable) {
        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (SpecUtil.hasText(q)) {
                String like = SpecUtil.contains(q);
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("summary")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("actorEmail")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("action")), like, SpecUtil.ESCAPE)));
            }
            if (SpecUtil.hasText(entityType)) {
                ps.add(cb.equal(cb.upper(root.get("entityType")), entityType.trim().toUpperCase()));
            }
            if (SpecUtil.hasText(action)) {
                ps.add(cb.equal(cb.upper(root.get("action")), action.trim().toUpperCase()));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(auditLogRepository.findAll(spec, pageable).map(a -> new AuditLogResponse(
                a.getId(),
                a.getActor() == null ? null : a.getActor().getId(),
                a.getActorEmail(),
                a.getActorRole(),
                a.getAction(),
                a.getEntityType(),
                a.getEntityId(),
                a.getSummary(),
                a.getCreatedAt())));
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
