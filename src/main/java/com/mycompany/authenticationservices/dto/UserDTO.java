package com.mycompany.authenticationservices.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import com.mycompany.authenticationservices.enums.RoleEnum;
import jakarta.validation.constraints.*;
import lombok.*;
import lombok.experimental.Accessors;

import java.util.List;


@Getter
@Setter
@Accessors(chain = true)
@RequiredArgsConstructor
public class UserDTO {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY) // in responses only; updates take the id from the URL
    private Long id;
    @NotBlank(message = "name is mandatory")
    @Size(min = 2, max = 100)
    private String name;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY) // in responses only; requests use the AuthenticatedUser's
    private String accountId;
    @Email
    @NotNull
    @NotBlank(message = "email is mandatory")
    private String email;
    private List<RoleEnum> roles; // read-only: the types of the user's roles
    private List<Long> roleIds; // roles of the account to assign (create), or to add (patch); returned as the user's roles
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long createdAt; // epoch milliseconds
    @JsonProperty(access = JsonProperty.Access.READ_ONLY) // changed only by /activate and /deactivate
    private Boolean enabled;
}


