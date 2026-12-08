package com.splitsmart.services;

import com.splitsmart.dto.MemberBalance;
import com.splitsmart.dto.SuggestedTransfer;
import com.splitsmart.models.Expense;
import com.splitsmart.models.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementServiceTest {

    private User user(Long id, String name) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(name.toLowerCase() + "@example.com");
        return user;
    }

    private Expense expense(User paidBy, String amount, User... participants) {
        Expense expense = new Expense();
        expense.setPaidBy(paidBy);
        expense.setAmount(new BigDecimal(amount));
        expense.setParticipants(Set.of(participants));
        return expense;
    }

    @Test
    void splitsExpensesEvenlyAcrossParticipants() {
        User alice = user(1L, "Alice");
        User bob = user(2L, "Bob");

        List<MemberBalance> balances = SettlementService.computeBalances(
                List.of(alice, bob),
                List.of(expense(alice, "100.00", alice, bob)));

        assertThat(balances).hasSize(2);
        assertThat(balances.get(0).name()).isEqualTo("Alice");
        assertThat(balances.get(0).paid()).isEqualByComparingTo("100.00");
        assertThat(balances.get(0).share()).isEqualByComparingTo("50.00");
        assertThat(balances.get(0).netBalance()).isEqualByComparingTo("50.00");
        assertThat(balances.get(1).netBalance()).isEqualByComparingTo("-50.00");
    }

    @Test
    void suggestsTransfersThatClearEveryBalance() {
        User alice = user(1L, "Alice");
        User bob = user(2L, "Bob");
        User carol = user(3L, "Carol");

        List<MemberBalance> balances = SettlementService.computeBalances(
                List.of(alice, bob, carol),
                List.of(expense(alice, "90.00", alice, bob, carol)));

        List<SuggestedTransfer> transfers = SettlementService.suggestSettlements(balances);

        assertThat(transfers).hasSize(2);
        assertThat(transfers).allSatisfy(transfer -> {
            assertThat(transfer.toName()).isEqualTo("Alice");
            assertThat(transfer.amount()).isEqualByComparingTo("30.00");
        });
        assertThat(transfers).extracting(SuggestedTransfer::fromName)
                .containsExactlyInAnyOrder("Bob", "Carol");
    }

    @Test
    void balancesNetToZeroWhenEveryoneIsSettled() {
        User alice = user(1L, "Alice");
        User bob = user(2L, "Bob");

        List<MemberBalance> balances = SettlementService.computeBalances(
                List.of(alice, bob),
                List.of(expense(alice, "40.00", alice, bob), expense(bob, "40.00", alice, bob)));

        assertThat(balances).allSatisfy(balance ->
                assertThat(balance.netBalance()).isEqualByComparingTo("0.00"));
        assertThat(SettlementService.suggestSettlements(balances)).isEmpty();
    }
}
