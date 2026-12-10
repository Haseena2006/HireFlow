package com.hireflow.web;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.dto.AuthDtos.UserResponse;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.UserDtos.*;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.UserService;
import com.hireflow.util.PageUtil;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private static final Set<String> SORT_FIELDS = Set.of("createdAt", "fullName", "email");

    private final UserService userService;

    @GetMapping
    @PreAuthorize(Roles.ADMIN)
    public PageResponse<UserResponse> list(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) RoleName role,
                                           @RequestParam(required = false) Boolean enabled,
                                           @RequestParam(required = false) AccountStatus status,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) String sort) {
        return userService.list(q, role, enabled, status,
                PageUtil.of(page, size, sort, SORT_FIELDS, "createdAt", Sort.Direction.DESC));
    }

    @PostMapping
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.ADMIN)
    public UserResponse update(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id,
                               @Valid @RequestBody UserUpdateRequest request) {
        return userService.update(actor, id, request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize(Roles.ADMIN)
    public UserResponse approve(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return userService.changeStatus(actor, id, AccountStatus.APPROVED);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize(Roles.ADMIN)
    public UserResponse reject(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return userService.changeStatus(actor, id, AccountStatus.REJECTED);
    }

    @PostMapping("/{id}/enable")
    @PreAuthorize(Roles.ADMIN)
    public UserResponse enable(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return userService.changeStatus(actor, id, AccountStatus.APPROVED);
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize(Roles.ADMIN)
    public UserResponse disable(@AuthenticationPrincipal UserPrincipal actor, @PathVariable Long id) {
        return userService.changeStatus(actor, id, AccountStatus.DISABLED);
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize(Roles.ADMIN)
    public ResponseEntity<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/lookup")
    @PreAuthorize(Roles.STAFF)
    public List<UserLookup> lookup(@RequestParam(required = false) RoleName role) {
        return userService.lookup(role);
    }
}
