package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.hireflow.TestData;
import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.dto.AuthDtos.UserResponse;
import com.hireflow.exception.BadRequestException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.RoleRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.UserPrincipal;
import com.hireflow.service.impl.UserServiceImpl;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T10:00:00Z"), ZoneOffset.UTC);
    private final UserPrincipal admin = TestData.principal(1L, RoleName.ADMIN);
    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(userRepository, roleRepository, new BCryptPasswordEncoder(), new DtoMapper(clock));
    }

    @Test
    void pendingUserCanBeApprovedAndEnabled() {
        User pending = TestData.user(2L, "pending@example.com", RoleName.RECRUITER);
        pending.setEnabled(false);
        pending.setStatus(AccountStatus.PENDING);
        when(userRepository.findById(2L)).thenReturn(Optional.of(pending));

        UserResponse res = service.changeStatus(admin, 2L, AccountStatus.APPROVED);

        assertTrue(res.enabled());
        assertEquals(AccountStatus.APPROVED, res.status());
    }

    @Test
    void pendingUserCanBeRejected() {
        User pending = TestData.user(2L, "pending@example.com", RoleName.INTERVIEWER);
        pending.setEnabled(false);
        pending.setStatus(AccountStatus.PENDING);
        when(userRepository.findById(2L)).thenReturn(Optional.of(pending));

        UserResponse res = service.changeStatus(admin, 2L, AccountStatus.REJECTED);

        assertFalse(res.enabled());
        assertEquals(AccountStatus.REJECTED, res.status());
    }

    @Test
    void disablingApprovedUserRevokesActiveTokens() {
        User active = TestData.user(2L, "user@example.com", RoleName.RECRUITER);
        active.setEnabled(true);
        active.setStatus(AccountStatus.APPROVED);
        active.setTokenVersion(3);
        when(userRepository.findById(2L)).thenReturn(Optional.of(active));

        UserResponse res = service.changeStatus(admin, 2L, AccountStatus.DISABLED);

        assertFalse(res.enabled());
        assertEquals(AccountStatus.DISABLED, res.status());
        assertEquals(4, active.getTokenVersion());
    }

    @Test
    void adminCannotDisableOrRejectSelfAndApprovedUserCannotBeRejected() {
        User self = TestData.user(1L, "admin@example.com", RoleName.ADMIN);
        self.setStatus(AccountStatus.APPROVED);
        when(userRepository.findById(1L)).thenReturn(Optional.of(self));

        assertThrows(BadRequestException.class, () -> service.changeStatus(admin, 1L, AccountStatus.DISABLED));
        assertThrows(BadRequestException.class, () -> service.changeStatus(admin, 1L, AccountStatus.REJECTED));

        User approved = TestData.user(2L, "user@example.com", RoleName.RECRUITER);
        approved.setStatus(AccountStatus.APPROVED);
        when(userRepository.findById(2L)).thenReturn(Optional.of(approved));

        assertThrows(BadRequestException.class, () -> service.changeStatus(admin, 2L, AccountStatus.REJECTED));
    }

    @Test
    void lookupFiltersByApprovedAndEnabledUsers() {
        User active = TestData.user(5L, "sneha@example.com", RoleName.INTERVIEWER);
        active.setFullName("Sneha Iyer");
        active.setStatus(AccountStatus.APPROVED);
        when(userRepository.findByRole_NameAndEnabledTrueAndStatusOrderByFullNameAsc(
                RoleName.INTERVIEWER, AccountStatus.APPROVED)).thenReturn(java.util.List.of(active));

        var list = service.lookup(RoleName.INTERVIEWER);

        assertEquals(1, list.size());
        assertEquals("Sneha Iyer", list.get(0).fullName());
        assertEquals(RoleName.INTERVIEWER, list.get(0).role());
    }
}
