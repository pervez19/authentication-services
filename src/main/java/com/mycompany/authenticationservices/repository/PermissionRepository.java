package com.mycompany.authenticationservices.repository;

import com.mycompany.authenticationservices.entity.PermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// Every lookup is scoped to an account; templates (account_id NULL) are only read when an account is created.
public interface PermissionRepository extends JpaRepository<PermissionEntity,Long> {
    List<PermissionEntity> findAllByAccountIdIsNull();

    List<PermissionEntity> findAllByAccountId(String accountId);

    Optional<PermissionEntity> findByIdAndAccountId(Long id, String accountId);

    boolean existsByAccountIdAndNameIgnoreCase(String accountId, String name);

    boolean existsByAccountIdAndValueIgnoreCase(String accountId, String value);

    boolean existsByAccountIdAndNameIgnoreCaseAndIdNot(String accountId, String name, Long id);

    boolean existsByAccountIdAndValueIgnoreCaseAndIdNot(String accountId, String value, Long id);
}
