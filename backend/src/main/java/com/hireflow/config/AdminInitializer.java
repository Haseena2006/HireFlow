package com.hireflow.config;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.repository.RoleRepository;
import com.hireflow.repository.UserRepository;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Secure first-admin bootstrap. When no administrator exists, one is created from ADMIN_EMAIL / ADMIN_PASSWORD
 * (environment variables). Nothing is created if the variables are absent, the password is weak, or an admin
 * already exists, so there is never a hard-coded default administrator.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private static final Pattern STRONG = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{10,100}$");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties props;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole_Name(RoleName.ADMIN)) {
            return;
        }
        String email = props.getAdmin().getEmail();
        String password = props.getAdmin().getPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("No administrator exists and ADMIN_EMAIL / ADMIN_PASSWORD are not set. "
                    + "Set them and restart to create the first administrator.");
            return;
        }
        if (!STRONG.matcher(password).matches()) {
            // fail fast: never start with a weak bootstrap credential configured
            throw new IllegalStateException(
                    "ADMIN_PASSWORD is too weak (minimum 10 characters including a letter and a digit)");
        }
        User admin = new User();
        admin.setFullName("System Administrator");
        admin.setEmail(email.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(roleRepository.findByName(RoleName.ADMIN).orElseThrow());
        admin.setEnabled(true);
        admin.setStatus(AccountStatus.APPROVED);
        userRepository.save(admin);
        log.info("First administrator created: {}", admin.getEmail());
    }
}
