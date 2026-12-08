package com.splitsmart.controllers;

import com.splitsmart.dto.*;
import com.splitsmart.services.ExpenseService;
import com.splitsmart.services.GroupService;
import com.splitsmart.services.SettlementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groupService;
    private final ExpenseService expenseService;
    private final SettlementService settlementService;

    public GroupController(GroupService groupService,
                           ExpenseService expenseService,
                           SettlementService settlementService) {
        this.groupService = groupService;
        this.expenseService = expenseService;
        this.settlementService = settlementService;
    }

    @GetMapping
    public ResponseEntity<List<GroupResponse>> list() {
        return ResponseEntity.ok(groupService.listForCurrentUser());
    }

    @PostMapping
    public ResponseEntity<GroupResponse> create(@Valid @RequestBody GroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.create(request));
    }

    @GetMapping("/{groupId}")
    public ResponseEntity<GroupResponse> get(@PathVariable Long groupId) {
        return ResponseEntity.ok(groupService.get(groupId));
    }

    @PutMapping("/{groupId}")
    public ResponseEntity<GroupResponse> update(@PathVariable Long groupId,
                                                @Valid @RequestBody GroupRequest request) {
        return ResponseEntity.ok(groupService.update(groupId, request));
    }

    @DeleteMapping("/{groupId}")
    public ResponseEntity<Void> delete(@PathVariable Long groupId) {
        groupService.delete(groupId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{groupId}/members")
    public ResponseEntity<GroupResponse> addMember(@PathVariable Long groupId,
                                                   @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.addMember(groupId, request.email()));
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    public ResponseEntity<GroupResponse> removeMember(@PathVariable Long groupId,
                                                      @PathVariable Long userId) {
        return ResponseEntity.ok(groupService.removeMember(groupId, userId));
    }

    @GetMapping("/{groupId}/expenses")
    public ResponseEntity<List<ExpenseResponse>> expenses(@PathVariable Long groupId) {
        return ResponseEntity.ok(expenseService.listForGroup(groupId));
    }

    @PostMapping("/{groupId}/expenses")
    public ResponseEntity<ExpenseResponse> createExpense(@PathVariable Long groupId,
                                                         @Valid @RequestBody ExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(expenseService.create(groupId, request));
    }

    @GetMapping("/{groupId}/settlements")
    public ResponseEntity<List<SettlementResponse>> settlements(@PathVariable Long groupId) {
        return ResponseEntity.ok(settlementService.listForGroup(groupId));
    }

    @GetMapping("/{groupId}/balances")
    public ResponseEntity<GroupBalanceResponse> balances(@PathVariable Long groupId) {
        return ResponseEntity.ok(settlementService.balances(groupId));
    }
}
