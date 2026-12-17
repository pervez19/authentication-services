package com.mycompany.authenticationservices.serviceImpl;

import java.util.*;
import java.util.stream.Collectors;


import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import com.mycompany.authenticationservices.exception.BadRequestException;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.exception.DuplicateException;
import com.mycompany.authenticationservices.mapper.*;
import com.mycompany.authenticationservices.repository.UserProfileRepository;
import com.mycompany.authenticationservices.repository.UserRepository;
import org.springframework.transaction.annotation.Transactional;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import com.mycompany.authenticationservices.service.RoleService;
import com.mycompany.authenticationservices.service.UserService;
import com.mycompany.authenticationservices.utils.Utils;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
    public List<UserDTO> getByAccountId(String accountId) {
        return userRepository.findByAccountId(accountId).stream().map(UserMapper.entityToDto()::map).toList();
    }
    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public UserDTO createUser(SignupDTO signupDTO, UserEntity actor) {
        String accountId = signupDTO.getAccountId();
        signupDTO.setEmail(StringUtils.trimToEmpty(signupDTO.getEmail()).toLowerCase(Locale.ROOT));
        if (userRepository.findByEmail(signupDTO.getEmail()).isPresent()) {
            throw new DuplicateException("Email Already exist !!");
        }

        UserEntity userEntity = UserMapper.dtoToEntity().map(signupDTO)
                .setId(null) // always insert: an id from the request must never overwrite an existing user
                .setAccountId(accountId)
                .setPassword(passwordEncoder.encode(signupDTO.getPassword()))
                .setRoles(resolveRoles(accountId, signupDTO.getRoleIds(), actor));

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
    public void deleteById(String accountId, Long id, UserEntity actor) {
        UserEntity user = findInAccount(accountId, id);
        checkCanChange(user, actor);
        if (user.hasRole(RoleEnum.ROLE_SUPER_ADMIN)
                && userRepository.countByAccountIdAndRoles_Code(user.getAccountId(), RoleEnum.ROLE_SUPER_ADMIN) <= 1) {
            throw new BadRequestException("The last Super Admin of an account cannot be deleted");
        }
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
    public UserDTO updateUser(UserDTO newUser, Long id, UserEntity actor) {
        String accountId = newUser.getAccountId();
		checkUpdatedUserIsExist(newUser);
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
    public UserDTO patchUser(UserDTO newUser, Long id, UserEntity actor) {
        String accountId = newUser.getAccountId();
		checkUpdatedUserIsExist(newUser);
        UserEntity user = findInAccount(accountId, id);
        checkCanChange(user, actor);
        if (!ObjectUtils.isEmpty(StringUtils.trimToNull(newUser.getName()))) {
            user.setName(newUser.getName().trim());
        }
        if (!ObjectUtils.isEmpty(newUser.getRoleIds())) {
            user.getRoles().addAll(resolveRoles(accountId, newUser.getRoleIds(), actor));
        }
        return UserMapper.entityToDto().map(userRepository.save(user));
    }

    /**
     * Get All Users
     *
     * @param pageable - Pageable object
     * @return Page of user Object
     * @author pervez
     * @version 1.0
     * @since 04 August, 2022
     */
    @Override
    public Page<UserDTO> getUsers(String accountId, Pageable pageable) {
        final Boolean isPaginationActive = Utils.isPaginationActive(pageable);
        List<UserEntity> users_ = new ArrayList<>();
        long totalElements = 0;
        if (isPaginationActive) {
            final Page<UserEntity> users = userRepository.findByAccountId(accountId, pageable);
            return new PageImpl<>(users.getContent().stream().map(UserMapper.entityToDto()::map).toList(), pageable, users.getTotalElements());
        } else {
            users_ = userRepository.findByAccountId(accountId);
            final Pageable pageWithElements = PageRequest.of(0, users_.size());
            totalElements = users_.size();
            return new PageImpl<>(users_.stream().map(UserMapper.entityToDto()::map).toList(), pageWithElements, totalElements);
        }
    }

    private UserEntity findInAccount(String accountId, Long id) {
        return userRepository.findByIdAndAccountId(id, accountId)
                .orElseThrow(() -> new DataNotFoundException("UserEntity not found for this id " + id));
    }

    // An Admin must not be able to change, or remove, the Super Admin who outranks them.
    private static void checkCanChange(UserEntity user, UserEntity actor) {
        if (user.hasRole(RoleEnum.ROLE_SUPER_ADMIN) && !actor.hasRole(RoleEnum.ROLE_SUPER_ADMIN)) {
            throw new AccessDeniedException("Only a Super Admin can change a Super Admin user");
        }
    }

    /** Roles of the given account; only a Super Admin can hand out the Super Admin role. */
    private Set<RoleEntity> resolveRoles(String accountId, List<Long> roleIds, UserEntity actor) {
        Set<RoleEntity> roles = roleService.getForAssignment(accountId, Optional.ofNullable(roleIds).orElse(List.of()));
        if (roles.stream().anyMatch(role -> role.getCode() == RoleEnum.ROLE_SUPER_ADMIN) && !actor.hasRole(RoleEnum.ROLE_SUPER_ADMIN)) {
            throw new AccessDeniedException("Only a Super Admin can assign the Super Admin role");
        }
        return roles;
    }

    private void checkUpdatedUserIsExist(UserDTO userDTO) {
        if (userRepository.findByEmailIgnoreCaseAndIdNot(userDTO.getEmail(), userDTO.getId()).isPresent()) {
            throw new DuplicateException("Email Already exist !!");
        }
    }

}
