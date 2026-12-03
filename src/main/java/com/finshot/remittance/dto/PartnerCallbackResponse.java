package com.finshot.remittance.dto;

public record PartnerCallbackResponse(
        String transferId,
        String partnerRef,
        String status,
        String eventId
) {}
