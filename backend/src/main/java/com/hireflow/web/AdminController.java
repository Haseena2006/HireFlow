package com.hireflow.web;

import com.hireflow.dto.AdminDtos.AdminOverview;
import com.hireflow.dto.AuditLogDtos.AuditLogResponse;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.service.AdminService;
import com.hireflow.service.AuditLogService;
import com.hireflow.util.PageUtil;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize(Roles.ADMIN)
@RequiredArgsConstructor
public class AdminController {

    private static final Set<String> AUDIT_SORT_FIELDS = Set.of("createdAt", "action", "entityType");

    private final AdminService adminService;
    private final AuditLogService auditLogService;

    @GetMapping("/overview")
    public AdminOverview overview(@RequestParam(defaultValue = "90") int days) {
        return adminService.overview(days);
    }

    @GetMapping("/audit-logs")
    public PageResponse<AuditLogResponse> auditLogs(@RequestParam(required = false) String q,
                                                    @RequestParam(required = false) String entityType,
                                                    @RequestParam(required = false) String action,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size,
                                                    @RequestParam(required = false) String sort) {
        return auditLogService.list(q, entityType, action,
                PageUtil.of(page, size, sort, AUDIT_SORT_FIELDS, "createdAt", Sort.Direction.DESC));
    }
}
