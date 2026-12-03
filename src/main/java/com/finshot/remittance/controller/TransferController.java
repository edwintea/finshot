package com.finshot.remittance.controller;

import com.finshot.remittance.dto.CreateTransferRequest;
import com.finshot.remittance.dto.TransferResponse;
import com.finshot.remittance.service.TransferService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {
    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = "X-Partner-Ref", required = false) String customPartnerRef,
            @RequestHeader(value = "X-Dispatch-Partner", required = false, defaultValue = "false") boolean dispatchPartner,
            @RequestBody CreateTransferRequest request
    ) {
        return transferService.createTransfer(idempotencyKey, customPartnerRef, dispatchPartner, request);
    }

    @GetMapping("/{transferId}")
    public TransferResponse get(@PathVariable String transferId) {
        return transferService.getTransfer(transferId);
    }

    @PostMapping("/{transferId}/cancel")
    public TransferResponse cancel(@PathVariable String transferId) {
        return transferService.cancelTransfer(transferId);
    }
}
