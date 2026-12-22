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

// Every lookup is scoped to an account; templates (account_id NULL) are only read when an account is created.
public interface PermissionRepository extends JpaRepository<PermissionEntity,Long> {
    List<PermissionEntity> findAllByAccountIdIsNull();

    String SEARCH = """
            select p from permission p
            where p.accountId = :accountId
            and (lower(coalesce(p.name, '')) like :search escape '!'
                or lower(coalesce(p.value, '')) like :search escape '!'
                or lower(coalesce(p.description, '')) like :search escape '!')
            """;

    /** One page of the permissions of an account; {@code search} comes from SearchFilter.searchPattern(). */
    @Query(SEARCH)
    Page<PermissionEntity> search(@Param("accountId") String accountId, @Param("search") String search, Pageable pageable);

    /** The same list without paging. */
    @Query(SEARCH)
    List<PermissionEntity> search(@Param("accountId") String accountId, @Param("search") String search, Sort sort);

    Optional<PermissionEntity> findByIdAndAccountId(Long id, String accountId);

    boolean existsByAccountIdAndNameIgnoreCase(String accountId, String name);

    boolean existsByAccountIdAndValueIgnoreCase(String accountId, String value);

    boolean existsByAccountIdAndNameIgnoreCaseAndIdNot(String accountId, String name, Long id);

    boolean existsByAccountIdAndValueIgnoreCaseAndIdNot(String accountId, String value, Long id);
}
