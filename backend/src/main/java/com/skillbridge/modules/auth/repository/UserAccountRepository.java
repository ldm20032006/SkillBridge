package com.skillbridge.modules.auth.repository;

import com.skillbridge.modules.auth.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    Optional<UserAccount> findByEmailIgnoreCaseOrUsernameIgnoreCase(String email, String username);
}
