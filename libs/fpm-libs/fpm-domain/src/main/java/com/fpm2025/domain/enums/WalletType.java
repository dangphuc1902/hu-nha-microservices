package com.fpm2025.domain.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

@Getter
@RequiredArgsConstructor
public enum WalletType {
    CASH("CASH"),
    CARD("CARD"),
    BANK("BANK"),
    SHARED("SHARED"),
    FAMILY("FAMILY"),
    SAVINGS("SAVINGS"),
    E_WALLET("E_WALLET"),
    OTHER("OTHER");

    private final String value;

    @JsonValue
    public String getValue() {
        return value;
    }

    @JsonCreator
    public static WalletType fromValue(String value) {
        return Arrays.stream(values())
                .filter(v -> v.value.equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid WalletType: " + value));
    }

    @Override
    public String toString() {
        return value;
    }
}
