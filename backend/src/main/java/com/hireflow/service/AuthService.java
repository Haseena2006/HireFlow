package com.hireflow.service;

import com.hireflow.dto.AuthDtos.*;
import com.hireflow.security.UserPrincipal;

public interface AuthService {
    RegisterResponse register(RegisterRequest request);
    LoginResponse login(LoginRequest request);
    void logout(UserPrincipal principal);
    UserResponse me(UserPrincipal principal);
    UserResponse updateProfile(UserPrincipal principal, ProfileRequest request);
    void changePassword(UserPrincipal principal, ChangePasswordRequest request);
}
