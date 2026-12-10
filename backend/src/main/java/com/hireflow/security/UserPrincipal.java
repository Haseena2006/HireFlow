package com.hireflow.security;

import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** Immutable snapshot of the authenticated user, passed from controllers into services. */
public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final RoleName role;
    private final boolean enabled;
    private final int tokenVersion;

    public UserPrincipal(Long id, String fullName, String email, String passwordHash, RoleName role,
                         boolean enabled, int tokenVersion) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.enabled = enabled;
        this.tokenVersion = tokenVersion;
    }

    public static UserPrincipal from(User u) {
        return new UserPrincipal(u.getId(), u.getFullName(), u.getEmail(), u.getPasswordHash(),
                u.getRoleName(), u.isEnabled(), u.getTokenVersion());
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public RoleName getRole() {
        return role;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    public boolean isAdmin() {
        return role == RoleName.ADMIN;
    }

    public boolean isRecruiter() {
        return role == RoleName.RECRUITER;
    }

    public boolean isInterviewer() {
        return role == RoleName.INTERVIEWER;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
