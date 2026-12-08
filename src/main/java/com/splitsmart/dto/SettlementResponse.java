package com.splitsmart.dto;

import com.splitsmart.models.Settlement;

import java.math.BigDecimal;
import java.time.Instant;

public record SettlementResponse(
        Long id,
        Long groupId,
        Long expenseId,
        UserResponse payer,
        UserResponse recipient,
        BigDecimal amount,
        Instant settledAt
) {

    public static SettlementResponse from(Settlement settlement) {
        return new SettlementResponse(
                settlement.getId(),
                settlement.getGroup().getId(),
                settlement.getExpense() == null ? null : settlement.getExpense().getId(),
                UserResponse.from(settlement.getPayer()),
                UserResponse.from(settlement.getRecipient()),
                settlement.getAmount(),
                settlement.getSettledAt()
        );
    }
}
