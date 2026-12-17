package com.mycompany.authenticationservices.serviceImpl;

import com.mycompany.authenticationservices.dto.AccountDetailsDTO;
import com.mycompany.authenticationservices.entity.AccountDetailsEntity;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.mapper.*;
import com.mycompany.authenticationservices.repository.AccountDetailsRepository;
import com.mycompany.authenticationservices.service.AccountDetailsService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;


@Service
@RequiredArgsConstructor
public class AccountDetailsServiceImpl implements AccountDetailsService {
    private final AccountDetailsRepository accountDetailsRepository;

    @Override
    public AccountDetailsDTO save(AccountDetailsDTO accountDetailsDTO) {
        AccountDetailsEntity accountDetails = AccountDetailsMapper.dtoToEntity().map(accountDetailsDTO)
                .setAccountId(null); // always a new account with a generated id
        return AccountDetailsMapper.entityToDto().map(accountDetailsRepository.save(accountDetails));
    }

    @Override
    public AccountDetailsDTO getByAccountId(String accountId) {
        return AccountDetailsMapper.entityToDto().map(accountDetailsRepository.findByAccountId(accountId)
                .orElseThrow(() -> new DataNotFoundException("Account details not found by this account id : " + accountId)));
    }

    @Override
    public AccountDetailsDTO update(AccountDetailsDTO accountDetailsDTO) {
        String accountId = accountDetailsDTO.getAccountId();
        return AccountDetailsMapper.entityToDto().map(accountDetailsRepository.findByAccountId(accountId).map(accountDetails -> {
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(accountDetailsDTO.getName())))
                accountDetails.setName(accountDetailsDTO.getName().trim());
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(accountDetailsDTO.getMotto())))
                accountDetails.setMotto(accountDetailsDTO.getMotto().trim());
            if (!ObjectUtils.isEmpty(accountDetailsDTO.getIndustryType()))
                accountDetails.setIndustryType(accountDetailsDTO.getIndustryType());
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(accountDetailsDTO.getWebsiteAddress())))
                accountDetails.setWebsiteAddress(accountDetailsDTO.getWebsiteAddress().trim());
            if (!ObjectUtils.isEmpty(accountDetailsDTO.getTeamSize()))
                accountDetails.setTeamSize(accountDetailsDTO.getTeamSize());
            if (!ObjectUtils.isEmpty(StringUtils.trimToNull(accountDetailsDTO.getAddress())))
                accountDetails.setAddress(accountDetailsDTO.getAddress().trim());
            return accountDetailsRepository.save(accountDetails);
        }).orElseThrow(() -> new DataNotFoundException("Account details not found by this " + accountId)));
    }
}
