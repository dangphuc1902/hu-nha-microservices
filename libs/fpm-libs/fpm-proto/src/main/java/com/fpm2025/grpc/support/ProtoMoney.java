package com.fpm2025.grpc.support;

import com.fpm2025.grpc.protocol.Money;

import java.math.BigDecimal;

/** Doi BigDecimal va Money trong proto, giu nguyen gia tri. */
public final class ProtoMoney {

    private static final String DEFAULT_CURRENCY = "VND";

    private ProtoMoney() {
    }

    public static Money of(BigDecimal amount, String currency) {
        return Money.newBuilder()
                .setAmount(amount != null ? amount.toPlainString() : "0")
                .setCurrency(currency != null && !currency.isBlank() ? currency : DEFAULT_CURRENCY)
                .build();
    }

    /** @throws IllegalArgumentException neu ben gui de trong hoac gui chuoi khong phai so */
    public static BigDecimal toBigDecimal(Money money) {
        try {
            return new BigDecimal(money.getAmount());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid money amount: '" + money.getAmount() + "'");
        }
    }
}
