package com.mycompany.authenticationservices.repository;

import com.mycompany.authenticationservices.enums.RoleEnum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.mycompany.authenticationservices.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

	// Emails are matched case-insensitively: "Alice@Mail.com" and "alice@mail.com" are the same account.
	@Query("SELECT u FROM users u WHERE lower(u.email) = lower(:email) AND u.enabled = true")
    Optional<UserEntity> findActiveByEmail(@Param("email") String email);
	@Query("SELECT u FROM users u WHERE lower(u.email) = lower(:email)")
	Optional<UserEntity> findByEmail(@Param("email") String email);

	Optional<UserEntity> findByEmailIgnoreCaseAndIdNot(String email, Long id);

	String SEARCH = """
			select u from users u
			where u.accountId = :accountId
			and (lower(coalesce(u.name, '')) like :search escape '!'
				or lower(coalesce(u.email, '')) like :search escape '!')
			and (:roleId = 0 or exists (select r.id from u.roles r where r.id = :roleId))
			and u.enabled in :enabledValues
			and u.createdAt between :createdFrom and :createdTo
			""";

	/** One page of the users of an account; {@code search} comes from SearchFilter.searchPattern(), {@code roleId} 0 = any role. */
	@Query(SEARCH)
	Page<UserEntity> search(@Param("accountId") String accountId, @Param("search") String search, @Param("roleId") long roleId,
			@Param("enabledValues") Collection<Boolean> enabledValues,
			@Param("createdFrom") long createdFrom, @Param("createdTo") long createdTo, Pageable pageable);

	/** The same list without paging. */
	@Query(SEARCH)
	List<UserEntity> search(@Param("accountId") String accountId, @Param("search") String search, @Param("roleId") long roleId,
			@Param("enabledValues") Collection<Boolean> enabledValues,
			@Param("createdFrom") long createdFrom, @Param("createdTo") long createdTo, Sort sort);

	Optional<UserEntity> findByIdAndAccountId(Long id, String accountId);

	boolean existsByRoles_Id(Long roleId);

	long countByAccountIdAndRoles_Code(String accountId, RoleEnum code);
}