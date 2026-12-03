package com.finshot.remittance.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class MoneyCalculator {
    private static final BigDecimal FEE_RATE = new BigDecimal("0.01");
    private static final BigDecimal MIN_FEE_KRW = new BigDecimal("3000");
    private static final BigDecimal FX_RATE_KRW_TO_PHP = new BigDecimal("0.0412");

    public record CalculationResult(
            long sendAmount,
            long fee,
            long totalDebit,
            String receiveAmount
    ) {}

    public CalculationResult calculate(long sendAmount) {
        BigDecimal send = BigDecimal.valueOf(sendAmount);

        BigDecimal rawFee = send.multiply(FEE_RATE).setScale(0, RoundingMode.HALF_UP);
        long fee = rawFee.max(MIN_FEE_KRW).longValueExact();

        long totalDebit = Math.addExact(sendAmount, fee);

        BigDecimal receive = send.multiply(FX_RATE_KRW_TO_PHP).setScale(2, RoundingMode.HALF_UP);

        return new CalculationResult(sendAmount, fee, totalDebit, receive.toPlainString());
    }
}
