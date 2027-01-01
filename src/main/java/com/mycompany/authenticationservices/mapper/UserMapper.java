package com.mycompany.authenticationservices.mapper;

import com.mycompany.authenticationservices.dto.LoginResponseDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.dto.UserProfileDTO;
import com.mycompany.authenticationservices.entity.RoleEntity;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.entity.UserProfileEntity;
import lombok.experimental.UtilityClass;

@UtilityClass
public class UserMapper {

    public EntityDtoMapper<UserEntity, UserDTO> entityToDto() {
        return entity -> new UserDTO()
                .setId(entity.getId())
                .setAccountId(entity.getAccountId())
                .setName(entity.getName())
                .setEmail(entity.getEmail())
                .setRoles(entity.getRoles().stream().map(RoleEntity::getCode).toList())
                .setRoleIds(entity.getRoles().stream().map(RoleEntity::getId).toList())
                .setCreatedAt(entity.getCreatedAt())
                .setEnabled(entity.isEnabled());
    }

    public EntityDtoMapper<UserProfileEntity, UserProfileDTO> profileToDto() {
        return profile -> new UserProfileDTO(profile.getUser().getName(), profile.getUser().getEmail(),
                profile.getImageUrl(), profile.getBirthDate(), profile.getGender(), profile.getReligion());
    }

    /** Account, password and roles are not mapped: callers set the account, encode the password and resolve the roles. */
    public EntityDtoMapper<UserDTO, UserEntity> dtoToEntity() {
        return dto -> new UserEntity()
                .setId(dto.getId())
                .setName(dto.getName())
                .setEmail(dto.getEmail());
    }

    public EntityDtoMapper<UserEntity, LoginResponseDTO> entityToLoginResponse() {
        return entity -> new LoginResponseDTO()
                .setUuid(entity.getUuid())
                .setAccountId(entity.getAccountId())
                .setName(entity.getName())
                .setEmail(entity.getEmail())
                .setRoles(entity.getRoles().stream().map(role -> role.getCode().name()).toList())
                .setPermissions(entity.getRoles().isEmpty() ? null : entity.getRoles().stream()
                        .flatMap(role -> role.getPermissions().stream())
                        .map(permission -> permission.getName().toUpperCase())
                        .distinct() // two roles can have the same permission
                        .toList());
    }
}
