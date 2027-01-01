package com.mycompany.authenticationservices.serviceImpl;

import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.dto.UserProfileDTO;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.entity.UserProfileEntity;
import com.mycompany.authenticationservices.enums.Gender;
import com.mycompany.authenticationservices.exception.BadRequestException;
import com.mycompany.authenticationservices.exception.DuplicateException;
import com.mycompany.authenticationservices.repository.UserProfileRepository;
import com.mycompany.authenticationservices.repository.UserRepository;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import com.mycompany.authenticationservices.service.RoleService;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.mockito.ArgumentCaptor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Users are identified by email (no username) and have a single "name". */
class EmailIdentityTest {

    private final UserRepository repository = mock(UserRepository.class);
    private final TokenRevocationService revocation = mock(TokenRevocationService.class);
    private final UserProfileRepository profiles = mock(UserProfileRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final UserDetailsServiceImpl service =
            new UserDetailsServiceImpl(repository, mock(RoleService.class), revocation, profiles, encoder);

    private final UserEntity admin = activeUser("owner@example.com").setId(99L).setAccountId("ACC-1")
            .setRoles(Set.of(new RoleEntity().setCode(RoleEnum.ROLE_SUPER_ADMIN)));

    @Test
    void springSecurityUsernameIsTheEmail() {
        assertThat(new UserEntity().setEmail("alice@example.com").getUsername()).isEqualTo("alice@example.com");
    }

    @Test
    void loginLooksUpActiveUserByTrimmedEmail() {
        UserEntity alice = activeUser("alice@example.com");
        when(repository.findActiveByEmail("Alice@Example.com")).thenReturn(Optional.of(alice));
        assertThat(service.loadUserByUsername("  Alice@Example.com ")).isSameAs(alice);
    }

    @Test
    void unknownEmailIsRejected() {
        when(repository.findActiveByEmail(any())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("nobody@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
        assertThatThrownBy(() -> service.loadUserByUsername("  "))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void createUserStoresNormalizedEmailAndName() {
        when(repository.findByEmail(any())).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        SignupDTO signup = new SignupDTO();
        signup.setEmail("  Alice@Example.COM ");
        signup.setName("Alice Smith");
        signup.setPassword("secret123");
        signup.setRoles(List.of());

        UserDTO created = service.createUser(signup, admin);

        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(saved.getValue().getName()).isEqualTo("Alice Smith");
        assertThat(created.getEmail()).isEqualTo("alice@example.com");
        assertThat(created.getName()).isEqualTo("Alice Smith");
    }

    @Test
    void duplicateEmailIsRejected() {
        when(repository.findByEmail("alice@example.com")).thenReturn(Optional.of(activeUser("alice@example.com")));
        SignupDTO signup = new SignupDTO();
        signup.setEmail("ALICE@example.com");
        signup.setName("Alice");
        signup.setPassword("secret123");
        signup.setRoles(List.of());
        assertThatThrownBy(() -> service.createUser(signup, admin)).isInstanceOf(DuplicateException.class);
    }

    @Test
    void patchUpdatesName() {
        UserEntity alice = activeUser("alice@example.com").setName("Alice");
        when(repository.findByIdAndAccountId(1L, "ACC-1")).thenReturn(Optional.of(alice));
        when(repository.findByEmailIgnoreCaseAndIdNot(any(), any())).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserDTO patch = new UserDTO().setEmail("alice@example.com").setName("  Alice Johnson ");
        assertThat(service.patchUser(patch, 1L, admin).getName()).isEqualTo("Alice Johnson");
        verify(repository).findByEmailIgnoreCaseAndIdNot("alice@example.com", 1L); // own email is not a duplicate
    }

    @Test
    void deletingUserRevokesTokensByEmail() {
        UserEntity alice = activeUser("alice@example.com");
        when(repository.findByIdAndAccountId(1L, "ACC-1")).thenReturn(Optional.of(alice));
        service.deleteById(1L, admin);
        verify(profiles).deleteByUser(alice); // profile removed with the user
        verify(revocation).revokeAllTokensOf("alice@example.com");
    }

    @Test
    void userUpdatesOwnProfileButNotTheEmail() {
        UserProfileEntity profile = new UserProfileEntity();
        profile.setUser(admin);
        when(repository.findByIdAndAccountId(99L, "ACC-1")).thenReturn(Optional.of(admin));
        when(profiles.findByUser(admin)).thenReturn(Optional.of(profile));
        when(profiles.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserProfileDTO saved = service.updateProfile(
                new UserProfileDTO(" Ada ", "other@example.com", " ", 0L, Gender.FEMALE, null), admin);

        assertThat(saved).isEqualTo(new UserProfileDTO("Ada", "owner@example.com", null, 0L, Gender.FEMALE, null));
        assertThat(admin.getName()).isEqualTo("Ada");
    }

    @Test
    void birthDateInTheFutureIsRejected() {
        UserProfileDTO profile = new UserProfileDTO("Ada", null, null, System.currentTimeMillis() + 60_000, null, null);
        assertThatThrownBy(() -> service.updateProfile(profile, admin)).isInstanceOf(BadRequestException.class);
    }

    private static UserEntity activeUser(String email) {
        return new UserEntity().setEmail(email).setName("Alice").setEnabled(true)
                .setAccountNonExpired(true).setAccountNonLocked(true).setCredentialsNonExpired(true);
    }
}
