package com.splitsmart.dto;

import java.math.BigDecimal;

public record MemberBalance(
        Long userId,
        String name,
        BigDecimal paid,
        BigDecimal share,
        BigDecimal netBalance
) {
}
