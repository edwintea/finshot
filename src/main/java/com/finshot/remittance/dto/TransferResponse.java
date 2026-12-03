package com.finshot.remittance.dto;

import com.finshot.remittance.entity.TransferEntity;

public record TransferResponse(
        String transferId,
        String status,
        String sendAmount,
        String fee,
        String totalDebit,
        String receiveAmount,
        String partnerRef,
        String failureReason,
        String createdAt
) {
    public static TransferResponse from(TransferEntity e) {
        return new TransferResponse(
                e.getTransferId(),
                e.getStatus(),
                String.valueOf(e.getSendAmount()),
                String.valueOf(e.getFee()),
                String.valueOf(e.getTotalDebit()),
                e.getReceiveAmount().setScale(2).toPlainString(),
                e.getPartnerRef(),
                e.getFailureReason(),
                e.getCreatedAt()
        );
    }
}
