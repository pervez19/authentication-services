package com.mycompany.authenticationservices.serviceImpl;

import com.mycompany.authenticationservices.dto.AccountDetailsDTO;
import com.mycompany.authenticationservices.entity.AccountDetailsEntity;
import com.mycompany.authenticationservices.exception.DataNotFoundException;
import com.mycompany.authenticationservices.mapper.AppMapper;
import com.mycompany.authenticationservices.repository.AccountDetailsRepository;
import com.mycompany.authenticationservices.security.CurrentUser;
import com.mycompany.authenticationservices.service.AccountDetailsService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AccountDetailsServiceImpl implements AccountDetailsService {
    private final AccountDetailsRepository accountDetailsRepository;

    @Override
    public AccountDetailsDTO save(AccountDetailsDTO accountDetailsDTO) {
        AccountDetailsEntity accountDetails = AppMapper.accountDetailsDtoToEntity(accountDetailsDTO)
                .setAccountId(null); // always a new account with a generated id
        return AppMapper.accountDetailsEntityToDTO(accountDetailsRepository.save(accountDetails));
    }

    @Override
    public AccountDetailsDTO getByAccountId(String accountId) {
        return AppMapper.accountDetailsEntityToDTO(findMyAccount(accountId)
                .orElseThrow(() -> new DataNotFoundException("Account details not found by this account id : " + accountId)));
    }

    @Override
    public List<AccountDetailsDTO> getAll() {
        return List.of(getByAccountId(CurrentUser.accountId())); // an account only sees itself
    }

    @Override
    public AccountDetailsDTO updateByAccountId(String accountId, AccountDetailsDTO accountDetailsDTO) {
        return AppMapper.accountDetailsEntityToDTO(findMyAccount(accountId).map(accountDetails -> {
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

    // Another account is reported as "not found", so account ids cannot be probed.
    private Optional<AccountDetailsEntity> findMyAccount(String accountId) {
        return CurrentUser.accountId().equals(accountId) ? accountDetailsRepository.findByAccountId(accountId) : Optional.empty();
    }
}
