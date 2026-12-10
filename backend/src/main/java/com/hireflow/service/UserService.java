package com.hireflow.service;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.dto.AuthDtos.UserResponse;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.UserDtos.*;
import com.hireflow.security.UserPrincipal;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface UserService {
    PageResponse<UserResponse> list(String q, RoleName role, Boolean enabled, AccountStatus status, Pageable pageable);
    UserResponse create(UserCreateRequest request);
    UserResponse update(UserPrincipal actor, Long id, UserUpdateRequest request);
    UserResponse changeStatus(UserPrincipal actor, Long id, AccountStatus targetStatus);
    void resetPassword(Long id, ResetPasswordRequest request);
    List<UserLookup> lookup(RoleName role);
}
