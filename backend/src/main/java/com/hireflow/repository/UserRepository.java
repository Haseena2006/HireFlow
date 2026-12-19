package com.hireflow.repository;

import com.hireflow.domain.AccountStatus;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole_Name(RoleName name);

    long countByRole_NameAndEnabledTrue(RoleName name);

    long countByRole_Name(RoleName name);

    long countByStatus(AccountStatus status);

    List<User> findTop5ByStatusOrderByCreatedAtDesc(AccountStatus status);

    List<User> findByEnabledTrueOrderByFullNameAsc();

    List<User> findByRole_NameAndEnabledTrueOrderByFullNameAsc(RoleName name);

    List<User> findByEnabledTrueAndStatusOrderByFullNameAsc(AccountStatus status);

    List<User> findByRole_NameAndEnabledTrueAndStatusOrderByFullNameAsc(RoleName name, AccountStatus status);

    List<User> findByRole_NameAndEnabledTrue(RoleName name);
}
