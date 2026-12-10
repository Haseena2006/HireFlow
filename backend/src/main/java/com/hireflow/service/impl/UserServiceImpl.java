package com.hireflow.service.impl;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.dto.AuthDtos.UserResponse;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.UserDtos.*;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.RoleRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.UserService;
import com.hireflow.util.SpecUtil;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String q, RoleName role, Boolean enabled, AccountStatus status,
                                           Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (SpecUtil.hasText(q)) {
                String like = SpecUtil.contains(q);
                ps.add(cb.or(cb.like(cb.lower(root.get("fullName")), like, SpecUtil.ESCAPE),
                        cb.like(cb.lower(root.get("email")), like, SpecUtil.ESCAPE)));
            }
            if (role != null) {
                ps.add(cb.equal(root.get("role").get("name"), role));
            }
            if (enabled != null) {
                ps.add(cb.equal(root.get("enabled"), enabled));
            }
            if (status != null) {
                ps.add(cb.equal(root.get("status"), status));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(userRepository.findAll(spec, pageable).map(mapper::user));
    }

    @Override
    @Transactional
    public UserResponse create(UserCreateRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        AccountStatus targetStatus = request.status() != null
                ? request.status()
                : ((request.enabled() == null || request.enabled()) ? AccountStatus.APPROVED : AccountStatus.DISABLED);
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(roleRepository.findByName(request.role()).orElseThrow());
        applyStatus(user, targetStatus);
        return mapper.user(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse update(UserPrincipal actor, Long id, UserUpdateRequest request) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        AccountStatus targetStatus = request.status() != null
                ? request.status()
                : (request.enabled() ? AccountStatus.APPROVED : AccountStatus.DISABLED);
        boolean targetEnabled = targetStatus == AccountStatus.APPROVED;
        boolean roleChanged = user.getRoleName() != request.role();
        boolean disabling = user.isEnabled() && !targetEnabled;
        if (user.getId().equals(actor.getId()) && (roleChanged || !targetEnabled)) {
            throw new BadRequestException("You cannot change your own role or disable your own account");
        }
        user.setFullName(request.fullName().trim());
        if (roleChanged) {
            user.setRole(roleRepository.findByName(request.role()).orElseThrow());
        }
        applyStatus(user, targetStatus);
        if (roleChanged || disabling) {
            user.setTokenVersion(user.getTokenVersion() + 1); // force re-authentication
        }
        return mapper.user(user);
    }

    @Override
    @Transactional
    public UserResponse changeStatus(UserPrincipal actor, Long id, AccountStatus targetStatus) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        boolean targetEnabled = targetStatus == AccountStatus.APPROVED;
        if (user.getId().equals(actor.getId()) && !targetEnabled) {
            throw new BadRequestException("You cannot disable or reject your own account");
        }
        if (targetStatus == AccountStatus.REJECTED && user.getStatus() == AccountStatus.APPROVED) {
            throw new BadRequestException("Approved accounts cannot be rejected; disable the account instead");
        }
        boolean revokingAccess = user.isEnabled() && !targetEnabled;
        applyStatus(user, targetStatus);
        if (revokingAccess) {
            user.setTokenVersion(user.getTokenVersion() + 1);
        }
        return mapper.user(user);
    }

    private void applyStatus(User user, AccountStatus targetStatus) {
        user.setStatus(targetStatus);
        user.setEnabled(targetStatus == AccountStatus.APPROVED);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, ResetPasswordRequest request) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserLookup> lookup(RoleName role) {
        List<User> users = role == null
                ? userRepository.findByEnabledTrueOrderByFullNameAsc()
                : userRepository.findByRole_NameAndEnabledTrueOrderByFullNameAsc(role);
        return users.stream()
                .map(u -> new UserLookup(u.getId(), u.getFullName(), u.getEmail(), u.getRoleName())).toList();
    }
}
