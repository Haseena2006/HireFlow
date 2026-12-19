package com.hireflow.service.impl;

import com.hireflow.config.AppProperties;
import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.Role;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.dto.AuthDtos.*;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.RoleRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.JwtService;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.AuditLogService;
import com.hireflow.service.AuthService;
import java.time.Clock;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    /** Pre-computed BCrypt hash compared against when the email is unknown, to keep timing similar. */
    private static final String DUMMY_HASH = "$2a$10$514BHxABbH7/zwhB83Qo3eb2oDx.oAz4W6.aNiPub0y7EqVwGcBWq";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final DtoMapper mapper;
    private final AppProperties props;
    private final Clock clock;
    private final AuditLogService auditLogService;

    public AuthServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder, JwtService jwtService, DtoMapper mapper,
                           AppProperties props, Clock clock) {
        this(userRepository, roleRepository, passwordEncoder, jwtService, mapper, props, clock, null);
    }

    @Autowired
    public AuthServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder, JwtService jwtService, DtoMapper mapper,
                           AppProperties props, Clock clock, AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.mapper = mapper;
        this.props = props;
        this.clock = clock;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (request.role() == RoleName.ADMIN) {
            throw new BadRequestException("Administrator accounts cannot be self-registered");
        }
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        boolean approved = props.getRegistration().isAutoApprove();
        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(roleOf(request.role()));
        user.setEnabled(approved);
        user.setStatus(approved ? AccountStatus.APPROVED : AccountStatus.PENDING);
        user = userRepository.save(user);
        if (auditLogService != null) {
            auditLogService.record(user.getId(), user.getEmail(), user.getRoleName().name(),
                    "USER_REGISTERED", "USER", user.getId(),
                    "Registered " + user.getEmail() + " (" + user.getRoleName() + ", status=" + user.getStatus() + ")");
        }
        String message = approved
                ? "Account created. You can sign in now."
                : "Account created. An administrator must approve it before you can sign in.";
        return new RegisterResponse(mapper.user(user), approved, message);
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        String hash = user != null ? user.getPasswordHash() : DUMMY_HASH;
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !matches) {
            throw new BadCredentialsException("Invalid email or password");
        }
        AccountStatus status = user.getStatus() != null
                ? user.getStatus()
                : (user.isEnabled() ? AccountStatus.APPROVED : AccountStatus.DISABLED);
        if (status == AccountStatus.PENDING) {
            throw new ForbiddenException(
                    "Your account is pending administrator approval. You can log in once an admin approves your request.");
        }
        if (status == AccountStatus.REJECTED) {
            throw new ForbiddenException(
                    "Your registration request was rejected by an administrator. Contact your administrator for assistance.");
        }
        if (status == AccountStatus.DISABLED || !user.isEnabled()) {
            throw new ForbiddenException(
                    "Your account has been disabled by an administrator. Contact your administrator to restore access.");
        }
        user.setLastLoginAt(clock.instant());
        Instant expiresAt = jwtService.expiryFromNow();
        String token = jwtService.generateToken(user, expiresAt);
        if (auditLogService != null) {
            auditLogService.record(user.getId(), user.getEmail(), user.getRoleName().name(),
                    "USER_LOGIN", "USER", user.getId(), "Signed in: " + user.getEmail());
        }
        return new LoginResponse(token, "Bearer", expiresAt, mapper.user(user));
    }

    @Override
    @Transactional
    public void logout(UserPrincipal principal) {
        User user = load(principal.getId());
        user.setTokenVersion(user.getTokenVersion() + 1);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse me(UserPrincipal principal) {
        return mapper.user(load(principal.getId()));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(UserPrincipal principal, ProfileRequest request) {
        User user = load(principal.getId());
        user.setFullName(request.fullName().trim());
        return mapper.user(user);
    }

    @Override
    @Transactional
    public void changePassword(UserPrincipal principal, ChangePasswordRequest request) {
        User user = load(principal.getId());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
    }

    private User load(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    private Role roleOf(RoleName name) {
        return roleRepository.findByName(name)
                .orElseThrow(() -> new IllegalStateException("Role " + name + " is missing from the database"));
    }
}
