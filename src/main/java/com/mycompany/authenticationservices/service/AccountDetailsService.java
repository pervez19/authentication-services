package com.mycompany.authenticationservices.service;

import com.mycompany.authenticationservices.dto.AccountDetailsDTO;


public interface AccountDetailsService {
    AccountDetailsDTO save(AccountDetailsDTO accountDetailsDTO);

    AccountDetailsDTO getByAccountId(String accountId);

    AccountDetailsDTO update(String accountId, AccountDetailsDTO accountDetailsDTO);
}
