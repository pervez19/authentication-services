package com.mycompany.authenticationservices.serviceImpl;

import com.mycompany.authenticationservices.dto.RoleDTO;
import com.mycompany.authenticationservices.dto.RolePermissionRequestDTO;
import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.entity.PermissionEntity;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.enums.RoleEnum;
import com.mycompany.authenticationservices.exception.BadRequestException;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.exception.DuplicateException;
import com.mycompany.authenticationservices.repository.PermissionRepository;
import com.mycompany.authenticationservices.repository.RoleRepository;
import com.mycompany.authenticationservices.repository.UserProfileRepository;
import com.mycompany.authenticationservices.repository.UserRepository;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Each account sees and changes only its own users, roles and permissions; Admins cannot outrank the Super Admin. */
class AccountIsolationTest {

    private final RoleRepository roles = mock(RoleRepository.class);
    private final PermissionRepository permissions = mock(PermissionRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final TokenRevocationService revocation = mock(TokenRevocationService.class);

    private final PermissionServiceImpl permissionService = new PermissionServiceImpl(permissions);
    private final RoleServiceImpl roleService = new RoleServiceImpl(roles, permissionService, users);
    private final UserDetailsServiceImpl userService = new UserDetailsServiceImpl(
            users, roleService, revocation, mock(UserProfileRepository.class), encoder);

    @Test
    void roleOfAnotherAccountIsNotFound() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(roles.findReadableById(7L, "ACC-1")).thenReturn(Optional.empty()); // role 7 belongs to ACC-2
        assertThatThrownBy(() -> roleService.findById("ACC-1", 7L)).isInstanceOf(DataNotFoundException.class);
        assertThatThrownBy(() -> roleService.delete("ACC-1", 7L)).isInstanceOf(DataNotFoundException.class);
    }

    @Test
    void permissionOfAnotherAccountCannotBeAssigned() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(roles.findReadableById(1L, "ACC-1")).thenReturn(Optional.of(role(RoleEnum.ROLE_CUSTOM)));
        when(permissions.findReadableById(50L, "ACC-1")).thenReturn(Optional.empty()); // permission 50 is ACC-2's
        RolePermissionRequestDTO request = new RolePermissionRequestDTO().setRoleId(1L).setPermissionIds(List.of(50L));
        assertThatThrownBy(() -> roleService.updateRolePermission(request, me)).isInstanceOf(DataNotFoundException.class);
    }

    @Test
    void userOfAnotherAccountIsNotFound() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(users.findByIdAndAccountId(5L, "ACC-1")).thenReturn(Optional.empty()); // user 5 is ACC-2's
        assertThatThrownBy(() -> userService.getById("ACC-1", 5L)).isInstanceOf(DataNotFoundException.class);
    }

    @Test
    void adminCannotGrantSuperAdminRole() {
        UserEntity me = signIn(RoleEnum.ROLE_ADMIN);
        when(users.findByIdAndAccountId(2L, "ACC-1")).thenReturn(Optional.of(user(2L, RoleEnum.ROLE_ADMIN)));
        when(users.findByEmailIgnoreCaseAndIdNot(any(), any())).thenReturn(Optional.empty());
        when(roles.findAllReadableById(Set.of(1L), "ACC-1")).thenReturn(List.of(role(RoleEnum.ROLE_SUPER_ADMIN)));
        UserDTO patch = new UserDTO().setRoleIds(List.of(1L));
        assertThatThrownBy(() -> userService.patchUser(patch, 2L, me)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminCannotChangeSuperAdminUser() {
        UserEntity me = signIn(RoleEnum.ROLE_ADMIN);
        when(users.findByIdAndAccountId(3L, "ACC-1")).thenReturn(Optional.of(user(3L, RoleEnum.ROLE_SUPER_ADMIN)));
        assertThatThrownBy(() -> userService.deleteById(3L, me)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void lastSuperAdminCannotBeDeleted() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(users.findByIdAndAccountId(1L, "ACC-1")).thenReturn(Optional.of(user(1L, RoleEnum.ROLE_SUPER_ADMIN)));
        when(users.countByAccountIdAndRoles_Code("ACC-1", RoleEnum.ROLE_SUPER_ADMIN)).thenReturn(1L);
        assertThatThrownBy(() -> userService.deleteById(1L, me)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void sharedRolesAreReadableButNobodyCanChangeThem() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        RoleEntity admin = role(RoleEnum.ROLE_ADMIN);
        when(roles.findReadableById(1L, "ACC-1")).thenReturn(Optional.of(admin));

        assertThat(roleService.findById("ACC-1", 1L).getCode()).isEqualTo(RoleEnum.ROLE_ADMIN);
        RoleDTO rename = new RoleDTO().setName("Hacked");
        rename.setId(1L);
        assertThatThrownBy(() -> roleService.update(rename, me)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> roleService.delete("ACC-1", 1L)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> roleService.setPermissions(1L, Set.of(), me)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> roleService.updateRolePermission(new RolePermissionRequestDTO().setRoleId(1L).setPermissionIds(List.of()), me))
                .isInstanceOf(BadRequestException.class);
        verify(roles, never()).save(any());
        verify(roles, never()).delete(any());
    }

    @Test
    void roleOfAnotherAccountCannotBeAssignedToUser() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(users.findByIdAndAccountId(2L, "ACC-1")).thenReturn(Optional.of(user(2L, RoleEnum.ROLE_CUSTOM)));
        when(users.findByEmailIgnoreCaseAndIdNot(any(), any())).thenReturn(Optional.empty());
        when(roles.findAllReadableById(Set.of(1L, 9L), "ACC-1")).thenReturn(List.of(role(RoleEnum.ROLE_ADMIN))); // 9 is ACC-2's
        UserDTO patch = new UserDTO().setRoleIds(List.of(1L, 9L));
        assertThatThrownBy(() -> userService.patchUser(patch, 2L, me)).isInstanceOf(DataNotFoundException.class);
    }

    @Test
    void createdRoleIsAlwaysACustomRoleOfTheAccount() {
        when(roles.save(any())).thenAnswer(inv -> ((RoleEntity) inv.getArgument(0)).setId(10L)); // the DB assigns an id

        // neither the code nor the default flag can be chosen
        RoleDTO sales = roleService.save("ACC-1", new RoleDTO().setName(" Sales Manager ").setCode(RoleEnum.ROLE_SUPER_ADMIN).setIsDefault(true));
        assertThat(sales.getName()).isEqualTo("Sales Manager");
        assertThat(sales.getCode()).isEqualTo(RoleEnum.ROLE_CUSTOM);
        assertThat(sales.getAccountId()).isEqualTo("ACC-1");
        assertThat(sales.getIsDefault()).isFalse();

        when(roles.existsByAccountIdAndNameIgnoreCase("ACC-1", "support")).thenReturn(true); // DB match ignores case
        when(roles.existsByAccountIdIsNullAndNameIgnoreCase("admin")).thenReturn(true); // a shared role's name
        assertThatThrownBy(() -> roleService.save("ACC-1", new RoleDTO().setName("support"))).isInstanceOf(DuplicateException.class);
        assertThatThrownBy(() -> roleService.save("ACC-1", new RoleDTO().setName("admin"))).isInstanceOf(DuplicateException.class);
    }

    @Test
    void createdUserJoinsCreatorsAccountWithHashedPassword() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(users.findByEmail(any())).thenReturn(Optional.empty());
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(encoder.encode("secret123")).thenReturn("hashed");
        SignupDTO request = new SignupDTO();
        request.setId(1L); // must not overwrite user 1
        request.setName("Bob");
        request.setEmail("bob@example.com");
        request.setPassword("secret123");

        userService.createUser(request, me);

        ArgumentCaptor<UserEntity> saved = ArgumentCaptor.forClass(UserEntity.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getId()).isNull();
        assertThat(saved.getValue().getAccountId()).isEqualTo("ACC-1");
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed");
    }

    @Test
    void defaultRolesAreTheSharedOnesAndMustExist() {
        RoleEntity superAdmin = role(RoleEnum.ROLE_SUPER_ADMIN);
        RoleEntity admin = role(RoleEnum.ROLE_ADMIN);
        when(roles.findAllByAccountIdIsNull()).thenReturn(List.of(superAdmin, admin), List.of());

        assertThat(roleService.getDefaultRoles()).containsExactlyInAnyOrder(superAdmin, admin);
        assertThatThrownBy(roleService::getDefaultRoles).isInstanceOf(IllegalStateException.class); // SQL script not run
        verify(roles, never()).save(any()); // no roles per account
    }

    @Test
    void nobodyCanMakeASecondSuperAdmin() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(users.findByIdAndAccountId(2L, "ACC-1")).thenReturn(Optional.of(user(2L, RoleEnum.ROLE_ADMIN)));
        when(users.findByEmail(any())).thenReturn(Optional.empty());
        when(roles.findAllReadableById(Set.of(1L), "ACC-1")).thenReturn(List.of(role(RoleEnum.ROLE_SUPER_ADMIN)));
        SignupDTO newUser = new SignupDTO();
        newUser.setRoleIds(List.of(1L));

        assertThatThrownBy(() -> userService.setRoles(2L, Set.of(1L), me)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> userService.patchUser(new UserDTO().setRoleIds(List.of(1L)), 2L, me)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> userService.createUser(newUser, me)).isInstanceOf(AccessDeniedException.class);
        verify(users, never()).save(any());
    }

    @Test
    void setRolesReplacesTheRolesAndSignsTheUserOutOnlyWhenOneIsLost() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        UserEntity bob = user(2L, RoleEnum.ROLE_ADMIN);
        RoleEntity admin = bob.getRoles().iterator().next();
        RoleEntity editor = role(RoleEnum.ROLE_CUSTOM, "read-users");
        when(users.findByIdAndAccountId(2L, "ACC-1")).thenReturn(Optional.of(bob));
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(roles.findAllReadableById(Set.of(1L, 2L), "ACC-1")).thenReturn(List.of(admin, editor));
        when(roles.findAllReadableById(Set.of(2L), "ACC-1")).thenReturn(List.of(editor));

        userService.setRoles(2L, Set.of(1L, 2L), me);
        assertThat(bob.getRoles()).containsExactlyInAnyOrder(admin, editor);
        verifyNoInteractions(revocation);

        userService.setRoles(2L, Set.of(2L), me);
        assertThat(bob.getRoles()).containsExactly(editor);
        verify(revocation).revokeAllTokensOf(bob.getEmail());

        userService.setRoles(2L, Set.of(), me);
        assertThat(bob.getRoles()).isEmpty();
    }

    @Test
    void lastSuperAdminKeepsTheRoleButAnExtraOneCanLoseIt() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        UserEntity other = user(3L, RoleEnum.ROLE_SUPER_ADMIN);
        when(users.findByIdAndAccountId(3L, "ACC-1")).thenReturn(Optional.of(other));
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(users.countByAccountIdAndRoles_Code("ACC-1", RoleEnum.ROLE_SUPER_ADMIN)).thenReturn(1L, 2L);

        assertThatThrownBy(() -> userService.setRoles(3L, Set.of(), me)).isInstanceOf(BadRequestException.class);
        userService.setRoles(3L, Set.of(), me); // an account from before the one-Super-Admin rule
        assertThat(other.getRoles()).isEmpty();
    }

    @Test
    void nobodyChangesTheirOwnRolesOrDeletesThemselves() {
        UserEntity me = signIn(RoleEnum.ROLE_ADMIN);
        when(users.findByIdAndAccountId(100L, "ACC-1")).thenReturn(Optional.of(me));
        assertThatThrownBy(() -> userService.setRoles(100L, Set.of(), me)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> userService.patchUser(new UserDTO().setRoleIds(List.of(2L)), 100L, me)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> userService.deleteById(100L, me)).isInstanceOf(BadRequestException.class);
        verify(users, never()).save(any());
        verify(users, never()).deleteById(any());
    }

    @Test
    void deactivatingSignsTheUserOutAndActivatingDoesNot() {
        UserEntity me = signIn(RoleEnum.ROLE_ADMIN);
        UserEntity bob = user(2L, RoleEnum.ROLE_CUSTOM);
        when(users.findByIdAndAccountId(2L, "ACC-1")).thenReturn(Optional.of(bob));
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(userService.setEnabled(2L, false, me).getEnabled()).isFalse();
        verify(revocation).revokeAllTokensOf(bob.getEmail());
        assertThat(userService.setEnabled(2L, true, me).getEnabled()).isTrue();
        verifyNoMoreInteractions(revocation);
    }

    @Test
    void aSuperAdminIsNeverDeactivatedNotEvenByAnotherSuperAdmin() {
        UserEntity me = signIn(RoleEnum.ROLE_SUPER_ADMIN);
        when(users.findByIdAndAccountId(3L, "ACC-1")).thenReturn(Optional.of(user(3L, RoleEnum.ROLE_SUPER_ADMIN)));
        assertThatThrownBy(() -> userService.setEnabled(3L, false, me)).isInstanceOf(BadRequestException.class);
        verify(users, never()).save(any());
    }

    @Test
    void nobodyDeactivatesThemselvesOrASuperAdminWhoOutranksThem() {
        UserEntity me = signIn(RoleEnum.ROLE_ADMIN);
        when(users.findByIdAndAccountId(100L, "ACC-1")).thenReturn(Optional.of(me));
        when(users.findByIdAndAccountId(3L, "ACC-1")).thenReturn(Optional.of(user(3L, RoleEnum.ROLE_SUPER_ADMIN)));
        assertThatThrownBy(() -> userService.setEnabled(100L, false, me)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> userService.setEnabled(3L, false, me)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> userService.setEnabled(9L, false, me)).isInstanceOf(DataNotFoundException.class); // other account
        verify(users, never()).save(any());
    }

    @Test
    void nobodyGivesPermissionsTheyDoNotHave() {
        UserEntity me = signIn(RoleEnum.ROLE_ADMIN).setRoles(Set.of(role(RoleEnum.ROLE_ADMIN, "read-users")));
        RoleEntity target = role(RoleEnum.ROLE_CUSTOM);
        when(roles.findReadableById(5L, "ACC-1")).thenReturn(Optional.of(target));
        when(roles.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(permissions.findReadableById(1L, "ACC-1")).thenReturn(Optional.of(permission("read-users")));
        when(permissions.findReadableById(2L, "ACC-1")).thenReturn(Optional.of(permission("delete-user")));

        assertThatThrownBy(() -> roleService.setPermissions(5L, Set.of(1L, 2L), me)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> roleService.updateRolePermission(new RolePermissionRequestDTO().setRoleId(5L).setPermissionIds(List.of(2L)), me))
                .isInstanceOf(AccessDeniedException.class);
        roleService.setPermissions(5L, Set.of(1L), me); // their own permission is fine
        assertThat(target.getPermissions()).containsExactly(permission("read-users"));

        // nor through a role that can do more than they can
        when(users.findByIdAndAccountId(2L, "ACC-1")).thenReturn(Optional.of(user(2L, RoleEnum.ROLE_CUSTOM)));
        when(roles.findAllReadableById(Set.of(6L), "ACC-1")).thenReturn(List.of(role(RoleEnum.ROLE_CUSTOM, "delete-user").setId(6L)));
        assertThatThrownBy(() -> userService.setRoles(2L, Set.of(6L), me)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void setPermissionsReplacesThem() {
        UserEntity me = signIn(RoleEnum.ROLE_ADMIN); // does not have delete-user, but the role already does: it may stay
        RoleEntity editor = role(RoleEnum.ROLE_CUSTOM, "read-users", "delete-user");
        when(roles.findReadableById(5L, "ACC-1")).thenReturn(Optional.of(editor));
        when(roles.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(permissions.findReadableById(2L, "ACC-1")).thenReturn(Optional.of(permission("delete-user")));

        roleService.setPermissions(5L, Set.of(2L), me);
        assertThat(editor.getPermissions()).containsExactly(permission("delete-user"));
    }

    private static UserEntity signIn(RoleEnum role) {
        return user(100L, role);
    }

    private static UserEntity user(Long id, RoleEnum role) {
        return new UserEntity().setId(id).setAccountId("ACC-1").setEmail("u" + id + "@example.com").setName("User")
                .setRoles(new HashSet<>(Set.of(role(role))));
    }

    private static RoleEntity role(RoleEnum code, String... permissionValues) {
        RoleEntity role = new RoleEntity().setId(code.ordinal() + 1L).setAccountId(code == RoleEnum.ROLE_CUSTOM ? "ACC-1" : null).setCode(code).setPermissions(new HashSet<>());
        for (String value : permissionValues) {
            role.getPermissions().add(permission(value));
        }
        return role;
    }

    private static PermissionEntity permission(String value) {
        return new PermissionEntity().setAccountId("ACC-1").setValue(value);
    }
}
