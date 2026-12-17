package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.access.prepost.PreAuthorize;
import com.mycompany.authenticationservices.dto.AccountDetailsDTO;
import com.mycompany.authenticationservices.dto.Response;
import com.mycompany.authenticationservices.service.AccountDetailsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/account-details")
public class AccountDetailsRestController {

    private final AccountDetailsService accountDetailsService;

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ACCOUNT + ")")
    @GetMapping("/account/{accountId}")
    public ResponseEntity<?> getAccountDetailsByAccountId(@PathVariable String accountId) {
        return ResponseEntity.ok(new Response("success", "Account Details Loaded Successfully !", accountDetailsService.getByAccountId(accountId)));
    }

    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_ACCOUNT + ") and #accountDetailsDTO.accountId == principal.accountId")
    @PutMapping
    public ResponseEntity<Response> updateAccountDetailsByAccountId(@RequestBody AccountDetailsDTO accountDetailsDTO) {
        return ResponseEntity.ok(new Response("success", "Account Details Updated Successfully", accountDetailsService.update(accountDetailsDTO)));
    }

}
