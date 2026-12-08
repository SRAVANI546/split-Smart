package com.splitsmart.services;

import com.splitsmart.dto.ExpenseRequest;
import com.splitsmart.dto.ExpenseResponse;
import com.splitsmart.exceptions.ApiException;
import com.splitsmart.models.Expense;
import com.splitsmart.models.Group;
import com.splitsmart.models.User;
import com.splitsmart.repositories.ExpenseRepository;
import com.splitsmart.repositories.SettlementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final SettlementRepository settlementRepository;
    private final GroupService groupService;
    private final UserService userService;

    public ExpenseService(ExpenseRepository expenseRepository,
                          SettlementRepository settlementRepository,
                          GroupService groupService,
                          UserService userService) {
        this.expenseRepository = expenseRepository;
        this.settlementRepository = settlementRepository;
        this.groupService = groupService;
        this.userService = userService;
    }

    @Transactional
    public ExpenseResponse create(Long groupId, ExpenseRequest request) {
        Group group = groupService.getMemberGroup(groupId);
        Expense expense = new Expense();
        expense.setGroup(group);
        applyRequest(expense, group, request);
        return ExpenseResponse.from(expenseRepository.save(expense));
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listForGroup(Long groupId) {
        groupService.getMemberGroup(groupId);
        return expenseRepository.findByGroupId(groupId).stream()
                .map(ExpenseResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ExpenseResponse get(Long expenseId) {
        return ExpenseResponse.from(getMemberExpense(expenseId));
    }

    @Transactional
    public ExpenseResponse update(Long expenseId, ExpenseRequest request) {
        Expense expense = getMemberExpense(expenseId);
        applyRequest(expense, expense.getGroup(), request);
        return ExpenseResponse.from(expenseRepository.save(expense));
    }

    @Transactional
    public void delete(Long expenseId) {
        Expense expense = getMemberExpense(expenseId);
        settlementRepository.deleteByExpenseId(expenseId);
        expenseRepository.delete(expense);
    }

    @Transactional(readOnly = true)
    public Expense getMemberExpense(Long expenseId) {
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> ApiException.notFound("Expense not found with id " + expenseId));
        groupService.getMemberGroup(expense.getGroup().getId());
        return expense;
    }

    private void applyRequest(Expense expense, Group group, ExpenseRequest request) {
        User payer = userService.getById(request.paidById());
        if (!groupService.isMember(group, payer)) {
            throw ApiException.badRequest("The payer must be a member of the group");
        }
        expense.setDescription(request.description().trim());
        expense.setAmount(request.amount());
        expense.setExpenseDate(request.expenseDate() == null ? LocalDate.now() : request.expenseDate());
        expense.setPaidBy(payer);

        Set<User> participants = new LinkedHashSet<>();
        if (request.participantIds() == null || request.participantIds().isEmpty()) {
            participants.add(payer);
        } else {
            for (Long participantId : request.participantIds()) {
                User participant = userService.getById(participantId);
                if (!groupService.isMember(group, participant)) {
                    throw ApiException.badRequest("Participant " + participantId + " is not a member of the group");
                }
                participants.add(participant);
            }
        }
        expense.getParticipants().clear();
        expense.getParticipants().addAll(participants);
    }
}
