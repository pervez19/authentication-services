package com.mycompany.authenticationservices.dto;

public record ErrorResponse(
        String status,
        String code,
        String message,
        long timestamp // epoch milliseconds (UTC)
) {}