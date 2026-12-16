package com.mycompany.authenticationservices.repository;

import com.mycompany.authenticationservices.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

// Every lookup is scoped to an account: roles of one account are invisible to another.
public interface RoleRepository extends JpaRepository<RoleEntity,Long> {
    Optional<RoleEntity> findByIdAndAccountId(Long id, String accountId);

    List<RoleEntity> findAllByAccountId(String accountId);

    List<RoleEntity> findAllByIdInAndAccountId(Collection<Long> ids, String accountId);

    List<RoleEntity> findAllByAccountIdAndIsDefaultTrue(String accountId);

    List<RoleEntity> findAllByPermissions_Id(Long permissionId);

    boolean existsByAccountIdAndNameIgnoreCase(String accountId, String name);

    boolean existsByAccountIdAndNameIgnoreCaseAndIdNot(String accountId, String name, Long id);
}
