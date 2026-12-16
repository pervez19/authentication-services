package com.mycompany.authenticationservices.service;

import com.mycompany.authenticationservices.dto.AccountDetailsDTO;

import java.util.List;

public interface AccountDetailsService {
    AccountDetailsDTO save(AccountDetailsDTO accountDetailsDTO);

    AccountDetailsDTO getByAccountId(String accountId);

    List<AccountDetailsDTO> getAll();

    AccountDetailsDTO updateByAccountId(String accountId, AccountDetailsDTO accountDetailsDTO);
}
