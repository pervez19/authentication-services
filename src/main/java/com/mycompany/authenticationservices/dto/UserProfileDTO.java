package com.mycompany.authenticationservices.dto;

import com.mycompany.authenticationservices.enums.Gender;
import com.mycompany.authenticationservices.enums.Religion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.apache.commons.lang3.StringUtils;

/** The signed-in user's own profile. An email in a request is ignored: it cannot be changed. */
public record UserProfileDTO(
        @NotBlank(message = "name is mandatory") @Size(min = 2, max = 100) String name,
        String email,
        @Size(max = 255) @Pattern(regexp = "https://\\S+", message = "image URL must start with https://") String imageUrl,
        Long birthDate, // epoch milliseconds
        Gender gender,
        Religion religion) {

    public UserProfileDTO {
        name = StringUtils.trimToNull(name);
        imageUrl = StringUtils.trimToNull(imageUrl);
    }
}
