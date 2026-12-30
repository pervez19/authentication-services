package com.mycompany.authenticationservices.mapper;

import com.mycompany.authenticationservices.dto.RoleDTO;
import com.mycompany.authenticationservices.dto.RolePermissionResponseDTO;
import com.mycompany.authenticationservices.entity.RoleEntity;
import lombok.experimental.UtilityClass;

@UtilityClass
public class RoleMapper {

    public EntityDtoMapper<RoleEntity, RoleDTO> entityToDto() {
        return entity -> fill(new RoleDTO(), entity);
    }

    /** isDefault is not mapped: it is read-only for clients. */
    public EntityDtoMapper<RoleDTO, RoleEntity> dtoToEntity() {
        return dto -> new RoleEntity()
                .setId(dto.getId())
                .setName(dto.getName())
                .setCode(dto.getCode())
                .setDescription(dto.getDescription())
                .setWelcomePageURL(dto.getWelcomePageURL());
    }

    public EntityDtoMapper<RoleEntity, RolePermissionResponseDTO> entityToRolePermissionResponse() {
        return entity -> {
            RolePermissionResponseDTO dto = fill(new RolePermissionResponseDTO(), entity);
            dto.setPermissions(entity.getPermissions().stream().map(PermissionMapper.entityToDto()::map).toList());
            return dto;
        };
    }

    private <T extends RoleDTO> T fill(T dto, RoleEntity entity) {
        dto.setId(entity.getId() != null ? entity.getId() : 0) // RoleDTO.id is a primitive long
                .setAccountId(entity.getAccountId())
                .setName(entity.getName())
                .setCode(entity.getCode())
                .setDescription(entity.getDescription())
                .setWelcomePageURL(entity.getWelcomePageURL())
                .setIsDefault(entity.getIsDefault())
                .setCreatedAt(entity.getCreatedAt());
        return dto;
    }
}
