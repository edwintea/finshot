package com.finshot.remittance.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class PartnerClientService {
    private static final Logger log = LoggerFactory.getLogger(PartnerClientService.class);

    public boolean submitWithRetry(String partnerRef) {
        long[] backoffsMs = {100L, 200L, 0L};
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                Thread.sleep(200L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.info("attempt={} partnerRef={} outcome=INTERRUPTED", attempt, partnerRef);
                return false;
            }

            boolean accepted = isDeterministicSuccess(partnerRef);
            if (accepted) {
                log.info("attempt={} partnerRef={} outcome=SUCCESS", attempt, partnerRef);
                return true;
            }

            log.info("attempt={} partnerRef={} outcome=FAILURE", attempt, partnerRef);
            if (attempt < 3) {
                try {
                    Thread.sleep(backoffsMs[attempt - 1]);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return false;
    }

    public boolean isDeterministicSuccess(String partnerRef) {
        if (partnerRef == null || partnerRef.isEmpty()) {
            return false;
        }
        char lastChar = partnerRef.charAt(partnerRef.length() - 1);
        if (Character.isDigit(lastChar)) {
            int digit = lastChar - '0';
            return digit >= 3;
        }
        return Math.abs(partnerRef.hashCode()) % 10 >= 3;
    }
}
