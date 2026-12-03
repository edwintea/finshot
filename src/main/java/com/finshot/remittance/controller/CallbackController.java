package com.finshot.remittance.controller;

import com.finshot.remittance.dto.PartnerCallbackRequest;
import com.finshot.remittance.dto.PartnerCallbackResponse;
import com.finshot.remittance.service.TransferService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/callbacks")
public class CallbackController {
    private final TransferService transferService;

    public CallbackController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping("/partner")
    public PartnerCallbackResponse partnerCallback(@RequestBody PartnerCallbackRequest request) {
        return transferService.handlePartnerCallback(request);
    }
}
