package com.splitsmart.controllers;

import com.splitsmart.dto.SettlementRequest;
import com.splitsmart.dto.SettlementResponse;
import com.splitsmart.services.SettlementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settlements")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @PostMapping
    public ResponseEntity<SettlementResponse> create(@Valid @RequestBody SettlementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(settlementService.create(request));
    }

    @GetMapping("/{settlementId}")
    public ResponseEntity<SettlementResponse> get(@PathVariable Long settlementId) {
        return ResponseEntity.ok(settlementService.get(settlementId));
    }

    @DeleteMapping("/{settlementId}")
    public ResponseEntity<Void> delete(@PathVariable Long settlementId) {
        settlementService.delete(settlementId);
        return ResponseEntity.noContent().build();
    }
}
