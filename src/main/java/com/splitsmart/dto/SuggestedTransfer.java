package com.splitsmart.dto;

import java.math.BigDecimal;

public record SuggestedTransfer(
        Long fromUserId,
        String fromName,
        Long toUserId,
        String toName,
        BigDecimal amount
) {
}
