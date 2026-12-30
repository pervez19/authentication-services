package com.mycompany.authenticationservices.repository;

import com.mycompany.authenticationservices.entity.PermissionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// Shared permissions (account_id NULL) are readable by every account; an account's own ones only by that account.
public interface PermissionRepository extends JpaRepository<PermissionEntity,Long> {
    List<PermissionEntity> findAllByAccountIdIsNull();

    String SEARCH = """
            select p from permission p
            where (p.accountId is null or p.accountId = :accountId)
            and (lower(coalesce(p.name, '')) like :search escape '!'
                or lower(coalesce(p.value, '')) like :search escape '!'
                or lower(coalesce(p.description, '')) like :search escape '!')
            """;

    /** One page of the shared permissions and the account's own; {@code search} comes from SearchFilter.searchPattern(). */
    @Query(SEARCH)
    Page<PermissionEntity> search(@Param("accountId") String accountId, @Param("search") String search, Pageable pageable);

    /** The same list without paging. */
    @Query(SEARCH)
    List<PermissionEntity> search(@Param("accountId") String accountId, @Param("search") String search, Sort sort);

    /** A permission the account may read and give to its roles: shared or its own. */
    @Query("select p from permission p where p.id = :id and (p.accountId is null or p.accountId = :accountId)")
    Optional<PermissionEntity> findReadableById(@Param("id") Long id, @Param("accountId") String accountId);
}
