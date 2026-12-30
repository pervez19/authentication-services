package com.mycompany.authenticationservices.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.stream.Stream;

/**
 * The kind of a role. ROLE_SUPER_ADMIN and ROLE_ADMIN are the two roles shared by all accounts; every role an
 * account creates is ROLE_CUSTOM. That code grants nothing: a custom role can do only what its permissions allow.
 */
public enum RoleEnum {
    ROLE_ADMIN("ROLE_ADMIN"),
    ROLE_CUSTOM("ROLE_CUSTOM"),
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
