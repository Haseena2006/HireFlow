package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.hireflow.TestData;
import com.hireflow.config.AppProperties;
import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.Role;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.dto.AuthDtos.*;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.ConflictException;
import com.hireflow.exception.ForbiddenException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.RoleRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.security.JwtService;
import com.hireflow.service.impl.AuthServiceImpl;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T10:00:00Z"), ZoneOffset.UTC);
    private AppProperties props;
    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        props = new AppProperties();
        props.getJwt().setSecret("0123456789abcdef0123456789abcdef");
        service = new AuthServiceImpl(userRepository, roleRepository, encoder, new JwtService(props, clock),
                new DtoMapper(clock), props, clock);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        for (RoleName name : RoleName.values()) {
            Role role = new Role();
            role.setName(name);
            when(roleRepository.findByName(name)).thenReturn(Optional.of(role));
        }
    }

    @Test
    void registrationCreatesDisabledAccountWithHashedPasswordWhenApprovalIsRequired() {
        RegisterResponse response = service.register(
                new RegisterRequest("Jane Doe", "Jane@Example.com", "Password1", RoleName.RECRUITER));

        assertFalse(response.approved());
        assertFalse(response.user().enabled());
        assertEquals(AccountStatus.PENDING, response.user().status());
        assertEquals("jane@example.com", response.user().email());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertNotEquals("Password1", saved.getValue().getPasswordHash());
        assertTrue(encoder.matches("Password1", saved.getValue().getPasswordHash()));
    }

    @Test
    void registrationIsAutoApprovedWhenConfigured() {
        props.getRegistration().setAutoApprove(true);
        RegisterResponse response = service.register(
                new RegisterRequest("Sam", "sam@example.com", "Password1", RoleName.INTERVIEWER));
        assertTrue(response.approved());
        assertTrue(response.user().enabled());
        assertEquals(AccountStatus.APPROVED, response.user().status());
    }

    @Test
    void administratorsCannotSelfRegister() {
        assertThrows(BadRequestException.class, () -> service.register(
                new RegisterRequest("Evil", "evil@example.com", "Password1", RoleName.ADMIN)));
        verify(userRepository, never()).save(any());
    }

    @Test
    void duplicateEmailIsRejected() {
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.register(
                new RegisterRequest("Dup", "dup@example.com", "Password1", RoleName.RECRUITER)));
    }

    @Test
    void loginReturnsBearerTokenForValidCredentials() {
        User user = TestData.user(1L, "a@example.com", RoleName.ADMIN);
        user.setPasswordHash(encoder.encode("Password1"));
        when(userRepository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(user));

        LoginResponse response = service.login(new LoginRequest("a@example.com", "Password1"));

        assertEquals("Bearer", response.tokenType());
        assertNotNull(response.token());
        assertEquals(RoleName.ADMIN, response.user().role());
        assertNotNull(user.getLastLoginAt());
    }

    @Test
    void loginFailsForWrongPasswordAndUnknownUser() {
        User user = TestData.user(1L, "a@example.com", RoleName.ADMIN);
        user.setPasswordHash(encoder.encode("Password1"));
        when(userRepository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("nobody@example.com")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class, () -> service.login(new LoginRequest("a@example.com", "Wrong123")));
        assertThrows(BadCredentialsException.class, () -> service.login(new LoginRequest("nobody@example.com", "Password1")));
    }

    @Test
    void pendingRejectedAndDisabledAccountsCannotLogInAndGetClearMessages() {
        User user = TestData.user(1L, "a@example.com", RoleName.RECRUITER);
        user.setPasswordHash(encoder.encode("Password1"));
        when(userRepository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(user));

        user.setEnabled(false);
        user.setStatus(AccountStatus.PENDING);
        ForbiddenException pendingEx = assertThrows(ForbiddenException.class,
                () -> service.login(new LoginRequest("a@example.com", "Password1")));
        assertTrue(pendingEx.getMessage().toLowerCase().contains("pending"));

        user.setStatus(AccountStatus.REJECTED);
        ForbiddenException rejectedEx = assertThrows(ForbiddenException.class,
                () -> service.login(new LoginRequest("a@example.com", "Password1")));
        assertTrue(rejectedEx.getMessage().toLowerCase().contains("rejected"));

        user.setStatus(AccountStatus.DISABLED);
        ForbiddenException disabledEx = assertThrows(ForbiddenException.class,
                () -> service.login(new LoginRequest("a@example.com", "Password1")));
        assertTrue(disabledEx.getMessage().toLowerCase().contains("disabled"));
    }

    @Test
    void changingPasswordRequiresCurrentPasswordAndInvalidatesTokens() {
        User user = TestData.user(1L, "a@example.com", RoleName.RECRUITER);
        user.setPasswordHash(encoder.encode("Password1"));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThrows(BadRequestException.class, () -> service.changePassword(
                TestData.principal(1L, RoleName.RECRUITER), new ChangePasswordRequest("WrongOne1", "NewPassword2")));

        service.changePassword(TestData.principal(1L, RoleName.RECRUITER),
                new ChangePasswordRequest("Password1", "NewPassword2"));
        assertTrue(encoder.matches("NewPassword2", user.getPasswordHash()));
        assertEquals(1, user.getTokenVersion());
    }
}
