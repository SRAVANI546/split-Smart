package com.splitsmart.controllers;

import com.splitsmart.dto.ExpenseRequest;
import com.splitsmart.dto.ExpenseResponse;
import com.splitsmart.services.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    public ExpenseController(ExpenseService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping("/{expenseId}")
    public ResponseEntity<ExpenseResponse> get(@PathVariable Long expenseId) {
        return ResponseEntity.ok(expenseService.get(expenseId));
    }

    @PutMapping("/{expenseId}")
    public ResponseEntity<ExpenseResponse> update(@PathVariable Long expenseId,
                                                  @Valid @RequestBody ExpenseRequest request) {
        return ResponseEntity.ok(expenseService.update(expenseId, request));
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<Void> delete(@PathVariable Long expenseId) {
        expenseService.delete(expenseId);
        return ResponseEntity.noContent().build();
    }
}
