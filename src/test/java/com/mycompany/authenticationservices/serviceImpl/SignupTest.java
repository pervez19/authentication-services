package com.mycompany.authenticationservices.serviceImpl;

import com.mycompany.authenticationservices.dto.AccountDetailsDTO;
import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import com.mycompany.authenticationservices.repository.UserProfileRepository;
import com.mycompany.authenticationservices.repository.UserRepository;
import com.mycompany.authenticationservices.service.AccountDetailsService;
import com.mycompany.authenticationservices.service.RoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SignupTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleService roleService = mock(RoleService.class);
    private final AccountDetailsService accountDetailsService = mock(AccountDetailsService.class);
    private final UserProfileRepository userProfileRepository = mock(UserProfileRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final AuthenticationServiceImpl service = new AuthenticationServiceImpl(
            null, null, null, null, passwordEncoder, userRepository, roleService, accountDetailsService, userProfileRepository);

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(any())).thenReturn("hashed");
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(roleService.getDefaultRoles()).thenReturn(Set.of(
                new RoleEntity().setId(1L).setCode(RoleEnum.ROLE_SUPER_ADMIN), new RoleEntity().setId(2L).setCode(RoleEnum.ROLE_ADMIN)));
        when(accountDetailsService.save(any())).thenReturn(new AccountDetailsDTO().setAccountId("ACC-1"));
    }

    @Test
    void registrantGetsTheSharedSuperAdminAndAdminRoles() {
        SignupDTO signup = new SignupDTO();
        signup.setName("Alice Smith");
        signup.setEmail("Alice@Example.com");
        signup.setPassword("secret123"); // no "roles" in the request

        UserDTO created = service.registration(signup);

        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
        assertThat(saved.getValue().getAccountId()).isEqualTo("ACC-1");
        verify(userProfileRepository).createFor(saved.getValue()); // every new user gets a profile
        assertThat(created.getRoles()).containsExactlyInAnyOrder(RoleEnum.ROLE_SUPER_ADMIN, RoleEnum.ROLE_ADMIN);
    }

    @Test
    void requestCannotChooseRolesOrOverwriteAnExistingUser() {
        SignupDTO signup = new SignupDTO();
        signup.setId(1L); // would merge into (take over) user 1
        signup.setAccountId("VICTIM-ACCOUNT");
        signup.setRoleIds(List.of(5L)); // e.g. another account's Super Admin role
        signup.setName("Mallory");
        signup.setEmail("mallory@example.com");
        signup.setPassword("secret123");

        service.registration(signup);

        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isNull();
        assertThat(saved.getValue().getAccountId()).isEqualTo("ACC-1");
        assertThat(saved.getValue().getRoles()).extracting(RoleEntity::getCode).containsExactlyInAnyOrder(RoleEnum.ROLE_SUPER_ADMIN, RoleEnum.ROLE_ADMIN);
    }

    @Test
    void newUserIsActiveAndCanLogIn() {
        SignupDTO signup = new SignupDTO();
        signup.setName("Alice Smith");
        signup.setEmail("alice@example.com");
        signup.setPassword("secret123");
        service.registration(signup);

        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepository).save(saved.capture());
        UserEntity user = saved.getValue();
        assertThat(user.isEnabled()).isTrue();
        assertThat(user.isAccountNonExpired()).isTrue();
        assertThat(user.isAccountNonLocked()).isTrue();
        assertThat(user.isCredentialsNonExpired()).isTrue();
        // the same check Spring Security runs at login; throws Locked/Disabled/Expired exceptions otherwise
        new AccountStatusUserDetailsChecker().check(user);
    }
}
