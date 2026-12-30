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

// Every lookup is scoped to an account: roles of one account are invisible to another.
public interface RoleRepository extends JpaRepository<RoleEntity,Long> {
    Optional<RoleEntity> findByIdAndAccountId(Long id, String accountId);

    String SEARCH = """
            select r from role r
            where r.accountId = :accountId
            and (lower(coalesce(r.name, '')) like :search escape '!'
                or lower(coalesce(r.description, '')) like :search escape '!')
            and r.isDefault in :defaultValues
            and r.createdAt between :createdFrom and :createdTo
            """;

    /** One page of the roles of an account; {@code search} comes from SearchFilter.searchPattern(). */
    @Query(SEARCH)
    Page<RoleEntity> search(@Param("accountId") String accountId, @Param("search") String search, @Param("defaultValues") Collection<Boolean> defaultValues,
            @Param("createdFrom") long createdFrom, @Param("createdTo") long createdTo, Pageable pageable);

    /** The same list without paging. */
    @Query(SEARCH)
    List<RoleEntity> search(@Param("accountId") String accountId, @Param("search") String search, @Param("defaultValues") Collection<Boolean> defaultValues,
            @Param("createdFrom") long createdFrom, @Param("createdTo") long createdTo, Sort sort);

    List<RoleEntity> findAllByIdInAndAccountId(Collection<Long> ids, String accountId);

    List<RoleEntity> findAllByAccountIdAndIsDefaultTrue(String accountId);

    List<RoleEntity> findAllByPermissions_Id(Long permissionId);

    boolean existsByAccountIdAndNameIgnoreCase(String accountId, String name);

    boolean existsByAccountIdAndNameIgnoreCaseAndIdNot(String accountId, String name, Long id);
}
