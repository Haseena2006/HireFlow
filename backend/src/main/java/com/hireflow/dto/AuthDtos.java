package com.hireflow.dto;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() { }

    public static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,100}$";
    public static final String PASSWORD_MESSAGE = "must be 8-100 characters and contain a letter and a digit";

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE) String password,
            @NotNull RoleName role) { }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) { }

    public record ProfileRequest(@NotBlank @Size(max = 120) String fullName) { }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Pattern(regexp = PASSWORD_REGEX, message = PASSWORD_MESSAGE) String newPassword) { }

    public record UserResponse(Long id, String fullName, String email, RoleName role, boolean enabled,
                               AccountStatus status, Instant createdAt, Instant lastLoginAt) { }

    public record LoginResponse(String token, String tokenType, Instant expiresAt, UserResponse user) { }

    public record RegisterResponse(UserResponse user, boolean approved, String message) { }
}
