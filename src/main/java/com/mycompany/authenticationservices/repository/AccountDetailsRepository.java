package com.mycompany.authenticationservices.repository;

import com.mycompany.authenticationservices.entity.AccountDetailsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountDetailsRepository extends JpaRepository<AccountDetailsEntity, String> {
    Optional<AccountDetailsEntity> findByAccountId(String accountId);
}
