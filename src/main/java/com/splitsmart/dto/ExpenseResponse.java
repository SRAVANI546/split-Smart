package com.splitsmart.dto;

import com.splitsmart.models.Expense;
import com.splitsmart.models.User;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public record ExpenseResponse(
        Long id,
        String description,
        BigDecimal amount,
        LocalDate expenseDate,
        Long groupId,
        UserResponse paidBy,
        List<UserResponse> participants,
        BigDecimal sharePerParticipant,
        Instant createdAt
) {

    public static ExpenseResponse from(Expense expense) {
        List<UserResponse> participants = expense.getParticipants().stream()
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .map(UserResponse::from)
                .toList();
        BigDecimal share = participants.isEmpty()
                ? BigDecimal.ZERO
                : expense.getAmount().divide(BigDecimal.valueOf(participants.size()), 2, java.math.RoundingMode.HALF_UP);
        return new ExpenseResponse(
                expense.getId(),
                expense.getDescription(),
                expense.getAmount(),
                expense.getExpenseDate(),
                expense.getGroup().getId(),
                UserResponse.from(expense.getPaidBy()),
                participants,
                share,
                expense.getCreatedAt()
        );
    }
}
