package com.mycompany.authenticationservices.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.mycompany.authenticationservices.enums.IndustryTypeEnum;
import com.mycompany.authenticationservices.enums.TeamSizeEnum;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class AccountDetailsDTO {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY) // in responses only; requests use the AuthenticatedUser's
    private String accountId;
    private String name;
    private String motto;
    private String address;
    @Enumerated(EnumType.STRING)
    private IndustryTypeEnum industryType;
    @Enumerated(EnumType.STRING)
    private TeamSizeEnum teamSize;
    private String websiteAddress;
}
