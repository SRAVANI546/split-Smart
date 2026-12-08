package com.splitsmart.services;

import com.splitsmart.dto.*;
import com.splitsmart.exceptions.ApiException;
import com.splitsmart.models.Expense;
import com.splitsmart.models.Group;
import com.splitsmart.models.Settlement;
import com.splitsmart.models.User;
import com.splitsmart.repositories.ExpenseRepository;
import com.splitsmart.repositories.SettlementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SettlementService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final SettlementRepository settlementRepository;
    private final ExpenseRepository expenseRepository;
    private final GroupService groupService;
    private final UserService userService;

    public SettlementService(SettlementRepository settlementRepository,
                             ExpenseRepository expenseRepository,
                             GroupService groupService,
                             UserService userService) {
        this.settlementRepository = settlementRepository;
        this.expenseRepository = expenseRepository;
        this.groupService = groupService;
        this.userService = userService;
    }

    @Transactional
    public SettlementResponse create(SettlementRequest request) {
        Group group = groupService.getMemberGroup(request.groupId());
        User payer = userService.getById(request.payerId());
        User recipient = userService.getById(request.recipientId());
        if (payer.getId().equals(recipient.getId())) {
            throw ApiException.badRequest("Payer and recipient must be different users");
        }
        if (!groupService.isMember(group, payer) || !groupService.isMember(group, recipient)) {
            throw ApiException.badRequest("Both payer and recipient must be members of the group");
        }

        Settlement settlement = new Settlement();
        settlement.setGroup(group);
        settlement.setPayer(payer);
        settlement.setRecipient(recipient);
        settlement.setAmount(request.amount());
        if (request.expenseId() != null) {
            Expense expense = expenseRepository.findById(request.expenseId())
                    .orElseThrow(() -> ApiException.notFound("Expense not found with id " + request.expenseId()));
            if (!expense.getGroup().getId().equals(group.getId())) {
                throw ApiException.badRequest("The expense does not belong to this group");
            }
            settlement.setExpense(expense);
        }
        return SettlementResponse.from(settlementRepository.save(settlement));
    }

    @Transactional(readOnly = true)
    public List<SettlementResponse> listForGroup(Long groupId) {
        groupService.getMemberGroup(groupId);
        return settlementRepository.findByGroupId(groupId).stream()
                .map(SettlementResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SettlementResponse get(Long settlementId) {
        return SettlementResponse.from(getMemberSettlement(settlementId));
    }

    @Transactional
    public void delete(Long settlementId) {
        Settlement settlement = getMemberSettlement(settlementId);
        settlementRepository.delete(settlement);
    }

    @Transactional(readOnly = true)
    public GroupBalanceResponse balances(Long groupId) {
        Group group = groupService.getMemberGroup(groupId);
        List<Expense> expenses = expenseRepository.findByGroupId(groupId);
        List<MemberBalance> balances = computeBalances(group.getMembers(), expenses);
        return new GroupBalanceResponse(
                group.getId(),
                group.getName(),
                balances,
                suggestSettlements(balances)
        );
    }

    private Settlement getMemberSettlement(Long settlementId) {
        Settlement settlement = settlementRepository.findById(settlementId)
                .orElseThrow(() -> ApiException.notFound("Settlement not found with id " + settlementId));
        groupService.getMemberGroup(settlement.getGroup().getId());
        return settlement;
    }

    /**
     * Net balance per member: what they paid minus their share of every expense they participate in.
     * A positive net balance means the group owes them money.
     */
    static List<MemberBalance> computeBalances(Iterable<User> members, List<Expense> expenses) {
        Map<Long, User> users = new HashMap<>();
        Map<Long, BigDecimal> paid = new HashMap<>();
        Map<Long, BigDecimal> share = new HashMap<>();
        for (User member : members) {
            users.put(member.getId(), member);
            paid.put(member.getId(), ZERO);
            share.put(member.getId(), ZERO);
        }

        for (Expense expense : expenses) {
            paid.merge(expense.getPaidBy().getId(), expense.getAmount(), BigDecimal::add);
            int participantCount = expense.getParticipants().size();
            if (participantCount == 0) {
                continue;
            }
            BigDecimal perParticipant = expense.getAmount()
                    .divide(BigDecimal.valueOf(participantCount), 2, java.math.RoundingMode.HALF_UP);
            for (User participant : expense.getParticipants()) {
                share.merge(participant.getId(), perParticipant, BigDecimal::add);
            }
        }

        List<MemberBalance> result = new ArrayList<>();
        for (User member : users.values()) {
            BigDecimal memberPaid = paid.get(member.getId());
            BigDecimal memberShare = share.get(member.getId());
            result.add(new MemberBalance(
                    member.getId(),
                    member.getName(),
                    memberPaid,
                    memberShare,
                    memberPaid.subtract(memberShare)));
        }
        result.sort(Comparator.comparing(MemberBalance::name, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    /**
     * Greedy simplification of who should pay whom so that every net balance reaches zero.
     */
    static List<SuggestedTransfer> suggestSettlements(List<MemberBalance> balances) {
        List<MemberBalance> debtors = new ArrayList<>();
        List<MemberBalance> creditors = new ArrayList<>();
        for (MemberBalance balance : balances) {
            int sign = balance.netBalance().compareTo(BigDecimal.ZERO);
            if (sign < 0) {
                debtors.add(balance);
            } else if (sign > 0) {
                creditors.add(balance);
            }
        }

        List<SuggestedTransfer> transfers = new ArrayList<>();
        int debtorIndex = 0;
        int creditorIndex = 0;
        BigDecimal debtLeft = debtors.isEmpty() ? ZERO : debtors.get(0).netBalance().negate();
        BigDecimal creditLeft = creditors.isEmpty() ? ZERO : creditors.get(0).netBalance();

        while (debtorIndex < debtors.size() && creditorIndex < creditors.size()) {
            MemberBalance debtor = debtors.get(debtorIndex);
            MemberBalance creditor = creditors.get(creditorIndex);
            BigDecimal amount = debtLeft.min(creditLeft);
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                transfers.add(new SuggestedTransfer(
                        debtor.userId(), debtor.name(),
                        creditor.userId(), creditor.name(),
                        amount));
            }
            debtLeft = debtLeft.subtract(amount);
            creditLeft = creditLeft.subtract(amount);

            if (debtLeft.compareTo(BigDecimal.ZERO) <= 0) {
                debtorIndex++;
                if (debtorIndex < debtors.size()) {
                    debtLeft = debtors.get(debtorIndex).netBalance().negate();
                }
            }
            if (creditLeft.compareTo(BigDecimal.ZERO) <= 0) {
                creditorIndex++;
                if (creditorIndex < creditors.size()) {
                    creditLeft = creditors.get(creditorIndex).netBalance();
                }
            }
        }
        return transfers;
    }
}
