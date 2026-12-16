package com.mycompany.authenticationservices.controller;

import com.mycompany.authenticationservices.helper.AuthorizationConstants;
import org.springframework.security.access.prepost.PreAuthorize;
import com.mycompany.authenticationservices.dto.AccountDetailsDTO;
import com.mycompany.authenticationservices.dto.Response;
import com.mycompany.authenticationservices.service.AccountDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/account-details")
public class AccountDetailsController {

    private final AccountDetailsService accountDetailsService;

    @Operation(summary = "Get all account details", description = "Get all account details exist in DB")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "get account details response", content = @Content(array = @ArraySchema(schema = @Schema(implementation = AccountDetailsDTO.class)))),
            @ApiResponse(responseCode = "404, 500", description = "Not Found , Internal Server Error", content = @Content(array = @ArraySchema(schema = @Schema(implementation = Response.class))))})
    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ACCOUNT + ")")
    @GetMapping
    public ResponseEntity<?> getAllAccountDetails() {
        log.info("getting all account details data from DB ");
        return ResponseEntity.ok(new Response("success", "Account Details List Retrieved Successfully", accountDetailsService.getAll()));
    }

    @Operation(summary = "Find account details by account id", description = "Find account details by account id")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Account Details Found", content = @Content(array = @ArraySchema(schema = @Schema(implementation = AccountDetailsDTO.class)))),
            @ApiResponse(responseCode = "404, 500", description = "Account details not found, Internal Server Error", content = @Content(array = @ArraySchema(schema = @Schema(implementation = Response.class))))})
    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.READ_ACCOUNT + ")")
    @GetMapping("/account/{accountId}")
    public ResponseEntity<?> getAccountDetailsByAccountId(@PathVariable String accountId) {
        return ResponseEntity.ok(new Response("success", "Account Details Loaded Successfully !", accountDetailsService.getByAccountId(accountId)));
    }

    @Operation(summary = "Update account details", description = "Update existing account details into DB")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Account details data update into database", content = @Content(array = @ArraySchema(schema = @Schema(implementation = AccountDetailsDTO.class)))),
            @ApiResponse(responseCode = "404", description = "Account details not found", content = @Content(array = @ArraySchema(schema = @Schema(implementation = Response.class))))})
    @PreAuthorize("hasAnyAuthority(" + AuthorizationConstants.UPDATE_ACCOUNT + ")")
    @PutMapping("/account/{accountId}")
    public ResponseEntity<Response> updateAccountDetailsByAccountId(@RequestBody AccountDetailsDTO accountDetailsDTO, @PathVariable String accountId) {
        return ResponseEntity.ok(new Response("success", "Account Details Updated Successfully", accountDetailsService.updateByAccountId(accountId, accountDetailsDTO)));
    }

}
