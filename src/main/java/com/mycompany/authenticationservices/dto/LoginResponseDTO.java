package com.mycompany.authenticationservices.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

@Data
@RequiredArgsConstructor
@Accessors(chain = true)
public class LoginResponseDTO {
    private String uuid;
    private String accountId;
    private String name;
    private String email;
    private String imageUrl;
    private String token;
    private Integer tokenDuration;
    @JsonIgnore // never in the body, where page scripts could read it: the controller sends it as an HttpOnly cookie
    private String refreshToken;
    private Integer refreshTokenDuration;
    private List roles;
    private List permissions;
}
