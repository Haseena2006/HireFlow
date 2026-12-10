package com.hireflow.dto;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class UserDtos {

    private UserDtos() { }

    public record UserCreateRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 190) String email,
            @NotBlank @Pattern(regexp = AuthDtos.PASSWORD_REGEX, message = AuthDtos.PASSWORD_MESSAGE) String password,
            @NotNull RoleName role,
            Boolean enabled,
            AccountStatus status) { }

    public record UserUpdateRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotNull RoleName role,
            @NotNull Boolean enabled,
            AccountStatus status) { }

    public record ResetPasswordRequest(
            @NotBlank @Pattern(regexp = AuthDtos.PASSWORD_REGEX, message = AuthDtos.PASSWORD_MESSAGE) String newPassword) { }

    public record UserLookup(Long id, String fullName, String email, RoleName role) { }
}
