package com.hospitalar.backend.business.persistence.repository;

import com.hospitalar.backend.business.domain.entity.UserAccount;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserAccountRepository extends BaseRepository<UserAccount> {
    Optional<UserAccount> findByExternalSubject(String subject);

    Optional<UserAccount> findByUsernameIgnoreCaseAndEliminadoFalse(String username);
}
