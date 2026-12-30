package com.mycompany.authenticationservices.repository;

import com.mycompany.authenticationservices.entity.RoleEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

// Shared roles (account_id NULL: Super Admin, Admin) are readable by every account; custom roles only by their own.
public interface RoleRepository extends JpaRepository<RoleEntity,Long> {
    /** The Super Admin and Admin roles. */
    List<RoleEntity> findAllByAccountIdIsNull();

    @Query("select r from role r where r.id = :id and (r.accountId is null or r.accountId = :accountId)")
    Optional<RoleEntity> findReadableById(@Param("id") Long id, @Param("accountId") String accountId);

    @Query("select r from role r where r.id in :ids and (r.accountId is null or r.accountId = :accountId)")
    List<RoleEntity> findAllReadableById(@Param("ids") Collection<Long> ids, @Param("accountId") String accountId);

    String SEARCH = """
            select r from role r
            where (r.accountId is null or r.accountId = :accountId)
            and (lower(coalesce(r.name, '')) like :search escape '!'
                or lower(coalesce(r.description, '')) like :search escape '!')
            and r.isDefault in :defaultValues
            and r.createdAt between :createdFrom and :createdTo
            """;

    /** One page of the shared roles and the account's own; {@code search} comes from SearchFilter.searchPattern(). */
    @Query(SEARCH)
    Page<RoleEntity> search(@Param("accountId") String accountId, @Param("search") String search, @Param("defaultValues") Collection<Boolean> defaultValues,
            @Param("createdFrom") long createdFrom, @Param("createdTo") long createdTo, Pageable pageable);

    /** The same list without paging. */
    @Query(SEARCH)
    List<RoleEntity> search(@Param("accountId") String accountId, @Param("search") String search, @Param("defaultValues") Collection<Boolean> defaultValues,
            @Param("createdFrom") long createdFrom, @Param("createdTo") long createdTo, Sort sort);

    boolean existsByAccountIdIsNullAndNameIgnoreCase(String name);

    boolean existsByAccountIdAndNameIgnoreCase(String accountId, String name);

    boolean existsByAccountIdAndNameIgnoreCaseAndIdNot(String accountId, String name, Long id);
}
