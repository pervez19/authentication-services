package com.mycompany.authenticationservices.mapper;

import com.mycompany.authenticationservices.dto.AccountDetailsDTO;
import com.mycompany.authenticationservices.entity.AccountDetailsEntity;
import lombok.experimental.UtilityClass;

@UtilityClass
public class AccountDetailsMapper {

    public EntityDtoMapper<AccountDetailsEntity, AccountDetailsDTO> entityToDto() {
        return entity -> new AccountDetailsDTO()
                .setAccountId(entity.getAccountId())
                .setName(entity.getName())
                .setMotto(entity.getMotto())
                .setAddress(entity.getAddress())
                .setIndustryType(entity.getIndustryType())
                .setTeamSize(entity.getTeamSize())
                .setWebsiteAddress(entity.getWebsiteAddress());
    }

    public EntityDtoMapper<AccountDetailsDTO, AccountDetailsEntity> dtoToEntity() {
        return dto -> new AccountDetailsEntity()
                .setAccountId(dto.getAccountId())
                .setName(dto.getName())
                .setMotto(dto.getMotto())
                .setAddress(dto.getAddress())
                .setIndustryType(dto.getIndustryType())
                .setTeamSize(dto.getTeamSize())
                .setWebsiteAddress(dto.getWebsiteAddress());
    }
}
