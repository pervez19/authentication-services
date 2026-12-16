package com.mycompany.authenticationservices.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.stream.Stream;

/**
 * The fixed role types. Every role of an account has one: the account's single Super Admin role is
 * ROLE_SUPER_ADMIN; every other role (the default "Admin" and roles the account creates) is ADMIN or MODERATOR.
 */
public enum RoleEnum {
    ROLE_ADMIN("ROLE_ADMIN"),
    ROLE_MODERATOR("ROLE_MODERATOR"),
    ROLE_SUPER_ADMIN("ROLE_SUPER_ADMIN");
    private String code;
    private RoleEnum(String code) {
        this.code = code;
    }
    @JsonCreator
    public static RoleEnum decode(final String code) {
        return Stream.of(RoleEnum.values()).filter(targetEnum -> targetEnum.code.equals(code)).findFirst().orElse(null);
    }

    @JsonValue
    public String getCode() {
        return code;
    }
}
