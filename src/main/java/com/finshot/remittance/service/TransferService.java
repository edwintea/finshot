package com.finshot.remittance.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finshot.remittance.dto.CreateTransferRequest;
import com.finshot.remittance.dto.PartnerCallbackRequest;
import com.finshot.remittance.dto.PartnerCallbackResponse;
import com.finshot.remittance.dto.TransferResponse;
import com.finshot.remittance.entity.CallbackEventEntity;
import com.finshot.remittance.entity.CustomerEntity;
import com.finshot.remittance.entity.IdempotencyRecordEntity;
import com.finshot.remittance.entity.TransferEntity;
import com.finshot.remittance.exception.ApiException;
import com.finshot.remittance.repository.CallbackEventRepository;
import com.finshot.remittance.repository.CustomerRepository;
import com.finshot.remittance.repository.IdempotencyRecordRepository;
import com.finshot.remittance.repository.TransferRepository;
import com.finshot.remittance.util.MoneyCalculator;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {
    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");
    private static final long DAILY_LIMIT_KRW = 3_000_000L;

    private final CustomerRepository customerRepository;
    private final TransferRepository transferRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final CallbackEventRepository callbackEventRepository;
    private final PartnerClientService partnerClientService;
    private final MoneyCalculator moneyCalculator = new MoneyCalculator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public TransferService(
            CustomerRepository customerRepository,
            TransferRepository transferRepository,
            IdempotencyRecordRepository idempotencyRepository,
            CallbackEventRepository callbackEventRepository,
            PartnerClientService partnerClientService
    ) {
        this.customerRepository = customerRepository;
        this.transferRepository = transferRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.callbackEventRepository = callbackEventRepository;
        this.partnerClientService = partnerClientService;
    }

    @Transactional
    public ResponseEntity<TransferResponse> createTransfer(
            String idempotencyKey,
            String customPartnerRef,
            boolean dispatchPartner,
            CreateTransferRequest req
    ) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "Idempotency-Key header is required");
        }
        if (req == null) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "Request body is required");
        }

        long parsedAmount = validateAndParseAmount(req.sendAmount());
        if (parsedAmount < 10_000L) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "sendAmount must be at least 10000");
        }
        if (!"KRW".equals(req.sendCurrency()) || !"PHP".equals(req.receiveCurrency())) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "Invalid currency pair; expected KRW to PHP");
        }
        if (req.recipientName() == null || req.recipientName().trim().isEmpty() || req.recipientName().length() > 100) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "recipientName must be 1 to 100 characters");
        }
        if (req.customerId() == null || req.customerId().isBlank()) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "Unknown customerId");
        }

        String hash = sha256Canonical(req, parsedAmount);

        Optional<IdempotencyRecordEntity> existing = idempotencyRepository.findById(idempotencyKey);
        if (existing.isPresent()) {
            IdempotencyRecordEntity record = existing.get();
            if (!record.getRequestHash().equals(hash)) {
                throw new ApiException("CONFLICT", HttpStatus.CONFLICT, "Idempotency-Key reused with different request payload");
            }
            TransferEntity existingTransfer = transferRepository.findById(record.getTransferId())
                    .orElseThrow(() -> new ApiException("NOT_FOUND", HttpStatus.NOT_FOUND, "Transfer not found"));
            return ResponseEntity.status(HttpStatus.CREATED).body(TransferResponse.from(existingTransfer));
        }

        CustomerEntity customer = customerRepository.findByIdForUpdate(req.customerId())
                .orElseThrow(() -> new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "Unknown customerId"));

        Instant now = Instant.now();
        LocalDate todaySeoul = now.atZone(SEOUL_ZONE).toLocalDate();
        List<TransferEntity> activeTransfers = transferRepository.findActiveTransfersByCustomer(customer.getCustomerId());
        long usedToday = activeTransfers.stream()
                .filter(t -> Instant.parse(t.getCreatedAt()).atZone(SEOUL_ZONE).toLocalDate().equals(todaySeoul))
                .mapToLong(TransferEntity::getSendAmount)
                .sum();

        if (usedToday + parsedAmount > DAILY_LIMIT_KRW) {
            throw new ApiException("LIMIT_EXCEEDED", HttpStatus.UNPROCESSABLE_ENTITY,
                    "Daily limit of 3000000 KRW exceeded");
        }

        var calc = moneyCalculator.calculate(parsedAmount);
        TransferEntity entity = new TransferEntity();
        entity.setTransferId(UUID.randomUUID().toString());
        entity.setCustomerId(customer.getCustomerId());
        entity.setSendCurrency(req.sendCurrency());
        entity.setReceiveCurrency(req.receiveCurrency());
        entity.setSendAmount(calc.sendAmount());
        entity.setFee(calc.fee());
        entity.setTotalDebit(calc.totalDebit());
        entity.setReceiveAmount(new BigDecimal(calc.receiveAmount()));
        entity.setRecipientName(req.recipientName().trim());
        entity.setStatus("REQUESTED");
        entity.setCreatedAt(now.toString());

        try {
            transferRepository.save(entity);
            IdempotencyRecordEntity idem = new IdempotencyRecordEntity();
            idem.setIdempotencyKey(idempotencyKey);
            idem.setRequestHash(hash);
            idem.setTransferId(entity.getTransferId());
            idempotencyRepository.saveAndFlush(idem);
        } catch (DataIntegrityViolationException ex) {
            IdempotencyRecordEntity raced = idempotencyRepository.findById(idempotencyKey)
                    .orElseThrow(() -> ex);
            if (!raced.getRequestHash().equals(hash)) {
                throw new ApiException("CONFLICT", HttpStatus.CONFLICT, "Idempotency-Key reused with different request payload");
            }
            TransferEntity existingTransfer = transferRepository.findById(raced.getTransferId())
                    .orElseThrow(() -> new ApiException("NOT_FOUND", HttpStatus.NOT_FOUND, "Transfer not found"));
            return ResponseEntity.status(HttpStatus.CREATED).body(TransferResponse.from(existingTransfer));
        }

        if (dispatchPartner) {
            String partnerRef = (customPartnerRef != null && !customPartnerRef.isBlank())
                    ? customPartnerRef.trim()
                    : generateDefaultSuccessRef();
            entity.setPartnerRef(partnerRef);
            entity.setStatus("SENDING");
            transferRepository.saveAndFlush(entity);

            boolean accepted = partnerClientService.submitWithRetry(partnerRef);
            if (!accepted) {
                entity.setStatus("FAILED");
                entity.setFailureReason("Partner rejected or failed after 3 attempts");
                transferRepository.save(entity);
            }
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(TransferResponse.from(entity));
    }

    public TransferResponse getTransfer(String transferId) {
        TransferEntity entity = transferRepository.findById(transferId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", HttpStatus.NOT_FOUND, "Transfer not found"));
        return TransferResponse.from(entity);
    }

    @Transactional
    public TransferResponse cancelTransfer(String transferId) {
        TransferEntity entity = transferRepository.findById(transferId)
                .orElseThrow(() -> new ApiException("NOT_FOUND", HttpStatus.NOT_FOUND, "Transfer not found"));
        if (!"REQUESTED".equals(entity.getStatus())) {
            throw new ApiException("CONFLICT", HttpStatus.CONFLICT, "Only REQUESTED transfers can be cancelled");
        }
        entity.setStatus("CANCELLED");
        transferRepository.save(entity);
        return TransferResponse.from(entity);
    }

    @Transactional
    public PartnerCallbackResponse handlePartnerCallback(PartnerCallbackRequest req) {
        if (req == null || req.partnerRef() == null || req.partnerRef().isBlank()
                || req.eventId() == null || req.eventId().isBlank()) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "partnerRef and eventId are required");
        }

        TransferEntity transfer = transferRepository.findByPartnerRef(req.partnerRef())
                .orElseThrow(() -> new ApiException("NOT_FOUND", HttpStatus.NOT_FOUND, "Unknown partnerRef"));

        Optional<CallbackEventEntity> existingEvent = callbackEventRepository.findById(req.eventId());
        if (existingEvent.isPresent()) {
            return new PartnerCallbackResponse(
                    transfer.getTransferId(),
                    transfer.getPartnerRef(),
                    transfer.getStatus(),
                    req.eventId()
            );
        }

        if (!"SENDING".equals(transfer.getStatus())) {
            throw new ApiException("CONFLICT", HttpStatus.CONFLICT, "Callback allowed only from SENDING status");
        }

        transfer.setStatus("COMPLETED");
        transferRepository.save(transfer);

        CallbackEventEntity event = new CallbackEventEntity();
        event.setEventId(req.eventId());
        event.setPartnerRef(transfer.getPartnerRef());
        event.setTransferId(transfer.getTransferId());
        event.setProcessedAt(Instant.now().toString());
        callbackEventRepository.save(event);

        return new PartnerCallbackResponse(
                transfer.getTransferId(),
                transfer.getPartnerRef(),
                transfer.getStatus(),
                req.eventId()
        );
    }

    private String generateDefaultSuccessRef() {
        String raw = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        return "PR-" + raw + "5";
    }

    private long validateAndParseAmount(String rawAmount) {
        if (rawAmount == null || !rawAmount.matches("^-?\\d+$")) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "sendAmount must be a whole integer string");
        }
        try {
            long val = Long.parseLong(rawAmount);
            if (val <= 0) {
                throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "sendAmount must be greater than 0");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ApiException("VALIDATION_ERROR", HttpStatus.BAD_REQUEST, "sendAmount is out of range");
        }
    }

    private String sha256Canonical(CreateTransferRequest req, long parsedAmount) {
        try {
            Map<String, Object> canonical = new LinkedHashMap<>();
            canonical.put("customerId", req.customerId());
            canonical.put("sendCurrency", req.sendCurrency());
            canonical.put("sendAmount", String.valueOf(parsedAmount));
            canonical.put("receiveCurrency", req.receiveCurrency());
            canonical.put("recipientName", req.recipientName().trim());
            String json = objectMapper.writeValueAsString(canonical);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(json.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to hash request", e);
        }
    }
}
