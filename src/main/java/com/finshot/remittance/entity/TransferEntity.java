package com.finshot.remittance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "transfers")
public class TransferEntity {
    @Id
    @Column(name = "transfer_id", length = 36)
    private String transferId;

    @Column(name = "customer_id", length = 10, nullable = false)
    private String customerId;

    @Column(name = "send_currency", length = 10, nullable = false)
    private String sendCurrency;

    @Column(name = "receive_currency", length = 10, nullable = false)
    private String receiveCurrency;

    @Column(name = "send_amount", nullable = false)
    private long sendAmount;

    @Column(name = "fee", nullable = false)
    private long fee;

    @Column(name = "total_debit", nullable = false)
    private long totalDebit;

    @Column(name = "receive_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal receiveAmount;

    @Column(name = "recipient_name", length = 100, nullable = false)
    private String recipientName;

    @Column(name = "status", length = 20, nullable = false)
    private String status;

    @Column(name = "partner_ref", length = 64, unique = true)
    private String partnerRef;

    @Column(name = "failure_reason", length = 255)
    private String failureReason;

    @Column(name = "created_at", length = 40, nullable = false)
    private String createdAt;

    public String getTransferId() { return transferId; }
    public void setTransferId(String transferId) { this.transferId = transferId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getSendCurrency() { return sendCurrency; }
    public void setSendCurrency(String sendCurrency) { this.sendCurrency = sendCurrency; }
    public String getReceiveCurrency() { return receiveCurrency; }
    public void setReceiveCurrency(String receiveCurrency) { this.receiveCurrency = receiveCurrency; }
    public long getSendAmount() { return sendAmount; }
    public void setSendAmount(long sendAmount) { this.sendAmount = sendAmount; }
    public long getFee() { return fee; }
    public void setFee(long fee) { this.fee = fee; }
    public long getTotalDebit() { return totalDebit; }
    public void setTotalDebit(long totalDebit) { this.totalDebit = totalDebit; }
    public BigDecimal getReceiveAmount() { return receiveAmount; }
    public void setReceiveAmount(BigDecimal receiveAmount) { this.receiveAmount = receiveAmount; }
    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPartnerRef() { return partnerRef; }
    public void setPartnerRef(String partnerRef) { this.partnerRef = partnerRef; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
