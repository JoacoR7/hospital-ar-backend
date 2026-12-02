package com.hospitalar.backend.repository;

import com.hospitalar.backend.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByExternalSubject(String subject);
    Optional<UserAccount> findByUsernameIgnoreCaseAndEliminadoFalse(String username);
    Optional<UserAccount> findByIdAndEliminadoFalse(UUID id);
    Page<UserAccount> findByEliminadoFalse(Pageable pageable);
}
