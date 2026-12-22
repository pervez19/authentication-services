package com.mycompany.authenticationservices.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class SignupDTO extends UserDTO {
    @NotBlank
    @NotNull
    @Size(min = 8, message = "Password should have at least 8 characters")
    private String password;
}
