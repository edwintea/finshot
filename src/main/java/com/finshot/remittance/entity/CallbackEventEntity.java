package com.finshot.remittance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "callback_events")
public class CallbackEventEntity {
    @Id
    @Column(name = "event_id", length = 128)
    private String eventId;

    @Column(name = "partner_ref", length = 64, nullable = false)
    private String partnerRef;

    @Column(name = "transfer_id", length = 36, nullable = false)
    private String transferId;

    @Column(name = "processed_at", length = 40, nullable = false)
    private String processedAt;

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getPartnerRef() { return partnerRef; }
    public void setPartnerRef(String partnerRef) { this.partnerRef = partnerRef; }
    public String getTransferId() { return transferId; }
    public void setTransferId(String transferId) { this.transferId = transferId; }
    public String getProcessedAt() { return processedAt; }
    public void setProcessedAt(String processedAt) { this.processedAt = processedAt; }
}
