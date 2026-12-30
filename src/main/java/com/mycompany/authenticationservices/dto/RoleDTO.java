package com.mycompany.authenticationservices.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import com.mycompany.authenticationservices.enums.RoleEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Accessors(chain = true)
@RequiredArgsConstructor
public class RoleDTO {
    private long id;
    private String name;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY) // set by the server
    @Enumerated(EnumType.STRING)
    private RoleEnum code;
    private String description;
    private String welcomePageURL;
    private Boolean isDefault; // read-only: ignored on create/update
    @JsonProperty(access = JsonProperty.Access.READ_ONLY) // in responses only; requests use the AuthenticatedUser's
    private String accountId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long createdAt; // epoch milliseconds
}
