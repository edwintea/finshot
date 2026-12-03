package com.finshot.remittance.dto;

public record ErrorResponse(
        String error,
        String message
) {}
