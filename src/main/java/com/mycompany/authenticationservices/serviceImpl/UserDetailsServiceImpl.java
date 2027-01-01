package com.mycompany.authenticationservices.serviceImpl;

import java.util.*;
import java.util.stream.Collectors;


import com.mycompany.authenticationservices.dto.PagedResult;
import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.dto.UserProfileDTO;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.entity.UserProfileEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import com.mycompany.authenticationservices.exception.BadRequestException;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.exception.DuplicateException;
import com.mycompany.authenticationservices.filter.UserFilter;
import com.mycompany.authenticationservices.mapper.*;
import com.mycompany.authenticationservices.repository.UserProfileRepository;
import com.mycompany.authenticationservices.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import com.mycompany.authenticationservices.service.RoleService;
import com.mycompany.authenticationservices.service.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;


import org.springframework.util.ObjectUtils;

/**
 * @author pervez
 * @version 1.0
 * @since 4 August, 2022
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserService {
    private static final Set<String> SORT_FIELDS = Set.of("name", "email", "createdAt", "updatedAt");

    private final UserRepository userRepository;
    private final RoleService roleService;
    private final TokenRevocationService tokenRevocationService;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountStatusUserDetailsChecker detailsChecker = new AccountStatusUserDetailsChecker();

    @Override
    public UserDetails loadUserByUsername(String email) {
        // Spring Security calls the login identifier "username"; in this service it is the email.
        Optional<UserEntity> user = Optional.ofNullable(StringUtils.trimToNull(email))
                .flatMap(userRepository::findActiveByEmail);
        if (user.isEmpty()) {
            throw new UsernameNotFoundException("Invalid email or password.");
        }
        detailsChecker.check(user.get());
        return user.get();
    }


    @Override
    public Object findAll(String accountId, UserFilter filter) {
        if (filter.pagedResult()) {
            return PagedResult.of(userRepository.search(accountId, filter.searchPattern(), filter.roleIdOrAny(), filter.enabledValues(), filter.createdFromOrMin(), filter.createdToOrMax(),
                    filter.toPageable(SORT_FIELDS, "createdAt")),
                    UserMapper.entityToDto());
        }
        return ListResultBuilder.build(userRepository.search(accountId, filter.searchPattern(), filter.roleIdOrAny(), filter.enabledValues(), filter.createdFromOrMin(), filter.createdToOrMax(),
                    filter.toSort(SORT_FIELDS, "createdAt")),
                UserMapper.entityToDto());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public UserDTO createUser(SignupDTO signupDTO, AuthenticatedUser actor) {
        String accountId = actor.getAccountId();
        signupDTO.setEmail(StringUtils.trimToEmpty(signupDTO.getEmail()).toLowerCase(Locale.ROOT));
        if (userRepository.findByEmail(signupDTO.getEmail()).isPresent()) {
            throw new DuplicateException("Email Already exist !!");
        }

        UserEntity userEntity = UserMapper.dtoToEntity().map(signupDTO)
                .setId(null) // always insert: an id from the request must never overwrite an existing user
                .setAccountId(accountId)
                .setPassword(passwordEncoder.encode(signupDTO.getPassword()))
                .setRoles(resolveRoles(Set.of(), signupDTO.getRoleIds(), actor));

        UserEntity savedUser = userRepository.save(userEntity);
        userProfileRepository.createFor(savedUser);
        return UserMapper.entityToDto().map(savedUser);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public UserDetails updatePassword(UserDetails user, String newPassword) {
        return null;
    }

    /**
     * Delete UserEntity
     *
     * @param id - user id
     * @author pervez
     * @version 1.0
     * @since 04 August, 2022
     */
    @Override
    @Transactional
    public void deleteById(Long id, AuthenticatedUser actor) {
        UserEntity user = findInAccount(actor.getAccountId(), id);
        checkCanChange(user, actor);
        checkNotSelf(user, actor, "You cannot delete yourself");
        checkNotLastSuperAdmin(user, "The last Super Admin of an account cannot be deleted");
        userProfileRepository.deleteByUser(user); // the profile row references the user, so it goes first
        userRepository.deleteById(id);
        tokenRevocationService.revokeAllTokensOf(user.getEmail()); // tokens already issued stop working at the gateway

    }

    /**
     * Get UserEntity by id
     *
     * @param id - user id
     * @return user Object
     * @author pervez
     * @version 1.0
     * @since 04 August, 2022
     */
    @Override
    public UserDTO getById(String accountId, Long id) {
        return UserMapper.entityToDto().map(findInAccount(accountId, id));
    }

    /**
     * Update UserEntity
     *
     * @param newUser - updated user object
     * @param id      - user id
     * @return user Object
     * @author pervez
     * @version 1.0
     * @since 04 August, 2022
     */
    @Override
    public UserDTO updateUser(UserDTO newUser, Long id, AuthenticatedUser actor) {
        String accountId = actor.getAccountId();
		checkUpdatedUserIsExist(newUser, id);
        UserEntity user = findInAccount(accountId, id);
        checkCanChange(user, actor);
        user.setName(StringUtils.trimToNull(newUser.getName()));
        return UserMapper.entityToDto().map(userRepository.save(user));
    }

    /**
     * Partially Update UserEntity
     *
     * @param newUser -partially updated user object
     * @param id      - user id
     * @return user Object
     * @author pervez
     * @version 1.0
     * @since 04 August, 2022
     */
    @Override
    public UserDTO patchUser(UserDTO newUser, Long id, AuthenticatedUser actor) {
        String accountId = actor.getAccountId();
		checkUpdatedUserIsExist(newUser, id);
        UserEntity user = findInAccount(accountId, id);
        checkCanChange(user, actor);
        if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newUser.getName()))) {
            user.setName(newUser.getName().trim());
        }
        if (!ObjectUtils.isEmpty(newUser.getRoleIds())) {
            checkNotSelf(user, actor, "You cannot change your own roles");
            addMissingRoles(user, resolveRoles(user.getRoles(), newUser.getRoleIds(), actor));
        }
        return UserMapper.entityToDto().map(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserProfileDTO getProfile(AuthenticatedUser actor) {
        return UserMapper.profileToDto().map(findProfile(actor));
    }

    @Override
    @Transactional // name and profile: both saved or none
    public UserProfileDTO updateProfile(UserProfileDTO dto, AuthenticatedUser actor) {
        if (dto.birthDate() != null && dto.birthDate() > System.currentTimeMillis()) {
            throw new BadRequestException("Birth date cannot be in the future");
        }
        UserProfileEntity profile = findProfile(actor);
        profile.getUser().setName(dto.name());
        profile.setImageUrl(dto.imageUrl());
        profile.setBirthDate(dto.birthDate());
        profile.setGender(dto.gender());
        profile.setReligion(dto.religion());
        userRepository.save(profile.getUser());
        return UserMapper.profileToDto().map(userProfileRepository.save(profile));
    }

    private UserProfileEntity findProfile(AuthenticatedUser actor) {
        UserEntity user = findInAccount(actor.getAccountId(), actor.getId());
        return userProfileRepository.findByUser(user).orElseGet(() -> userProfileRepository.createFor(user));
    }

    @Override
    @Transactional
    public UserDTO setEnabled(Long id, boolean enabled, AuthenticatedUser actor) {
        UserEntity user = findInAccount(actor.getAccountId(), id);
        checkCanChange(user, actor);
        checkNotSelf(user, actor, "You cannot activate or deactivate yourself");
        if (!enabled && user.hasRole(RoleEnum.ROLE_SUPER_ADMIN)) {
            throw new BadRequestException("The Super Admin cannot be deactivated");
        }
        UserEntity saved = userRepository.save(user.setEnabled(enabled));
        if (!enabled) {
            tokenRevocationService.revokeAllTokensOf(user.getEmail()); // tokens already issued stop working at the gateway
        }
        return UserMapper.entityToDto().map(saved);
    }

    @Override
    @Transactional
    public UserDTO setRoles(Long id, Set<Long> roleIds, AuthenticatedUser actor) {
        UserEntity user = findInAccount(actor.getAccountId(), id);
        checkCanChange(user, actor);
        checkNotSelf(user, actor, "You cannot change your own roles");
        Set<RoleEntity> wanted = resolveRoles(user.getRoles(), roleIds, actor);
        if (wanted.stream().noneMatch(role -> role.getCode() == RoleEnum.ROLE_SUPER_ADMIN)) {
            checkNotLastSuperAdmin(user, "The last Super Admin of an account must keep that role");
        }
        boolean lostRole = user.getRoles().removeIf(role -> !hasId(wanted, role.getId()));
        addMissingRoles(user, wanted);
        UserEntity saved = userRepository.save(user);
        if (lostRole) {
            tokenRevocationService.revokeAllTokensOf(user.getEmail()); // issued tokens still carry the old permissions
        }
        return UserMapper.entityToDto().map(saved);
    }

    private UserEntity findInAccount(String accountId, Long id) {
        return userRepository.findByIdAndAccountId(id, accountId)
                .orElseThrow(() -> new DataNotFoundException("UserEntity not found for this id " + id));
    }

    // An Admin must not be able to change, or remove, the Super Admin who outranks them.
    private static void checkCanChange(UserEntity user, AuthenticatedUser actor) {
        if (user.hasRole(RoleEnum.ROLE_SUPER_ADMIN) && !actor.hasRole(RoleEnum.ROLE_SUPER_ADMIN)) {
            throw new AccessDeniedException("Only a Super Admin can change a Super Admin user");
        }
    }

    // Otherwise a user could give themselves more rights, or lock themselves out.
    private static void checkNotSelf(UserEntity user, AuthenticatedUser actor, String message) {
        if (actor.getId().equals(user.getId())) {
            throw new BadRequestException(message);
        }
    }

    private void checkNotLastSuperAdmin(UserEntity user, String message) {
        if (user.hasRole(RoleEnum.ROLE_SUPER_ADMIN)
                && userRepository.countByAccountIdAndRoles_Code(user.getAccountId(), RoleEnum.ROLE_SUPER_ADMIN) <= 1) {
            throw new BadRequestException(message);
        }
    }

    /**
     * Roles of the actor's account. Roles the user does not have yet ({@code currentRoles}) are checked:
     * an account has one Super Admin (who signed up), so nobody can hand out that role, and nobody can
     * give another user permissions they do not have themselves.
     */
    private Set<RoleEntity> resolveRoles(Set<RoleEntity> currentRoles, Collection<Long> roleIds, AuthenticatedUser actor) {
        Set<RoleEntity> roles = roleService.getForAssignment(actor.getAccountId(), Optional.ofNullable(roleIds).orElse(List.of()));
        for (RoleEntity role : roles) {
            if (hasId(currentRoles, role.getId())) {
                continue;
            }
            if (role.getCode() == RoleEnum.ROLE_SUPER_ADMIN) {
                throw new AccessDeniedException("An account has only one Super Admin; the role cannot be assigned");
            }
            if (!role.getPermissions().stream().allMatch(permission -> actor.hasPermission(permission.getValue()))) {
                throw new AccessDeniedException("You can only assign roles whose permissions you have yourself");
            }
        }
        return roles;
    }

    private static void addMissingRoles(UserEntity user, Set<RoleEntity> roles) {
        roles.stream().filter(role -> !hasId(user.getRoles(), role.getId())).forEach(user.getRoles()::add);
    }

    // By id, not contains(): RoleEntity's hash includes its permissions, which Hibernate may load after filling the set.
    private static boolean hasId(Set<RoleEntity> roles, Long id) {
        return roles.stream().anyMatch(role -> role.getId().equals(id));
    }

    private void checkUpdatedUserIsExist(UserDTO userDTO, Long id) {
        if (userRepository.findByEmailIgnoreCaseAndIdNot(userDTO.getEmail(), id).isPresent()) {
            throw new DuplicateException("Email Already exist !!");
        }
    }

}
