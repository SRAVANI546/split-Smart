package com.splitsmart.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SettlementRequest(
        @NotNull(message = "groupId is required") Long groupId,
        Long expenseId,

        @NotNull(message = "payerId is required") Long payerId,
        @NotNull(message = "recipientId is required") Long recipientId,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than zero")
        BigDecimal amount
) {
}
