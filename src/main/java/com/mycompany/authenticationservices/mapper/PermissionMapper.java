package com.mycompany.authenticationservices.mapper;

import com.mycompany.authenticationservices.dto.PermissionDTO;
import com.mycompany.authenticationservices.entity.PermissionEntity;
import lombok.experimental.UtilityClass;

@UtilityClass
public class PermissionMapper {

    public EntityDtoMapper<PermissionEntity, PermissionDTO> entityToDto() {
        return entity -> new PermissionDTO()
                .setId(entity.getId())
                .setAccountId(entity.getAccountId())
                .setName(entity.getName())
                .setValue(entity.getValue())
                .setDescription(entity.getDescription())
                .setUrl(entity.getUrl());
    }

    public EntityDtoMapper<PermissionDTO, PermissionEntity> dtoToEntity() {
        return dto -> new PermissionEntity()
                .setId(dto.getId())
                .setAccountId(dto.getAccountId())
                .setName(dto.getName())
                .setValue(dto.getValue())
                .setDescription(dto.getDescription())
                .setUrl(dto.getUrl());
    }
}
